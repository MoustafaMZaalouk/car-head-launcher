package com.moustafazaalouk.carlauncher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** One launchable app, with its icon already loaded so scrolling does not touch the disk. */
public final class AppEntry {

    public final String label;
    public final String packageName;
    public final Drawable icon;

    AppEntry(String label, String packageName, Drawable icon) {
        this.label = label;
        this.packageName = packageName;
        this.icon = icon;
    }

    public static List<AppEntry> load(Context c, PackageManager pm, Locale locale) {
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found;
        try {
            found = pm.queryIntentActivities(main, 0);
        } catch (Exception e) {
            return new ArrayList<>();
        }
        String self = c.getPackageName();
        List<AppEntry> out = new ArrayList<>();
        for (ResolveInfo ri : found) {
            if (ri == null || ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg == null || self.equals(pkg)) continue;
            boolean seen = false;
            for (AppEntry e : out) {
                if (e.packageName.equals(pkg)) {
                    seen = true;
                    break;
                }
            }
            if (seen) continue;
            CharSequence label;
            try {
                label = ri.loadLabel(pm);
            } catch (Exception e) {
                label = null;
            }
            Drawable icon;
            try {
                icon = ri.loadIcon(pm);
            } catch (Exception e) {
                icon = null;
            }
            out.add(new AppEntry(label == null ? pkg : label.toString().trim(), pkg, icon));
        }
        final Collator collator = Collator.getInstance(locale);
        Collections.sort(out, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return collator.compare(a.label, b.label);
            }
        });
        return out;
    }

    /** First installed package from the list, or null. */
    public static String firstInstalled(PackageManager pm, String[] packages) {
        for (String pkg : packages) {
            try {
                pm.getPackageInfo(pkg, 0);
                return pkg;
            } catch (Exception ignored) {
                // not installed
            }
        }
        return null;
    }

    public static String labelOf(PackageManager pm, String pkg) {
        try {
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    public static Drawable iconOf(PackageManager pm, String pkg) {
        try {
            return pm.getApplicationIcon(pkg);
        } catch (Exception e) {
            return null;
        }
    }
}
