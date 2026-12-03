package queueflow.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import queueflow.dao.AtencionDAO;
import queueflow.dao.ConexionBD;
import queueflow.dao.HistorialDAO;
import queueflow.dao.ServicioDAO;
import queueflow.dao.TurnoDAO;
import queueflow.dao.VentanillaDAO;
import queueflow.exception.QueueFlowException;
import queueflow.exception.ReglaNegocioException;
import queueflow.model.Atencion;
import queueflow.model.AtencionActual;
import queueflow.model.EstadoTurno;
import queueflow.model.MotorPriorizacion;
import queueflow.model.Permiso;
import queueflow.model.Servicio;
import queueflow.model.TipoTurno;
import queueflow.model.Turno;
import queueflow.model.TurnoEnCola;
import queueflow.model.Usuario;
import queueflow.model.Ventanilla;

/**
 * Coordina el flujo operativo: generar turno -> priorizar -> iniciar atención -> finalizar / cancelar.
 * Cada método (1) comprueba el permiso del usuario, (2) toma UN instante de referencia,
 * (3) aplica las reglas con los objetos del dominio y (4) persiste de forma transaccional.
 */
public class TurnoService extends BaseService {

    private static final Pattern CODIGO = Pattern.compile("^([NP])-(\\d{5,9})$");

    private final ServicioDAO servicioDAO;
    private final VentanillaDAO ventanillaDAO;
    private final TurnoDAO turnoDAO;
    private final AtencionDAO atencionDAO;
    private final HistorialDAO historialDAO;
    private final MotorPriorizacion motor;
    private final Supplier<LocalDateTime> reloj;

    public TurnoService(ConexionBD bd, ServicioDAO servicioDAO, VentanillaDAO ventanillaDAO, TurnoDAO turnoDAO,
                        AtencionDAO atencionDAO, HistorialDAO historialDAO, MotorPriorizacion motor,
                        Supplier<LocalDateTime> reloj) {
        super(bd);
        this.servicioDAO = servicioDAO;
        this.ventanillaDAO = ventanillaDAO;
        this.turnoDAO = turnoDAO;
        this.atencionDAO = atencionDAO;
        this.historialDAO = historialDAO;
        this.motor = motor;
        this.reloj = reloj;
    }

    /** Instante actual con precisión de milisegundos (la misma de DATETIME2(3) en SQL Server). */
    private LocalDateTime ahora() { return reloj.get().truncatedTo(ChronoUnit.MILLIS); }

    public MotorPriorizacion getMotor() { return motor; }

    // ---------------------------------------------------------------- generación

    public Turno generarTurno(Usuario actor, int idServicio, TipoTurno tipo) throws QueueFlowException {
        actor.requerir(Permiso.GENERAR_TURNOS);
        if (tipo == null) throw new ReglaNegocioException("Seleccione un tipo de turno válido.");
        LocalDateTime ahora = ahora();
        return conConexion(c -> {
            Servicio s = servicioDAO.buscarPorId(c, idServicio)
                    .orElseThrow(() -> new ReglaNegocioException("El servicio seleccionado no existe."));
            if (!s.isActivo()) {
                throw new ReglaNegocioException("El servicio '" + s.getNombre() + "' está inactivo.");
            }
            int id = turnoDAO.registrar(c, idServicio, tipo, ahora, actor.getId());
            return turnoDAO.buscarPorId(c, id)
                    .orElseThrow(() -> new ReglaNegocioException("No se pudo recuperar el turno generado."));
        });
    }

    // ---------------------------------------------------------------- consultas

    /** Cola ordenada por el motor de priorización para un servicio, evaluada en este instante. */
    public List<TurnoEnCola> consultarCola(Usuario actor, int idServicio) throws QueueFlowException {
        actor.requerir(Permiso.VER_OPERACION);
        LocalDateTime ahora = ahora();
        List<Turno> enEspera = conConexion(c -> turnoDAO.listarEnEspera(c, idServicio));
        return motor.ordenarCola(enEspera, idServicio, ahora);
    }

    public Optional<AtencionActual> atencionActual(Usuario actor, int idVentanilla) throws QueueFlowException {
        actor.requerir(Permiso.VER_OPERACION);
        return conConexion(c -> {
            Optional<Atencion> a = atencionDAO.buscarActivaPorVentanilla(c, idVentanilla);
            if (a.isEmpty()) return Optional.empty();
            Optional<Turno> t = turnoDAO.buscarPorId(c, a.get().getIdTurno());
            return t.map(turno -> new AtencionActual(turno, a.get()));
        });
    }

    // ---------------------------------------------------------------- atención

