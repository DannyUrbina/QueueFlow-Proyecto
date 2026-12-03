package queueflow.model;

/** Servicio de atención ofrecido por el centro (ej.: Matrícula). */
public class Servicio {
    private final int id;
    private String nombre;
    private boolean activo;

    public Servicio(int id, String nombre, boolean activo) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del servicio es obligatorio.");
        }
        this.id = id;
        this.nombre = nombre;
        this.activo = activo;
    }

    public int getId() { return id; }
    public String getNombre() { return nombre; }
    public boolean isActivo() { return activo; }

    @Override
    public String toString() { return nombre; }
}
