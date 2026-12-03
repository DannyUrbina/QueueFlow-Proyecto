package queueflow.model;

/**
 * Ciclo de vida de un turno.
 * Transiciones permitidas: EN_ESPERA -> EN_ATENCION, EN_ATENCION -> FINALIZADO, EN_ESPERA -> CANCELADO.
 * FINALIZADO y CANCELADO son estados definitivos.
 */
public enum EstadoTurno {
    EN_ESPERA("En espera"),
    EN_ATENCION("En atención"),
    FINALIZADO("Finalizado"),
    CANCELADO("Cancelado");

    private final String etiqueta;

    EstadoTurno(String etiqueta) { this.etiqueta = etiqueta; }

    public boolean esFinal() { return this == FINALIZADO || this == CANCELADO; }

    public boolean puedeTransicionarA(EstadoTurno destino) {
        return switch (this) {
            case EN_ESPERA -> destino == EN_ATENCION || destino == CANCELADO;
            case EN_ATENCION -> destino == FINALIZADO;
            case FINALIZADO, CANCELADO -> false;
        };
    }

    @Override
    public String toString() { return etiqueta; }
}
