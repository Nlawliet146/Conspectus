package app.conspectus.ai;

/** Why the AI gave no usable answer. The message never holds the key or the reel. */
public final class AnalystException extends Exception {
    /** LIMIT_REACHED lasts for the day. BUSY passes within a minute or so. */
    public enum Reason { KEY_REFUSED, LIMIT_REACHED, BUSY, UNAVAILABLE }
    public final Reason reason;
    public AnalystException(Reason reason, String detail) { super(reason + ": " + detail); this.reason = reason; }
}
