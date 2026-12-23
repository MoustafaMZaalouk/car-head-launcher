package com.moustafazaalouk.carlauncher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.cachemanager.CacheManager;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

/**
 * OpenStreetMap screen. Tiles come from the OpenStreetMap tile servers at runtime, so no
 * map data ships in the APK; "Download this area" caches a small radius for offline use.
 */
public class MapActivity extends Activity {

    private static final int REQ_LOCATION = 41;
    private static final double FALLBACK_LAT = 31.2001;
    private static final double FALLBACK_LON = 29.9187;
    private static final int MIN_ZOOM = 11;
    private static final int MAX_ZOOM = 16;

    private Theme theme;
    private MapView map;
    private TextView status;
    private TextView nightButton;
    private MyLocationNewOverlay locationOverlay;
    private boolean night;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        org.osmdroid.config.IConfigurationProvider config = Configuration.getInstance();
        config.load(this, getSharedPreferences("osmdroid", MODE_PRIVATE));
        config.setUserAgentValue(getPackageName());
        config.setTileFileSystemCacheMaxBytes(120L * 1024L * 1024L);
        theme = Theme.of(this);
        Ui.theme(theme);
        night = Prefs.darkTheme(this);
        setContentView(buildRoot());
        hideSystemUi();
        applyNightTint();
        ensureLocation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (map != null) map.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (map != null) map.onPause();
    }

    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    private View buildRoot() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(theme.bg);
        root.setLayoutDirection(Prefs.isRtl(this) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, Ui.dp(this, 12), pad, 0);

        root.addView(buildHeader());

        map = new MapView(this);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.setTilesScaledToDpi(true);
        map.getController().setZoom(13.0);
        map.getController().setCenter(new GeoPoint(FALLBACK_LAT, FALLBACK_LON));
        LinearLayout.LayoutParams mapLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        mapLp.topMargin = Ui.dp(this, 12);
        root.addView(map, mapLp);
        return root;
    }

    private View buildHeader() {
        LinearLayout header = Ui.row(this);
        header.addView(Ui.text(this, res().getString(R.string.map_title), Tokens.TITLE, theme.text, true),
                Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        nightButton = pill(res().getString(R.string.map_night), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                night = !night;
                applyNightTint();
                nightButton.setText(night ? res().getString(R.string.map_night_on)
                        : res().getString(R.string.map_night));
            }
        });
        header.addView(nightButton);

        TextView download = pill(res().getString(R.string.map_download), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseArea();
            }
        });
        LinearLayout.LayoutParams dlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.setMarginStart(Ui.dp(this, 8));
        header.addView(download, dlp);

        TextView done = pill(res().getString(R.string.done), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        LinearLayout.LayoutParams doneLp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        doneLp.setMarginStart(Ui.dp(this, 8));
        header.addView(done, doneLp);

        status = Ui.text(this, "", Tokens.BODY, theme.muted, false);
        LinearLayout wrapper = Ui.column(this);
        wrapper.addView(header);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = Ui.dp(this, 4);
        wrapper.addView(status, statusLp);
        return wrapper;
    }

    private TextView pill(String label, View.OnClickListener listener) {
        TextView t = Ui.text(this, label, Tokens.BODY, theme.text, false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.card(this, theme.surfaceAlt, 12f));
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        t.setOnClickListener(listener);
        return t;
    }

    private android.content.res.Resources res() {
        return Prefs.resources(this);
    }

    private void applyNightTint() {
        if (map == null || map.getOverlayManager() == null) return;
        if (map.getOverlayManager().getTilesOverlay() == null) return;
        if (night) {
            map.getOverlayManager().getTilesOverlay().setColorFilter(
                    new PorterDuffColorFilter(Color.argb(130, 4, 12, 26), PorterDuff.Mode.SRC_ATOP));
        } else {
            map.getOverlayManager().getTilesOverlay().setColorFilter(null);
        }
        map.invalidate();
    }

    private void ensureLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_LOCATION);
            return;
        }
        enableLocation();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_LOCATION) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
                enableLocation();
            } else {
                status.setText(res().getString(R.string.map_no_location));
            }
        }
    }

    private void enableLocation() {
        if (map == null) return;
        if (locationOverlay == null) {
            locationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(this), map);
            map.getOverlays().add(locationOverlay);
        }
        try {
            locationOverlay.enableMyLocation();
        } catch (Exception ignored) {
            // no provider on this unit
        }
        Location last = lastKnown();
        if (last != null) {
            map.getController().animateTo(new GeoPoint(last.getLatitude(), last.getLongitude()));
        }
    }

    private Location lastKnown() {
        try {
            LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (lm == null) return null;
            Location gps = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location net = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (gps == null) return net;
            if (net == null) return gps;
            return gps.getTime() >= net.getTime() ? gps : net;
        } catch (SecurityException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private void chooseArea() {
        final String[] options = {
                res().getString(R.string.map_radius_5),
                res().getString(R.string.map_radius_15),
                res().getString(R.string.map_radius_30)
        };
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(R.string.map_download)
                .setItems(options, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        double km = which == 0 ? 5 : which == 1 ? 15 : 30;
                        downloadArea(km);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void downloadArea(double radiusKm) {
        if (map == null) return;
        GeoPoint center = (GeoPoint) map.getMapCenter();
        if (center == null) return;
        double latDelta = radiusKm / 111.0;
        double lonDelta = radiusKm / (111.0 * Math.max(0.2, Math.cos(Math.toRadians(center.getLatitude()))));
        BoundingBox box = new BoundingBox(
                center.getLatitude() + latDelta,
                center.getLongitude() + lonDelta,
                center.getLatitude() - latDelta,
                center.getLongitude() - lonDelta);
        final CacheManager manager = new CacheManager(map);
        status.setText(res().getString(R.string.map_downloading));
        manager.downloadAreaAsyncNoUI(this, box, MIN_ZOOM, MAX_ZOOM,
                new CacheManager.CacheManagerCallback() {
                    @Override
                    public void onTaskComplete() {
                        status.setText(res().getString(R.string.map_download_done));
                    }

                    @Override
                    public void updateProgress(int progress, int currentZoomLevel,
                                               int zoomMin, int zoomMax) {
                        status.setText(Tokens.latinDigits(res().getString(R.string.map_progress, progress,
                                currentZoomLevel)));
                    }

                    @Override
                    public void downloadStarted() {
                        status.setText(res().getString(R.string.map_downloading));
                    }

                    @Override
                    public void setPossibleTilesInArea(int total) {
                        status.setText(Tokens.latinDigits(res().getString(R.string.map_tiles, total)));
                    }

                    @Override
                    public void onTaskFailed(int errors) {
                        status.setText(res().getString(R.string.map_download_failed, errors));
                        Toast.makeText(MapActivity.this,
                                res().getString(R.string.map_download_failed, errors),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
