package queueflow.controller;

import queueflow.model.Servicio;
import queueflow.model.Turno;
import queueflow.model.Usuario;
import queueflow.exception.ReglaNegocioException;
import queueflow.service.CatalogoService;
import queueflow.service.TurnoService;
import queueflow.view.Formato;
import queueflow.view.GeneracionPanel;

public class GeneracionController extends ControladorBase {

    private final GeneracionPanel vista;
    private final TurnoService turnos;
    private final CatalogoService catalogo;
    private final Usuario usuario;
    private boolean cargando = false;

    public GeneracionController(GeneracionPanel vista, TurnoService turnos, CatalogoService catalogo, Usuario usuario) {
        this.vista = vista;
        this.turnos = turnos;
        this.catalogo = catalogo;
        this.usuario = usuario;
        vista.alGenerar(e -> generar());
        vista.alCambiarServicio(e -> { if (!cargando) refrescarCola(); });
    }

    @Override
    public void refrescar() {
        ejecutar(vista, () -> {
            Servicio previo = vista.getServicioSeleccionado();
            cargando = true;
            try {
                vista.setServicios(catalogo.listarServicios(usuario, true));
                if (previo != null) vista.seleccionarServicio(previo.getId());
            } finally {
                cargando = false;
            }
            refrescarCola();
        });
    }

    private void refrescarCola() {
        Servicio s = vista.getServicioSeleccionado();
        if (s == null) { vista.setCola(java.util.List.of()); return; }
        ejecutar(vista, () -> vista.setCola(turnos.consultarCola(usuario, s.getId())));
    }

    private void generar() {
        ejecutar(vista, () -> {
            Servicio s = vista.getServicioSeleccionado();
            if (s == null) throw new ReglaNegocioException("Seleccione un servicio activo.");
            Turno t = turnos.generarTurno(usuario, s.getId(), vista.getTipoSeleccionado());
            vista.setUltimoTurno(t.getCodigo(), s.getNombre() + " · " + t.getTipo() + " · registrado "
                    + Formato.fecha(t.getFechaRegistro()));
            refrescarCola();
        });
    }
}
