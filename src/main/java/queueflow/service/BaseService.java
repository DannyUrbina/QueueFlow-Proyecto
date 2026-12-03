package queueflow.service;

import java.sql.Connection;
import java.sql.SQLException;
import queueflow.dao.ConexionBD;
import queueflow.exception.AccesoDatosException;
import queueflow.exception.QueueFlowException;
import queueflow.exception.ReglaNegocioException;

/**
 * Utilidades comunes de los servicios: apertura/cierre de conexión, control transaccional
 * (commit / rollback) y traducción de errores de SQL Server a mensajes comprensibles.
 */
abstract class BaseService {

    @FunctionalInterface
    protected interface OperacionBD<T> {
        T ejecutar(Connection c) throws SQLException, QueueFlowException;
    }

    protected final ConexionBD bd;

    protected BaseService(ConexionBD bd) { this.bd = bd; }

    /** Operación de lectura o de una sola sentencia (autocommit). */
    protected <T> T conConexion(OperacionBD<T> op) throws QueueFlowException {
        try (Connection c = bd.abrir()) {
            return op.ejecutar(c);
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    /**
     * Varias operaciones como una unidad: MISMA conexión, un único commit al final
     * y rollback completo si cualquiera falla.
     */
    protected <T> T enTransaccion(OperacionBD<T> op) throws QueueFlowException {
        try (Connection c = bd.abrir()) {
            c.setAutoCommit(false);
            try {
                T resultado = op.ejecutar(c);
                c.commit();
                return resultado;
            } catch (QueueFlowException | RuntimeException e) {
                revertir(c);
                throw e;
            } catch (SQLException e) {
                revertir(c);
                throw traducir(e);
            }
        } catch (SQLException e) {
            throw traducir(e);
        }
    }

    private void revertir(Connection c) {
        try { c.rollback(); } catch (SQLException ignorado) { /* la conexión se cierra a continuación */ }
    }

    /** Convierte códigos de error de SQL Server en excepciones con mensajes para el usuario. */
    protected QueueFlowException traducir(SQLException e) {
        int codigo = e.getErrorCode();
        String msg = e.getMessage() == null ? "" : e.getMessage();
        if (codigo == 2601 || codigo == 2627) {
            if (msg.contains("UX_Atencion_VentanillaActiva")) {
                return new ReglaNegocioException("La ventanilla ya tiene una atención activa.");
            }
            if (msg.contains("UQ_Atencion_Turno")) {
                return new ReglaNegocioException("El turno ya tiene una atención registrada.");
            }
            return new ReglaNegocioException("Ya existe un registro con ese nombre.");
        }
        if (codigo == 547) {
            return new ReglaNegocioException(
                    "La operación viola una restricción de integridad de la base de datos (dato inválido o dependencias).");
        }
        if (codigo >= 50000 && codigo < 51000) {
            return new ReglaNegocioException(msg);   // errores de negocio lanzados con THROW en SQL Server
        }
        return new AccesoDatosException("Error de base de datos (código " + codigo + "): " + msg, e);
    }
}
