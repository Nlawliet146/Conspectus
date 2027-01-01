package app.conspectus.instagram;

import static org.junit.Assert.*;

import org.json.JSONException;
import org.junit.Test;

public class ClueParsingTest {
    @Test public void readsTheSummary() throws JSONException {
        assertEquals("Snow in \"Shimla\" ❄️\n#shimla", ReelSummary.cluesIn("{\"title\":\"Snow in \\\"Shimla\\\" ❄️\\n#shimla\",\"author_name\":\"a\"}").caption);
        assertEquals("https://x/a.jpg", ReelSummary.cluesIn("{\"title\":\"t\",\"thumbnail_url\":\"https://x/a.jpg\"}").coverUrl);
        assertEquals("", ReelSummary.cluesIn("{\"title\":null}").caption);
        assertEquals("", ReelSummary.cluesIn("{\"title\":\"\"}").caption);
    }
    @Test(expected = JSONException.class) public void aLoginPageIsNotASummary() throws JSONException { ReelSummary.cluesIn("<!DOCTYPE html><html>"); }
    @Test(expected = JSONException.class) public void aChangedAnswerIsNotEmpty() throws JSONException { ReelSummary.cluesIn("{\"status\":\"ok\"}"); }

    @Test public void findsTheVideoOnlyOnInstagramsServers() {
        assertEquals("https://scontent.cdninstagram.com/v/a.mp4?x=1&y=2", ReelVideo.linkIn("{\\\"video_url\\\":\\\"https:\\\\\\/\\\\\\/scontent.cdninstagram.com\\\\\\/v\\\\\\/a.mp4?x=1\\\\u0026y=2\\\",\\\"z\\\":1}"));
        assertNull(ReelVideo.linkIn("{\\\"video_url\\\":\\\"https:\\/\\/evil.example\\/a.mp4\\\"}"));
        assertNull(ReelVideo.linkIn("{\\\"video_url\\\":null}"));
    }
    @Test public void readsThePage() {
        assertEquals("Snow &amp; \"Shimla\" ❄\n#shimla", PublicReelPage.cluesIn(
            "<meta property=\"og:title\" content=\"Asha on Instagram: &quot;Snow &amp;amp; &quot;Shimla&quot; &#x2744;\n#shimla&quot;\" />").caption);
        assertEquals("Hi there", PublicReelPage.cluesIn("<meta property=\"og:description\" content=\"1,234 likes, 56 comments - asha on December 3, 2026: &quot;Hi there&quot;. \" />").caption);
        assertEquals("", PublicReelPage.cluesIn("<title>Login • Instagram</title><meta property=\"og:title\" content=\"Instagram\" /><meta property=\"og:image\" content=\"https://x/logo.png\" />").coverUrl);
    }
}
