package com.moustafazaalouk.carlauncher;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.text.TextUtils;
import android.view.View;

import java.util.Locale;

/** Small, synchronous settings store. Nothing here starts work in the background. */
public final class Prefs {

    private static final String FILE = "launcher";
    private static final String KEY_LANG = "lang";
    private static final String KEY_CLOCK24 = "clock24";
    private static final String KEY_PROJECTION = "projection_pkg";

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** "" means "follow the system language"; otherwise "ar" or "en". */
    public static String language(Context c) {
        return sp(c).getString(KEY_LANG, "");
    }

    public static void setLanguage(Context c, String lang) {
        sp(c).edit().putString(KEY_LANG, lang == null ? "" : lang).apply();
    }

    public static boolean clock24(Context c) {
        return sp(c).getBoolean(KEY_CLOCK24, true);
    }

    public static void setClock24(Context c, boolean value) {
        sp(c).edit().putBoolean(KEY_CLOCK24, value).apply();
    }

    /** Package of the projection app the user picked, or null to auto-detect. */
    public static String projectionPackage(Context c) {
        return sp(c).getString(KEY_PROJECTION, null);
    }

    public static void setProjectionPackage(Context c, String pkg) {
        sp(c).edit().putString(KEY_PROJECTION, pkg).apply();
    }

    public static Locale locale(Context c) {
        String lang = language(c);
        if (lang != null && !lang.isEmpty()) {
            return new Locale(lang);
        }
        return Locale.getDefault();
    }

    public static boolean isRtl(Context c) {
        return TextUtils.getLayoutDirectionFromLocale(locale(c)) == View.LAYOUT_DIRECTION_RTL;
    }

    /**
     * Resources for the chosen language. The system configuration is left alone, so a
     * language switch here never changes the rest of the head unit.
     */
    public static Resources resources(Context base) {
        String lang = language(base);
        if (lang == null || lang.isEmpty()) {
            return base.getResources();
        }
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(new Locale(lang));
        return base.createConfigurationContext(cfg).getResources();
    }
}
