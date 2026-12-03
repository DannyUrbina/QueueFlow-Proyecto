package queueflow.model;

import java.time.Duration;
import java.time.LocalDateTime;

/** Turno normal: sube a prioridad ALTA cuando su espera alcanza el umbral de promoción. */
public class TurnoNormal extends Turno {

    public TurnoNormal(int id, int idServicio, EstadoTurno estado, LocalDateTime fechaRegistro) {
        super(id, idServicio, estado, fechaRegistro);
    }

    @Override
    public TipoTurno getTipo() { return TipoTurno.NORMAL; }

    @Override
    public boolean estaPromovido(LocalDateTime ahora, Duration umbralPromocion) {
        // "Al alcanzar" el umbral cuenta como promovido: espera >= umbral.
        return tiempoEspera(ahora).compareTo(umbralPromocion) >= 0;
    }

    @Override
    public int calcularPrioridad(LocalDateTime ahora, Duration umbralPromocion) {
        return estaPromovido(ahora, umbralPromocion) ? PRIORIDAD_ALTA : PRIORIDAD_NORMAL;
    }
}
