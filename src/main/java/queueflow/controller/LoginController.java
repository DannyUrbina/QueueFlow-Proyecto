package queueflow.controller;

import java.util.function.Consumer;
import queueflow.exception.QueueFlowException;
import queueflow.model.Usuario;
import queueflow.service.AutenticacionService;
import queueflow.view.LoginView;

/** Controlador del inicio de sesión: lee los campos, llama al servicio y avisa si el ingreso fue exitoso. */
public class LoginController {

    public LoginController(LoginView vista, AutenticacionService autenticacion, Consumer<Usuario> alIngresar) {
        vista.alIngresar(e -> {
            try {
                Usuario usuario = autenticacion.iniciarSesion(vista.getUsuario(), vista.getClave());
                alIngresar.accept(usuario);   // abre la ventana principal antes de cerrar el login
                vista.dispose();
            } catch (QueueFlowException ex) {
                vista.mostrarMensaje(ex.getMessage());
                vista.limpiarClave();
            } catch (RuntimeException ex) {
                ex.printStackTrace();
                vista.mostrarMensaje("Error inesperado: " + ex);
            }
        });
    }
}
