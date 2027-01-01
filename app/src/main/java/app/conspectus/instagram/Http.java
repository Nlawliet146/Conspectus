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

    /** The body, or null when there is nothing at the address. Any other refusal is an error to retry later. */
    public static InputStream open(String url) throws IOException {
        URL address = new URL(url); // it can come from a page, so it may be anything
        if (!"https".equals(address.getProtocol())) throw new IOException("not an https address");
        final HttpURLConnection c = (HttpURLConnection) address.openConnection();
        c.setRequestProperty("User-Agent", USER_AGENT);
        c.setRequestProperty("Accept-Language", "en");
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(TIMEOUT_MS);
        int status = c.getResponseCode();
        if (status == HttpURLConnection.HTTP_OK) {
            return new FilterInputStream(c.getInputStream()) {
                @Override public void close() throws IOException { c.disconnect(); super.close(); }
            };
        }
        c.disconnect();
        if (status == HttpURLConnection.HTTP_NOT_FOUND || status == HttpURLConnection.HTTP_GONE) return null;
        throw new IOException("HTTP " + status);
    }
}
