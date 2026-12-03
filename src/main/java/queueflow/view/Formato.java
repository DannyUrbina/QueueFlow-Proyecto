package queueflow.view;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Formatos de fechas y duraciones para mostrar en pantalla. */
public final class Formato {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Formato() { }

    public static String fecha(LocalDateTime f) { return f == null ? "—" : f.format(FECHA_HORA); }

    public static String hora(LocalDateTime f) { return f == null ? "—" : f.format(HORA); }

    /** mm:ss, o h:mm:ss si supera una hora. */
    public static String duracion(Duration d) {
        long s = Math.max(0, d.getSeconds());
        long h = s / 3600, m = (s % 3600) / 60, seg = s % 60;
        return h > 0 ? String.format("%d:%02d:%02d", h, m, seg) : String.format("%02d:%02d", m, seg);
    }

    public static String segundos(Double s) {
        return s == null ? "—" : duracion(Duration.ofSeconds(Math.round(s)));
    }
}
