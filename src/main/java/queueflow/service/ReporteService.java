package queueflow.service;

import java.time.LocalDateTime;
import java.util.List;
import queueflow.dao.ConexionBD;
import queueflow.dao.ReporteDAO;
import queueflow.exception.QueueFlowException;
import queueflow.exception.ReglaNegocioException;
import queueflow.model.CambioEstado;
import queueflow.model.EstadisticaServicio;
import queueflow.model.EstadoTurno;
import queueflow.model.FilaHistorial;
import queueflow.model.Permiso;
import queueflow.model.Usuario;

/** Estadísticas (Inicio) e historial (consulta filtrada). */
public class ReporteService extends BaseService {

    private final ReporteDAO reporteDAO;

    public ReporteService(ConexionBD bd, ReporteDAO reporteDAO) {
        super(bd);
        this.reporteDAO = reporteDAO;
    }

    public List<EstadisticaServicio> estadisticas(Usuario actor) throws QueueFlowException {
        actor.requerir(Permiso.VER_OPERACION);
        return conConexion(reporteDAO::estadisticas);
    }

    public List<FilaHistorial> historial(Usuario actor, Integer idServicio, EstadoTurno estado,
                                         LocalDateTime desde, LocalDateTime hastaExclusivo) throws QueueFlowException {
        actor.requerir(Permiso.VER_HISTORIAL);
        if (desde != null && hastaExclusivo != null && !hastaExclusivo.isAfter(desde)) {
            throw new ReglaNegocioException("La fecha 'Hasta' no puede ser anterior a la fecha 'Desde'.");
        }
        return conConexion(c -> reporteDAO.historial(c, idServicio, estado, desde, hastaExclusivo));
    }

    public List<CambioEstado> cambiosDeTurno(Usuario actor, int idTurno) throws QueueFlowException {
        actor.requerir(Permiso.VER_HISTORIAL);
        return conConexion(c -> reporteDAO.cambiosDeTurno(c, idTurno));
    }
}
