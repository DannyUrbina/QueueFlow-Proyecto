package queueflow.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import queueflow.model.TurnoEnCola;
import queueflow.model.Ventanilla;

/** Pantalla protagonista: ventanilla, turno actual, cola priorizada y acciones de atención. */
public class AtencionPanel extends JPanel {

    private final JComboBox<Ventanilla> cmbVentanilla = new JComboBox<>();
    private final JLabel lblServicio = Estilo.etiqueta("Servicio: —");
    private final JLabel lblEstado = new JLabel("—");
    private final JLabel lblTurnoActual = new JLabel("—");
    private final JLabel lblDetalleActual = Estilo.etiqueta("La ventanilla no está atendiendo ningún turno.");
    private final TablaCola cola = new TablaCola();
    private final JButton btnLlamar = Estilo.boton("Llamar siguiente turno", Estilo.VERDE);
    private final JButton btnFinalizar = Estilo.boton("Finalizar atención", Estilo.AZUL);
    private final JTextField txtCodigo = new JTextField(8);
    private final JButton btnCancelar = Estilo.boton("Cancelar turno", Estilo.ROJO);
    private final JButton btnActualizar = Estilo.boton("Actualizar", Estilo.AZUL_MARINO);

    public AtencionPanel() {
        super(new BorderLayout(0, 12));
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel selector = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        selector.setOpaque(false);
        cmbVentanilla.setFont(Estilo.FUENTE);
        lblEstado.setFont(Estilo.NEGRITA);
        selector.add(Estilo.etiqueta("Ventanilla:"));
        selector.add(cmbVentanilla);
        selector.add(lblServicio);
        selector.add(lblEstado);

        JPanel actual = new JPanel(new BorderLayout());
        actual.setBackground(java.awt.Color.WHITE);
        actual.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 6, 0, 0, Estilo.AZUL),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)));
        lblTurnoActual.setFont(Estilo.GRANDE);
        lblTurnoActual.setForeground(Estilo.AZUL_MARINO);
        actual.add(Estilo.etiqueta("TURNO EN ATENCIÓN"), BorderLayout.NORTH);
        actual.add(lblTurnoActual, BorderLayout.CENTER);
        actual.add(lblDetalleActual, BorderLayout.SOUTH);

        JPanel norte = new JPanel(new BorderLayout(0, 8));
        norte.setOpaque(false);
        norte.add(Estilo.titulo("Gestión de atención"), BorderLayout.NORTH);
        JPanel bloque = new JPanel(new BorderLayout(0, 8));
        bloque.setOpaque(false);
        bloque.add(selector, BorderLayout.NORTH);
        bloque.add(actual, BorderLayout.CENTER);
        norte.add(bloque, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        acciones.setOpaque(false);
        txtCodigo.setFont(Estilo.FUENTE);
        acciones.add(btnLlamar);
        acciones.add(btnFinalizar);
        acciones.add(Estilo.etiqueta("   Código a cancelar:"));
        acciones.add(txtCodigo);
        acciones.add(btnCancelar);
        acciones.add(btnActualizar);

        JPanel centro = new JPanel(new BorderLayout(0, 6));
        centro.setOpaque(false);
        centro.add(Estilo.titulo("Cola pendiente (orden de atención calculado por el motor)"), BorderLayout.NORTH);
        centro.add(cola, BorderLayout.CENTER);

        add(norte, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
        add(acciones, BorderLayout.SOUTH);

        cola.alSeleccionar(t -> txtCodigo.setText(t.turno().getCodigo()));
    }

    public void setVentanillas(List<Ventanilla> ventanillas) {
        cmbVentanilla.removeAllItems();
        for (Ventanilla v : ventanillas) cmbVentanilla.addItem(v);
    }

    public Ventanilla getVentanillaSeleccionada() { return (Ventanilla) cmbVentanilla.getSelectedItem(); }
    public void seleccionarVentanilla(int idVentanilla) {
        for (int i = 0; i < cmbVentanilla.getItemCount(); i++) {
            if (cmbVentanilla.getItemAt(i).getId() == idVentanilla) { cmbVentanilla.setSelectedIndex(i); return; }
        }
    }

    public void setServicio(String nombre) { lblServicio.setText("Servicio: " + nombre); }

    public void setEstadoVentanilla(boolean ocupada) {
        lblEstado.setText(ocupada ? "● OCUPADA" : "● LIBRE");
        lblEstado.setForeground(ocupada ? Estilo.ROJO : Estilo.VERDE);
    }

    public void setTurnoActual(String codigo, String detalle) { lblTurnoActual.setText(codigo); lblDetalleActual.setText(detalle); }

    public void setCola(List<TurnoEnCola> datos) { cola.setDatos(datos); }
    public String getCodigoCancelar() { return txtCodigo.getText(); }
    public void limpiarCodigoCancelar() { txtCodigo.setText(""); }

    public void alLlamar(ActionListener l) { btnLlamar.addActionListener(l); }
    public void alFinalizar(ActionListener l) { btnFinalizar.addActionListener(l); }
    public void alCancelar(ActionListener l) { btnCancelar.addActionListener(l); }
    public void alActualizar(ActionListener l) { btnActualizar.addActionListener(l); }
    public void alCambiarVentanilla(ActionListener l) { cmbVentanilla.addActionListener(l); }
    public void alSeleccionarTurno(Consumer<TurnoEnCola> c) { cola.alSeleccionar(c); }
}
