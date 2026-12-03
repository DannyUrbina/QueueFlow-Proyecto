package queueflow.tools;

import queueflow.util.PasswordHasher;

/**
 * Herramienta de apoyo: genera sentencias INSERT para la tabla Usuario con hash PBKDF2 y sal aleatoria.
 * Uso:  java queueflow.tools.GeneradorCuentas <usuario> "<nombre completo>" <ADMINISTRADOR|OPERADOR> <clave>
 * Sin argumentos genera las cuentas ficticias de demostración.
 */
public class GeneradorCuentas {

    public static void main(String[] args) {
        if (args.length == 4) {
            System.out.println(insertar(args[0], args[1], args[2], args[3]));
            return;
        }
        System.out.println("-- Cuentas ficticias de demostración (clave indicada en el comentario)");
        System.out.println("-- admin / Admin#2026");
        System.out.println(insertar("admin", "Administrador Demo", "ADMINISTRADOR", "Admin#2026"));
        System.out.println("-- operador1 / Oper#2026");
        System.out.println(insertar("operador1", "Operador Demo Uno", "OPERADOR", "Oper#2026"));
    }

    static String insertar(String usuario, String nombre, String rol, String clave) {
        byte[] sal = PasswordHasher.nuevaSal();
        int it = PasswordHasher.ITERACIONES_POR_DEFECTO;
        byte[] hash = PasswordHasher.calcular(clave.toCharArray(), sal, it);
        return "INSERT INTO dbo.Usuario (NombreUsuario, NombreCompleto, Rol, Iteraciones, Salt, HashClave, Activo)\n"
                + "VALUES (N'" + usuario + "', N'" + nombre + "', '" + rol + "', " + it + ", "
                + PasswordHasher.aHex(sal) + ", " + PasswordHasher.aHex(hash) + ", 1);";
    }
}
