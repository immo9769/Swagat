package com.imran.swagat;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

/**
 * Pure-Java 6-theme engine matching the Electro UI specification.
 * Compatible with Android API 23+ (no WebView or AndroidX required).
 */
public final class Themes {
    public final String id;
    public final String name;
    public final String shortName;
    public final boolean isDay;
    public final int bgBase;
    public final int panelRgb;
    public final int accentPrimary;
    public final int accentSecondary;
    public final int textPrimary;
    public final int textMuted;
    public final int readyColor;
    public final int sportColor;

    public Themes(String id, String name, String shortName, boolean isDay,
                  int bgBase, int panelRgb, int accentPrimary, int accentSecondary,
                  int textPrimary, int textMuted, int readyColor, int sportColor) {
        this.id = id;
        this.name = name;
        this.shortName = shortName;
        this.isDay = isDay;
        this.bgBase = bgBase;
        this.panelRgb = panelRgb;
        this.accentPrimary = accentPrimary;
        this.accentSecondary = accentSecondary;
        this.textPrimary = textPrimary;
        this.textMuted = textMuted;
        this.readyColor = readyColor;
        this.sportColor = sportColor;
    }

    public static final Themes[] ALL = new Themes[]{
            new Themes("electro", "Electro Neon", "Electro", false,
                    0xFF080E1A, 0xFF10192B, 0xFF00E5FF, 0xFFA855F7,
                    0xFFF8FAFC, 0xFF94A3B8, 0xFF22C55E, 0xFFF43F5E),
            new Themes("crimson", "Racing Crimson", "Crimson", false,
                    0xFF0E0808, 0xFF1C1212, 0xFFFF2E2E, 0xFFFF6B1A,
                    0xFFF8FAFC, 0xFFB8A0A0, 0xFFFF6B1A, 0xFFFF2E2E),
            new Themes("emerald", "Emerald Cyber", "Emerald", false,
                    0xFF06120E, 0xFF0D211B, 0xFF00E676, 0xFFAEEA00,
                    0xFFECFDF5, 0xFF86EFAC, 0xFF00E676, 0xFFAEEA00),
            new Themes("amber", "Amber Gold", "Amber", false,
                    0xFF0F0D0A, 0xFF1D1912, 0xFFF59E0B, 0xFFFDE68A,
                    0xFFFFFBEB, 0xFFD6C49E, 0xFF34D399, 0xFFF59E0B),
            new Themes("arctic", "Arctic Ice", "Arctic", true,
                    0xFFE6F0F7, 0xFFFFFFFF, 0xFF0284C7, 0xFF38BDF8,
                    0xFF0F172A, 0xFF475569, 0xFF059669, 0xFF0284C7),
            new Themes("aurora", "Aurora Glass", "Aurora", false,
                    0xFF060D18, 0xFF122034, 0xFF38F6FF, 0xFFA78BFA,
                    0xFFF1F5F9, 0xFF94B3C9, 0xFF4ADE80, 0xFFC084FC)
    };

    public static Themes byId(String id) {
        if (id != null) {
            for (Themes t : ALL) {
                if (t.id.equals(id)) return t;
            }
        }
        return ALL[0];
    }

    public static int withAlpha(int color, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public GradientDrawable glassCard(float radiusPx, int opacityPct, int strokePx, int strokeColor) {
        int a = Math.round(255f * Math.max(30, Math.min(95, opacityPct)) / 100f);
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        withAlpha(panelRgb, Math.min(255, a + 16)),
                        withAlpha(panelRgb, a)
                });
        d.setCornerRadius(radiusPx);
        d.setStroke(strokePx, strokeColor);
        return d;
    }

    public GradientDrawable pill(float radiusPx, boolean active, int opacityPct) {
        int a = Math.round(255f * Math.max(35, Math.min(95, opacityPct)) / 100f);
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(radiusPx);
        if (active) {
            d.setColor(withAlpha(accentPrimary, isDay ? 42 : 54));
            d.setStroke(3, accentPrimary);
        } else {
            d.setColor(withAlpha(panelRgb, a));
            d.setStroke(2, withAlpha(accentPrimary, isDay ? 65 : 58));
        }
        return d;
    }

    public GradientDrawable gradientButton(float radiusPx) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{accentPrimary, accentSecondary});
        d.setCornerRadius(radiusPx);
        return d;
    }
}
