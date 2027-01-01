package app.conspectus.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Faint crossed lines behind every screen, clearest in two soft pools and nearly gone between them. */
final class CrissCross extends Drawable {
    private static final int GAP = 14, WIDE_GAP = 56;
    private static final int WIDE_ALPHA = 153, FAINT_ALPHA = 56; // of 255
    private final int background;
    private final float density;
    private final Paint color = new Paint();
    private Bitmap lines; // drawn once, because the screen behind it repaints often

    CrissCross(int background, int lineColor, float density) { this.background = background; this.density = density; color.setColor(lineColor); }

    @Override protected void onBoundsChange(Rect b) {
        // A shorter screen, as when the keyboard opens, keeps its lines where they are.
        if (b.isEmpty() || lines != null && lines.getWidth() == b.width() && lines.getHeight() >= b.height()) return;
        lines = Bitmap.createBitmap(b.width(), b.height(), Bitmap.Config.ALPHA_8);
        Canvas c = new Canvas(lines);
        draw(c, GAP, 255);
        draw(c, WIDE_GAP, WIDE_ALPHA);
        fade(c);
    }

    private void draw(Canvas c, int gap, int alpha) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeWidth(density);
        p.setAlpha(alpha);
        float step = gap * density * (float) Math.sqrt(2);
        int w = c.getWidth(), h = c.getHeight();
        for (float x = -h; x < w; x += step) c.drawLine(x, 0, x + h, h, p);
        for (float x = 0; x < w + h; x += step) c.drawLine(x, 0, x - h, h, p);
    }

    private static void fade(Canvas c) {
        int w = c.getWidth(), h = c.getHeight();
        Paint keep = new Paint();
        keep.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        c.saveLayer(0, 0, w, h, keep);
        c.drawColor(Color.argb(FAINT_ALPHA, 0, 0, 0));
        pool(c, w * .12f, h * .30f, w * .75f, h * .42f);
        pool(c, w * .92f, h * .86f, w * .80f, h * .45f);
        c.restore();
    }

    private static void pool(Canvas c, float x, float y, float rx, float ry) {
        RadialGradient g = new RadialGradient(0, 0, 1, Color.BLACK, Color.TRANSPARENT, Shader.TileMode.CLAMP);
        Matrix m = new Matrix();
        m.setScale(rx, ry);
        m.postTranslate(x, y);
        g.setLocalMatrix(m);
        Paint p = new Paint();
        p.setShader(g);
        c.drawPaint(p);
    }

    @Override public void draw(Canvas c) {
        c.drawColor(background);
        if (lines != null) c.drawBitmap(lines, 0, 0, color);
    }
    @Override public void setAlpha(int alpha) {}
    @Override public void setColorFilter(ColorFilter f) {}
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
