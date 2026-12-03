package com.discoteca.gestion.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * Utilidades para guardar y verificar claves con PBKDF2-HMAC-SHA256.
 * El formato almacenado es: pbkdf2$iteraciones$saltBase64$hashBase64.
 */
public final class ClaveUtil {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 120_000;
    private static final int LONGITUD_CLAVE_BITS = 256;
    private static final int LONGITUD_SALT_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private ClaveUtil() {
    }

    /** Genera el hash con un salt aleatorio nuevo. */
    public static String hashear(String clavePlana) {
        byte[] salt = new byte[LONGITUD_SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] hash = derivar(clavePlana, salt, ITERACIONES);
        return "pbkdf2$" + ITERACIONES + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    /** Compara la clave escrita por el usuario con el hash almacenado. */
    public static boolean verificar(String clavePlana, String almacenado) {
        if (clavePlana == null || almacenado == null || !almacenado.startsWith("pbkdf2$")) {
            return false;
        }
        String[] partes = almacenado.split("\\$");
        if (partes.length != 4) {
            return false;
        }
        try {
            int iteraciones = Integer.parseInt(partes[1]);
            byte[] salt = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            byte[] calculado = derivar(clavePlana, salt, iteraciones);
            return MessageDigest.isEqual(esperado, calculado);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] derivar(String clavePlana, byte[] salt, int iteraciones) {
        PBEKeySpec spec = new PBEKeySpec(clavePlana.toCharArray(), salt, iteraciones, LONGITUD_CLAVE_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("No fue posible derivar la clave", ex);
        } finally {
            spec.clearPassword();
        }
    }
}
