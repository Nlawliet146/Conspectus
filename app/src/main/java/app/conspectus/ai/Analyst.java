package app.conspectus.ai;

/** An online AI that the user connected with their own key. One class per provider. */
public interface Analyst {
    /** Blocks. */
    Analysis analyse(Evidence evidence) throws AnalystException;
    /** Blocks. One or two sentences about the reel, never empty. */
    String summarise(Evidence evidence) throws AnalystException;
    /** Blocks. Returns normally when the key works. Does not use up the user's free requests. */
    void checkKey() throws AnalystException;
}
