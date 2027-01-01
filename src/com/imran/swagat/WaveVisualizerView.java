package com.imran.swagat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

/**
 * Full-screen glowing 3D perspective animated audio wave visualizer ("See your music").
 * Pure native Android Canvas — smooth 60fps on every car head unit.
 */
public class WaveVisualizerView extends View {
    private Themes theme = Themes.ALL[0];
    private boolean playing = true;
    private float phase = 0f;
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public WaveVisualizerView(Context ctx) {
        super(ctx);
        linePaint.setStyle(Paint.Style.STROKE);
        fillPaint.setStyle(Paint.Style.FILL);
    }

    public void setTheme(Themes t) {
        this.theme = t;
        invalidate();
    }

    public void setPlaying(boolean p) {
        this.playing = p;
    }

    public void tick() {
        phase += playing ? 0.085f : 0.025f;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        c.drawColor(theme.bgBase);

        float horizonY = h * 0.52f;
        glowPaint.setShader(new RadialGradient(
                w / 2f, horizonY + h * 0.14f, w * 0.56f,
                new int[]{
                        Themes.withAlpha(theme.accentPrimary, playing ? 72 : 34),
                        Themes.withAlpha(theme.accentSecondary, playing ? 44 : 20),
                        0x00000000
                },
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, glowPaint);

        float beat = playing
                ? 0.72f + 0.28f * (float) (Math.sin(phase * 2.8f) * Math.cos(phase * 1.4f))
                : 0.34f;

        int layers = 8;
        for (int l = 0; l < layers; l++) {
            float depth = l / (float) (layers - 1);
            float baseY = horizonY + depth * (h * 0.42f);
            float amp = (14f + depth * 54f) * beat;
            float freq = 0.0052f + depth * 0.003f;

            path.reset();
            int step = Math.max(12, w / 48);
            for (int x = 0; x <= w + step; x += step) {
                float nx = (x / (float) w) * 2f - 1f;
                float env = 1f - nx * nx * 0.52f;
                float y = baseY - (float) (
                        Math.sin(x * freq + phase * (1.2f + depth * 0.7f) + l * 0.9f) * 0.65
                                + Math.sin(x * freq * 2.1f - phase * 1.7f + l * 1.3f) * 0.35
                ) * amp * env;
                if (x == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }

            linePaint.setStrokeWidth(2f + depth * 3f);
            linePaint.setShader(new LinearGradient(
                    0, baseY, w, baseY,
                    Themes.withAlpha(theme.accentPrimary, (int) (70 + depth * 175)),
                    Themes.withAlpha(theme.accentSecondary, (int) (70 + depth * 175)),
                    Shader.TileMode.CLAMP));
            c.drawPath(path, linePaint);

            path.lineTo(w, h);
            path.lineTo(0, h);
            path.close();
            int fillCol = (l % 2 == 0) ? theme.accentPrimary : theme.accentSecondary;
            fillPaint.setShader(new LinearGradient(
                    0, baseY - amp, 0, h,
                    Themes.withAlpha(fillCol, (int) (18 + depth * 18)),
                    0x00000000, Shader.TileMode.CLAMP));
            c.drawPath(path, fillPaint);
        }
    }
}
