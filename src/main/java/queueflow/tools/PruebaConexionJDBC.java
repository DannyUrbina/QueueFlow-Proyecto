package queueflow.tools;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import queueflow.config.Configuracion;

/**
 * Prueba mínima de conexión JDBC con SQL Server (no depende del resto de QueueFlow).
 * Ejecución:  PruebaConexionJDBC            -> se conecta a la base configurada (BD_QueueFlow)
 *             PruebaConexionJDBC master     -> se conecta a master (útil antes de crear BD_QueueFlow)
 */
public class PruebaConexionJDBC {

    public static void main(String[] args) {
        System.out.println("=== Prueba de conexión JDBC con SQL Server ===");
        System.out.println("Java: " + System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
        try {
            Configuracion cfg = Configuracion.cargar();
            String base = (args.length > 0) ? args[0] : cfg.getBaseDatos();
            String url = cfg.urlJdbc(base);
            System.out.println("URL: " + url);
            System.out.println("Usuario SQL: " + cfg.getUsuarioBd());

            try (Connection c = DriverManager.getConnection(url, cfg.getUsuarioBd(), cfg.getClaveBd())) {
                DatabaseMetaData md = c.getMetaData();
                System.out.println("Controlador: " + md.getDriverName() + " " + md.getDriverVersion());
                System.out.println("Servidor: " + md.getDatabaseProductName() + " " + md.getDatabaseProductVersion());

                try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT 1 AS Prueba")) {
                    rs.next();
                    System.out.println("SELECT 1 -> " + rs.getInt("Prueba"));
                }
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT @@SERVERNAME AS Servidor, DB_NAME() AS BaseDatos, "
                             + "SUSER_SNAME() AS Login, SYSDATETIME() AS HoraServidor")) {
                    rs.next();
                    System.out.println("Servidor lógico: " + rs.getString("Servidor"));
                    System.out.println("Base de datos actual: " + rs.getString("BaseDatos"));
                    System.out.println("Login: " + rs.getString("Login"));
                    System.out.println("Hora del servidor: " + rs.getObject("HoraServidor", java.time.LocalDateTime.class));
                }
                try (Statement st = c.createStatement();
                     ResultSet rs = st.executeQuery("SELECT local_tcp_port FROM sys.dm_exec_connections WHERE session_id = @@SPID")) {
                    if (rs.next()) System.out.println("Puerto TCP real de la instancia: " + rs.getInt(1));
                } catch (SQLException e) {
                    System.out.println("(No se pudo consultar el puerto TCP: requiere permiso VIEW SERVER STATE)");
                }
            }
            System.out.println("\nRESULTADO: CONEXIÓN EXITOSA");
        } catch (SQLException e) {
            System.out.println("\nRESULTADO: FALLÓ LA CONEXIÓN");
            System.out.println("Mensaje: " + e.getMessage());
            System.out.println("SQLState: " + e.getSQLState() + " | Código: " + e.getErrorCode());
            System.out.println("Consulte la sección 'Diagnóstico JDBC' del README.md.");
        } catch (Exception e) {
            System.out.println("\nRESULTADO: ERROR -> " + e.getMessage());
        }
    }
}
