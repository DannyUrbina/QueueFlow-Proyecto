package queueflow.model;

import java.util.EnumSet;
import java.util.Set;

/** Roles del sistema y los permisos que concede cada uno. */
public enum Rol {
    ADMINISTRADOR(EnumSet.allOf(Permiso.class)),
    OPERADOR(EnumSet.of(Permiso.GENERAR_TURNOS, Permiso.ATENDER_TURNOS,
            Permiso.CANCELAR_TURNOS, Permiso.VER_OPERACION));

    private final Set<Permiso> permisos;

    Rol(Set<Permiso> permisos) { this.permisos = permisos; }

    public boolean tiene(Permiso permiso) { return permisos.contains(permiso); }
}
