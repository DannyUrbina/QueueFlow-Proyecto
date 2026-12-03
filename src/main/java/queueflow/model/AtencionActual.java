package queueflow.model;

/** Turno que una ventanilla está atendiendo en este momento, junto con su atención. */
public record AtencionActual(Turno turno, Atencion atencion) { }
