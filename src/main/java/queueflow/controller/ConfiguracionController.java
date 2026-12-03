package queueflow.controller;

import java.util.List;
import queueflow.exception.ReglaNegocioException;
import queueflow.model.Servicio;
import queueflow.model.Usuario;
import queueflow.model.Ventanilla;
import queueflow.service.CatalogoService;
import queueflow.view.ConfiguracionPanel;
import queueflow.view.ServiciosPanel;
import queueflow.view.VentanillasPanel;

/** Controlador de "Servicios y ventanillas". Los permisos los comprueba CatalogoService, no la vista. */
public class ConfiguracionController extends ControladorBase {

    private final ConfiguracionPanel vista;
    private final CatalogoService catalogo;
    private final Usuario usuario;

    public ConfiguracionController(ConfiguracionPanel vista, CatalogoService catalogo, Usuario usuario) {
        this.vista = vista;
        this.catalogo = catalogo;
        this.usuario = usuario;
        ServiciosPanel sp = vista.getServicios();
        VentanillasPanel vp = vista.getVentanillas();

        sp.alRegistrar(e -> ejecutar(vista, () -> {
            catalogo.registrarServicio(usuario, sp.getNombre());
            sp.limpiar();
            cargar();
        }));
        sp.alRenombrar(e -> ejecutar(vista, () -> {
            catalogo.renombrarServicio(usuario, servicioElegido().getId(), sp.getNombre());
            cargar();
        }));
        sp.alCambiarEstado(e -> ejecutar(vista, () -> {
            Servicio s = servicioElegido();
            catalogo.cambiarEstadoServicio(usuario, s.getId(), !s.isActivo());
            cargar();
        }));

        vp.alRegistrar(e -> ejecutar(vista, () -> {
            Servicio s = vp.getServicioElegido();
            if (s == null) throw new ReglaNegocioException("Seleccione el servicio de la ventanilla.");
            catalogo.registrarVentanilla(usuario, s.getId(), vp.getNombre());
            vp.limpiar();
            cargar();
        }));
        vp.alGuardar(e -> ejecutar(vista, () -> {
            Ventanilla v = ventanillaElegida();
            Servicio s = vp.getServicioElegido();
            if (s == null) throw new ReglaNegocioException("Seleccione el servicio de la ventanilla.");
            catalogo.modificarVentanilla(usuario, v.getId(), vp.getNombre(), s.getId());
            cargar();
        }));
        vp.alCambiarEstado(e -> ejecutar(vista, () -> {
            Ventanilla v = ventanillaElegida();
            catalogo.cambiarEstadoVentanilla(usuario, v.getId(), !v.isActiva());
            cargar();
        }));
    }

    private Servicio servicioElegido() throws ReglaNegocioException {
        Servicio s = vista.getServicios().getSeleccionado();
        if (s == null) throw new ReglaNegocioException("Seleccione un servicio de la tabla.");
        return s;
    }

    private Ventanilla ventanillaElegida() throws ReglaNegocioException {
        Ventanilla v = vista.getVentanillas().getSeleccionada();
        if (v == null) throw new ReglaNegocioException("Seleccione una ventanilla de la tabla.");
        return v;
    }

    private void cargar() throws queueflow.exception.QueueFlowException {
        List<Servicio> todos = catalogo.listarServicios(usuario, false);
        vista.getServicios().setServicios(todos);
        vista.getVentanillas().setServicios(catalogo.listarServicios(usuario, true));
        vista.getVentanillas().setVentanillas(catalogo.listarVentanillas(usuario, false), todos);
    }

    @Override
    public void refrescar() { ejecutar(vista, this::cargar); }
}
