package queueflow.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import queueflow.model.Ventanilla;

/** Acceso a datos de Ventanilla. La ocupación se deduce de las atenciones sin fecha de fin (no se guarda). */
public class VentanillaDAO {

    private static final String SELECT_BASE =
            "SELECT v.IdVentanilla, v.IdServicio, v.Nombre, v.Activo, "
            + "CASE WHEN EXISTS (SELECT 1 FROM dbo.Atencion a "
            + "                  WHERE a.IdVentanilla = v.IdVentanilla AND a.FechaFin IS NULL) "
            + "     THEN 1 ELSE 0 END AS Ocupada "
            + "FROM dbo.Ventanilla v ";

    private static Ventanilla mapear(ResultSet rs) throws SQLException {
        return new Ventanilla(rs.getInt("IdVentanilla"), rs.getInt("IdServicio"), rs.getString("Nombre"),
                rs.getBoolean("Activo"), rs.getBoolean("Ocupada"));
    }

    public List<Ventanilla> listar(Connection c, boolean soloActivas) throws SQLException {
        String sql = SELECT_BASE + (soloActivas ? "WHERE v.Activo = 1 " : "") + "ORDER BY v.IdVentanilla";
        List<Ventanilla> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        }
        return lista;
    }

    public Optional<Ventanilla> buscarPorId(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE v.IdVentanilla = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    public boolean existeNombre(Connection c, String nombre, int excluirId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM dbo.Ventanilla WHERE Nombre = ? AND IdVentanilla <> ?")) {
            ps.setString(1, nombre);
            ps.setInt(2, excluirId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public int insertar(Connection c, int idServicio, String nombre) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO dbo.Ventanilla (IdServicio, Nombre, Activo) VALUES (?, ?, 1)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idServicio);
            ps.setString(2, nombre);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public boolean actualizar(Connection c, int id, String nombre, int idServicio) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE dbo.Ventanilla SET Nombre = ?, IdServicio = ? WHERE IdVentanilla = ?")) {
            ps.setString(1, nombre);
            ps.setInt(2, idServicio);
            ps.setInt(3, id);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean actualizarActivo(Connection c, int id, boolean activo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE dbo.Ventanilla SET Activo = ? WHERE IdVentanilla = ?")) {
            ps.setBoolean(1, activo);
            ps.setInt(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    /** Cantidad de atenciones históricas de la ventanilla (impide cambiarle el servicio). */
    public int contarAtenciones(Connection c, int idVentanilla) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM dbo.Atencion WHERE IdVentanilla = ?")) {
            ps.setInt(1, idVentanilla);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
