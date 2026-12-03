package queueflow.service;

import java.util.List;
import queueflow.dao.ConexionBD;
import queueflow.dao.ServicioDAO;
import queueflow.dao.VentanillaDAO;
import queueflow.exception.QueueFlowException;
import queueflow.exception.ReglaNegocioException;
import queueflow.model.Permiso;
import queueflow.model.Servicio;
import queueflow.model.Usuario;
import queueflow.model.Validaciones;
import queueflow.model.Ventanilla;

/**
 * Configuración del centro: servicios y ventanillas. Las consultas requieren permiso operativo;
 * las modificaciones exigen CONFIGURAR_CENTRO (solo ADMINISTRADOR). Nunca se borra nada: se desactiva.
 */
public class CatalogoService extends BaseService {

    private final ServicioDAO servicioDAO;
    private final VentanillaDAO ventanillaDAO;

    public CatalogoService(ConexionBD bd, ServicioDAO servicioDAO, VentanillaDAO ventanillaDAO) {
        super(bd);
        this.servicioDAO = servicioDAO;
        this.ventanillaDAO = ventanillaDAO;
    }

    // ------------------------------------------------------------ consultas

    public List<Servicio> listarServicios(Usuario actor, boolean soloActivos) throws QueueFlowException {
        actor.requerir(Permiso.VER_OPERACION);
        return conConexion(c -> servicioDAO.listar(c, soloActivos));
    }

    public List<Ventanilla> listarVentanillas(Usuario actor, boolean soloActivas) throws QueueFlowException {
        actor.requerir(Permiso.VER_OPERACION);
        return conConexion(c -> ventanillaDAO.listar(c, soloActivas));
    }

    // ------------------------------------------------------------ servicios

    public void registrarServicio(Usuario actor, String nombreIngresado) throws QueueFlowException {
        actor.requerir(Permiso.CONFIGURAR_CENTRO);
        String nombre = Validaciones.nombre(nombreIngresado, "Nombre del servicio");
        enTransaccion(c -> {
            if (servicioDAO.existeNombre(c, nombre, 0)) {
                throw new ReglaNegocioException("Ya existe un servicio llamado '" + nombre + "'.");
            }
            return servicioDAO.insertar(c, nombre);
        });
    }

    public void renombrarServicio(Usuario actor, int idServicio, String nombreIngresado) throws QueueFlowException {
        actor.requerir(Permiso.CONFIGURAR_CENTRO);
        String nombre = Validaciones.nombre(nombreIngresado, "Nombre del servicio");
        enTransaccion(c -> {
            servicioDAO.buscarPorId(c, idServicio)
                    .orElseThrow(() -> new ReglaNegocioException("El servicio no existe."));
            if (servicioDAO.existeNombre(c, nombre, idServicio)) {
                throw new ReglaNegocioException("Ya existe otro servicio llamado '" + nombre + "'.");
            }
            return servicioDAO.actualizarNombre(c, idServicio, nombre);
        });
    }

    /** Activa o desactiva. No se puede desactivar un servicio con turnos en espera o en atención. */
    public void cambiarEstadoServicio(Usuario actor, int idServicio, boolean activo) throws QueueFlowException {
        actor.requerir(Permiso.CONFIGURAR_CENTRO);
        enTransaccion(c -> {
            Servicio s = servicioDAO.buscarPorId(c, idServicio)
                    .orElseThrow(() -> new ReglaNegocioException("El servicio no existe."));
            if (!activo) {
                int pendientes = servicioDAO.contarTurnosPendientes(c, idServicio);
                if (pendientes > 0) {
                    throw new ReglaNegocioException("No se puede desactivar '" + s.getNombre() + "': tiene "
                            + pendientes + " turno(s) en espera o en atención.");
                }
            }
            return servicioDAO.actualizarActivo(c, idServicio, activo);
        });
    }

    // ------------------------------------------------------------ ventanillas

    public void registrarVentanilla(Usuario actor, int idServicio, String nombreIngresado) throws QueueFlowException {
        actor.requerir(Permiso.CONFIGURAR_CENTRO);
        String nombre = Validaciones.nombre(nombreIngresado, "Nombre de la ventanilla");
        enTransaccion(c -> {
            Servicio s = servicioDAO.buscarPorId(c, idServicio)
                    .orElseThrow(() -> new ReglaNegocioException("El servicio seleccionado no existe."));
            if (!s.isActivo()) {
                throw new ReglaNegocioException("No se puede asociar una ventanilla a un servicio inactivo.");
            }
            if (ventanillaDAO.existeNombre(c, nombre, 0)) {
                throw new ReglaNegocioException("Ya existe una ventanilla llamada '" + nombre + "'.");
            }
            return ventanillaDAO.insertar(c, idServicio, nombre);
        });
    }

    /** Modifica nombre y servicio. Cambiar el servicio se rechaza si hay historial de atenciones o está ocupada. */
    public void modificarVentanilla(Usuario actor, int idVentanilla, String nombreIngresado, int idServicio)
            throws QueueFlowException {
        actor.requerir(Permiso.CONFIGURAR_CENTRO);
        String nombre = Validaciones.nombre(nombreIngresado, "Nombre de la ventanilla");
        enTransaccion(c -> {
            Ventanilla v = ventanillaDAO.buscarPorId(c, idVentanilla)
                    .orElseThrow(() -> new ReglaNegocioException("La ventanilla no existe."));
            Servicio destino = servicioDAO.buscarPorId(c, idServicio)
                    .orElseThrow(() -> new ReglaNegocioException("El servicio seleccionado no existe."));
            if (ventanillaDAO.existeNombre(c, nombre, idVentanilla)) {
                throw new ReglaNegocioException("Ya existe otra ventanilla llamada '" + nombre + "'.");
            }
            if (idServicio != v.getIdServicio()) {
                if (!destino.isActivo()) {
                    throw new ReglaNegocioException("No se puede asociar la ventanilla a un servicio inactivo.");
                }
                if (v.isOcupada() || ventanillaDAO.contarAtenciones(c, idVentanilla) > 0) {
                    throw new ReglaNegocioException("No se puede cambiar el servicio de '" + v.getNombre()
                            + "': tiene atenciones registradas y alteraría la interpretación del historial. "
                            + "Cree una ventanilla nueva para el otro servicio.");
                }
            }
            return ventanillaDAO.actualizar(c, idVentanilla, nombre, idServicio);
        });
    }

    /** Activa o desactiva. No se puede desactivar una ventanilla ocupada. */
    public void cambiarEstadoVentanilla(Usuario actor, int idVentanilla, boolean activa) throws QueueFlowException {
        actor.requerir(Permiso.CONFIGURAR_CENTRO);
        enTransaccion(c -> {
            Ventanilla v = ventanillaDAO.buscarPorId(c, idVentanilla)
                    .orElseThrow(() -> new ReglaNegocioException("La ventanilla no existe."));
            if (!activa && v.isOcupada()) {
                throw new ReglaNegocioException("No se puede desactivar '" + v.getNombre()
                        + "' porque está atendiendo un turno.");
            }
            return ventanillaDAO.actualizarActivo(c, idVentanilla, activa);
        });
    }
}
