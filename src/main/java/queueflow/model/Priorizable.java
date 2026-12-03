package queueflow.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Contrato de cualquier objeto que pueda ser ordenado en una cola de atención.
 * Convención: un número MENOR significa que se atiende ANTES.
 * La prioridad se calcula al vuelo (nunca se guarda) con un instante de referencia dado.
 */
public interface Priorizable {
    int PRIORIDAD_ALTA = 1;
    int PRIORIDAD_NORMAL = 2;

    int calcularPrioridad(LocalDateTime ahora, Duration umbralPromocion);
}
