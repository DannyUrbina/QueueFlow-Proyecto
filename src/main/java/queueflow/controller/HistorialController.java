package queueflow.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import queueflow.exception.QueueFlowException;
import queueflow.exception.ReglaNegocioException;
import queueflow.model.Usuario;
import queueflow.service.CatalogoService;
import queueflow.service.ReporteService;
import queueflow.view.HistorialPanel;

public class HistorialController extends ControladorBase {

    private final HistorialPanel vista;
    private final ReporteService reportes;
    private final CatalogoService catalogo;
    private final Usuario usuario;

    public HistorialController(HistorialPanel vista, ReporteService reportes, CatalogoService catalogo, Usuario usuario) {
        this.vista = vista;
        this.reportes = reportes;
        this.catalogo = catalogo;
        this.usuario = usuario;
        vista.alConsultar(e -> ejecutar(vista, this::consultar));
        vista.alSeleccionarFila(f -> ejecutar(vista, () -> vista.setCambios(reportes.cambiosDeTurno(usuario, f.idTurno()))));
    }

    @Override
    public void refrescar() {
        ejecutar(vista, () -> {
            Integer servicioPrevio = vista.getIdServicioFiltro();
            vista.setServicios(catalogo.listarServicios(usuario, false));
            consultar();
        });
    }

    private void consultar() throws QueueFlowException {
        LocalDateTime desde = null, hasta = null;
        try {
            if (!vista.getDesdeTexto().isEmpty()) desde = LocalDate.parse(vista.getDesdeTexto()).atStartOfDay();
            if (!vista.getHastaTexto().isEmpty()) hasta = LocalDate.parse(vista.getHastaTexto()).plusDays(1).atStartOfDay();
        } catch (DateTimeParseException e) {
            throw new ReglaNegocioException("Fecha inválida. Use el formato aaaa-mm-dd (ejemplo: 2026-11-30).");
        }
        vista.setFilas(reportes.historial(usuario, vista.getIdServicioFiltro(), vista.getEstadoFiltro(), desde, hasta));
    }
}
