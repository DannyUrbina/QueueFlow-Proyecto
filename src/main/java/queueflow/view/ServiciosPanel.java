package queueflow.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import queueflow.model.Servicio;

/** Configuración de servicios: registrar, renombrar y activar/desactivar (nunca se elimina). */
public class ServiciosPanel extends JPanel {

    private final DefaultTableModel modelo = Estilo.modelo("ID", "Nombre", "Estado");
    private final JTable tabla = Estilo.tabla(modelo);
    private final JTextField txtNombre = new JTextField(22);
    private final JButton btnRegistrar = Estilo.boton("Registrar nuevo", Estilo.VERDE);
    private final JButton btnRenombrar = Estilo.boton("Guardar nombre", Estilo.AZUL);
    private final JButton btnEstado = Estilo.boton("Activar / Desactivar", Estilo.AMBAR);
    private List<Servicio> datos = new ArrayList<>();

    public ServiciosPanel() {
        super(new BorderLayout(0, 10));
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        form.setOpaque(false);
        txtNombre.setFont(Estilo.FUENTE);
        form.add(Estilo.etiqueta("Nombre:"));
        form.add(txtNombre);
        form.add(btnRegistrar);
        form.add(btnRenombrar);
        form.add(btnEstado);
        add(Estilo.titulo("Servicios"), BorderLayout.NORTH);
        add(new JScrollPane(tabla), BorderLayout.CENTER);
        add(form, BorderLayout.SOUTH);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            Servicio s = getSeleccionado();
            if (!e.getValueIsAdjusting() && s != null) txtNombre.setText(s.getNombre());
        });
    }

    public void setServicios(List<Servicio> servicios) {
        datos = new ArrayList<>(servicios);
        modelo.setRowCount(0);
        for (Servicio s : datos) modelo.addRow(new Object[]{s.getId(), s.getNombre(), s.isActivo() ? "Activo" : "Inactivo"});
    }

    public Servicio getSeleccionado() {
        int f = tabla.getSelectedRow();
        return (f >= 0 && f < datos.size()) ? datos.get(f) : null;
    }
    public String getNombre() { return txtNombre.getText(); }
    public void limpiar() { txtNombre.setText(""); tabla.clearSelection(); }
    public void alRegistrar(ActionListener l) { btnRegistrar.addActionListener(l); }
    public void alRenombrar(ActionListener l) { btnRenombrar.addActionListener(l); }
    public void alCambiarEstado(ActionListener l) { btnEstado.addActionListener(l); }
}
