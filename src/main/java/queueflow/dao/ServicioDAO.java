package queueflow.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import queueflow.model.Servicio;

/** Acceso a datos de la tabla Servicio. Todas las consultas son parametrizadas. */
public class ServicioDAO {

    private static Servicio mapear(ResultSet rs) throws SQLException {
        return new Servicio(rs.getInt("IdServicio"), rs.getString("Nombre"), rs.getBoolean("Activo"));
    }

    public List<Servicio> listar(Connection c, boolean soloActivos) throws SQLException {
        String sql = "SELECT IdServicio, Nombre, Activo FROM dbo.Servicio"
                + (soloActivos ? " WHERE Activo = 1" : "") + " ORDER BY Nombre";
        List<Servicio> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        }
        return lista;
    }

    public Optional<Servicio> buscarPorId(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT IdServicio, Nombre, Activo FROM dbo.Servicio WHERE IdServicio = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    /** ¿Existe otro servicio con ese nombre? (excluirId = 0 para registros nuevos). */
    public boolean existeNombre(Connection c, String nombre, int excluirId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM dbo.Servicio WHERE Nombre = ? AND IdServicio <> ?")) {
            ps.setString(1, nombre);
            ps.setInt(2, excluirId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public int insertar(Connection c, String nombre) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO dbo.Servicio (Nombre, Activo) VALUES (?, 1)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public boolean actualizarNombre(Connection c, int id, String nombre) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE dbo.Servicio SET Nombre = ? WHERE IdServicio = ?")) {
            ps.setString(1, nombre);
            ps.setInt(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean actualizarActivo(Connection c, int id, boolean activo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE dbo.Servicio SET Activo = ? WHERE IdServicio = ?")) {
            ps.setBoolean(1, activo);
            ps.setInt(2, id);
            return ps.executeUpdate() == 1;
        }
    }

    /** Turnos EN_ESPERA o EN_ATENCION del servicio (impiden desactivarlo). */
    public int contarTurnosPendientes(Connection c, int idServicio) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM dbo.Turno WHERE IdServicio = ? AND Estado IN ('EN_ESPERA','EN_ATENCION')")) {
            ps.setInt(1, idServicio);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
