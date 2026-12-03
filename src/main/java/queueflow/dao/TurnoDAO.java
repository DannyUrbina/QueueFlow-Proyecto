package queueflow.dao;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import queueflow.model.EstadoTurno;
import queueflow.model.Turno;
import queueflow.model.TipoTurno;

/** Acceso a datos de Turno. Devuelve objetos del dominio (TurnoNormal / TurnoPreferencial). */
public class TurnoDAO {

    private static final String COLUMNAS = "IdTurno, IdServicio, Tipo, Estado, FechaRegistro";

    private static Turno mapear(ResultSet rs) throws SQLException {
        return Turno.reconstruir(
                rs.getInt("IdTurno"),
                rs.getInt("IdServicio"),
                TipoTurno.desdeCodigo(rs.getString("Tipo").charAt(0)),
                EstadoTurno.valueOf(rs.getString("Estado")),
                rs.getObject("FechaRegistro", LocalDateTime.class));
    }

    /**
     * Registra un turno llamando al procedimiento almacenado sp_RegistrarTurno
     * (inserta el turno y su primer registro de historial dentro de una transacción de SQL Server).
     * El identificador lo genera IDENTITY: no se usa COUNT + 1.
     */
    public int registrar(Connection c, int idServicio, TipoTurno tipo, LocalDateTime fecha, Integer idUsuario)
            throws SQLException {
        try (CallableStatement cs = c.prepareCall("{call dbo.sp_RegistrarTurno(?, ?, ?, ?, ?)}")) {
            cs.setInt(1, idServicio);
            cs.setString(2, String.valueOf(tipo.getCodigo()));
            cs.setObject(3, fecha);
            if (idUsuario == null) cs.setNull(4, Types.INTEGER); else cs.setInt(4, idUsuario);
            cs.registerOutParameter(5, Types.INTEGER);
            cs.execute();
            return cs.getInt(5);
        }
    }

    public List<Turno> listarEnEspera(Connection c, int idServicio) throws SQLException {
        List<Turno> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNAS
                + " FROM dbo.Turno WHERE IdServicio = ? AND Estado = 'EN_ESPERA'")) {
            ps.setInt(1, idServicio);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        }
        return lista;
    }

    public Optional<Turno> buscarPorId(Connection c, int idTurno) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNAS + " FROM dbo.Turno WHERE IdTurno = ?")) {
            ps.setInt(1, idTurno);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Cambia el estado SOLO si el turno todavía está en el estado esperado (actualización condicional).
     * Devuelve false si otro usuario ya lo había modificado: evita atender dos veces el mismo turno.
     */
    public boolean cambiarEstado(Connection c, int idTurno, EstadoTurno esperado, EstadoTurno nuevo)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE dbo.Turno SET Estado = ? WHERE IdTurno = ? AND Estado = ?")) {
            ps.setString(1, nuevo.name());
            ps.setInt(2, idTurno);
            ps.setString(3, esperado.name());
            return ps.executeUpdate() == 1;
        }
    }
}
