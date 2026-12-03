package queueflow.exception;

/** Se lanza cuando el rol del usuario no permite ejecutar la operación solicitada. */
public class AutorizacionException extends QueueFlowException {
    public AutorizacionException(String mensaje) { super(mensaje); }
}
