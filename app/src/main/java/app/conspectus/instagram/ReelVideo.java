package app.conspectus.instagram;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Gets a reel's video when Instagram's public embed offers one, which it does for only some reels. It is kept in memory, never on disk. */
public final class ReelVideo {
    private static final int MAX_PAGE = 600000, PIECE = 16384;
    private static final int MAX_VIDEO = 13000000; // Gemini takes 20 MB per request, and sending makes it a third larger
    private static final Pattern CODE = Pattern.compile("instagram\\.com/(?:reel|p|tv)/([A-Za-z0-9_-]+)");
    // The embed holds JSON inside a JavaScript string, so quotes and slashes are escaped once or more.
    private static final Pattern VIDEO = Pattern.compile("video_url\\\\*\"\\s*:\\s*\\\\*\"(https:.+?)\\\\*\"");

    /** @return null when there is no video to be had, or it is too large to send */
    public byte[] of(String reelUrl) throws IOException {
        Matcher code = CODE.matcher(reelUrl);
        if (!code.find()) return null;
        String video = linkIn(new String(read(Http.open("https://www.instagram.com/p/" + code.group(1) + "/embed/captioned/"), MAX_PAGE), "UTF-8"));
        if (video == null) return null;
        byte[] bytes = read(Http.open(video), MAX_VIDEO + 1);
        return bytes.length == 0 || bytes.length > MAX_VIDEO ? null : bytes;
    }

    static String linkIn(String page) {
        Matcher m = VIDEO.matcher(page);
        if (!m.find()) return null;
        String link = m.group(1).replaceAll("\\\\+u0026", "&").replace("\\", "");
        try {
            String host = new URI(link).getHost();
            return host != null && (host.endsWith(".cdninstagram.com") || host.endsWith(".fbcdn.net")) ? link : null;
        } catch (java.net.URISyntaxException odd) { return null; }
    }

    private static byte[] read(Http.Body from, int max) throws IOException {
        if (from == null) return new byte[0];
        // With the right size from the start, a video is not copied over and over while it grows.
        ByteArrayOutputStream out = new ByteArrayOutputStream((int) Math.max(PIECE, Math.min(max, from.length)));
        try (InputStream in = from) {
            byte[] b = new byte[PIECE];
            for (int n; out.size() < max && (n = in.read(b)) > 0; ) out.write(b, 0, n);
        }
        return out.toByteArray();
    }
}
