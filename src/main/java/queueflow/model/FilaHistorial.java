package queueflow.model;

import java.time.LocalDateTime;

/** Fila del historial de turnos (vista vw_HistorialTurnos). Los campos pueden ser null según el estado. */
public record FilaHistorial(int idTurno, String codigo, String servicio, TipoTurno tipo, EstadoTurno estado,
                            LocalDateTime fechaRegistro, LocalDateTime fechaInicio, LocalDateTime fechaFin,
                            LocalDateTime fechaCancelacion, String ventanilla,
                            Double esperaSeg, Double atencionSeg) { }
