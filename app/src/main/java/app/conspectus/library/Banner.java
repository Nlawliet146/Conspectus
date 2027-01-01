package app.conspectus.library;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;
import app.conspectus.R;
import app.conspectus.ui.Background;
import app.conspectus.ui.Ui;

/** Photo strips, which look frosted behind the link box if there is one. */
public final class Banner extends FrameLayout {
    private static final int[] PHOTOS = {R.drawable.strip_mountain, R.drawable.strip_luffy, R.drawable.strip_ramen, R.drawable.strip_circuit, R.drawable.strip_politecat, R.drawable.strip_doomsday, R.drawable.strip_concert};
    /** A tall banner has room for fewer and wider strips, so only photos that still look good there. */
    private static final int[] TALL_PHOTOS = {R.drawable.strip_luffy, R.drawable.strip_mountain, R.drawable.strip_politecat, R.drawable.strip_doomsday};
    private static final int[] TINTS = {R.color.travel_fill, R.color.style_fill, R.color.home_fill, R.color.fitness_fill, R.color.tech_fill, R.color.food_fill, R.color.home_fill};
    private static final int TINT_ALPHA = 41; // of 255
    private static final float[] SHADE_STOPS = {0, .28f, .66f, 1};
    private static final int GAP_DP = 2, GLASS_RADIUS_DP = 18, BLUR_DP = 14;
    private final Paint smooth = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG), frosted = new Paint(smooth);
    private final Background background = new Background();
    private final Rect all = new Rect();
    private Strips strips; // null until they are ready
    /** The last ones made. The tutorial shows the same banner again at nearly every step. */
    private static Strips shared;

    public Banner(Context c, AttributeSet a) { super(c, a); setWillNotDraw(false); }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        if (w == 0 || h == 0) return;
        all.set(0, 0, w, h);
        boolean glass = findViewById(R.id.linkBox) != null;
        int bg = getContext().getColor(R.color.bg), density = getResources().getDisplayMetrics().densityDpi;
        background.cancel(); // what was asked for an earlier size
        if (shared != null && shared.fits(w, h, glass, bg, density)) { use(shared); return; }
        // Until the new ones are ready, the old ones are stretched a little, or the plain background shows.
        background.latest(() -> make(w, h, glass, bg, density), made -> { shared = made; use(made); });
    }

    private void use(Strips s) {
        strips = s;
        frosted.setShader(s.frosted);
        invalidate();
    }

    private Strips make(int w, int h, boolean glass, int bg, int density) {
        Bitmap sharp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(sharp);
        drawPhotos(c, w, h);
        shade(c, w, h);
        sharp.prepareToDraw();
        return new Strips(sharp, glass ? frost(sharp) : null, bg, density);
    }

    /** Static, because the shared ones must not hold on to a closed screen. */
    private static final class Strips {
        final Bitmap sharp;
        final Shader frosted; // null when nothing needs it
        private final int background, density; // the look and the phone's settings can change them
        Strips(Bitmap sharp, Shader frosted, int background, int density) { this.sharp = sharp; this.frosted = frosted; this.background = background; this.density = density; }
        boolean fits(int w, int h, boolean glass, int background, int density) {
            return sharp.getWidth() == w && sharp.getHeight() == h && (frosted != null || !glass) && this.background == background && this.density == density;
        }
    }

    /** The link box may have grown, and the frosted part has its shape. */
    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) { super.onLayout(changed, l, t, r, b); invalidate(); }

    @Override protected void onDraw(Canvas c) {
        if (strips == null) return;
        c.drawBitmap(strips.sharp, null, all, smooth);
        View box = findViewById(R.id.linkBox);
        if (box == null) return;
        int r = Ui.dp(getContext(), GLASS_RADIUS_DP);
        c.drawRoundRect(box.getLeft(), box.getTop(), box.getRight(), box.getBottom(), r, r, frosted);
    }

    private void drawPhotos(Canvas c, int w, int h) {
        c.drawColor(getContext().getColor(R.color.bg));
        int[] photos = h > w ? TALL_PHOTOS : PHOTOS;
        float gap = Ui.dp(getContext(), GAP_DP), width = (w - gap * (photos.length - 1)) / photos.length;
        Paint tint = new Paint();
        for (int i = 0; i < photos.length; i++) {
            float x = i * (width + gap);
            RectF to = new RectF(x, 0, x + width, h);
            Bitmap photo = photo(photos[i], to);
            c.drawBitmap(photo, middle(photo, to), to, smooth);
            photo.recycle();
            tint.setColor(getContext().getColor(TINTS[i]));
            tint.setAlpha(TINT_ALPHA);
            c.drawRect(to, tint);
        }
    }

    /** The photos are large enough for the tallest strips. Shrinking them a lot while drawing would look rough, so most of it happens here. */
    private Bitmap photo(int id, RectF strip) {
        BitmapFactory.Options how = new BitmapFactory.Options();
        how.inJustDecodeBounds = true;
        BitmapFactory.decodeResource(getResources(), id, how);
        how.inJustDecodeBounds = false;
        how.inSampleSize = Integer.highestOneBit(Math.max(1, (int) (1 / scale(how.outWidth, how.outHeight, strip))));
        return BitmapFactory.decodeResource(getResources(), id, how);
    }

    /** From a photo's size to the smallest one that fills the strip. */
    private static float scale(int width, int height, RectF strip) { return Math.max(strip.width() / width, strip.height() / height); }

    /** The largest part of the photo that has the strip's shape. */
    private static Rect middle(Bitmap photo, RectF strip) {
        float scale = scale(photo.getWidth(), photo.getHeight(), strip);
        int w = Math.round(strip.width() / scale), h = Math.round(strip.height() / scale);
        int x = (photo.getWidth() - w) / 2, y = (photo.getHeight() - h) / 2;
        return new Rect(x, y, x + w, y + h);
    }

    private void shade(Canvas c, int w, int h) {
        Context x = getContext();
        int bg = x.getColor(R.color.bg);
        Paint p = new Paint();
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{x.getColor(R.color.shade_top), x.getColor(R.color.shade_mid), bg & 0xFFFFFF, bg}, SHADE_STOPS, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
    }

    /** The photos never change, so a shrunken copy stretched back looks blurred without blurring anything on each frame. */
    private Shader frost(Bitmap strips) {
        int blur = Ui.dp(getContext(), BLUR_DP);
        Bitmap small = strips;
        while (small.getHeight() > strips.getHeight() / blur) small = Bitmap.createScaledBitmap(small, Math.max(1, small.getWidth() / 2), Math.max(1, small.getHeight() / 2), true);
        // Stretching in two steps hides the blocks that one step would show.
        small = Bitmap.createScaledBitmap(small, small.getWidth() * 4, small.getHeight() * 4, true);
        BitmapShader s = new BitmapShader(small, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix m = new Matrix();
        m.setScale((float) strips.getWidth() / small.getWidth(), (float) strips.getHeight() / small.getHeight());
        s.setLocalMatrix(m);
        return s;
    }
}
