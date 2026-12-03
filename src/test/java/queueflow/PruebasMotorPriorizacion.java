package queueflow;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import queueflow.exception.AutorizacionException;
import queueflow.exception.ReglaNegocioException;
import queueflow.model.EstadoTurno;
import queueflow.model.MotorPriorizacion;
import queueflow.model.Permiso;
import queueflow.model.Rol;
import queueflow.model.TipoTurno;
import queueflow.model.Turno;
import queueflow.model.TurnoEnCola;
import queueflow.model.Usuario;
import queueflow.util.PasswordHasher;

/**
 * Pruebas sin dependencias externas (no requieren JUnit ni SQL Server).
 * Ejecución: ejecutar esta clase (tiene main). Termina con código 1 si alguna prueba falla.
 * Usan fechas controladas: no hay que esperar 15 minutos reales.
 */
public class PruebasMotorPriorizacion {

    private static int ok = 0, fallos = 0;
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 11, 30, 12, 0, 0);   // "ahora" de las pruebas
    private static final MotorPriorizacion MOTOR = new MotorPriorizacion(Duration.ofMinutes(15));

    private static Turno t(int id, int serv, TipoTurno tipo, EstadoTurno est, LocalDateTime reg) {
        return Turno.reconstruir(id, serv, tipo, est, reg);
    }
    private static LocalDateTime antes(long min) { return BASE.minusMinutes(min); }

    private static String orden(List<Turno> turnos, int serv, LocalDateTime ahora) {
        return MOTOR.ordenarCola(turnos, serv, ahora).stream().map(c -> c.turno().getCodigo())
                .collect(Collectors.joining(","));
    }

    private static void esperar(String id, String descripcion, Object esperado, Object obtenido) {
        boolean paso = esperado == null ? obtenido == null : esperado.equals(obtenido);
        if (paso) ok++; else fallos++;
        System.out.printf("[%s] %s  %s%s%n", paso ? "PASA " : "FALLA", id, descripcion,
                paso ? "" : "  (esperado=" + esperado + ", obtenido=" + obtenido + ")");
    }

    private static void rechazo(String id, String descripcion, Runnable accionQueDebeFallar) {
        try {
            accionQueDebeFallar.run();
            fallos++;
            System.out.printf("[FALLA] %s  %s  (no fue rechazado)%n", id, descripcion);
        } catch (RuntimeException e) {
            if (e.getCause() instanceof ReglaNegocioException || e.getCause() instanceof AutorizacionException) {
                ok++;
                System.out.printf("[PASA ] %s  %s  -> %s%n", id, descripcion, e.getCause().getMessage());
            } else {
                fallos++;
                System.out.printf("[FALLA] %s  %s  (excepción inesperada %s)%n", id, descripcion, e);
            }
        }
    }

    @FunctionalInterface interface Accion { void ejecutar() throws Exception; }
    private static Runnable envolver(Accion a) {
        return () -> { try { a.ejecutar(); } catch (Exception e) { throw new RuntimeException(e); } };
    }

    public static void main(String[] args) {
        System.out.println("=== Pruebas del motor de priorización (instante de evaluación: " + BASE + ") ===");

        // PR-01 Ejemplo oficial del enunciado
        List<Turno> ejemplo = List.of(
                t(1, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, BASE.minusMinutes(20)),        // 11:40
                t(2, 1, TipoTurno.PREFERENCIAL, EstadoTurno.EN_ESPERA, BASE.minusMinutes(5)),   // 11:55
                t(3, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, BASE.minusMinutes(3)));        // 11:57
        esperar("PR-01", "Ejemplo del enunciado: N-00001 (promovido), P-00002, N-00003",
                "N-00001,P-00002,N-00003", orden(ejemplo, 1, BASE));

        // PR-02 Solo normales: por antigüedad
        esperar("PR-02", "Turnos normales se ordenan por antigüedad", "N-00005,N-00004,N-00006",
                orden(List.of(t(4, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, antes(8)),
                        t(5, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, antes(10)),
                        t(6, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, antes(2))), 1, BASE));

        // PR-03 Preferencial antes que normal no promovido (aunque el normal sea más antiguo)
        esperar("PR-03", "Preferencial adelanta a normal (14 min) no promovido", "P-00008,N-00007",
                orden(List.of(t(7, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, antes(14)),
                        t(8, 1, TipoTurno.PREFERENCIAL, EstadoTurno.EN_ESPERA, antes(1))), 1, BASE));

        // PR-04 / PR-05 Umbral exacto: 14:59 no promueve, 15:00 sí
        Turno n14 = t(9, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, BASE.minusMinutes(14).minusSeconds(59));
        Turno n15 = t(10, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, BASE.minusMinutes(15));
        Duration u = Duration.ofMinutes(15);
        esperar("PR-04", "14:59 de espera NO promueve (prioridad NORMAL=2)", 2, n14.calcularPrioridad(BASE, u));
        esperar("PR-05", "15:00 exactos SÍ promueve (prioridad ALTA=1)", 1, n15.calcularPrioridad(BASE, u));

        // PR-06 Normal promovido más antiguo supera a preferencial más reciente
        esperar("PR-06", "Promovido antiguo antes que preferencial reciente", "N-00010,P-00011",
                orden(List.of(t(11, 1, TipoTurno.PREFERENCIAL, EstadoTurno.EN_ESPERA, antes(1)), n15), 1, BASE));

        // PR-07 Misma fecha exacta: desempate por id
        LocalDateTime igual = antes(5);
        esperar("PR-07", "Misma fecha: desempata el identificador menor", "P-00012,P-00013",
                orden(List.of(t(13, 1, TipoTurno.PREFERENCIAL, EstadoTurno.EN_ESPERA, igual),
                        t(12, 1, TipoTurno.PREFERENCIAL, EstadoTurno.EN_ESPERA, igual)), 1, BASE));

        // PR-08 Exclusión de otros servicios
        esperar("PR-08", "Excluye turnos de otro servicio", "N-00014",
                orden(List.of(t(14, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, antes(3)),
                        t(15, 2, TipoTurno.PREFERENCIAL, EstadoTurno.EN_ESPERA, antes(30))), 1, BASE));

        // PR-09 Exclusión de estados no válidos
        esperar("PR-09", "Excluye EN_ATENCION, FINALIZADO y CANCELADO", "N-00016",
                orden(List.of(t(16, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, antes(3)),
                        t(17, 1, TipoTurno.NORMAL, EstadoTurno.EN_ATENCION, antes(40)),
                        t(18, 1, TipoTurno.NORMAL, EstadoTurno.FINALIZADO, antes(50)),
                        t(19, 1, TipoTurno.PREFERENCIAL, EstadoTurno.CANCELADO, antes(60))), 1, BASE));

        // PR-10 Cola vacía
        esperar("PR-10", "Cola vacía: no hay siguiente turno", true,
                MOTOR.siguiente(new ArrayList<Turno>(), 1, BASE).isEmpty());

        // PR-11 El tipo original no cambia al promoverse
        TurnoEnCola prom = MOTOR.ordenarCola(List.of(n15), 1, BASE).get(0);
        esperar("PR-11", "Normal promovido sigue siendo NORMAL y se describe como promovido",
                "NORMAL|ALTA (promovido por espera)", prom.turno().getTipo().name() + "|" + prom.descripcionPrioridad());

        // PR-12 Cambiar el umbral cambia el resultado (sin recompilar lógica)
        MotorPriorizacion corto = new MotorPriorizacion(Duration.ofMinutes(5));
        esperar("PR-12", "Con umbral de 5 min un normal de 6 min ya está promovido", "N-00020,P-00021",
                corto.ordenarCola(List.of(t(21, 1, TipoTurno.PREFERENCIAL, EstadoTurno.EN_ESPERA, antes(1)),
                        t(20, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, antes(6))), 1, BASE)
                        .stream().map(c -> c.turno().getCodigo()).collect(Collectors.joining(",")));

        // PR-13 Código visible
        esperar("PR-13", "Código visible N-00001 / P-00002", "N-00001,P-00002",
                ejemplo.get(0).getCodigo() + "," + ejemplo.get(1).getCodigo());

        // ---- Estados ----
        Turno e1 = t(30, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, antes(10));
        try { e1.iniciarAtencion(BASE); } catch (ReglaNegocioException e) { /* no debe ocurrir */ }
        esperar("ES-01", "EN_ESPERA -> EN_ATENCION permitido", EstadoTurno.EN_ATENCION, e1.getEstado());
        rechazo("ES-02", "Cancelar un turno EN_ATENCION se rechaza", envolver(() -> e1.cancelar(BASE)));
        try { e1.finalizar(); } catch (ReglaNegocioException e) { /* no debe ocurrir */ }
        esperar("ES-03", "EN_ATENCION -> FINALIZADO permitido", EstadoTurno.FINALIZADO, e1.getEstado());
        rechazo("ES-04", "Atender un turno FINALIZADO se rechaza", envolver(() -> e1.iniciarAtencion(BASE)));
        Turno e2 = t(31, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, antes(10));
        rechazo("ES-05", "Finalizar un turno sin atención iniciada se rechaza", envolver(e2::finalizar));
        try { e2.cancelar(BASE); } catch (ReglaNegocioException e) { /* no debe ocurrir */ }
        esperar("ES-06", "EN_ESPERA -> CANCELADO permitido", EstadoTurno.CANCELADO, e2.getEstado());
        rechazo("ES-07", "Atender un turno CANCELADO se rechaza", envolver(() -> e2.iniciarAtencion(BASE)));
        Turno e3 = t(32, 1, TipoTurno.NORMAL, EstadoTurno.EN_ESPERA, BASE);
        rechazo("ES-08", "Iniciar atención antes del registro se rechaza (cronología)",
                envolver(() -> e3.iniciarAtencion(BASE.minusMinutes(1))));

        // ---- Seguridad ----
        Usuario op = new Usuario(2, "operador1", "Operador", Rol.OPERADOR);
        Usuario ad = new Usuario(1, "admin", "Admin", Rol.ADMINISTRADOR);
        esperar("SE-01", "OPERADOR puede generar turnos", true, op.puede(Permiso.GENERAR_TURNOS));
        esperar("SE-02", "OPERADOR NO puede configurar el centro", false, op.puede(Permiso.CONFIGURAR_CENTRO));
        esperar("SE-03", "ADMINISTRADOR puede ver el historial", true, ad.puede(Permiso.VER_HISTORIAL));
        rechazo("SE-04", "requerir() rechaza a OPERADOR en una acción de administrador",
                envolver(() -> op.requerir(Permiso.CONFIGURAR_CENTRO)));

        byte[] sal = PasswordHasher.nuevaSal();
        byte[] h = PasswordHasher.calcular("Clave#Prueba1".toCharArray(), sal, 10_000);
        esperar("SE-05", "Hash PBKDF2: contraseña correcta verifica", true,
                PasswordHasher.verificar("Clave#Prueba1".toCharArray(), sal, 10_000, h));
        esperar("SE-06", "Hash PBKDF2: contraseña incorrecta no verifica", false,
                PasswordHasher.verificar("otra".toCharArray(), sal, 10_000, h));
        esperar("SE-07", "Dos cuentas con la misma clave tienen hashes distintos (sal individual)", false,
                java.util.Arrays.equals(h, PasswordHasher.calcular("Clave#Prueba1".toCharArray(),
                        PasswordHasher.nuevaSal(), 10_000)));

        System.out.printf("%nRESUMEN: %d pasan, %d fallan%n", ok, fallos);
        System.exit(fallos == 0 ? 0 : 1);
    }
}
