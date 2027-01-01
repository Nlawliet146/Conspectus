package app.conspectus.settings;

import static org.junit.Assert.assertEquals;

import java.time.Instant;
import org.junit.Test;

public class FreeLimitTest {
    private static String after(String now) { return Instant.ofEpochMilli(FreeLimit.resetAfter(Instant.parse(now).toEpochMilli())).toString(); }
    @Test public void startsAgainAtMidnightInCalifornia() {
        assertEquals("2027-01-02T08:00:00Z", after("2027-01-01T19:30:00Z"));
        assertEquals("2027-01-02T08:00:00Z", after("2027-01-02T07:59:00Z"));
        assertEquals("2027-07-02T07:00:00Z", after("2027-07-01T19:30:00Z")); // summer time
    }
}
