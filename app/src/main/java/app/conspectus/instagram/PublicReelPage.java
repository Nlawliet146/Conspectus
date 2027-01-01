package app.conspectus.instagram;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the clues from the start of a reel's public page, signed out. The video is never downloaded. */
public final class PublicReelPage implements ReelSource {
    /** The caption sits in the page head; the rest of the page is not needed. */
    private static final int MAX_CHARS = 400000;

    private static final Pattern META = Pattern.compile("<meta\\s+property=\"og:(title|description|image)\"\\s+content=\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);
    // Someone on Instagram: "caption"   or   12 likes, 3 comments - someone on 1 January 2027: "caption".
    private static final Pattern QUOTED = Pattern.compile(":\\s*[\"\u201C](.+)[\"\u201D]", Pattern.DOTALL);
    private static final Pattern ENTITY = Pattern.compile("&(?:#x([0-9a-fA-F]{1,6})|#([0-9]{1,7})|(amp|lt|gt|quot|apos));");

    @Override public ReelClues cluesFor(String reelUrl) throws IOException {
        try (InputStream in = Http.open(reelUrl)) { return in == null ? ReelClues.NONE : cluesIn(readHead(in)); }
    }

    private static String readHead(InputStream in) throws IOException {
        Reader r = new InputStreamReader(in, StandardCharsets.UTF_8);
        StringBuilder page = new StringBuilder();
        char[] b = new char[8192];
        for (int n; page.length() < MAX_CHARS && (n = r.read(b)) > 0; ) {
            int from = Math.max(0, page.length() - "</head>".length());
            page.append(b, 0, n);
            if (page.indexOf("</head>", from) >= 0) break;
        }
        return page.toString();
    }

    static ReelClues cluesIn(String html) {
        String caption = "", cover = "";
        Matcher meta = META.matcher(html);
        while (meta.find()) {
            String value = unescape(meta.group(2));
            if (meta.group(1).equalsIgnoreCase("image")) { cover = value; continue; }
            Matcher q = QUOTED.matcher(value);
            if (q.find() && q.group(1).trim().length() > caption.length()) caption = q.group(1).trim();
        }
        // Without a caption this is a login or error page, and its picture is only a logo.
        return caption.isEmpty() ? ReelClues.NONE : new ReelClues(caption, cover);
    }

    private static String unescape(String s) {
        Matcher m = ENTITY.matcher(s);
        StringBuffer out = new StringBuffer();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement(decode(m)));
        return m.appendTail(out).toString();
    }

    private static String decode(Matcher m) {
        if (m.group(3) != null) {
            switch (m.group(3)) {
                case "amp": return "&";
                case "lt": return "<";
                case "gt": return ">";
                case "quot": return "\"";
                default: return "'";
            }
        }
        int code = m.group(1) != null ? Integer.parseInt(m.group(1), 16) : Integer.parseInt(m.group(2));
        return Character.isValidCodePoint(code) ? new String(Character.toChars(code)) : "";
    }
}
