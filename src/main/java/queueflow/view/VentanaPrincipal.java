package queueflow.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.event.ChangeListener;

/** Ventana principal: encabezado con el usuario y pestañas por módulo. */
public class VentanaPrincipal extends JFrame {

    private final JTabbedPane pestanas = new JTabbedPane();
    private final JLabel lblUsuario = new JLabel();
    private final JButton btnSalir = Estilo.boton("Cerrar sesión", Estilo.ROJO);

    public VentanaPrincipal() {
        super("QueueFlow — Gestión dinámica de turnos");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 720);
        setLocationRelativeTo(null);

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBackground(Estilo.AZUL_MARINO);
        cabecera.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        JLabel logo = new JLabel("QueueFlow  ·  Centro de atención administrativa (demo)");
        logo.setFont(Estilo.TITULO);
        logo.setForeground(Color.WHITE);
        lblUsuario.setForeground(Color.WHITE);
        lblUsuario.setFont(Estilo.FUENTE);
        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        derecha.setOpaque(false);
        derecha.add(lblUsuario);
        derecha.add(btnSalir);
        cabecera.add(logo, BorderLayout.WEST);
        cabecera.add(derecha, BorderLayout.EAST);

        pestanas.setFont(Estilo.NEGRITA);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(cabecera, BorderLayout.NORTH);
        getContentPane().add(pestanas, BorderLayout.CENTER);
    }

    public void agregarPestana(String titulo, JComponent contenido) { pestanas.addTab(titulo, contenido); }
    public Component getPestanaSeleccionada() { return pestanas.getSelectedComponent(); }
    public void setUsuarioActual(String texto) { lblUsuario.setText(texto); }
    public void alCerrarSesion(ActionListener l) { btnSalir.addActionListener(l); }
    public void alCambiarPestana(ChangeListener l) { pestanas.addChangeListener(l); }
}
