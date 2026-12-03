package queueflow.model;

import queueflow.exception.AutorizacionException;

/** Usuario autenticado. No contiene contraseña ni hash: solo identidad y rol. */
public class Usuario {
    private final int id;
    private final String nombreUsuario;
    private final String nombreCompleto;
    private final Rol rol;

    public Usuario(int id, String nombreUsuario, String nombreCompleto, Rol rol) {
        this.id = id;
        this.nombreUsuario = nombreUsuario;
        this.nombreCompleto = nombreCompleto;
        this.rol = rol;
    }

    public int getId() { return id; }
    public String getNombreUsuario() { return nombreUsuario; }
    public String getNombreCompleto() { return nombreCompleto; }
    public Rol getRol() { return rol; }

    public boolean puede(Permiso permiso) { return rol.tiene(permiso); }

    /** Verificación de autorización que usan los servicios ANTES de ejecutar una operación restringida. */
    public void requerir(Permiso permiso) throws AutorizacionException {
        if (!puede(permiso)) {
            throw new AutorizacionException("Su rol (" + rol + ") no tiene permiso para "
                    + permiso.getDescripcion() + ".");
        }
    }
}
