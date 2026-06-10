package common;

/**
 * Simple line-based protocol between client and server.
 */
public final class Protocol {
    public static final String REGISTER = "REGISTER";
    public static final String LOGIN = "LOGIN";
    public static final String LOGOUT = "LOGOUT";
    public static final String MSG = "MSG";
    public static final String CLEAR = "CLEAR";
    public static final String CLEAR_HISTORY = "CLEAR_HISTORY";
    public static final String HISTORY = "HISTORY";
    public static final String CLEARED = "CLEARED";
    public static final String OK = "OK";
    public static final String FAIL = "FAIL";
    public static final String END_HISTORY = "END_HISTORY";

    private Protocol() {}
}
