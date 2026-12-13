package chat.common;

/** Shared line-based protocol constants and validation helpers. */
public final class Protocol {
    public static final int DEFAULT_PORT = 5000;
    public static final int MAX_MESSAGE_LENGTH = 1000;
    private Protocol() { }

    public static boolean validUsername(String username) {
        return username != null && username.matches("[A-Za-z0-9_]{3,20}");
    }
}
