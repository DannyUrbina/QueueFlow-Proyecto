package queueflow.model;

import java.time.Duration;
import java.time.LocalDateTime;

/** Turno preferencial: siempre tiene prioridad ALTA, sin importar el tiempo de espera. */
public class TurnoPreferencial extends Turno {

    public TurnoPreferencial(int id, int idServicio, EstadoTurno estado, LocalDateTime fechaRegistro) {
        super(id, idServicio, estado, fechaRegistro);
    }

    @Override
    public TipoTurno getTipo() { return TipoTurno.PREFERENCIAL; }

    @Override
    public boolean estaPromovido(LocalDateTime ahora, Duration umbralPromocion) { return false; }

    @Override
    public int calcularPrioridad(LocalDateTime ahora, Duration umbralPromocion) { return PRIORIDAD_ALTA; }
}
