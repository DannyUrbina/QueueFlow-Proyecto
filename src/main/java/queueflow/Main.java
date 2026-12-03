package queueflow;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import queueflow.controller.AplicacionController;

/**
 * Punto de entrada de QueueFlow. Solo configura el aspecto visual de Swing
 * y delega todo el arranque en el controlador principal (MVC).
 */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ex) {
            // Si falla se usa el aspecto por defecto; no es un error crítico.
        }
        // Swing debe iniciarse en el hilo de eventos (Event Dispatch Thread).
        SwingUtilities.invokeLater(() -> new AplicacionController().iniciar());
    }
}
