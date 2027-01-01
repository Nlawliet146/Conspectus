package app.conspectus.ui;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** A rounded card whose colour fades towards the background. GradientDrawable only knows steps of 45 degrees. */
final class FadingFill extends Drawable {
    private static final float KEPT = .4f;
    private static final float[] STOPS = {0, .3f, 1};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int from, to;
    private final double angle;
    private final float radius;

    /** @param degrees clockwise, 0 is upwards */
    FadingFill(int fill, int background, int degrees, float radius) {
        from = fill; to = mix(fill, background); angle = Math.toRadians(degrees); this.radius = radius;
    }

    private static int mix(int a, int b) {
        return Color.rgb(channel(Color.red(a), Color.red(b)), channel(Color.green(a), Color.green(b)), channel(Color.blue(a), Color.blue(b)));
    }
    private static int channel(int a, int b) { return Math.round(a * KEPT + b * (1 - KEPT)); }

    @Override protected void onBoundsChange(Rect b) {
        float dx = (float) Math.sin(angle), dy = (float) -Math.cos(angle);
        float half = (Math.abs(b.width() * dx) + Math.abs(b.height() * dy)) / 2, x = b.exactCenterX(), y = b.exactCenterY();
        paint.setShader(new LinearGradient(x - dx * half, y - dy * half, x + dx * half, y + dy * half, new int[]{from, from, to}, STOPS, Shader.TileMode.CLAMP));
    }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        c.drawRoundRect(b.left, b.top, b.right, b.bottom, radius, radius, paint);
    }
    @Override public void getOutline(Outline o) { o.setRoundRect(getBounds(), radius); }
    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter f) { paint.setColorFilter(f); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
