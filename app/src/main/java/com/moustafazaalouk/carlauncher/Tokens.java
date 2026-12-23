package com.moustafazaalouk.carlauncher;

import android.content.Context;
import android.graphics.Typeface;

/**
 * The design system: one type scale, one spacing rhythm, three radii, one elevation model.
 * Every screen takes its numbers from here so the app reads as one product.
 */
public final class Tokens {

    /** Type scale, in sp. */
    public static final float DISPLAY = 76f;
    public static final float TITLE = 26f;
    public static final float HEADING = 19f;
    public static final float BODY = 15f;
    public static final float CAPTION = 13f;
    public static final float LABEL = 11f;

    /** Spacing, on a 4dp sub-grid inside an 8dp rhythm. */
    public static final int S1 = 4;
    public static final int S2 = 8;
    public static final int S3 = 12;
    public static final int S4 = 16;
    public static final int S5 = 24;
    public static final int S6 = 32;

    /** Radii. */
    public static final float R_DOT = 4f;
    public static final float R_SMALL = 12f;
    public static final float R_CARD = 20f;

    /** The single elevation model: a flat surface with a hairline edge, no shadows. */
    public static final float HAIRLINE_DP = 1f;

    /** Component sizes, in dp. */
    public static final int TOUCH = 56;   // minimum touch target on a car screen
    public static final int KEY = 52;     // icon button
    public static final int ICON = 44;    // app icon inside a card
    public static final int ART = 64;     // album art
    public static final int CARD_H = 96;  // projection / navigation card height

    private Tokens() {
    }

    public static Typeface typeface(Context c, boolean display, boolean strong) {
        boolean rtl = Prefs.isRtl(c);
        if (rtl) {
            // Arabic has no case and light weights get muddy on a head unit, so keep one
            // weight family for Arabic and let size carry the hierarchy.
            return Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL);
        }
        if (display) return Typeface.create("sans-serif-light", Typeface.NORMAL);
        return Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL);
    }

    /**
     * Latin digits everywhere. Android formats Arabic locales with Arabic-Indic digits,
     * which would give a clock reading in Arabic-Indic digits next to a speed of 42; Egypt writes numbers
     * with Latin digits, so every number goes through here.
     */
    public static String latinDigits(String value) {
        if (value == null) return null;
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch >= '\u0660' && ch <= '\u0669') {
                out.append((char) ('0' + (ch - '\u0660')));
            } else if (ch >= '\u06F0' && ch <= '\u06F9') {
                out.append((char) ('0' + (ch - '\u06F0')));
            } else {
                out.append(ch);
            }
        }
        return out.toString();
    }
}
