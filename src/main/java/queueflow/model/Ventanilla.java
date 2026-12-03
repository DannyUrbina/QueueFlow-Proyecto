package queueflow.model;

/**
 * Ventanilla de atención asociada a un servicio.
 * 'ocupada' es un dato DERIVADO: la base de datos lo calcula a partir de las atenciones sin fecha de fin.
 */
public class Ventanilla {
    private final int id;
    private final int idServicio;
    private final String nombre;
    private final boolean activa;
    private final boolean ocupada;

    public Ventanilla(int id, int idServicio, String nombre, boolean activa, boolean ocupada) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la ventanilla es obligatorio.");
        }
        this.id = id;
        this.idServicio = idServicio;
        this.nombre = nombre;
        this.activa = activa;
        this.ocupada = ocupada;
    }

    public int getId() { return id; }
    public int getIdServicio() { return idServicio; }
    public String getNombre() { return nombre; }
    public boolean isActiva() { return activa; }
    public boolean isOcupada() { return ocupada; }

    @Override
    public String toString() { return nombre; }
}
