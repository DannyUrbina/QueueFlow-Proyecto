package queueflow.model;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Motor de priorización dinámica. Es lógica pura de Java: no usa JDBC ni SQL.
 * Orden de atención dentro de un servicio:
 *   1) Prioridad efectiva (preferencial o normal promovido, antes que normal).
 *   2) Antigüedad (fecha de registro más antigua primero).
 *   3) Identificador (desempate final).
 * Todas las evaluaciones usan el MISMO instante 'ahora' para que el orden sea consistente.
 */
public class MotorPriorizacion {

    /** Umbral por defecto (propuesto para QueueFlow, no es una norma oficial). */
    public static final Duration UMBRAL_POR_DEFECTO = Duration.ofMinutes(15);

    private final Duration umbralPromocion;

    public MotorPriorizacion(Duration umbralPromocion) {
        if (umbralPromocion == null || umbralPromocion.isZero() || umbralPromocion.isNegative()) {
            throw new IllegalArgumentException("El umbral de promoción debe ser una duración positiva.");
        }
        this.umbralPromocion = umbralPromocion;
    }

    public Duration getUmbralPromocion() { return umbralPromocion; }

    /** Devuelve la cola ordenada de un servicio, descartando turnos de otros servicios o que no estén en espera. */
    public List<TurnoEnCola> ordenarCola(Collection<Turno> turnos, int idServicio, LocalDateTime ahora) {
        List<Turno> candidatos = new ArrayList<>();
        for (Turno t : turnos) {
            if (t.getEstado() == EstadoTurno.EN_ESPERA && t.getIdServicio() == idServicio) {
                candidatos.add(t);
            }
        }
        Comparator<Turno> orden = Comparator
                .comparingInt((Turno t) -> t.calcularPrioridad(ahora, umbralPromocion))
                .thenComparing(Turno::getFechaRegistro)
                .thenComparingInt(Turno::getId);
        candidatos.sort(orden);

        List<TurnoEnCola> cola = new ArrayList<>();
        int posicion = 1;
        for (Turno t : candidatos) {
            cola.add(new TurnoEnCola(posicion++, t,
                    t.calcularPrioridad(ahora, umbralPromocion),
                    t.estaPromovido(ahora, umbralPromocion),
                    t.tiempoEspera(ahora)));
        }
        return cola;
    }

    /** Selecciona el siguiente turno a atender, o vacío si no hay turnos elegibles. */
    public Optional<Turno> siguiente(Collection<Turno> turnos, int idServicio, LocalDateTime ahora) {
        return ordenarCola(turnos, idServicio, ahora).stream().findFirst().map(TurnoEnCola::turno);
    }
}
