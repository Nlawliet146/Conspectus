package app.conspectus.cover;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PicturesTest {
    @Test public void onlyHugePicturesAreShrunk() {
        assertEquals(1, Pictures.shrinkBy(1080, 1920));
        assertEquals(16, Pictures.shrinkBy(40_000, 40_000));
    }
}
