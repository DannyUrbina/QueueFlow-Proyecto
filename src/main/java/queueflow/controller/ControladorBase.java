package queueflow.controller;

import java.awt.Component;
import queueflow.exception.QueueFlowException;
import queueflow.view.Mensajes;

/** Comportamiento común: ejecutar una acción y comunicar cualquier error al usuario con un mensaje claro. */
abstract class ControladorBase implements Refrescable {

    @FunctionalInterface
    protected interface Accion {
        void ejecutar() throws QueueFlowException;
    }

    protected void ejecutar(Component padre, Accion accion) {
        try {
            accion.ejecutar();
        } catch (QueueFlowException e) {
            Mensajes.error(padre, e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            Mensajes.error(padre, "Ocurrió un error inesperado: " + e);
        }
    }
}
