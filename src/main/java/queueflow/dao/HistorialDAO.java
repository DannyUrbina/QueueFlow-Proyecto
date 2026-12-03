package queueflow.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import queueflow.model.EstadoTurno;

/**
 * Registra los cambios de estado en HistorialTurno. Solo Java escribe este historial
 * (no hay trigger equivalente), para no duplicar registros.
 */
public class HistorialDAO {

    public void registrar(Connection c, int idTurno, EstadoTurno anterior, EstadoTurno nuevo,
                          LocalDateTime fecha, Integer idUsuario) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO dbo.HistorialTurno (IdTurno, EstadoAnterior, EstadoNuevo, FechaCambio, IdUsuario) "
                + "VALUES (?, ?, ?, ?, ?)")) {
            ps.setInt(1, idTurno);
            if (anterior == null) ps.setNull(2, Types.VARCHAR); else ps.setString(2, anterior.name());
            ps.setString(3, nuevo.name());
            ps.setObject(4, fecha);
            if (idUsuario == null) ps.setNull(5, Types.INTEGER); else ps.setInt(5, idUsuario);
            ps.executeUpdate();
        }
    }
}
