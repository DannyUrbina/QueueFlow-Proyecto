package queueflow.model;

/** Acciones protegidas por autorización. Cada operación de los servicios exige uno de estos permisos. */
public enum Permiso {
    GENERAR_TURNOS("generar turnos"),
    ATENDER_TURNOS("atender turnos"),
    CANCELAR_TURNOS("cancelar turnos"),
    VER_OPERACION("consultar la información operativa"),
    CONFIGURAR_CENTRO("configurar servicios y ventanillas"),
    VER_HISTORIAL("consultar el historial y los reportes");

    private final String descripcion;

    Permiso(String descripcion) { this.descripcion = descripcion; }

    public String getDescripcion() { return descripcion; }
}
