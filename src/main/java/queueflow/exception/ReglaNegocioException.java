package queueflow.exception;

/** Se lanza cuando una operación viola una regla de negocio (estado inválido, duplicado, etc.). */
public class ReglaNegocioException extends QueueFlowException {
    public ReglaNegocioException(String mensaje) { super(mensaje); }
}
