package queueflow.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import queueflow.model.Rol;
import queueflow.model.Usuario;

/** Acceso a datos de Usuario (solo lectura de credenciales; no hay registro público de cuentas). */
public class UsuarioDAO {

    /** Datos necesarios para verificar una contraseña. Nunca sale de la capa de servicio. */
    public record Credencial(Usuario usuario, boolean activo, int iteraciones, byte[] sal, byte[] hash) { }

    public Optional<Credencial> buscarCredencial(Connection c, String nombreUsuario) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT IdUsuario, NombreUsuario, NombreCompleto, Rol, Iteraciones, Salt, HashClave, Activo "
                + "FROM dbo.Usuario WHERE NombreUsuario = ?")) {
            ps.setString(1, nombreUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Usuario u = new Usuario(rs.getInt("IdUsuario"), rs.getString("NombreUsuario"),
                        rs.getString("NombreCompleto"), Rol.valueOf(rs.getString("Rol")));
                return Optional.of(new Credencial(u, rs.getBoolean("Activo"), rs.getInt("Iteraciones"),
                        rs.getBytes("Salt"), rs.getBytes("HashClave")));
            }
        }
    }
}
