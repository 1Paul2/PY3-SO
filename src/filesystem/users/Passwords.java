package filesystem.users;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Passwords {
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final int ITERACIONES = 600_000;

    private Passwords() {
    }

    static String generarSal() {
        byte[] sal = new byte[16];
        ALEATORIO.nextBytes(sal);
        return Base64.getEncoder().encodeToString(sal);
    }

    static String calcularHash(char[] contrasena, String sal) throws GeneralSecurityException {
        PBEKeySpec especificacion = new PBEKeySpec(contrasena, Base64.getDecoder().decode(sal), ITERACIONES, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacion).getEncoded();
            return Base64.getEncoder().encodeToString(hash);
        } finally {
            especificacion.clearPassword();
        }
    }
}
