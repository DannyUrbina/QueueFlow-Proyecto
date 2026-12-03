package queueflow.controller;

import java.util.List;
import java.util.Optional;
import javax.swing.Timer;
import queueflow.exception.ReglaNegocioException;
import queueflow.model.AtencionActual;
import queueflow.model.Servicio;
import queueflow.model.Turno;
import queueflow.model.Usuario;
import queueflow.model.Ventanilla;
import queueflow.service.CatalogoService;
import queueflow.service.TurnoService;
import queueflow.view.AtencionPanel;
import queueflow.view.Formato;
import queueflow.view.Mensajes;

public class AtencionController extends ControladorBase {

    private final AtencionPanel vista;
    private final TurnoService turnos;
    private final CatalogoService catalogo;
    private final Usuario usuario;
    private final Timer temporizador;
    private boolean cargando = false;

    public AtencionController(AtencionPanel vista, TurnoService turnos, CatalogoService catalogo, Usuario usuario) {
        this.vista = vista;
        this.turnos = turnos;
        this.catalogo = catalogo;
        this.usuario = usuario;
        vista.alLlamar(e -> llamar());
        vista.alFinalizar(e -> finalizar());
        vista.alCancelar(e -> cancelar());
        vista.alActualizar(e -> refrescar());
        vista.alCambiarVentanilla(e -> { if (!cargando) refrescarDetalle(); });
        // Los tiempos de espera crecen con el reloj: se recalculan cada 10 s mientras la pantalla está visible.
        temporizador = new Timer(10_000, e -> { if (vista.isShowing()) refrescarSilencioso(); });
        temporizador.start();
    }

    public void detener() { temporizador.stop(); }

    private void refrescarSilencioso() {
        try { cargarTodo(); } catch (Exception ignorado) { /* se reintenta en el siguiente ciclo */ }
    }

    @Override
    public void refrescar() { ejecutar(vista, this::cargarTodo); }

    private void cargarTodo() throws queueflow.exception.QueueFlowException {
        Ventanilla previa = vista.getVentanillaSeleccionada();
        cargando = true;
        try {
            vista.setVentanillas(catalogo.listarVentanillas(usuario, true));
            if (previa != null) vista.seleccionarVentanilla(previa.getId());
        } finally {
            cargando = false;
        }
        cargarDetalle();
    }

    private void refrescarDetalle() { ejecutar(vista, this::cargarDetalle); }

    private void cargarDetalle() throws queueflow.exception.QueueFlowException {
        Ventanilla v = vista.getVentanillaSeleccionada();
        if (v == null) {
            vista.setServicio("—");
            vista.setTurnoActual("—", "No hay ventanillas activas.");
            vista.setCola(List.of());
            return;
        }
        String servicio = "?";
        for (Servicio s : catalogo.listarServicios(usuario, false)) {
            if (s.getId() == v.getIdServicio()) servicio = s.getNombre();
        }
        vista.setServicio(servicio);
        vista.setEstadoVentanilla(v.isOcupada());
        Optional<AtencionActual> actual = turnos.atencionActual(usuario, v.getId());
        if (actual.isPresent()) {
            Turno t = actual.get().turno();
            vista.setTurnoActual(t.getCodigo(), t.getTipo() + " · inicio "
                    + Formato.hora(actual.get().atencion().getFechaInicio()));
        } else {
            vista.setTurnoActual("—", "La ventanilla no está atendiendo ningún turno.");
        }
        vista.setCola(turnos.consultarCola(usuario, v.getIdServicio()));
    }

    private Ventanilla ventanillaObligatoria() throws ReglaNegocioException {
        Ventanilla v = vista.getVentanillaSeleccionada();
        if (v == null) throw new ReglaNegocioException("Seleccione una ventanilla.");
        return v;
    }

    private void llamar() {
        ejecutar(vista, () -> {
            turnos.llamarSiguiente(usuario, ventanillaObligatoria().getId());
            cargarTodo();
        });
    }

    private void finalizar() {
        ejecutar(vista, () -> {
            turnos.finalizarAtencion(usuario, ventanillaObligatoria().getId());
            cargarTodo();
        });
    }

    private void cancelar() {
        ejecutar(vista, () -> {
            String codigo = vista.getCodigoCancelar();
            if (codigo == null || codigo.isBlank()) {
                throw new ReglaNegocioException("Seleccione un turno de la cola o escriba su código.");
            }
            if (!Mensajes.confirmar(vista, "¿Cancelar el turno " + codigo.trim().toUpperCase() + "?")) return;
            Turno t = turnos.cancelarTurno(usuario, codigo);
            vista.limpiarCodigoCancelar();
            cargarTodo();
            Mensajes.info(vista, "Turno " + t.getCodigo() + " cancelado.");
        });
    }
}
