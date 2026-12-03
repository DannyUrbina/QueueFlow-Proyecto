package queueflow.model;

import java.time.Duration;
import java.time.LocalDateTime;
import queueflow.exception.ReglaNegocioException;

/**
 * Turno de atención (clase abstracta). Encapsula su identidad y su ciclo de vida:
 * el estado solo cambia mediante los métodos de transición, que validan las reglas.
 * Las subclases (TurnoNormal y TurnoPreferencial) definen cómo se calcula su prioridad.
 */
public abstract class Turno implements Priorizable {

    private final int id;
    private final int idServicio;
    private final LocalDateTime fechaRegistro;
    private EstadoTurno estado;

    protected Turno(int id, int idServicio, EstadoTurno estado, LocalDateTime fechaRegistro) {
        if (estado == null || fechaRegistro == null) {
            throw new IllegalArgumentException("El estado y la fecha de registro son obligatorios.");
        }
        this.id = id;
        this.idServicio = idServicio;
        this.estado = estado;
        this.fechaRegistro = fechaRegistro;
    }

    /** Crea el objeto concreto (normal o preferencial) a partir de los datos leídos de la base de datos. */
    public static Turno reconstruir(int id, int idServicio, TipoTurno tipo, EstadoTurno estado,
                                    LocalDateTime fechaRegistro) {
        return switch (tipo) {
            case NORMAL -> new TurnoNormal(id, idServicio, estado, fechaRegistro);
            case PREFERENCIAL -> new TurnoPreferencial(id, idServicio, estado, fechaRegistro);
        };
    }

    public abstract TipoTurno getTipo();

    /** Indica si el turno recibe tratamiento preferente por su espera (solo aplica a los normales). */
    public abstract boolean estaPromovido(LocalDateTime ahora, Duration umbralPromocion);

    public int getId() { return id; }
    public int getIdServicio() { return idServicio; }
    public EstadoTurno getEstado() { return estado; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }

    /** Código visible derivado del identificador persistente. Ejemplos: N-00001, P-00002. */
    public String getCodigo() { return String.format("%c-%05d", getTipo().getCodigo(), id); }

    /** Tiempo transcurrido desde el registro. Defensivo: nunca devuelve una duración negativa. */
    public Duration tiempoEspera(LocalDateTime ahora) {
        Duration d = Duration.between(fechaRegistro, ahora);
        return d.isNegative() ? Duration.ZERO : d;
    }

    // ------------------------------------------------------------------ transiciones de estado

    public void iniciarAtencion(LocalDateTime inicio) throws ReglaNegocioException {
        if (inicio.isBefore(fechaRegistro)) {
            throw new ReglaNegocioException("La atención del turno " + getCodigo()
                    + " no puede iniciar antes de su registro.");
        }
        cambiarA(EstadoTurno.EN_ATENCION);
    }

    public void finalizar() throws ReglaNegocioException { cambiarA(EstadoTurno.FINALIZADO); }

    public void cancelar(LocalDateTime fecha) throws ReglaNegocioException {
        if (fecha.isBefore(fechaRegistro)) {
            throw new ReglaNegocioException("El turno " + getCodigo() + " no puede cancelarse antes de su registro.");
        }
        cambiarA(EstadoTurno.CANCELADO);
    }

    private void cambiarA(EstadoTurno destino) throws ReglaNegocioException {
        if (!estado.puedeTransicionarA(destino)) {
            throw new ReglaNegocioException(mensajeTransicionInvalida(destino));
        }
        estado = destino;
    }

    private String mensajeTransicionInvalida(EstadoTurno destino) {
        String cod = getCodigo();
        if (estado.esFinal()) {
            return "El turno " + cod + " ya está " + estado.toString().toLowerCase()
                    + " y no admite más operaciones.";
        }
        if (destino == EstadoTurno.FINALIZADO) {
            return "El turno " + cod + " no puede finalizarse porque su atención no ha comenzado.";
        }
        if (destino == EstadoTurno.CANCELADO) {
            return "El turno " + cod + " no puede cancelarse porque ya está en atención.";
        }
        return "Transición no permitida para el turno " + cod + ": de " + estado + " a " + destino + ".";
    }

    @Override
    public String toString() { return getCodigo() + " [" + estado + "]"; }
}
