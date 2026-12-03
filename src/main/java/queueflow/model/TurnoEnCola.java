package queueflow.model;

import java.time.Duration;

/** Resultado de evaluar un turno en una cola en un instante concreto (solo lectura, no se persiste). */
public record TurnoEnCola(int posicion, Turno turno, int prioridad, boolean promovido, Duration espera) {

    public String descripcionPrioridad() {
        if (turno.getTipo() == TipoTurno.PREFERENCIAL) return "ALTA (preferencial)";
        return promovido ? "ALTA (promovido por espera)" : "NORMAL";
    }
}
