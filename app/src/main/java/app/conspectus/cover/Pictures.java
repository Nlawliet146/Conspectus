package app.conspectus.cover;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Fetching and shrinking cover pictures. */
public final class Pictures {
    private static final int SMALL_SIDE = 240, JPEG_QUALITY = 80;
    private Pictures() {}

    /** @return null when the bytes are not a picture */
    public static Bitmap decode(InputStream in) throws IOException {
        return BitmapFactory.decodeStream(in);
    }

    /** Big enough to read words on it, small enough to send quickly. */
    public static byte[] jpegToSend(Bitmap b) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
        return out.toByteArray();
    }

    public static void saveSmall(Bitmap b, File to) throws IOException {
        float s = Math.min(1f, (float) SMALL_SIDE / Math.min(b.getWidth(), b.getHeight()));
        Bitmap small = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * s)), Math.max(1, Math.round(b.getHeight() * s)), true);
        try (OutputStream out = new FileOutputStream(to)) { small.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out); }
    }
}
