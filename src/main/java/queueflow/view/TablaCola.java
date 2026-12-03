package queueflow.view;

import java.awt.Color;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import queueflow.model.TurnoEnCola;

/** Tabla reutilizable que muestra una cola de turnos ya ordenada por el motor de priorización. */
public class TablaCola extends JScrollPane {

    private final DefaultTableModel modelo =
            Estilo.modelo("Pos.", "Código", "Tipo", "Prioridad efectiva", "Registro", "Espera (mm:ss)");
    private final JTable tabla = Estilo.tabla(modelo);
    private List<TurnoEnCola> datos = new ArrayList<>();

    public TablaCola() {
        setViewportView(tabla);
        tabla.getColumnModel().getColumn(0).setMaxWidth(50);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(220);
        // La prioridad se comunica con TEXTO y además con color (no solo color).
        tabla.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco,
                                                           int fila, int col) {
                Component c = super.getTableCellRendererComponent(t, v, sel, foco, fila, col);
                String s = String.valueOf(v);
                if (!sel) {
                    c.setForeground(s.contains("promovido") ? Estilo.AMBAR
                            : s.contains("preferencial") ? Estilo.AZUL : Color.DARK_GRAY);
                }
                return c;
            }
        });
    }

    public void setDatos(List<TurnoEnCola> nuevos) {
        TurnoEnCola previo = getSeleccionado();
        datos = new ArrayList<>(nuevos);
        modelo.setRowCount(0);
        for (TurnoEnCola t : datos) {
            modelo.addRow(new Object[]{t.posicion(), t.turno().getCodigo(), t.turno().getTipo(),
                    t.descripcionPrioridad(), Formato.fecha(t.turno().getFechaRegistro()),
                    Formato.duracion(t.espera())});
        }
        if (previo != null) {   // conserva la selección tras refrescar
            for (int i = 0; i < datos.size(); i++) {
                if (datos.get(i).turno().getId() == previo.turno().getId()) {
                    tabla.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
    }

    public TurnoEnCola getSeleccionado() {
        int fila = tabla.getSelectedRow();
        return (fila >= 0 && fila < datos.size()) ? datos.get(fila) : null;
    }

    public void alSeleccionar(Consumer<TurnoEnCola> accion) {
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                TurnoEnCola s = getSeleccionado();
                if (s != null) accion.accept(s);
            }
        });
    }
}
