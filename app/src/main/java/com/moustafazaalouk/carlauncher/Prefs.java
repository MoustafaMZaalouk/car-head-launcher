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
    private static final String KEY_DARK = "dark_theme";
    private static final String KEY_ACCENT = "accent";
    private static final String KEY_FAVOURITES = "favourites";
    private static final String KEY_DASHBOARD = "dashboard";
    private static final String KEY_LAYOUT = "layout_style";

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

    public static boolean darkTheme(Context c) {
        return sp(c).getBoolean(KEY_DARK, true);
    }

    public static void setDarkTheme(Context c, boolean value) {
        sp(c).edit().putBoolean(KEY_DARK, value).apply();
    }

    /** 0 teal, 1 amber, 2 blue, 3 red. */
    public static int accent(Context c) {
        return sp(c).getInt(KEY_ACCENT, 0);
    }

    public static void setAccent(Context c, int value) {
        sp(c).edit().putInt(KEY_ACCENT, value).apply();
    }

    public static java.util.Set<String> favourites(Context c) {
        java.util.Set<String> stored = sp(c).getStringSet(KEY_FAVOURITES, null);
        if (stored == null) return new java.util.HashSet<>();
        return new java.util.HashSet<>(stored);
    }

    public static void setFavourite(Context c, String pkg, boolean favourite) {
        java.util.Set<String> current = favourites(c);
        if (favourite) current.add(pkg); else current.remove(pkg);
        sp(c).edit().putStringSet(KEY_FAVOURITES, current).apply();
    }

    public static boolean isFavourite(Context c, String pkg) {
        return favourites(c).contains(pkg);
    }

    public static boolean dashboard(Context c) {
        return sp(c).getBoolean(KEY_DASHBOARD, true);
    }

    public static void setDashboard(Context c, boolean value) {
        sp(c).edit().putBoolean(KEY_DASHBOARD, value).apply();
    }

    /** 0 cards, 1 tiles, 2 focus. */
    public static int layoutStyle(Context c) {
        return sp(c).getInt(KEY_LAYOUT, 0);
    }

    public static void setLayoutStyle(Context c, int value) {
        sp(c).edit().putInt(KEY_LAYOUT, Math.max(0, Math.min(2, value))).apply();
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
