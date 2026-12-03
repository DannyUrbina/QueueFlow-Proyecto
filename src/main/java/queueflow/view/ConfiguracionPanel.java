package queueflow.view;

import java.awt.BorderLayout;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

/** Contenedor del módulo "Servicios y ventanillas" (solo ADMINISTRADOR). */
public class ConfiguracionPanel extends JPanel {

    private final ServiciosPanel servicios = new ServiciosPanel();
    private final VentanillasPanel ventanillas = new VentanillasPanel();

    public ConfiguracionPanel() {
        super(new BorderLayout());
        JTabbedPane sub = new JTabbedPane();
        sub.setFont(Estilo.NEGRITA);
        sub.addTab("Servicios", servicios);
        sub.addTab("Ventanillas", ventanillas);
        add(sub, BorderLayout.CENTER);
    }

    public ServiciosPanel getServicios() { return servicios; }
    public VentanillasPanel getVentanillas() { return ventanillas; }
}
