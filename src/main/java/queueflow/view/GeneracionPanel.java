package queueflow.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import queueflow.model.Servicio;
import queueflow.model.TipoTurno;
import queueflow.model.TurnoEnCola;

/** Módulo de generación de turnos: servicio + tipo -> turno nuevo, con la cola actual del servicio. */
public class GeneracionPanel extends JPanel {

    private final JComboBox<Servicio> cmbServicio = new JComboBox<>();
    private final JRadioButton rbNormal = new JRadioButton("Normal", true);
    private final JRadioButton rbPreferencial = new JRadioButton("Preferencial");
    private final JButton btnGenerar = Estilo.boton("Generar turno", Estilo.VERDE);
    private final JLabel lblCodigo = new JLabel("—");
    private final JLabel lblDetalle = Estilo.etiqueta("Aún no se ha generado ningún turno en esta sesión.");
    private final TablaCola cola = new TablaCola();

    public GeneracionPanel() {
        super(new BorderLayout(0, 14));
        setBackground(Estilo.FONDO);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel formulario = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        formulario.setOpaque(false);
        cmbServicio.setFont(Estilo.FUENTE);
        rbNormal.setFont(Estilo.FUENTE);
        rbPreferencial.setFont(Estilo.FUENTE);
        rbNormal.setOpaque(false);
        rbPreferencial.setOpaque(false);
        ButtonGroup grupo = new ButtonGroup();
        grupo.add(rbNormal);
        grupo.add(rbPreferencial);
        formulario.add(Estilo.etiqueta("Servicio:"));
        formulario.add(cmbServicio);
        formulario.add(Estilo.etiqueta("Tipo:"));
        formulario.add(rbNormal);
        formulario.add(rbPreferencial);
        formulario.add(btnGenerar);

        JPanel resultado = new JPanel(new BorderLayout());
        resultado.setBackground(java.awt.Color.WHITE);
        resultado.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Estilo.BORDE), BorderFactory.createEmptyBorder(10, 16, 10, 16)));
        JLabel t = Estilo.etiqueta("Último turno generado");
        lblCodigo.setFont(Estilo.GRANDE);
        lblCodigo.setForeground(Estilo.AZUL_MARINO);
        resultado.add(t, BorderLayout.NORTH);
        resultado.add(lblCodigo, BorderLayout.CENTER);
        resultado.add(lblDetalle, BorderLayout.SOUTH);

        JPanel norte = new JPanel(new BorderLayout(0, 10));
        norte.setOpaque(false);
        norte.add(Estilo.titulo("Generación de turnos"), BorderLayout.NORTH);
        JPanel centro = new JPanel(new BorderLayout(0, 8));
        centro.setOpaque(false);
        centro.add(formulario, BorderLayout.NORTH);
        centro.add(resultado, BorderLayout.CENTER);
        norte.add(centro, BorderLayout.CENTER);

        JPanel sur = new JPanel(new BorderLayout(0, 6));
        sur.setOpaque(false);
        sur.add(Estilo.titulo("Cola del servicio seleccionado (orden de atención)"), BorderLayout.NORTH);
        sur.add(cola, BorderLayout.CENTER);

        add(norte, BorderLayout.NORTH);
        add(sur, BorderLayout.CENTER);
    }

    public void setServicios(List<Servicio> servicios) {
        cmbServicio.removeAllItems();
        for (Servicio s : servicios) cmbServicio.addItem(s);
    }

    public void seleccionarServicio(int idServicio) {
        for (int i = 0; i < cmbServicio.getItemCount(); i++) {
            if (cmbServicio.getItemAt(i).getId() == idServicio) { cmbServicio.setSelectedIndex(i); return; }
        }
    }

    public Servicio getServicioSeleccionado() { return (Servicio) cmbServicio.getSelectedItem(); }
    public TipoTurno getTipoSeleccionado() {
        return rbPreferencial.isSelected() ? TipoTurno.PREFERENCIAL : TipoTurno.NORMAL;
    }
    public void setUltimoTurno(String codigo, String detalle) { lblCodigo.setText(codigo); lblDetalle.setText(detalle); }
    public void setCola(List<TurnoEnCola> datos) { cola.setDatos(datos); }
    public void alGenerar(ActionListener l) { btnGenerar.addActionListener(l); }
    public void alCambiarServicio(ActionListener l) { cmbServicio.addActionListener(l); }
}
