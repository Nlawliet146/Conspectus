package app.conspectus.instagram;

import static org.junit.Assert.*;

import org.junit.Test;

public class ReelLinkTest {
    @Test public void links() {
        String r = "https://www.instagram.com/reel/DAbc_12-x/";
        assertEquals(r, ReelLink.find("https://www.instagram.com/reel/DAbc_12-x/?igsh=MzRlODBiNWFlZA=="));
        assertEquals(r, ReelLink.find("Look at this instagram.com/reels/DAbc_12-x now"));
        assertEquals(r, ReelLink.find("https://instagram.com/some.user/reel/DAbc_12-x"));
        assertEquals("https://www.instagram.com/p/DAbc_12-x/", ReelLink.find("https://www.instagram.com/p/DAbc_12-x/"));
        assertEquals("https://www.instagram.com/share/BAtoken99/", ReelLink.find("https://www.instagram.com/share/BAtoken99"));
        assertEquals("https://www.instagram.com/share/reel/BAtoken99/", ReelLink.find("https://www.instagram.com/share/reel/BAtoken99/?x=1"));
        for (String bad : new String[]{null, "", "hello", "https://youtube.com/shorts/abcdefg", "https://www.instagram.com/some.user/",
            "https://notinstagram.com/reel/DAbc_12-x", "https://evil.com/instagram.com/reel/DAbc_12-x", "https://www.instagram.com/reels/audio/123456789/"})
            assertNull(bad, ReelLink.find(bad));
        assertNull("endless", ReelLink.find("https://www.instagram.com/reel/" + String.join("", java.util.Collections.nCopies(101, "a")) + "/"));
        assertEquals("Shimla in snow", ReelLink.textWithoutLinks("Shimla in snow https://www.instagram.com/reel/DAbc/?igsh=1"));
    }

    @Test public void everyLinkToOneReelHasTheSameIdentity() {
        for (String same : new String[]{"https://www.instagram.com/reel/DAbc_12-xyz/?igsh=MzRl", "https://www.instagram.com/p/DAbc_12-xyz/", "instagram.com/tv/DAbc_12-xyz",
            "https://m.instagram.com/some.user/reels/DAbc_12-xyz/?utm_source=ig_web_copy_link", "https://www.instagram.com/reel/DAbc_12-xyz" + "a1B2c3D4e5F6g7H8i9J0k1L2m3N4" + "/"})
            assertEquals(same, "DAbc_12-xyz", ReelLink.identity(ReelLink.find(same)));
        assertEquals("share/BAtoken99", ReelLink.identity(ReelLink.find("https://www.instagram.com/share/reel/BAtoken99")));
        assertEquals("share/BAtoken99", ReelLink.identity(ReelLink.find("https://www.instagram.com/share/BAtoken99/?x=1")));
        assertNotEquals(ReelLink.identity(ReelLink.find("instagram.com/p/DAbc_12-xyz")), ReelLink.identity(ReelLink.find("instagram.com/p/DAbc_12-xyZ")));
    }

    @Test public void onlySecureAddressesAreOpened() {
        for (String odd : new String[]{"http://example.com/a.jpg", "file:///data/data/app.conspectus/databases/reels.db", "nonsense"})
            try { Http.open(odd); fail(odd); } catch (java.io.IOException expected) { }
    }
}
