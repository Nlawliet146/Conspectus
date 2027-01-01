package app.conspectus.instagram;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Reads the clues from Instagram's small public summary of a reel, a few KB instead of a whole page.
 * The address is undocumented, so the reel's page is the fallback when the answer makes no sense.
 */
public final class ReelSummary implements ReelSource {
    private static final String ADDRESS = "https://www.instagram.com/api/v1/oembed/?url=";
    private static final int MAX_BYTES = 200000;
    private final ReelSource fallback;

    public ReelSummary(ReelSource fallback) { this.fallback = fallback; }

    @Override public ReelClues cluesFor(String reelUrl) throws IOException {
        // Copied "share" links carry a token, not the reel's code. Only the page knows where they lead.
        if (ReelLink.isShareToken(reelUrl)) return fallback.cluesFor(reelUrl);
        // A refusal (too many requests, sign-in needed) is thrown here and not worked around.
        try (InputStream in = Http.open(ADDRESS + URLEncoder.encode(reelUrl, "UTF-8"))) {
            return in == null ? ReelClues.NONE : cluesIn(read(in));
        } catch (JSONException changed) {
            return fallback.cluesFor(reelUrl);
        }
    }

    static ReelClues cluesIn(String json) throws JSONException {
        JSONObject o = new JSONObject(json);
        if (!o.has("title")) throw new JSONException("no title");
        return new ReelClues(text(o, "title"), text(o, "thumbnail_url"));
    }

    // Android turns a JSON null into the word "null".
    private static String text(JSONObject o, String key) { return o.isNull(key) ? "" : o.optString(key).trim(); }

    private static String read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        for (int n; (n = in.read(b)) > 0 && out.size() < MAX_BYTES; ) out.write(b, 0, n);
        return out.toString("UTF-8");
    }
}
