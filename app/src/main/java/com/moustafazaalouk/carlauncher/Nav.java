package com.moustafazaalouk.carlauncher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.provider.MediaStore;
import android.provider.Settings;

import java.util.Locale;

/** Navigation apps, the camera, and the system settings panels, all reached by intent. */
public final class Nav {

    /** Google Maps first, then Waze, then Yandex Maps. */
    private static final String[] NAV_PACKAGES = {
            "com.google.android.apps.maps",
            "com.waze",
            "ru.yandex.yandexmaps",
            "com.yandex.yandexmaps"
    };

    private Nav() {
    }

    public static String resolveNavigation(PackageManager pm) {
        return AppEntry.firstInstalled(pm, NAV_PACKAGES);
    }

    public static String navigationLabel(PackageManager pm, String pkg) {
        if ("com.google.android.apps.maps".equals(pkg)) return "Google Maps";
        if ("com.waze".equals(pkg)) return "Waze";
        if (pkg != null && pkg.startsWith("ru.yandex")) return "Yandex Maps";
        if (pkg != null && pkg.startsWith("com.yandex")) return "Yandex Maps";
        return pkg == null ? null : AppEntry.labelOf(pm, pkg);
    }

    /**
     * Opens the navigation app. With a location it starts guidance to that point;
     * without one it just opens the app rather than inventing a destination.
     */
    public static Intent navigationIntent(PackageManager pm, String pkg, Location location) {
        if (pkg == null) return null;
        if (location != null) {
            double lat = location.getLatitude();
            double lng = location.getLongitude();
            if ("com.google.android.apps.maps".equals(pkg)) {
                String uri = String.format(Locale.US, "geo:%f,%f?q=%f,%f(Here)", lat, lng, lat, lng);
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                i.setPackage(pkg);
                return i;
            }
            if ("com.waze".equals(pkg)) {
                String uri = String.format(Locale.US, "https://waze.com/ul?ll=%f,%f&navigate=yes", lat, lng);
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                i.setPackage(pkg);
                return i;
            }
            String uri = String.format(Locale.US, "geo:%f,%f?q=%f,%f", lat, lng, lat, lng);
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            i.setPackage(pkg);
            return i;
        }
        return launchIntent(pm, pkg);
    }

    public static Intent cameraIntent(PackageManager pm) {
        Intent intent = new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
        if (pm != null && intent.resolveActivity(pm) != null) return intent;
        return null;
    }

    public static Intent launchIntent(PackageManager pm, String pkg) {
        if (pm == null || pkg == null) return null;
        try {
            return pm.getLaunchIntentForPackage(pkg);
        } catch (Exception e) {
            return null;
        }
    }

    public static void openWifiSettings(Context c) {
        try {
            c.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) {
            // some units ship without the settings panel
        }
    }

    public static void openBluetoothSettings(Context c) {
        try {
            c.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) {
            // some units ship without the settings panel
        }
    }
}
