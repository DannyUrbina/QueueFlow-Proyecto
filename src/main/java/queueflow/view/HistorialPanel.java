package queueflow.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.util.function.Consumer;
import queueflow.model.CambioEstado;
import queueflow.model.EstadoTurno;
import queueflow.model.FilaHistorial;
import queueflow.model.Servicio;

/** Historial y reportes: filtros, tabla de turnos y cambios de estado del turno seleccionado. */
public class HistorialPanel extends JPanel {

    private static final String TODOS = "Todos";
    private final JComboBox<String> cmbServicio = new JComboBox<>();
    private final JComboBox<Object> cmbEstado = new JComboBox<>();
    private final JTextField txtDesde = new JTextField(9);
    private final JTextField txtHasta = new JTextField(9);
    private final JButton btnConsultar = Estilo.boton("Consultar", Estilo.AZUL);
    private final JLabel lblResumen = Estilo.etiqueta(" ");
    private final DefaultTableModel modelo = Estilo.modelo("Código", "Servicio", "Tipo", "Estado", "Registro",
            "Inicio", "Fin / Cancelación", "Ventanilla", "Espera", "Atención");
    private final JTable tabla = Estilo.tabla(modelo);
    private final DefaultTableModel modeloCambios = Estilo.modelo("De", "A", "Fecha y hora", "Usuario");
    private List<FilaHistorial> filas = new ArrayList<>();
    private List<Servicio> servicios = new ArrayList<>();

    public HistorialPanel() {
        super(new BorderLayout(0, 10));
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        cmbEstado.addItem(TODOS);
        for (EstadoTurno e : EstadoTurno.values()) cmbEstado.addItem(e);
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        filtros.setOpaque(false);
        filtros.add(Estilo.etiqueta("Servicio:"));
        filtros.add(cmbServicio);
        filtros.add(Estilo.etiqueta("Estado:"));
        filtros.add(cmbEstado);
        filtros.add(Estilo.etiqueta("Desde (aaaa-mm-dd):"));
        filtros.add(txtDesde);
        filtros.add(Estilo.etiqueta("Hasta:"));
        filtros.add(txtHasta);
        filtros.add(btnConsultar);

        JPanel norte = new JPanel(new BorderLayout());
        norte.setOpaque(false);
        norte.add(Estilo.titulo("Historial y reportes"), BorderLayout.NORTH);
        norte.add(filtros, BorderLayout.CENTER);
        norte.add(lblResumen, BorderLayout.SOUTH);

        JPanel inferior = new JPanel(new BorderLayout(0, 4));
        inferior.setOpaque(false);
        inferior.add(Estilo.etiqueta("Cambios de estado del turno seleccionado:"), BorderLayout.NORTH);
        inferior.add(new JScrollPane(Estilo.tabla(modeloCambios)), BorderLayout.CENTER);

        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tabla), inferior);
        division.setResizeWeight(0.7);
        add(norte, BorderLayout.NORTH);
        add(division, BorderLayout.CENTER);
    }

    public void setServicios(List<Servicio> lista) {
        servicios = new ArrayList<>(lista);
        cmbServicio.removeAllItems();
        cmbServicio.addItem(TODOS);
        for (Servicio s : servicios) cmbServicio.addItem(s.getNombre());
    }

    /** null = todos los servicios. */
    public Integer getIdServicioFiltro() {
        int i = cmbServicio.getSelectedIndex();
        return (i <= 0 || i > servicios.size()) ? null : servicios.get(i - 1).getId();
    }
    public EstadoTurno getEstadoFiltro() {
        Object o = cmbEstado.getSelectedItem();
        return (o instanceof EstadoTurno e) ? e : null;
    }
    public String getDesdeTexto() { return txtDesde.getText().trim(); }
    public String getHastaTexto() { return txtHasta.getText().trim(); }

    public void setFilas(List<FilaHistorial> datos) {
        filas = new ArrayList<>(datos);
        modelo.setRowCount(0);
        modeloCambios.setRowCount(0);
        for (FilaHistorial f : filas) {
            modelo.addRow(new Object[]{f.codigo(), f.servicio(), f.tipo(), f.estado(), Formato.fecha(f.fechaRegistro()),
                    Formato.fecha(f.fechaInicio()),
                    Formato.fecha(f.fechaFin() != null ? f.fechaFin() : f.fechaCancelacion()),
                    f.ventanilla() == null ? "—" : f.ventanilla(), Formato.segundos(f.esperaSeg()),
                    Formato.segundos(f.atencionSeg())});
        }
        lblResumen.setText(filas.size() + " turno(s) encontrado(s). Espera/atención en mm:ss.");
    }

    public void setCambios(List<CambioEstado> cambios) {
        modeloCambios.setRowCount(0);
        for (CambioEstado c : cambios) {
            modeloCambios.addRow(new Object[]{c.estadoAnterior() == null ? "(registro inicial)" : c.estadoAnterior(),
                    c.estadoNuevo(), Formato.fecha(c.fecha()), c.usuario() == null ? "—" : c.usuario()});
        }
    }

    public FilaHistorial getFilaSeleccionada() {
        int f = tabla.getSelectedRow();
        return (f >= 0 && f < filas.size()) ? filas.get(f) : null;
    }
    public void alConsultar(ActionListener l) { btnConsultar.addActionListener(l); }
    public void alSeleccionarFila(Consumer<FilaHistorial> c) {
        tabla.getSelectionModel().addListSelectionListener(e -> {
            FilaHistorial f = getFilaSeleccionada();
            if (!e.getValueIsAdjusting() && f != null) c.accept(f);
        });
    }
}
