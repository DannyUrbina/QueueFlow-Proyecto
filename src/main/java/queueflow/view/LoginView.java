package queueflow.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/** Ventana de inicio de sesión. Solo presenta datos y expone sus componentes al controlador. */
public class LoginView extends JFrame {

    private final JTextField txtUsuario = new JTextField(18);
    private final JPasswordField txtClave = new JPasswordField(18);
    private final JButton btnIngresar = Estilo.boton("Iniciar sesión", Estilo.AZUL);
    private final JLabel lblMensaje = new JLabel(" ", SwingConstants.CENTER);

    public LoginView() {
        super("QueueFlow — Inicio de sesión");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.setBackground(Estilo.FONDO);

        JPanel cabecera = new JPanel(new GridBagLayout());
        cabecera.setBackground(Estilo.AZUL_MARINO);
        cabecera.setBorder(BorderFactory.createEmptyBorder(22, 20, 22, 20));
        JLabel logo = new JLabel("QueueFlow");
        logo.setFont(Estilo.TITULO.deriveFont(30f));
        logo.setForeground(Color.WHITE);
        cabecera.add(logo);
        raiz.add(cabecera, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(24, 30, 24, 30));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; form.add(Estilo.etiqueta("Usuario"), g);
        g.gridx = 1; form.add(txtUsuario, g);
        g.gridx = 0; g.gridy = 1; form.add(Estilo.etiqueta("Contraseña"), g);
        g.gridx = 1; form.add(txtClave, g);
        g.gridx = 0; g.gridy = 2; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL;
        form.add(btnIngresar, g);
        g.gridy = 3;
        lblMensaje.setForeground(Estilo.ROJO);
        lblMensaje.setFont(Estilo.FUENTE);
        form.add(lblMensaje, g);
        raiz.add(form, BorderLayout.CENTER);

        setContentPane(raiz);
        getRootPane().setDefaultButton(btnIngresar);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    public String getUsuario() { return txtUsuario.getText(); }
    public char[] getClave() { return txtClave.getPassword(); }
    public void limpiarClave() { txtClave.setText(""); txtClave.requestFocusInWindow(); }
    public void mostrarMensaje(String mensaje) { lblMensaje.setText(mensaje); }
    public void alIngresar(ActionListener l) { btnIngresar.addActionListener(l); }
}
