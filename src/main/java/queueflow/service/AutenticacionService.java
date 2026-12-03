package queueflow.service;

import java.util.Arrays;
import java.util.Optional;
import queueflow.dao.ConexionBD;
import queueflow.dao.UsuarioDAO;
import queueflow.dao.UsuarioDAO.Credencial;
import queueflow.exception.QueueFlowException;
import queueflow.exception.ReglaNegocioException;
import queueflow.model.Usuario;
import queueflow.util.PasswordHasher;

/** Inicio de sesión: valida credenciales contra el hash PBKDF2 almacenado. */
public class AutenticacionService extends BaseService {

    private static final String MENSAJE_INVALIDO = "Usuario o contraseña incorrectos.";
    private final UsuarioDAO usuarioDAO;

    public AutenticacionService(ConexionBD bd, UsuarioDAO usuarioDAO) {
        super(bd);
        this.usuarioDAO = usuarioDAO;
    }

    public Usuario iniciarSesion(String nombreUsuario, char[] clave) throws QueueFlowException {
        try {
            if (nombreUsuario == null || nombreUsuario.isBlank() || clave == null || clave.length == 0) {
                throw new ReglaNegocioException("Ingrese su usuario y contraseña.");
            }
            Optional<Credencial> cred = conConexion(c -> usuarioDAO.buscarCredencial(c, nombreUsuario.trim()));
            // Mismo mensaje para usuario inexistente y clave errónea: no revela qué cuentas existen.
            if (cred.isEmpty()) throw new ReglaNegocioException(MENSAJE_INVALIDO);
            Credencial cr = cred.get();
            if (!PasswordHasher.verificar(clave, cr.sal(), cr.iteraciones(), cr.hash())) {
                throw new ReglaNegocioException(MENSAJE_INVALIDO);
            }
            if (!cr.activo()) {
                throw new ReglaNegocioException("La cuenta está desactivada. Contacte al administrador.");
            }
            return cr.usuario();
        } finally {
            if (clave != null) Arrays.fill(clave, '\0');   // no dejar la contraseña en memoria
        }
    }
}
