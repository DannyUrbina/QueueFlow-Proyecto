package queueflow.controller;

import java.awt.Component;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import queueflow.config.Configuracion;
import queueflow.dao.AtencionDAO;
import queueflow.dao.ConexionBD;
import queueflow.dao.HistorialDAO;
import queueflow.dao.ReporteDAO;
import queueflow.dao.ServicioDAO;
import queueflow.dao.TurnoDAO;
import queueflow.dao.UsuarioDAO;
import queueflow.dao.VentanillaDAO;
import queueflow.exception.QueueFlowException;
import queueflow.model.MotorPriorizacion;
import queueflow.model.Permiso;
import queueflow.model.Usuario;
import queueflow.service.AutenticacionService;
import queueflow.service.CatalogoService;
import queueflow.service.ReporteService;
import queueflow.service.TurnoService;
import queueflow.view.AtencionPanel;
import queueflow.view.ConfiguracionPanel;
import queueflow.view.GeneracionPanel;
import queueflow.view.HistorialPanel;
import queueflow.view.InicioPanel;
import queueflow.view.LoginView;
import queueflow.view.Mensajes;
import queueflow.view.VentanaPrincipal;

/**
 * Controlador de arranque: ensambla DAO -> servicios -> controladores -> vistas y gestiona la sesión.
 * Es el único lugar donde se "conectan" las capas (composición manual, sin frameworks).
 */
public class AplicacionController {

    private AutenticacionService autenticacion;
    private TurnoService turnos;
    private CatalogoService catalogo;
    private ReporteService reportes;

    public void iniciar() {
        try {
            Configuracion cfg = Configuracion.cargar();
            ConexionBD bd = new ConexionBD(cfg);
            ServicioDAO servicioDAO = new ServicioDAO();
            VentanillaDAO ventanillaDAO = new VentanillaDAO();
            autenticacion = new AutenticacionService(bd, new UsuarioDAO());
            catalogo = new CatalogoService(bd, servicioDAO, ventanillaDAO);
            reportes = new ReporteService(bd, new ReporteDAO());
            turnos = new TurnoService(bd, servicioDAO, ventanillaDAO, new TurnoDAO(), new AtencionDAO(),
                    new HistorialDAO(), new MotorPriorizacion(cfg.getUmbralPromocion()), LocalDateTime::now);
        } catch (QueueFlowException e) {
            Mensajes.error(null, e.getMessage());
            System.exit(1);
            return;
        }
        mostrarLogin();
    }

    private void mostrarLogin() {
        LoginView login = new LoginView();
        new LoginController(login, autenticacion, this::abrirPrincipal);
        login.setVisible(true);
    }

    private void abrirPrincipal(Usuario u) {
        VentanaPrincipal ventana = new VentanaPrincipal();
        ventana.setUsuarioActual(u.getNombreCompleto() + "  ·  " + u.getRol());
        Map<Component, Refrescable> refrescables = new HashMap<>();

        InicioPanel inicio = new InicioPanel();
        GeneracionPanel generacion = new GeneracionPanel();
        AtencionPanel atencion = new AtencionPanel();
        ventana.agregarPestana("Inicio", inicio);
        ventana.agregarPestana("Generar turno", generacion);
        ventana.agregarPestana("Atención", atencion);
        Refrescable ctrlInicio = new InicioController(inicio, reportes, u);
        AtencionController ctrlAtencion = new AtencionController(atencion, turnos, catalogo, u);
        refrescables.put(inicio, ctrlInicio);
        refrescables.put(generacion, new GeneracionController(generacion, turnos, catalogo, u));
        refrescables.put(atencion, ctrlAtencion);

        // Ocultar pestañas es solo comodidad visual: la autorización real la aplican los servicios.
        if (u.puede(Permiso.CONFIGURAR_CENTRO)) {
            ConfiguracionPanel conf = new ConfiguracionPanel();
            ventana.agregarPestana("Servicios y ventanillas", conf);
            refrescables.put(conf, new ConfiguracionController(conf, catalogo, u));
        }
        if (u.puede(Permiso.VER_HISTORIAL)) {
            HistorialPanel hist = new HistorialPanel();
            ventana.agregarPestana("Historial y reportes", hist);
            refrescables.put(hist, new HistorialController(hist, reportes, catalogo, u));
        }

        ventana.alCambiarPestana(e -> {
            Refrescable r = refrescables.get(ventana.getPestanaSeleccionada());
            if (r != null) r.refrescar();
        });
        ventana.alCerrarSesion(e -> {
            ctrlAtencion.detener();
            mostrarLogin();       // primero el login, para que siempre haya una ventana abierta
            ventana.dispose();
        });
        ventana.setVisible(true);
        ctrlInicio.refrescar();
    }
}
