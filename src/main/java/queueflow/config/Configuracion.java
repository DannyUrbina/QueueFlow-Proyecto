package queueflow.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Properties;
import queueflow.exception.QueueFlowException;

/**
 * Parámetros de conexión y de negocio, leídos del archivo queueflow.properties.
 * Las credenciales JDBC (usuario de SQL Server) NO son las credenciales de QueueFlow (tabla Usuario).
 * El archivo se busca en: -Dqueueflow.config=ruta, o en la carpeta de trabajo (donde se ejecuta el programa).
 */
public class Configuracion {

    private final Properties p;

    private Configuracion(Properties p) { this.p = p; }

    public static Configuracion cargar() throws QueueFlowException {
        Path ruta = Paths.get(System.getProperty("queueflow.config", "queueflow.properties"));
        if (!Files.isRegularFile(ruta)) {
            throw new QueueFlowException("No se encontró el archivo de configuración: "
                    + ruta.toAbsolutePath() + "\nCopie queueflow.properties.example como queueflow.properties "
                    + "en esa carpeta y complete sus datos de conexión.");
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(ruta)) {
            props.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new QueueFlowException("No se pudo leer " + ruta.toAbsolutePath() + ": " + e.getMessage(), e);
        }
        return new Configuracion(props);
    }

    private String texto(String clave, String porDefecto) { return p.getProperty(clave, porDefecto).trim(); }

    public String getUsuarioBd() { return texto("bd.usuario", ""); }
    public String getClaveBd() { return p.getProperty("bd.clave", ""); }
    public String getBaseDatos() { return texto("bd.base", "BD_QueueFlow"); }

    /** Variante para pruebas de conexión: misma instancia pero otra base (ej.: master). */
    public String urlJdbc(String baseDatos) {
        StringBuilder sb = new StringBuilder("jdbc:sqlserver://").append(texto("bd.servidor", "localhost"));
        String puerto = texto("bd.puerto", "");
        if (!puerto.isEmpty()) sb.append(':').append(puerto);
        sb.append(";databaseName=").append(baseDatos);
        String instancia = texto("bd.instancia", "");
        if (!instancia.isEmpty()) sb.append(";instanceName=").append(instancia);
        sb.append(";encrypt=").append(texto("bd.cifrar", "true"));
        sb.append(";trustServerCertificate=").append(texto("bd.confiarCertificado", "true"));
        sb.append(";loginTimeout=10");
        return sb.toString();
    }

    public String getUrlJdbc() { return urlJdbc(getBaseDatos()); }

    /** Umbral de promoción de turnos normales (minutos). Por defecto 15. */
    public Duration getUmbralPromocion() {
        try {
            long minutos = Long.parseLong(texto("prioridad.umbralMinutos", "15"));
            return Duration.ofMinutes(minutos > 0 ? minutos : 15);
        } catch (NumberFormatException e) {
            return Duration.ofMinutes(15);
        }
    }
}
