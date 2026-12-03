package queueflow.exception;

/** Se lanza cuando falla la comunicación con SQL Server (conexión, consulta o error inesperado). */
public class AccesoDatosException extends QueueFlowException {
    public AccesoDatosException(String mensaje, Throwable causa) { super(mensaje, causa); }
}
