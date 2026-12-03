package queueflow.model;

/** Tipo original de un turno. Nunca cambia: un turno normal promovido sigue siendo NORMAL. */
public enum TipoTurno {
    NORMAL('N', "Normal"),
    PREFERENCIAL('P', "Preferencial");

    private final char codigo;
    private final String etiqueta;

    TipoTurno(char codigo, String etiqueta) {
        this.codigo = codigo;
        this.etiqueta = etiqueta;
    }

    /** Letra usada en la base de datos (columna Tipo) y en el código visible (N-00001). */
    public char getCodigo() { return codigo; }

    public static TipoTurno desdeCodigo(char codigo) {
        for (TipoTurno t : values()) {
            if (t.codigo == codigo) return t;
        }
        throw new IllegalArgumentException("Tipo de turno inválido: " + codigo);
    }

    @Override
    public String toString() { return etiqueta; }
}
