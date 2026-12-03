package queueflow.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash seguro de contraseñas con PBKDF2WithHmacSHA256 (biblioteca estándar de Java).
 * - Sal aleatoria individual por cuenta (16 bytes).
 * - Factor de trabajo (iteraciones) guardado por cuenta, de modo que se puede aumentar en el futuro.
 * - Comparación en tiempo constante (MessageDigest.isEqual).
 */
public final class PasswordHasher {

    public static final int ITERACIONES_POR_DEFECTO = 210_000;
    public static final int BYTES_SAL = 16;
    public static final int BYTES_HASH = 32;

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private PasswordHasher() { }

    public static byte[] nuevaSal() {
        byte[] sal = new byte[BYTES_SAL];
        ALEATORIO.nextBytes(sal);
        return sal;
    }

    public static byte[] calcular(char[] clave, byte[] sal, int iteraciones) {
        PBEKeySpec spec = new PBEKeySpec(clave, sal, iteraciones, BYTES_HASH * 8);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña.", e);
        } finally {
            spec.clearPassword();
        }
    }

    public static boolean verificar(char[] clave, byte[] sal, int iteraciones, byte[] hashEsperado) {
        return MessageDigest.isEqual(calcular(clave, sal, iteraciones), hashEsperado);
    }

    public static String aHex(byte[] datos) {
        StringBuilder sb = new StringBuilder("0x");
        for (byte b : datos) sb.append(String.format("%02X", b));
        return sb.toString();
    }
}
