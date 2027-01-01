package com.imran.swagat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/**
 * Hardware-accelerated native Speedometer arc gauge + live animated audio waveform.
 */
public class SpeedometerView extends View {
    private Themes theme = Themes.ALL[0];
    private float speedMps = 0f;
    private int speedLimit = 80;
    private boolean playing = false;
    private float wavePhase = 0f;

    private final Paint arcBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcFgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final RectF outerOval = new RectF();

    private static final float[] BARS = {
            0.22f, 0.34f, 0.50f, 0.72f, 0.90f, 0.55f, 0.36f, 0.62f,
            0.84f, 1.00f, 0.70f, 0.42f, 0.58f, 0.88f, 0.66f, 0.40f,
            0.28f, 0.48f, 0.68f, 0.44f, 0.25f
    };

    public SpeedometerView(Context ctx) {
        super(ctx);
        arcBgPaint.setStyle(Paint.Style.STROKE);
        arcBgPaint.setStrokeCap(Paint.Cap.ROUND);
        arcFgPaint.setStyle(Paint.Style.STROKE);
        arcFgPaint.setStrokeCap(Paint.Cap.ROUND);
        textPaint.setTextAlign(Paint.Align.CENTER);
        barPaint.setStyle(Paint.Style.FILL);
    }

    public void setTheme(Themes t) {
        this.theme = t;
        invalidate();
    }

    public void setSpeed(float mps, int limitKmh) {
        this.speedMps = Math.max(0f, mps);
        this.speedLimit = Math.max(20, limitKmh);
        invalidate();
    }

    public void setPlaying(boolean p) {
        this.playing = p;
        invalidate();
    }

    public void tickWave() {
        wavePhase += playing ? 0.26f : 0.06f;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        int kmh = Math.round(speedMps * 3.6f);
        boolean over = kmh > speedLimit;

        float gaugeH = h * 0.66f;
        float cx = w / 2f;
        float cy = gaugeH * 0.56f;
        float r = Math.min(w * 0.37f, gaugeH * 0.44f);

        oval.set(cx - r, cy - r, cx + r, cy + r);
        float outerR = r * 1.18f;
        outerOval.set(cx - outerR, cy - outerR, cx + outerR, cy + outerR);

        // Background track
        arcBgPaint.setStrokeWidth(Math.max(6f, r * 0.13f));
        arcBgPaint.setColor(Themes.withAlpha(theme.textMuted, 60));
        c.drawArc(oval, 140f, 260f, false, arcBgPaint);

        // Active glowing arc
        int colStart = over ? 0xFFFF2E2E : theme.readyColor;
        int colMid = over ? 0xFFFF453A : theme.accentPrimary;
        int colEnd = over ? 0xFFFF6B1A : theme.accentSecondary;
        arcFgPaint.setStrokeWidth(Math.max(4f, r * 0.09f));
        arcFgPaint.setShader(new LinearGradient(
                cx - r, cy, cx + r, cy,
                new int[]{colStart, colMid, colEnd}, null, Shader.TileMode.CLAMP));
        float sweep = kmh == 0 ? 260f : Math.min(260f, Math.max(12f, (kmh / 180f) * 260f));
        c.drawArc(oval, 140f, sweep, false, arcFgPaint);
        arcFgPaint.setShader(null);

        // Side mini-arcs (temp left, fuel right)
        arcFgPaint.setStrokeWidth(Math.max(3f, r * 0.06f));
        arcFgPaint.setColor(over ? 0xFFFF2E2E : theme.readyColor);
        c.drawArc(outerOval, 152f, 44f, false, arcFgPaint);
        arcFgPaint.setColor(theme.accentPrimary);
        c.drawArc(outerOval, 344f, 44f, false, arcFgPaint);

        // Central speed readout
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setColor(over ? 0xFFFF3B30 : theme.textPrimary);
        textPaint.setTextSize(r * 0.88f);
        c.drawText(String.valueOf(kmh), cx, cy + r * 0.20f, textPaint);

        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        textPaint.setColor(theme.textMuted);
        textPaint.setTextSize(r * 0.24f);
        c.drawText("km/h", cx, cy + r * 0.48f, textPaint);

        // Status line
        float statusY = gaugeH + h * 0.02f;
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextSize(Math.max(12f, h * 0.048f));
        if (over) {
            textPaint.setColor(0xFFFF3B30);
            c.drawText("OVER LIMIT (" + speedLimit + ")", cx, statusY, textPaint);
        } else {
            textPaint.setColor(theme.readyColor);
            c.drawText("READY  •  SPORT MODE", cx, statusY, textPaint);
        }

        // GPS m/s -> km/h sub-label
        textPaint.setTypeface(Typeface.MONOSPACE);
        textPaint.setColor(theme.textMuted);
        textPaint.setTextSize(Math.max(10f, h * 0.036f));
        c.drawText(String.format("GPS: %.2f m/s • %d km/h", speedMps, kmh),
                cx, statusY + Math.max(15f, h * 0.052f), textPaint);

        // Animated audio waveform box below
        float boxTop = statusY + Math.max(24f, h * 0.085f);
        float boxBot = h - 6f;
        float boxH = boxBot - boxTop;
        if (boxH > 18f) {
            RectF wf = new RectF(8f, boxTop, w - 8f, boxBot);
            Paint boxP = new Paint(Paint.ANTI_ALIAS_FLAG);
            boxP.setColor(Themes.withAlpha(theme.accentPrimary, theme.isDay ? 18 : 16));
            c.drawRoundRect(wf, 14f, 14f, boxP);

            barPaint.setShader(new LinearGradient(
                    0, boxTop, w, boxBot,
                    theme.accentPrimary, theme.accentSecondary, Shader.TileMode.CLAMP));

            float midY = boxTop + boxH / 2f;
            float gap = (w - 36f) / (float) BARS.length;
            float bw = Math.max(2.5f, gap * 0.56f);
            for (int i = 0; i < BARS.length; i++) {
                float anim = playing
                        ? 0.40f + 0.60f * Math.abs((float) Math.sin(wavePhase + i * 0.55f))
                        : 0.42f + 0.25f * (float) Math.sin(wavePhase + i * 0.4f);
                float bh = Math.max(4f, BARS[i] * boxH * 0.72f * anim);
                float bx = 18f + i * gap;
                c.drawRoundRect(new RectF(bx, midY - bh / 2f, bx + bw, midY + bh / 2f),
                        bw, bw, barPaint);
            }
            barPaint.setShader(null);
        }
    }
}
