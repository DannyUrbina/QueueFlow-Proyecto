package queueflow.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

/** Identidad visual de QueueFlow (azul marino, azul tecnológico, blanco y colores semánticos). */
public final class Estilo {

    public static final Color AZUL_MARINO = new Color(0x0B2545);
    public static final Color AZUL = new Color(0x1F6FEB);
    public static final Color FONDO = new Color(0xF4F7FB);
    public static final Color VERDE = new Color(0x1B873F);
    public static final Color ROJO = new Color(0xC62828);
    public static final Color AMBAR = new Color(0xB7791F);
    public static final Color GRIS = new Color(0x4A5568);
    public static final Color BORDE = new Color(0xD0D7E2);

    public static final Font FUENTE = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font NEGRITA = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font TITULO = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font GRANDE = new Font("Segoe UI", Font.BOLD, 40);

    private Estilo() { }

    public static JButton boton(String texto, Color fondo) {
        JButton b = new JButton(texto);
        b.setBackground(fondo);
        b.setForeground(Color.WHITE);
        b.setFont(NEGRITA);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        return b;
    }

    public static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(TITULO);
        l.setForeground(AZUL_MARINO);
        return l;
    }

    public static JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(FUENTE);
        l.setForeground(GRIS);
        return l;
    }

    public static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };
    }

    public static JTable tabla(DefaultTableModel modelo) {
        JTable t = new JTable(modelo);
        t.setRowHeight(26);
        t.setFont(FUENTE);
        t.setGridColor(BORDE);
        t.setFillsViewportHeight(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setFont(NEGRITA);
        t.getTableHeader().setBackground(AZUL_MARINO);
        t.getTableHeader().setForeground(Color.WHITE);
        t.getTableHeader().setReorderingAllowed(false);
        return t;
    }

    /** Tarjeta con un número grande (indicador). */
    public static javax.swing.JPanel tarjeta(String titulo, JLabel valor, Color color) {
        javax.swing.JPanel p = new javax.swing.JPanel(new java.awt.BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 6, 0, 0, color),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        JLabel t = etiqueta(titulo);
        valor.setFont(GRANDE);
        valor.setForeground(color);
        valor.setHorizontalAlignment(SwingConstants.LEFT);
        p.add(t, java.awt.BorderLayout.NORTH);
        p.add(valor, java.awt.BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(220, 110));
        return p;
    }
}
