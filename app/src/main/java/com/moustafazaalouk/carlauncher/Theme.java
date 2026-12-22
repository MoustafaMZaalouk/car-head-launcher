package com.moustafazaalouk.carlauncher;

import android.content.Context;
import android.graphics.Color;

/** Dark and light palettes with four accent colours, resolved once per screen build. */
public final class Theme {

    private static final int[] ACCENTS = {0xFF37C8B4, 0xFFF0A03A, 0xFF4C9EF5, 0xFFE2604F};

    public final boolean dark;
    public final int bg;
    public final int surface;
    public final int surfaceAlt;
    public final int text;
    public final int muted;
    public final int accent;
    public final int accentDim;
    public final int scrim;

    private Theme(boolean dark, int bg, int surface, int surfaceAlt, int text, int muted,
                  int accent, int accentDim, int scrim) {
        this.dark = dark;
        this.bg = bg;
        this.surface = surface;
        this.surfaceAlt = surfaceAlt;
        this.text = text;
        this.muted = muted;
        this.accent = accent;
        this.accentDim = accentDim;
        this.scrim = scrim;
    }

    public static Theme of(Context c) {
        int index = Math.max(0, Math.min(ACCENTS.length - 1, Prefs.accent(c)));
        int accent = ACCENTS[index];
        if (Prefs.darkTheme(c)) {
            return new Theme(true, 0xFF0E1216, 0xFF1A2027, 0xFF232C34, 0xFFECF2F6, 0xFF8C9BA6,
                    accent, blend(accent, 0xFF0E1216, 0.30f), 0x66000000);
        }
        return new Theme(false, 0xFFF2F5F7, 0xFFFFFFFF, 0xFFE6ECF1, 0xFF11181E, 0xFF5A6A76,
                accent, blend(accent, 0xFFFFFFFF, 0.20f), 0x22000000);
    }

    public static int accentAt(int index) {
        return ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, index))];
    }

    public static int accentCount() {
        return ACCENTS.length;
    }

    private static int blend(int fg, int bg, float alpha) {
        int r = Math.round(Color.red(fg) * alpha + Color.red(bg) * (1f - alpha));
        int g = Math.round(Color.green(fg) * alpha + Color.green(bg) * (1f - alpha));
        int b = Math.round(Color.blue(fg) * alpha + Color.blue(bg) * (1f - alpha));
        return Color.rgb(r, g, b);
    }
}
