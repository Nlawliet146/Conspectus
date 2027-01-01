package app.conspectus.instagram;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Finds an Instagram reel or post link in shared text and strips tracking parts. */
public final class ReelLink {
    // Real codes have 11 to about 40 characters. The limit keeps made-up endless links out of the library.
    private static final Pattern LINK = Pattern.compile(
        "(?<![\\w.@/-])(?:https?://)?(?:www\\.|m\\.)?instagram\\.com/((?:[A-Za-z0-9_.]+/)?(?:share/)?(?:reel|reels|p|tv)|share)/(?!audio/|reel/|p/)([A-Za-z0-9_-]{5,100})(?![A-Za-z0-9_-])",
        Pattern.CASE_INSENSITIVE);

    /** Links to reels of private accounts have this many more characters after the reel's own code. */
    private static final int PRIVATE_SUFFIX = 28;
    private static final String SHARE = "share/";

    private ReelLink() {}

    /** A clean https link, or null if the text has no reel link. */
    public static String find(String text) {
        if (text == null) return null;
        Matcher m = LINK.matcher(text);
        if (!m.find()) return null;
        String path = m.group(1).toLowerCase(java.util.Locale.ROOT);
        String code = m.group(2);
        if (path.equals("share")) return "https://www.instagram.com/share/" + code + "/";
        String kind = path.substring(path.lastIndexOf('/') + 1);
        if (kind.equals("reels")) kind = "reel";
        // Share codes are not reel codes, so that part of the path has to stay.
        String prefix = path.startsWith("share/") || path.contains("/share/") ? "share/" : "";
        return "https://www.instagram.com/" + prefix + kind + "/" + code + "/";
    }

    /** True for links from Instagram's share menu. They carry a token, and only Instagram knows which reel it stands for. */
    public static boolean isShareToken(String cleanUrl) { return cleanUrl.contains("instagram.com/" + SHARE); }

    /** The same for every link to one reel, whether it says /reel/ or /p/. A share token stands for itself until it is looked up. */
    public static String identity(String cleanUrl) {
        String code = cleanUrl.substring(cleanUrl.lastIndexOf('/', cleanUrl.length() - 2) + 1, cleanUrl.length() - 1);
        if (isShareToken(cleanUrl)) return SHARE + code;
        return code.length() > PRIVATE_SUFFIX ? code.substring(0, code.length() - PRIVATE_SUFFIX) : code;
    }

    /** What is left of the shared text once every link is removed, e.g. a caption. */
    public static String textWithoutLinks(String text) {
        if (text == null) return "";
        return text.replaceAll("(?i)(?:https?://|www\\.)\\S+", " ")
                   .replaceAll("(?i)\\binstagram\\.com/\\S+", " ")
                   .replaceAll("\\s+", " ").trim();
    }
}
