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
    private static final int SMALL_SIDE = 240, JPEG_QUALITY = 80, MAX_FILE = 10_000_000, MAX_PIXELS = 8_000_000;
    private Pictures() {}

    /** Never needs more memory than MAX_PIXELS, whatever size the picture claims to be. @return null when the bytes are not a picture, or far too many */
    public static Bitmap decode(InputStream in) throws IOException {
        byte[] file = read(in);
        if (file == null) return null;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(file, 0, file.length, o);
        if (o.outWidth <= 0 || o.outHeight <= 0) return null;
        o.inJustDecodeBounds = false;
        o.inSampleSize = shrinkBy(o.outWidth, o.outHeight);
        return BitmapFactory.decodeByteArray(file, 0, file.length, o);
    }

    static int shrinkBy(int width, int height) {
        int by = 1;
        while ((long) (width / by) * (height / by) > MAX_PIXELS) by *= 2;
        return by;
    }

    private static byte[] read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) {
            out.write(b, 0, n);
            if (out.size() > MAX_FILE) return null;
        }
        return out.toByteArray();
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
