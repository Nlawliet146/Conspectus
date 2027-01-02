package app.conspectus.sorting;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class JudgeTest {
    private static final String SPAM = "Japan makes footstep electricity! Engineers in Tokyo developed floor tiles that generate power.";

    private static void decides(String expected, String caption, String cover, String... things) {
        Verdict v = Judge.decide(caption, cover, Arrays.asList(things), null, GroupNames.NONE);
        assertEquals(expected, v.group + " | " + v.name + (v.check ? " | check" : ""));
    }
    @Test public void agreeing() {
        decides("Travel | Snow Shimla Trip", "Snow in Shimla", "Shimla in 2 days itinerary");
        decides("Travel | Snow Shimla Trip", "Snow in Shimla", "", "Mountain", "Lake");
    }
    @Test public void aRealReelFromAtalTunnel() {
        decides("Travel | Atal Himachal Traffic Tunnel", "A traffic jam turned into an unexpected dance party! Sometimes, the best memories happen when plans don't go as planned. \uD83D\uDCCD Atal Tunnel, Himachal Pradesh",
            "POV: You're stuck in Atal\nTunnel?\nButit turns into a dance floor");
    }
    @Test public void captionAlone() {
        decides("Travel | Snow Shimla Trip", "Snow in Shimla", "");
        decides("Travel | Snow Shimla Trip", "Snow in Shimla", "", "Food"); // one thing is too weak to object
    }
    @Test public void disagreeing() {
        decides("Food | Butter Chicken Recipe | check", "Snow in Shimla", "Butter chicken recipe");
        decides("Travel | Snow Shimla Trip | check", "Snow in Shimla", "", "Food", "Cuisine");
    }
    @Test public void aLookBackGoesByTheSubjectInTheCaption() {
        decides("News | 2026 Elections Verdicts", "Everything that happened in 2026: elections, floods, the World Cup and the biggest court verdicts.", "2026 YEAR IN REVIEW");
        decides("Life | 2026 Recap | check", "Thank you for every sunrise", "2026 recap");
    }
    @Test public void spamNeverPicksTheGroup() {
        decides("To sort |  | check", SPAM, "");
        decides("Fitness | Abs Workout Beginners | check", SPAM, "Abs workout for beginners");
        decides("Food |  | check", SPAM, "", "Food", "Cuisine");
    }
    @Test public void memesAreKnownByHowTheyStart() {
        decides("Meme | You tell your home boys | check", "", "POV: you tell your home boys\nthat a girl texted you");
        decides("Art | You tell your home boys | check", "Art commissions are open", "POV: you tell your home boys\nthat a girl texted you");
        decides("Travel | Stuck Shimla Trip | check", "", "POV: you're stuck in Shimla");
    }
    /** Real reels the owner sent. */
    @Test public void theOwnersReels() {
        decides("Movies | When Doom changes your height | check", "#avengerssecretwars #marvel #avengersdoomsday #mcu #steverogers", "When Do\u09E6om changes your height from5'3 to 6'3\nmarried to prime Megan Fox with");
        decides("Anime | Happy New Year", "\uD83C\uDF86 HAPPY NEW YEAR \u2728\n\nSPRINKLES\n\n\u65B0\u5E74\u30A2\u30CB\u30E1\u30A8\u30C7\u30A3\u30C3\u30C8", "");
        decides("Anime | Doraiman Vs Saitama", "Doraiman vs Saitama\uD83D\uDE2E\n\nCartoon Network", "");
    }
    @Test public void nothingUseful() { decides("To sort | ", "", ""); decides("To sort | ", "\uD83D\uDE0D", "", "Person", "Sky"); }
    @Test public void spotsSpamButNotOrdinaryCaptions() {
        assertTrue(SpamCheck.suspicious("japan makes footstep electricity"));
        assertTrue(SpamCheck.suspicious("so good #a1 #a2 #a3 #a4 #a5 #a6 #a7 #a8 #a9 #b1 #b2 #b3 #b4 #b5 #b6"));
        assertFalse(SpamCheck.suspicious("7 days in Japan: Tokyo, Kyoto and Osaka on a budget #japan #travel"));
        assertFalse(SpamCheck.suspicious("The softest paneer you will ever make at home. Full recipe below"));
        assertFalse(SpamCheck.suspicious(""));
    }
}
