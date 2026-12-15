package util;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordHasher {

    private static final int STRENGTH = 12;

    public static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(STRENGTH));
    }

    public static boolean check(String password, String hash) {
        if (password == null || hash == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
