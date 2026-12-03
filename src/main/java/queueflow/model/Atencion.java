package queueflow.model;

import java.time.Duration;
import java.time.LocalDateTime;
import queueflow.exception.ReglaNegocioException;

/** Atención efectiva de un turno en una ventanilla. Está activa mientras no tenga fecha de fin. */
public class Atencion {
    private final int id;
    private final int idTurno;
    private final int idVentanilla;
    private final LocalDateTime fechaInicio;
    private LocalDateTime fechaFin;

    public Atencion(int id, int idTurno, int idVentanilla, LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        if (fechaInicio == null) throw new IllegalArgumentException("La fecha de inicio es obligatoria.");
        if (fechaFin != null && fechaFin.isBefore(fechaInicio)) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior al inicio.");
        }
        this.id = id;
        this.idTurno = idTurno;
        this.idVentanilla = idVentanilla;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
    }

    public int getId() { return id; }
    public int getIdTurno() { return idTurno; }
    public int getIdVentanilla() { return idVentanilla; }
    public LocalDateTime getFechaInicio() { return fechaInicio; }
    public LocalDateTime getFechaFin() { return fechaFin; }
    public boolean estaActiva() { return fechaFin == null; }

    /** Cierra la atención validando la coherencia cronológica (nunca una duración negativa). */
    public void finalizar(LocalDateTime fin) throws ReglaNegocioException {
        if (!estaActiva()) throw new ReglaNegocioException("La atención ya fue finalizada.");
        if (fin.isBefore(fechaInicio)) {
            throw new ReglaNegocioException("La fecha de fin no puede ser anterior al inicio de la atención.");
        }
        this.fechaFin = fin;
    }

    /** Duración de la atención; vacía si todavía está activa. */
    public Duration duracion() {
        return fechaFin == null ? null : Duration.between(fechaInicio, fechaFin);
    }
}
