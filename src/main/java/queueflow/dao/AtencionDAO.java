package queueflow.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Optional;
import queueflow.model.Atencion;

/** Acceso a datos de Atencion (asignación de un turno a una ventanilla). */
public class AtencionDAO {

    public int insertar(Connection c, int idTurno, int idVentanilla, LocalDateTime inicio) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO dbo.Atencion (IdTurno, IdVentanilla, FechaInicio) VALUES (?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idTurno);
            ps.setInt(2, idVentanilla);
            ps.setObject(3, inicio);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public Optional<Atencion> buscarActivaPorVentanilla(Connection c, int idVentanilla) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT IdAtencion, IdTurno, IdVentanilla, FechaInicio, FechaFin FROM dbo.Atencion "
                + "WHERE IdVentanilla = ? AND FechaFin IS NULL")) {
            ps.setInt(1, idVentanilla);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new Atencion(rs.getInt("IdAtencion"), rs.getInt("IdTurno"),
                        rs.getInt("IdVentanilla"), rs.getObject("FechaInicio", LocalDateTime.class),
                        rs.getObject("FechaFin", LocalDateTime.class)));
            }
        }
    }

    /** Cierra la atención solo si sigue activa. Devuelve false si ya estaba cerrada. */
    public boolean registrarFin(Connection c, int idAtencion, LocalDateTime fin) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE dbo.Atencion SET FechaFin = ? WHERE IdAtencion = ? AND FechaFin IS NULL")) {
            ps.setObject(1, fin);
            ps.setInt(2, idAtencion);
            return ps.executeUpdate() == 1;
        }
    }
}
