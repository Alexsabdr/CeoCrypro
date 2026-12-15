
package util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

public final class HashUtil {

    private HashUtil() {
        throw new UnsupportedOperationException(
                "Utility class"
        );
    }

    public static String sha256(String text) {
        Objects.requireNonNull(text, "text не может быть null");

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] bytes = digest.digest(
                    text.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(bytes);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "SHA-256 не поддерживается", e
            );
        }
    }
}