    /**
     * Llama al siguiente turno e inicia su atención (una sola operación).
     * Transacción: actualizar estado del turno + registrar la atención + registrar el historial.
     */
    public AtencionActual llamarSiguiente(Usuario actor, int idVentanilla) throws QueueFlowException {
        actor.requerir(Permiso.ATENDER_TURNOS);
        LocalDateTime ahora = ahora();      // mismo instante para elegir el turno y para iniciar la atención
        return enTransaccion(c -> {
            Ventanilla v = ventanillaDAO.buscarPorId(c, idVentanilla)
                    .orElseThrow(() -> new ReglaNegocioException("La ventanilla seleccionada no existe."));
            if (!v.isActiva()) {
                throw new ReglaNegocioException("La ventanilla '" + v.getNombre() + "' está inactiva.");
            }
            if (atencionDAO.buscarActivaPorVentanilla(c, idVentanilla).isPresent()) {
                throw new ReglaNegocioException("La ventanilla '" + v.getNombre()
                        + "' ya está atendiendo un turno. Finalice esa atención primero.");
            }
            List<Turno> enEspera = turnoDAO.listarEnEspera(c, v.getIdServicio());
            Turno turno = motor.siguiente(enEspera, v.getIdServicio(), ahora)
                    .orElseThrow(() -> new ReglaNegocioException(
                            "No hay turnos en espera para el servicio de esta ventanilla."));

            turno.iniciarAtencion(ahora);   // el objeto valida la transición y la cronología
            if (!turnoDAO.cambiarEstado(c, turno.getId(), EstadoTurno.EN_ESPERA, EstadoTurno.EN_ATENCION)) {
                throw new ReglaNegocioException("El turno " + turno.getCodigo()
                        + " ya no está en espera (fue modificado por otro usuario). Intente de nuevo.");
            }
            int idAtencion = atencionDAO.insertar(c, turno.getId(), idVentanilla, ahora);
            historialDAO.registrar(c, turno.getId(), EstadoTurno.EN_ESPERA, EstadoTurno.EN_ATENCION,
                    ahora, actor.getId());
            return new AtencionActual(turno, new Atencion(idAtencion, turno.getId(), idVentanilla, ahora, null));
        });
    }

    /** Finaliza la atención en curso de una ventanilla. */
    public Turno finalizarAtencion(Usuario actor, int idVentanilla) throws QueueFlowException {
        actor.requerir(Permiso.ATENDER_TURNOS);
        LocalDateTime ahora = ahora();
        return enTransaccion(c -> {
            Ventanilla v = ventanillaDAO.buscarPorId(c, idVentanilla)
                    .orElseThrow(() -> new ReglaNegocioException("La ventanilla seleccionada no existe."));
            Atencion atencion = atencionDAO.buscarActivaPorVentanilla(c, idVentanilla)
                    .orElseThrow(() -> new ReglaNegocioException(
                            "La ventanilla '" + v.getNombre() + "' no tiene una atención en curso."));
            Turno turno = turnoDAO.buscarPorId(c, atencion.getIdTurno())
                    .orElseThrow(() -> new ReglaNegocioException("El turno de la atención no existe."));

            atencion.finalizar(ahora);      // valida que la duración no sea negativa
            turno.finalizar();              // valida EN_ATENCION -> FINALIZADO
            if (!atencionDAO.registrarFin(c, atencion.getId(), ahora)
                    || !turnoDAO.cambiarEstado(c, turno.getId(), EstadoTurno.EN_ATENCION, EstadoTurno.FINALIZADO)) {
                throw new ReglaNegocioException("La atención ya fue finalizada por otro usuario.");
            }
            historialDAO.registrar(c, turno.getId(), EstadoTurno.EN_ATENCION, EstadoTurno.FINALIZADO,
                    ahora, actor.getId());
            return turno;
        });
    }

    /** Cancela un turno identificado por su código visible (ej.: N-00012). Solo si sigue en espera. */
    public Turno cancelarTurno(Usuario actor, String codigoIngresado) throws QueueFlowException {
        actor.requerir(Permiso.CANCELAR_TURNOS);
        String codigo = codigoIngresado == null ? "" : codigoIngresado.trim().toUpperCase();
        Matcher m = CODIGO.matcher(codigo);
        if (!m.matches()) {
            throw new ReglaNegocioException("Código de turno inválido. Use el formato N-00001 o P-00001.");
        }
        int idTurno = Integer.parseInt(m.group(2));
        LocalDateTime ahora = ahora();
        return enTransaccion(c -> {
            Turno turno = turnoDAO.buscarPorId(c, idTurno)
                    .filter(t -> t.getCodigo().equals(codigo))
                    .orElseThrow(() -> new ReglaNegocioException("No existe un turno con el código " + codigo + "."));
            turno.cancelar(ahora);          // rechaza turnos en atención, finalizados o ya cancelados
            if (!turnoDAO.cambiarEstado(c, idTurno, EstadoTurno.EN_ESPERA, EstadoTurno.CANCELADO)) {
                throw new ReglaNegocioException("El turno " + codigo
                        + " ya no está en espera (fue modificado por otro usuario).");
            }
            historialDAO.registrar(c, idTurno, EstadoTurno.EN_ESPERA, EstadoTurno.CANCELADO, ahora, actor.getId());
            return turno;
        });
    }
}
