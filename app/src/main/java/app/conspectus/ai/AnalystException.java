package app.conspectus.ai;

/** Why the AI gave no usable answer. The message never holds the key or the reel. */
public final class AnalystException extends Exception {
    public enum Reason { KEY_REFUSED, LIMIT_REACHED, UNAVAILABLE }
    public final Reason reason;
    AnalystException(Reason reason, String detail) { super(reason + ": " + detail); this.reason = reason; }
}
