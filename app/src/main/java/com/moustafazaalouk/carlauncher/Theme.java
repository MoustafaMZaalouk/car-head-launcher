package com.moustafazaalouk.carlauncher;

import android.content.Context;
import android.graphics.Color;

/** Two restrained palettes and four accents. Everything else comes from {@link Tokens}. */
public final class Theme {

    private static final int[] ACCENTS = {0xFF2FD3B5, 0xFFF2A33C, 0xFF5AA9F8, 0xFFF26D5B};

    public final boolean dark;
    public final int bg;
    public final int surface;
    public final int surfaceAlt;
    public final int text;
    public final int muted;
    public final int accent;
    public final int accentDim;
    public final int hairline;

    private Theme(boolean dark, int bg, int surface, int surfaceAlt, int text, int muted,
                  int accent, int accentDim, int hairline) {
        this.dark = dark;
        this.bg = bg;
        this.surface = surface;
        this.surfaceAlt = surfaceAlt;
        this.text = text;
        this.muted = muted;
        this.accent = accent;
        this.accentDim = accentDim;
        this.hairline = hairline;
    }

    public static Theme of(Context c) {
        int index = Math.max(0, Math.min(ACCENTS.length - 1, Prefs.accent(c)));
        int accent = ACCENTS[index];
        if (Prefs.darkTheme(c)) {
            return new Theme(true,
                    0xFF0B0F13,   // bg: deep, not washed out in daylight
                    0xFF141A20,   // surface
                    0xFF1D252C,   // surfaceAlt
                    0xFFF2F6F9,   // text
                    0xFF94A3B0,   // muted
                    accent,
                    blend(accent, 0xFF0B0F13, 0.26f),
                    0x1FFFFFFF);  // hairline, 12% white
        }
        return new Theme(false,
                0xFFEEF2F5,
                0xFFFFFFFF,
                0xFFE3E9EE,
                0xFF0E141A,
                0xFF55636E,
                accent,
                blend(accent, 0xFFFFFFFF, 0.18f),
                0x1F000000);
    }

    public static int accentAt(int index) {
        return ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, index))];
    }

    public static int accentCount() {
        return ACCENTS.length;
    }

    private static int blend(int fg, int bg, float alpha) {
        int r = Math.round(Color.red(fg) * alpha + Color.red(bg) * (1 - alpha));
        int g = Math.round(Color.green(fg) * alpha + Color.green(bg) * (1 - alpha));
        int b = Math.round(Color.blue(fg) * alpha + Color.blue(bg) * (1 - alpha));
        return Color.rgb(r, g, b);
    }
}
