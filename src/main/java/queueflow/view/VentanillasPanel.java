package queueflow.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import queueflow.model.Servicio;
import queueflow.model.Ventanilla;

/** Configuración de ventanillas: registrar, modificar y activar/desactivar. Muestra si están libres u ocupadas. */
public class VentanillasPanel extends JPanel {

    private final DefaultTableModel modelo = Estilo.modelo("ID", "Nombre", "Servicio", "Configuración", "Ocupación");
    private final JTable tabla = Estilo.tabla(modelo);
    private final JTextField txtNombre = new JTextField(16);
    private final JComboBox<Servicio> cmbServicio = new JComboBox<>();
    private final JButton btnRegistrar = Estilo.boton("Registrar nueva", Estilo.VERDE);
    private final JButton btnGuardar = Estilo.boton("Guardar cambios", Estilo.AZUL);
    private final JButton btnEstado = Estilo.boton("Activar / Desactivar", Estilo.AMBAR);
    private List<Ventanilla> datos = new ArrayList<>();

    public VentanillasPanel() {
        super(new BorderLayout(0, 10));
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        form.setOpaque(false);
        txtNombre.setFont(Estilo.FUENTE);
        cmbServicio.setFont(Estilo.FUENTE);
        form.add(Estilo.etiqueta("Nombre:"));
        form.add(txtNombre);
        form.add(Estilo.etiqueta("Servicio:"));
        form.add(cmbServicio);
        form.add(btnRegistrar);
        form.add(btnGuardar);
        form.add(btnEstado);
        add(Estilo.titulo("Ventanillas"), BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(form, BorderLayout.SOUTH);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            Ventanilla v = getSeleccionada();
            if (e.getValueIsAdjusting() || v == null) return;
            txtNombre.setText(v.getNombre());
            for (int i = 0; i < cmbServicio.getItemCount(); i++) {
                if (cmbServicio.getItemAt(i).getId() == v.getIdServicio()) { cmbServicio.setSelectedIndex(i); break; }
            }
        });
    }

    public void setServicios(List<Servicio> servicios) {
        cmbServicio.removeAllItems();
        for (Servicio s : servicios) cmbServicio.addItem(s);
    }

    public void setVentanillas(List<Ventanilla> ventanillas, List<Servicio> todosLosServicios) {
        Map<Integer, String> nombres = new HashMap<>();
        for (Servicio s : todosLosServicios) nombres.put(s.getId(), s.getNombre());
        datos = new ArrayList<>(ventanillas);
        modelo.setRowCount(0);
        for (Ventanilla v : datos) {
            modelo.addRow(new Object[]{v.getId(), v.getNombre(), nombres.getOrDefault(v.getIdServicio(), "?"),
                    v.isActiva() ? "Activa" : "Inactiva", v.isOcupada() ? "OCUPADA" : "Libre"});
        }
    }

    public Ventanilla getSeleccionada() {
        int f = tabla.getSelectedRow();
        return (f >= 0 && f < datos.size()) ? datos.get(f) : null;
    }
    public String getNombre() { return txtNombre.getText(); }
    public Servicio getServicioElegido() { return (Servicio) cmbServicio.getSelectedItem(); }
    public void limpiar() { txtNombre.setText(""); tabla.clearSelection(); }
    public void alRegistrar(ActionListener l) { btnRegistrar.addActionListener(l); }
    public void alGuardar(ActionListener l) { btnGuardar.addActionListener(l); }
    public void alCambiarEstado(ActionListener l) { btnEstado.addActionListener(l); }
}
