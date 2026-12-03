package queueflow.model;

import java.util.regex.Pattern;
import queueflow.exception.ReglaNegocioException;

/** Validaciones de entrada reutilizables (texto introducido por el usuario). */
public final class Validaciones {

    private static final Pattern NOMBRE = Pattern.compile("^[\\p{L}\\p{N} .\\-]{1,60}$");

    private Validaciones() { }

    /** Devuelve el nombre sin espacios sobrantes o lanza una excepción si no es válido. */
    public static String nombre(String valor, String campo) throws ReglaNegocioException {
        if (valor == null || valor.trim().isEmpty()) {
            throw new ReglaNegocioException("El campo '" + campo + "' es obligatorio.");
        }
        String limpio = valor.trim().replaceAll("\\s+", " ");
        if (!NOMBRE.matcher(limpio).matches()) {
            throw new ReglaNegocioException("El campo '" + campo
                    + "' solo admite letras, números, espacios, punto y guion (máximo 60 caracteres).");
        }
        return limpio;
    }
}
