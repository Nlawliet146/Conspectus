package app.conspectus.ai;

import static org.junit.Assert.*;

import java.util.*;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.json.JSONObject;
import org.junit.*;

/** Talks to a stand-in server, so it checks our side of the conversation, not Google's. */
public class GeminiAnalystTest {
    private final MockWebServer server = new MockWebServer();
    private int status = 200;
    private String reply = "";

    @After public void stop() throws Exception { server.shutdown(); }

    private Analysis ask() throws AnalystException {
        server.enqueue(new MockResponse().setResponseCode(status).setBody(reply));
        return new GeminiAnalyst("http://" + server.getHostName() + ":" + server.getPort(), "k3y", "To sort")
            .analyse(new Evidence("Snow ❄", new byte[]{1, 2, 3}, null, Arrays.asList("Travel"), Collections.singletonList("zumba: Dance")));
    }
    private static String answer(String json) throws org.json.JSONException {
        return new JSONObject().put("candidates", Collections.singletonList(new JSONObject().put("content", new JSONObject()
            .put("parts", Arrays.asList(new JSONObject().put("thought", true).put("text", "hmm"), new JSONObject().put("text", json)))))).toString();
    }
    private void failsWith(AnalystException.Reason r) {
        try { ask(); fail(); } catch (AnalystException e) { assertEquals(r, e.reason); assertFalse(e.getMessage().contains("k3y")); }
    }

    @Test public void asksAndReads() throws Exception {
        reply = answer("{\"cover_text\":\"Shimla\",\"title\":\" Shimla  Winter Trip \",\"group\":\"Travel\",\"tags\":[\"#Shimla\",\"snow\",\"snow\"],\"confidence\":0.9}");
        Analysis a = ask();
        assertEquals("Travel | Shimla Winter Trip | shimla snow | Shimla | false", a.group + " | " + a.title + " | " + a.tags + " | " + a.coverText + " | " + a.unsure);
        RecordedRequest sent = server.takeRequest();
        assertEquals("k3y", sent.getHeader("x-goog-api-key"));
        String asked = sent.getBody().readUtf8();
        assertTrue(asked.contains("\"AQID\"") && asked.contains("The user's groups: Travel") && asked.contains("zumba: Dance") && asked.contains("Snow ❄"));
    }
    @Test public void summarises() throws Exception {
        GeminiAnalyst ai = new GeminiAnalyst("http://" + server.getHostName() + ":" + server.getPort(), "k3y", "To sort");
        Evidence e = new Evidence("Snow ❄", new byte[]{1, 2, 3}, null, Collections.emptyList(), Collections.emptyList());
        server.enqueue(new MockResponse().setBody(answer("{\"summary\":\" A trip\\n to Shimla. \"}")));
        assertEquals("A trip to Shimla.", ai.summarise(e));
        String asked = server.takeRequest().getBody().readUtf8();
        assertTrue(asked.contains("\"AQID\"") && asked.contains("Snow ❄") && !asked.contains("groups"));
        for (String bad : new String[]{"{\"summary\":\" \"}", "{}", "oops"}) {
            server.enqueue(new MockResponse().setBody(answer(bad)));
            try { ai.summarise(e); fail(bad); } catch (AnalystException x) { assertEquals(AnalystException.Reason.UNAVAILABLE, x.reason); }
        }
    }
    @Test public void sendsTheWholeVideo() throws Exception {
        byte[] video = new byte[100001];
        new Random(1).nextBytes(video);
        server.enqueue(new MockResponse().setBody(answer("{\"cover_text\":\"\",\"title\":\"x\",\"group\":\"Travel\",\"tags\":[],\"confidence\":1}")));
        new GeminiAnalyst("http://" + server.getHostName() + ":" + server.getPort(), "k3y", "To sort")
            .analyse(new Evidence("a caption with @@video@@ in it", new byte[]{1, 2, 3}, video, Arrays.asList("Travel"), Collections.emptyList()));
        JSONObject sent = new JSONObject(server.takeRequest().getBody().readUtf8());
        org.json.JSONArray parts = sent.getJSONArray("contents").getJSONObject(0).getJSONArray("parts");
        assertEquals("the video replaces the cover", 2, parts.length());
        assertTrue(parts.getJSONObject(0).getString("text").contains("with @@video@@ in"));
        assertArrayEquals(video, Base64.getDecoder().decode(parts.getJSONObject(1).getJSONObject("inlineData").getString("data")));
        assertEquals("MEDIA_RESOLUTION_LOW", sent.getJSONObject("generationConfig").getString("mediaResolution"));
    }
    @Test public void keepsTheConnectionForTheNextReel() throws Exception {
        reply = answer("{\"cover_text\":\"\",\"title\":\"x\",\"group\":\"Travel\",\"tags\":[],\"confidence\":1}");
        ask(); ask();
        assertEquals(0, server.takeRequest().getSequenceNumber());
        assertEquals(1, server.takeRequest().getSequenceNumber());
    }
    @Test public void noGroupAndLowConfidenceAreDoubtful() throws Exception {
        reply = answer("{\"cover_text\":\"\",\"title\":\"x\",\"group\":\"Anime\",\"tags\":[],\"confidence\":1}");
        assertEquals("Anime", ask().group);
        assertFalse(ask().unsure);
        reply = answer("{\"cover_text\":\"\",\"title\":\"x\",\"group\":\"\",\"tags\":[],\"confidence\":1}");
        assertEquals("To sort", ask().group);
        assertTrue(ask().unsure);
        reply = answer("{\"cover_text\":\"\",\"title\":\"x\",\"group\":\"Travel\",\"tags\":[],\"confidence\":0.3}");
        assertTrue(ask().unsure);
    }
    @Test public void tellsRefusalsApart() throws Exception {
        status = 400; reply = "{\"error\":{\"details\":[{\"reason\":\"API_KEY_INVALID\"}]}}"; failsWith(AnalystException.Reason.KEY_REFUSED);
        reply = "{\"error\":{}}"; failsWith(AnalystException.Reason.UNAVAILABLE);
        status = 403; failsWith(AnalystException.Reason.KEY_REFUSED);
        status = 429; reply = "{\"error\":{\"details\":[{\"violations\":[{\"quotaId\":\"GenerateRequestsPerDayPerProjectPerModel-FreeTier\"}]}]}}"; failsWith(AnalystException.Reason.LIMIT_REACHED);
        reply = "{\"error\":{\"details\":[{\"violations\":[{\"quotaId\":\"GenerateRequestsPerMinutePerProjectPerModel-FreeTier\"}]}]}}"; failsWith(AnalystException.Reason.BUSY);
        status = 503; failsWith(AnalystException.Reason.UNAVAILABLE);
        status = 200; reply = "{\"candidates\":[]}"; failsWith(AnalystException.Reason.UNAVAILABLE); // blocked by Google's filters
        reply = answer("not json"); failsWith(AnalystException.Reason.UNAVAILABLE);
    }
}
