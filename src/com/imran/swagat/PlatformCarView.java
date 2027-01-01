package com.imran.swagat;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/**
 * Extra-large vehicle showcase: silver Maruti Suzuki Ritz (or custom photo)
 * floating over an animated glowing concentric circular studio platform.
 * Zero text overlays or captions.
 */
public class PlatformCarView extends View {
    private Themes theme = Themes.ALL[0];
    private Bitmap carBitmap;
    private float phase = 0f;
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint platPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint carPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF oval = new RectF();
    private final RectF dst = new RectF();

    public PlatformCarView(Context ctx) {
        super(ctx);
        rimPaint.setStyle(Paint.Style.STROKE);
    }

    public void setTheme(Themes t) {
        this.theme = t;
        invalidate();
    }

    public void setCarBitmap(Bitmap bmp) {
        this.carBitmap = bmp;
        invalidate();
    }

    public void tick() {
        phase += 0.06f;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float pulse = 0.72f + 0.28f * (float) Math.sin(phase);
        float floatY = (float) Math.sin(phase * 0.85f) * Math.min(8f, h * 0.025f);
        float cx = w / 2f;
        float platY = h * 0.80f;
        float platRx = w * 0.44f;
        float platRy = Math.max(18f, h * 0.095f);

        // Ambient glowing studio halo
        haloPaint.setShader(new RadialGradient(
                cx, h * 0.56f, w * 0.48f,
                new int[]{
                        Themes.withAlpha(theme.accentPrimary, (int) (58 * pulse)),
                        Themes.withAlpha(theme.accentSecondary, (int) (36 * pulse)),
                        0x00000000
                },
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, h * 0.56f, w * 0.48f, haloPaint);

        // Glowing circular studio platform
        oval.set(cx - platRx, platY - platRy, cx + platRx, platY + platRy);
        platPaint.setShader(new RadialGradient(
                cx, platY, platRx,
                new int[]{
                        Themes.withAlpha(theme.accentPrimary, (int) (78 * pulse)),
                        Themes.withAlpha(theme.panelRgb, 215),
                        Themes.withAlpha(theme.bgBase, 240)
                },
                new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        c.drawOval(oval, platPaint);

        // Outer neon rim
        rimPaint.setStrokeWidth(Math.max(3f, h * 0.01f));
        rimPaint.setColor(Themes.withAlpha(theme.accentPrimary, (int) (185 + 70 * pulse)));
        c.drawOval(oval, rimPaint);

        // Inner secondary neon ring
        float inset = Math.max(7f, platRy * 0.28f);
        oval.inset(inset * 1.4f, inset);
        rimPaint.setStrokeWidth(Math.max(1.8f, h * 0.005f));
        rimPaint.setColor(Themes.withAlpha(theme.accentSecondary, (int) (155 + 80 * pulse)));
        c.drawOval(oval, rimPaint);

        // Extra-large car cutout floating cleanly above platform
        if (carBitmap != null && !carBitmap.isRecycled()) {
            float bw = carBitmap.getWidth();
            float bh = carBitmap.getHeight();
            float maxW = w * 0.96f;
            float maxH = h * 0.78f;
            float scale = Math.min(maxW / bw, maxH / bh);
            float dw = bw * scale;
            float dh = bh * scale;
            float left = cx - dw / 2f;
            float bottom = platY + platRy * 0.42f + floatY;
            float top = bottom - dh;
            dst.set(left, top, left + dw, bottom);
            c.drawBitmap(carBitmap, null, dst, carPaint);
        }
    }
}
