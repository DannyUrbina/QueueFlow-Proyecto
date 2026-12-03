package queueflow.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;
import queueflow.model.EstadisticaServicio;

/** Módulo Inicio: indicadores globales y resumen por servicio (datos reales de SQL Server). */
public class InicioPanel extends JPanel {

    private final JLabel lblEspera = new JLabel("0");
    private final JLabel lblAtencion = new JLabel("0");
    private final JLabel lblFinalizados = new JLabel("0");
    private final JLabel lblCancelados = new JLabel("0");
    private final JLabel lblActualizado = Estilo.etiqueta(" ");
    private final JButton btnActualizar = Estilo.boton("Actualizar", Estilo.AZUL);
    private final DefaultTableModel modelo = Estilo.modelo("Servicio", "Estado", "En espera", "En atención",
            "Finalizados", "Cancelados", "Espera prom. pendientes", "Espera prom. atendidos",
            "Espera prom. cancelados", "Atención prom.");

    public InicioPanel() {
        super(new BorderLayout(0, 14));
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel tarjetas = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        tarjetas.setOpaque(false);
        tarjetas.add(Estilo.tarjeta("Turnos en espera", lblEspera, Estilo.AMBAR));
        tarjetas.add(Estilo.tarjeta("En atención", lblAtencion, Estilo.AZUL));
        tarjetas.add(Estilo.tarjeta("Finalizados", lblFinalizados, Estilo.VERDE));
        tarjetas.add(Estilo.tarjeta("Cancelados", lblCancelados, Estilo.ROJO));

        JPanel norte = new JPanel(new BorderLayout());
        norte.setOpaque(false);
        norte.add(Estilo.titulo("Resumen del centro de atención"), BorderLayout.NORTH);
        norte.add(tarjetas, BorderLayout.CENTER);
        norte.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        ((BorderLayout) norte.getLayout()).setVgap(10);

        JPanel pie = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        pie.setOpaque(false);
        pie.add(btnActualizar);
        pie.add(lblActualizado);

        add(norte, BorderLayout.NORTH);
        add(new JScrollPane(Estilo.tabla(modelo)), BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);
    }

    public void setContadores(int espera, int atencion, int finalizados, int cancelados) {
        lblEspera.setText(String.valueOf(espera));
        lblAtencion.setText(String.valueOf(atencion));
        lblFinalizados.setText(String.valueOf(finalizados));
        lblCancelados.setText(String.valueOf(cancelados));
    }

    public void setResumen(List<EstadisticaServicio> filas) {
        modelo.setRowCount(0);
        for (EstadisticaServicio e : filas) {
            modelo.addRow(new Object[]{e.servicio(), e.activo() ? "Activo" : "Inactivo", e.enEspera(),
                    e.enAtencion(), e.finalizados(), e.cancelados(),
                    Formato.segundos(e.promEsperaPendientesSeg()), Formato.segundos(e.promEsperaAtendidosSeg()),
                    Formato.segundos(e.promEsperaCanceladosSeg()), Formato.segundos(e.promAtencionSeg())});
        }
    }

    public void setActualizado(String texto) { lblActualizado.setText(texto); }
    public void alActualizar(ActionListener l) { btnActualizar.addActionListener(l); }
}
