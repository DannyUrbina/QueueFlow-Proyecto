package queueflow.controller;

import java.time.LocalDateTime;
import java.util.List;
import queueflow.model.EstadisticaServicio;
import queueflow.model.Usuario;
import queueflow.service.ReporteService;
import queueflow.view.Formato;
import queueflow.view.InicioPanel;

public class InicioController extends ControladorBase {

    private final InicioPanel vista;
    private final ReporteService reportes;
    private final Usuario usuario;

    public InicioController(InicioPanel vista, ReporteService reportes, Usuario usuario) {
        this.vista = vista;
        this.reportes = reportes;
        this.usuario = usuario;
        vista.alActualizar(e -> refrescar());
    }

    @Override
    public void refrescar() {
        ejecutar(vista, () -> {
            List<EstadisticaServicio> datos = reportes.estadisticas(usuario);
            int espera = 0, atencion = 0, fin = 0, canc = 0;
            for (EstadisticaServicio d : datos) {
                espera += d.enEspera();
                atencion += d.enAtencion();
                fin += d.finalizados();
                canc += d.cancelados();
            }
            vista.setContadores(espera, atencion, fin, canc);
            vista.setResumen(datos);
            vista.setActualizado("Actualizado: " + Formato.hora(LocalDateTime.now()));
        });
    }
}
