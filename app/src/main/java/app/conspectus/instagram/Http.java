package app.conspectus.instagram;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Signed-out requests: no cookies, and the app says what it is. */
public final class Http {
    private static final String USER_AGENT = "Conspectus/0.1 (Android)";
    private static final int TIMEOUT_MS = 10000;

    private Http() {}

    /** Close it. The connection then stays open for a moment, because the next request often goes to the same place. */
    public static final class Body extends FilterInputStream {
        /** As announced, which may be wrong, or -1. */
        final long length;
        Body(InputStream in, long length) { super(in); this.length = length; }
    }

    /** Where this address leads, or null when it leads nowhere else. Nothing is downloaded. */
    static String redirectOf(String url) throws IOException {
        HttpURLConnection c = connect(url);
        c.setRequestMethod("HEAD");
        c.setInstanceFollowRedirects(false);
        int status = c.getResponseCode();
        String to = c.getHeaderField("Location");
        if (status < 400) c.getInputStream().close(); // leaves the connection open for the caption, which the same server has
        else c.disconnect();
        if (status >= 300 && status < 400 && to != null) return new URL(new URL(url), to).toString();
        if (status == HttpURLConnection.HTTP_OK || isGone(status)) return null;
        throw new IOException("HTTP " + status);
    }

    /** The body, or null when there is nothing at the address. Any other refusal is an error to retry later. */
    public static Body open(String url) throws IOException {
        HttpURLConnection c = connect(url);
        int status = c.getResponseCode();
        if (status == HttpURLConnection.HTTP_OK) {
            return new Body(c.getInputStream(), c.getContentLengthLong());
        }
        c.disconnect();
        if (isGone(status)) return null;
        throw new IOException("HTTP " + status);
    }

    private static boolean isGone(int status) { return status == HttpURLConnection.HTTP_NOT_FOUND || status == HttpURLConnection.HTTP_GONE; }

    private static HttpURLConnection connect(String url) throws IOException {
        URL address = new URL(url); // it can come from a page, so it may be anything
        if (!"https".equals(address.getProtocol())) throw new IOException("not an https address");
        HttpURLConnection c = (HttpURLConnection) address.openConnection();
        c.setRequestProperty("User-Agent", USER_AGENT);
        c.setRequestProperty("Accept-Language", "en");
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(TIMEOUT_MS);
        return c;
    }
}
