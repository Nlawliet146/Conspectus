package app.conspectus.instagram;

import static org.junit.Assert.*;

import org.json.JSONException;
import org.junit.Test;

public class CaptionParsingTest {
    @Test public void readsTheSummary() throws JSONException {
        assertEquals("Snow in \"Shimla\" ❄️\n#shimla", ReelSummary.captionIn("{\"title\":\"Snow in \\\"Shimla\\\" ❄️\\n#shimla\",\"author_name\":\"a\"}"));
        assertEquals("", ReelSummary.captionIn("{\"title\":null}"));
        assertEquals("", ReelSummary.captionIn("{\"title\":\"\"}"));
    }
    @Test(expected = JSONException.class) public void aLoginPageIsNotASummary() throws JSONException { ReelSummary.captionIn("<!DOCTYPE html><html>"); }
    @Test(expected = JSONException.class) public void aChangedAnswerIsNotEmpty() throws JSONException { ReelSummary.captionIn("{\"status\":\"ok\"}"); }

    @Test public void readsThePage() {
        assertEquals("Snow &amp; \"Shimla\" ❄\n#shimla", PublicReelPage.captionIn(
            "<meta property=\"og:title\" content=\"Asha on Instagram: &quot;Snow &amp;amp; &quot;Shimla&quot; &#x2744;\n#shimla&quot;\" />"));
        assertEquals("Hi there", PublicReelPage.captionIn("<meta property=\"og:description\" content=\"1,234 likes, 56 comments - asha on December 3, 2026: &quot;Hi there&quot;. \" />"));
        assertEquals("", PublicReelPage.captionIn("<title>Login • Instagram</title><meta property=\"og:title\" content=\"Instagram\" />"));
    }
}
