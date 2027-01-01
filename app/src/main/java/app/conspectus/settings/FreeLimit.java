package app.conspectus.settings;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Google's daily free requests start again at midnight in California. */
final class FreeLimit {
    private static final ZoneId GOOGLE = ZoneId.of("America/Los_Angeles");
    private FreeLimit() {}
    static long resetAfter(long now) {
        LocalDate today = Instant.ofEpochMilli(now).atZone(GOOGLE).toLocalDate();
        return today.plusDays(1).atStartOfDay(GOOGLE).toInstant().toEpochMilli();
    }
}
