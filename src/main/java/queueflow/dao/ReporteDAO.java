package queueflow.dao;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import queueflow.model.CambioEstado;
import queueflow.model.EstadisticaServicio;
import queueflow.model.EstadoTurno;
import queueflow.model.FilaHistorial;
import queueflow.model.TipoTurno;

/** Consultas de solo lectura sobre las vistas y procedimientos de reporte de SQL Server. */
public class ReporteDAO {

    private static Double dbl(ResultSet rs, String col) throws SQLException {
        BigDecimal v = rs.getBigDecimal(col);
        return v == null ? null : v.doubleValue();
    }

    public List<EstadisticaServicio> estadisticas(Connection c) throws SQLException {
        List<EstadisticaServicio> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM dbo.vw_EstadisticasServicio ORDER BY Servicio");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new EstadisticaServicio(rs.getInt("IdServicio"), rs.getString("Servicio"),
                        rs.getBoolean("Activo"), rs.getInt("EnEspera"), rs.getInt("EnAtencion"),
                        rs.getInt("Finalizados"), rs.getInt("Cancelados"), rs.getInt("Total"),
                        dbl(rs, "PromEsperaPendientesSeg"), dbl(rs, "PromEsperaAtendidosSeg"),
                        dbl(rs, "PromEsperaCanceladosSeg"), dbl(rs, "PromAtencionSeg")));
            }
        }
        return lista;
    }

    /** Llama a sp_HistorialFiltrado. Cualquier filtro en null significa "sin filtrar". */
    public List<FilaHistorial> historial(Connection c, Integer idServicio, EstadoTurno estado,
                                         LocalDateTime desde, LocalDateTime hastaExclusivo) throws SQLException {
        List<FilaHistorial> lista = new ArrayList<>();
        try (CallableStatement cs = c.prepareCall("{call dbo.sp_HistorialFiltrado(?, ?, ?, ?)}")) {
            if (idServicio == null) cs.setNull(1, Types.INTEGER); else cs.setInt(1, idServicio);
            if (estado == null) cs.setNull(2, Types.VARCHAR); else cs.setString(2, estado.name());
            if (desde == null) cs.setNull(3, Types.TIMESTAMP); else cs.setObject(3, desde);
            if (hastaExclusivo == null) cs.setNull(4, Types.TIMESTAMP); else cs.setObject(4, hastaExclusivo);
            try (ResultSet rs = cs.executeQuery()) {
                while (rs.next()) {
                    lista.add(new FilaHistorial(rs.getInt("IdTurno"), rs.getString("Codigo"),
                            rs.getString("Servicio"), TipoTurno.desdeCodigo(rs.getString("Tipo").charAt(0)),
                            EstadoTurno.valueOf(rs.getString("Estado")),
                            rs.getObject("FechaRegistro", LocalDateTime.class),
                            rs.getObject("FechaInicio", LocalDateTime.class),
                            rs.getObject("FechaFin", LocalDateTime.class),
                            rs.getObject("FechaCancelacion", LocalDateTime.class),
                            rs.getString("Ventanilla"), dbl(rs, "EsperaSegundos"), dbl(rs, "AtencionSegundos")));
                }
            }
        }
        return lista;
    }

    public List<CambioEstado> cambiosDeTurno(Connection c, int idTurno) throws SQLException {
        List<CambioEstado> lista = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT h.EstadoAnterior, h.EstadoNuevo, h.FechaCambio, u.NombreUsuario "
                + "FROM dbo.HistorialTurno h LEFT JOIN dbo.Usuario u ON u.IdUsuario = h.IdUsuario "
                + "WHERE h.IdTurno = ? ORDER BY h.FechaCambio, h.IdHistorial")) {
            ps.setInt(1, idTurno);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new CambioEstado(rs.getString("EstadoAnterior"), rs.getString("EstadoNuevo"),
                            rs.getObject("FechaCambio", LocalDateTime.class), rs.getString("NombreUsuario")));
                }
            }
        }
        return lista;
    }
}
