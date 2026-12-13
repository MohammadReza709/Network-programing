package studentmanagement.protocol;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * One request per TCP line. Text values are Base64-encoded UTF-8 to safely
 * support spaces, Unicode and the '|' field separator.
 */
public final class Protocol {
    private Protocol() { }

    public static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    public static String decode(String value) {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    public static String ok(String... fields) {
        StringBuilder b = new StringBuilder("OK");
        for (String field : fields) b.append('|').append(encode(field == null ? "" : field));
        return b.toString();
    }

    public static String error(String code, String message) {
        return "ERR|" + code + "|" + encode(message);
    }

    public static String[] split(String line) {
        return line.split("\\|", -1);
    }
}
