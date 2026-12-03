package queueflow.exception;

/** Excepción base (comprobada) de QueueFlow. Su mensaje siempre es apto para mostrarse al usuario. */
public class QueueFlowException extends Exception {
    public QueueFlowException(String mensaje) { super(mensaje); }
    public QueueFlowException(String mensaje, Throwable causa) { super(mensaje, causa); }
}
