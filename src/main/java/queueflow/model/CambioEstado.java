package queueflow.model;

import java.time.LocalDateTime;

/** Registro de un cambio de estado de un turno (tabla HistorialTurno). */
public record CambioEstado(String estadoAnterior, String estadoNuevo, LocalDateTime fecha, String usuario) { }
