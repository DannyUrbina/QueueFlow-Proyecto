package queueflow.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import queueflow.config.Configuracion;
import queueflow.exception.AccesoDatosException;

/** Fábrica de conexiones JDBC. Cada operación abre su conexión y la cierra con try-with-resources. */
public class ConexionBD {

    private final Configuracion config;

    public ConexionBD(Configuracion config) { this.config = config; }

    public Connection abrir() throws AccesoDatosException {
        try {
            return DriverManager.getConnection(config.getUrlJdbc(), config.getUsuarioBd(), config.getClaveBd());
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo conectar con SQL Server. Verifique que el servicio esté "
                    + "activo, el servidor/puerto y las credenciales de queueflow.properties.\nDetalle: "
                    + e.getMessage(), e);
        }
    }
}
