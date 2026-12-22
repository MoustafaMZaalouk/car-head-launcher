package com.moustafazaalouk.carlauncher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Finds the app on this unit that runs CarPlay or Android Auto.
 *
 * This launcher contains no projection code of its own: CarPlay and Android Auto come
 * either from the unit's built-in module (ZLink, CarLetter, AutoKit, CarLink and similar)
 * or from a separate receiver app. All this class does is find that app and open it.
 */
public final class Projection {

    /** Packages seen on Chinese head units, most common first. */
    private static final List<String> KNOWN = Arrays.asList(
            "com.zjinnova.zlink",
            "cn.manstep.phonemirrorBox",
            "net.easyconn.carman",
            "com.suding.speedplay",
            "com.carletter.car",
            "com.google.android.projection.gearhead",
            "com.andrerinas.headunitrevived",
            "gb.xxy.hr");

    /** Package or app-name fragments that mean "this app projects a phone". */
    private static final String[] WORDS = {
            "zlink", "carplay", "autokit", "carlink", "carletter", "easyconn",
            "tlink", "phonelink", "phonemirror", "speedplay", "carbit", "headunit"
    };

    private Projection() {
    }

    public static boolean looksLikeProjection(String pkg, String label) {
        if (pkg == null) return false;
        if (KNOWN.contains(pkg)) return true;
        String lower = pkg.toLowerCase(Locale.ROOT);
        for (String part : lower.split("[._]")) {
            for (String word : WORDS) {
                if (part.startsWith(word)) return true;
            }
        }
        if (label != null) {
            String text = label.toLowerCase(Locale.ROOT);
            for (String word : WORDS) {
                if (text.contains(word)) return true;
            }
        }
        return false;
    }

    /** The package that will be opened: the user's pick if still installed, else the best guess. */
    public static String resolvePackage(Context c, PackageManager pm, List<AppEntry> apps) {
        String chosen = Prefs.projectionPackage(c);
        if (chosen != null) {
            try {
                pm.getPackageInfo(chosen, 0);
                return chosen;
            } catch (Exception ignored) {
                // uninstalled since it was picked; fall through to detection
            }
        }
        for (String pkg : KNOWN) {
            try {
                pm.getPackageInfo(pkg, 0);
                return pkg;
            } catch (Exception ignored) {
                // not installed
            }
        }
        for (AppEntry app : apps) {
            if (looksLikeProjection(app.packageName, app.label)) return app.packageName;
        }
        return null;
    }

    public static Intent launchIntent(PackageManager pm, String pkg) {
        if (pkg == null) return null;
        try {
            return pm.getLaunchIntentForPackage(pkg);
        } catch (Exception e) {
            return null;
        }
    }
}
