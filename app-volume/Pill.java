package dev.local.appvolume;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;

/** One app's slider, drawn like One UI's own: sizes and colours are SystemUI's volume_seekbar_* values. */
final class Pill extends View {
    interface Listener { void touched(boolean down); void changed(int volume, boolean done); }

    static final int WIDTH = 42, HEIGHT = 210; // dp
    private final Drawable icon;
    private final RectF glyph; // where the picture is inside its square, 0 to 1
    private final Listener listener;
    private final Paint back = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path(), level = new Path();
    private final RectF box = new RectF();
    private final float dp;
    private float shown;       // 0 to 100, what is drawn
    private int volume, before = 100;
    private float downY, downVolume;
    private boolean dragging;
    private android.animation.ValueAnimator glide;

    Pill(Context c, Drawable icon, CharSequence name, int volume, boolean night, Listener listener) {
        super(c);
        this.icon = plain(icon);
        glyph = ink(this.icon);
        this.listener = listener;
        this.volume = volume;
        shown = volume;
        dp = getResources().getDisplayMetrics().density;
        back.setColor(night ? 0xf2a6a6a9 : 0xf2bfbfc1);
        int full = night ? 0xffe5e5e5 : 0xffffffff;
        fill.setShader(new LinearGradient(0, 0, 0, Math.round(HEIGHT * dp), full, full & 0x66ffffff, Shader.TileMode.CLAMP));
        line.setColor(night ? 0x26000000 : 0x1a000000);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp / 2);
        setContentDescription(name + " volume " + volume);
        setElevation(8 * dp);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), v.getWidth() / 2f); o.setAlpha(0.5f); }
        });
    }

    /** One dark colour like the panel's icons, from the app's themed icon. Apps without one keep their own. */
    private static Drawable plain(Drawable d) {
        Drawable one = d instanceof AdaptiveIconDrawable ? ((AdaptiveIconDrawable) d).getMonochrome() : null;
        if (one == null) return d.mutate();
        one = one.mutate();
        one.setTint(0xff252525);
        return one;
    }

    private static RectF ink(Drawable d) {
        int n = 72, l = n, t = n, r = 0, b = 0;
        Bitmap m = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, n, n);
        d.draw(new Canvas(m));
        int[] all = new int[n * n];
        m.getPixels(all, 0, n, 0, 0, n, n);
        for (int i = 0; i < all.length; i++) if (all[i] >>> 24 > 60) {
            l = Math.min(l, i % n); r = Math.max(r, i % n + 1); t = Math.min(t, i / n); b = Math.max(b, i / n + 1);
        }
        return r > l ? new RectF(l / (float) n, t / (float) n, r / (float) n, b / (float) n) : new RectF(0, 0, 1, 1);
    }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(Math.round(WIDTH * dp), Math.round(HEIGHT * dp)); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        shape.reset();
        shape.addRoundRect(0, 0, w, h, w / 2f, w / 2f, Path.Direction.CW);
    }

    @Override protected void onDraw(Canvas g) {
        float w = getWidth(), h = getHeight(), r = w / 2;
        g.drawPath(shape, back);
        if (shown > 0) {
            g.save();
            g.clipPath(shape);
            float top = h - h * shown / 100;
            level.reset();
            level.addRoundRect(0, 0, w, h, r, r, Path.Direction.CW);
            g.translate(0, top); // a whole pill pushed down, solid at its top and 40 % at its end
            g.drawPath(level, fill);
            g.restore();
        }
        box.set(dp / 4, dp / 4, w - dp / 4, h - dp / 4);
        g.drawRoundRect(box, r, r, line);
        float size = 20 * dp / Math.max(glyph.width(), glyph.height());
        int x = Math.round(r - glyph.centerX() * size), y = Math.round(h - 21 * dp - glyph.centerY() * size);
        icon.setBounds(x, y, x + Math.round(size), y + Math.round(size));
        icon.setAlpha(volume == 0 ? 90 : 255);
        icon.draw(g);
    }

    private void set(float v, boolean done) {
        shown = Math.max(0, Math.min(100, v));
        int now = Math.round(shown);
        if (now != volume || done) {
            if (now != volume && (now == 0 || now == 100)) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            volume = now;
            listener.changed(now, done);
        }
        invalidate();
    }

    private void glide(int to) {
        glide = android.animation.ValueAnimator.ofFloat(shown, to).setDuration(180);
        glide.addUpdateListener(a -> set((Float) a.getAnimatedValue(), false));
        glide.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator a) { set(to, true); }
        });
        glide.start();
    }

    /** Drag from anywhere, tap to go there, tap the icon to mute and back. */
    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (glide != null) { glide.removeAllListeners(); glide.cancel(); glide = null; }
                downY = e.getY();
                downVolume = shown;
                dragging = false;
                listener.touched(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                float moved = downY - e.getY();
                if (!dragging && Math.abs(moved) < ViewConfiguration.get(getContext()).getScaledTouchSlop()) return true;
                if (!dragging) { dragging = true; downY = e.getY(); moved = 0; }
                set(downVolume + moved * 100 / getHeight(), false);
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) set(shown, true);
                else if (e.getY() > getHeight() - 42 * dp) {
                    if (volume > 0) { before = volume; glide(0); } else glide(before);
                } else glide(Math.round(100 - e.getY() * 100 / getHeight()));
                listener.touched(false);
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                set(shown, true);
                listener.touched(false);
                return true;
        }
        return false;
    }
    @Override public boolean performClick() { return super.performClick(); }
}
