package com.moustafazaalouk.carlauncher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The home screen. Two swipeable pages, a dashboard strip, media keys, and the projection
 * and navigation apps the unit already has. No services, no receivers; the only repeating
 * work is a clock tick and, while a screen is in front, a media poll and a sensor listener.
 */
public class LauncherActivity extends Activity implements SensorEventListener {

    private static final int REQ_LOCATION = 11;
    private static final int REQ_WRITE_SETTINGS = 12;

    private Theme theme;
    private Resources res;
    private String appliedState;

    private TextView timeView;
    private TextView dateView;
    private TextView speedView;
    private TextView headingView;
    private LinearLayout projectionCard;
    private LinearLayout navCard;
    private ImageView artView;
    private TextView trackView;
    private TextView artistView;
    private TextView mediaHint;
    private LinearLayout favouritesStrip;
    private HorizontalScrollView pager;
    private LinearLayout dots;
    private GridView grid;
    private SeekBar brightnessBar;
    private SeekBar volumeBar;

    private final List<AppEntry> apps = new ArrayList<>();
    private AppAdapter adapter;
    private int pageWidth;

    private SensorManager sensors;
    private Sensor rotationSensor;
    private float heading = -1f;
    private Location lastLocation;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            updateMedia();
            handler.postDelayed(this, 3000L);
        }
    };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        theme = Theme.of(this);
        Ui.theme(theme);
        // Testing hook: lets an explicit intent pin the UI language, so a screenshot run
        // can capture Arabic without rebooting the device.
        if (saved == null && getIntent() != null && getIntent().hasExtra("lang")) {
            Prefs.setLanguage(this, getIntent().getStringExtra("lang"));
        }
        if (saved == null && getIntent() != null && getIntent().hasExtra("layout")) {
            Prefs.setLayoutStyle(this, getIntent().getIntExtra("layout", 0));
        }
        res = Prefs.resources(this);
        appliedState = stateKey();
        pageWidth = getResources().getDisplayMetrics().widthPixels;
        setContentView(buildRoot());
        hideSystemUi();
        applyWindowBrightness();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        if (!stateKey().equals(appliedState)) {
            recreate();
            return;
        }
        reloadApps();
        refreshProjection();
        refreshNavigation();
        updateClock();
        updateMedia();
        startSensors();
        updateLocation();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 3000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
        stopSensors();
    }

    private String stateKey() {
        return Prefs.language(this) + "|" + Prefs.clock24(this) + "|" + Prefs.darkTheme(this)
                + "|" + Prefs.accent(this) + "|" + Prefs.dashboard(this);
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

    // ------------------------------------------------------------- layout

    private View buildRoot() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(theme.bg);
        root.setLayoutDirection(Prefs.isRtl(this) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int hPad = Ui.dp(this, 24);
        root.setPadding(hPad, Ui.dp(this, 16), hPad, Ui.dp(this, 8));
        // Pages are exactly as wide as the pager's viewport, or the right edge clips.
        pageWidth = getResources().getDisplayMetrics().widthPixels - 2 * hPad;

        root.addView(buildHeader());
        root.addView(buildPager(), Ui.fillWeighted(1f));
        root.addView(buildFooter());
        return root;
    }

    private View buildHeader() {
        LinearLayout header = Ui.row(this);
        boolean slim = Prefs.layoutStyle(this) != 0;

        LinearLayout clockBox = Ui.column(this);
        int heightDp = getResources().getConfiguration().screenHeightDp;
        if (heightDp <= 0) heightDp = 600;
        float clockSp = Math.max(44f, Math.min(Tokens.DISPLAY, heightDp * 0.15f));
        float dateSp = Math.max(Tokens.CAPTION, Math.min(Tokens.HEADING, heightDp * 0.032f));
        timeView = Ui.text(this, "--:--", clockSp, theme.text, true);
        dateView = Ui.text(this, "", dateSp, theme.muted, false);
        clockBox.addView(timeView);
        LinearLayout.LayoutParams dateLp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        dateLp.topMargin = Ui.dp(this, 0);
        clockBox.addView(dateView, dateLp);
        if (slim) {
            clockBox.setVisibility(View.INVISIBLE);
            timeView = null;
            dateView = null;
        }
        header.addView(clockBox, Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (Prefs.dashboard(this) && !slim) {
            LinearLayout dashboard = Ui.row(this);
            speedView = chip("0 km/h", 15f);
            headingView = chip("--", 15f);
            dashboard.addView(speedView);
            LinearLayout.LayoutParams hl = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            hl.setMarginStart(Ui.dp(this, 8));
            dashboard.addView(headingView, hl);
            LinearLayout.LayoutParams dl = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            dl.setMarginEnd(Ui.dp(this, 8));
            header.addView(dashboard, dl);
        }

        ImageButton mapButton = Ui.key(this, R.drawable.ic_map, res.getString(R.string.map_title),
                theme.muted, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(LauncherActivity.this, MapActivity.class));
                    }
                });
        int keySize = Ui.dp(this, Tokens.KEY);
        header.addView(mapButton, Ui.lp(keySize, keySize));

        ImageButton settings = Ui.key(this, R.drawable.ic_settings,
                res.getString(R.string.settings), theme.muted, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(LauncherActivity.this, SettingsActivity.class));
                    }
                });
        LinearLayout.LayoutParams settingsLp = Ui.lp(keySize, keySize);
        settingsLp.setMarginStart(Ui.dp(this, 8));
        header.addView(settings, settingsLp);

        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headerLp.bottomMargin = Ui.dp(this, 12);
        header.setLayoutParams(headerLp);
        return header;
    }

    private TextView chip(String label, float sp) {
        TextView t = Ui.text(this, label, sp, theme.text, false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.card(this, theme.surfaceAlt, 12f));
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        return t;
    }

    private View buildPager() {
        pager = new HorizontalScrollView(this);
        pager.setHorizontalScrollBarEnabled(false);
        pager.setFillViewport(true);

        LinearLayout pages = Ui.row(this);
        pages.addView(buildHomePage(), new LinearLayout.LayoutParams(pageWidth,
                ViewGroup.LayoutParams.MATCH_PARENT));
        pages.addView(buildAppsPage(), new LinearLayout.LayoutParams(pageWidth,
                ViewGroup.LayoutParams.MATCH_PARENT));
        pager.addView(pages, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));

        pager.setOnTouchListener(new View.OnTouchListener() {
            private float startX;

            @Override
            public boolean onTouch(View v, android.view.MotionEvent event) {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    startX = event.getX();
                } else if (event.getAction() == android.view.MotionEvent.ACTION_UP) {
                    float delta = event.getX() - startX;
                    int page = pager.getScrollX() > pageWidth / 2 ? 1 : 0;
                    if (Math.abs(delta) > Ui.dp(LauncherActivity.this, 48)) {
                        page = delta < 0 ? 1 : 0;
                    }
                    snapTo(page);
                }
                return false;
            }
        });
        return pager;
    }

    private void snapTo(int page) {
        pager.smoothScrollTo(page * pageWidth, 0);
        updateDots(page);
    }

    private void updateDots(int page) {
        if (dots == null) return;
        for (int i = 0; i < dots.getChildCount(); i++) {
            View dot = dots.getChildAt(i);
            dot.setBackground(Ui.card(this, i == page ? theme.accent : theme.surfaceAlt, 4f));
        }
    }

    private View buildHomePage() {
        int style = Prefs.layoutStyle(this);
        if (style == 1) return buildTilesPage();
        if (style == 2) return buildFocusPage();
        return buildCardsPage();
    }

    private View buildCardsPage() {
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setLayoutDirection(Prefs.isRtl(this) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        LinearLayout page = Ui.column(this);
        int p = Ui.dp(this, 0);
        page.setPadding(p, 0, p, Ui.dp(this, 8));

        page.addView(buildProjectionCard());
        page.addView(buildNavCard());
        page.addView(buildNowPlayingCard());
        page.addView(buildFavouritesStrip());

        scroll.addView(page, new android.widget.ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }

    private View buildProjectionCard() {
        projectionCard = Ui.row(this);
        projectionCard.setBackground(Ui.card(this, theme.surface, 20f));
        int p = Ui.dp(this, 16);
        projectionCard.setPadding(p, p, p, p);
        projectionCard.setClickable(true);
        projectionCard.setFocusable(true);
        projectionCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openProjection();
            }
        });
        projectionCard.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                startActivity(new Intent(LauncherActivity.this, SettingsActivity.class)
                        .putExtra(SettingsActivity.EXTRA_PICK_PROJECTION, true));
                return true;
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, Tokens.CARD_H));
        lp.bottomMargin = Ui.dp(this, 8);
        projectionCard.setLayoutParams(lp);
        return projectionCard;
    }

    private View buildNavCard() {
        navCard = Ui.row(this);
        navCard.setBackground(Ui.card(this, theme.surface, 20f));
        int p = Ui.dp(this, 16);
        navCard.setPadding(p, p, p, p);
        navCard.setClickable(true);
        navCard.setFocusable(true);
        navCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openNavigation();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, Tokens.CARD_H));
        lp.bottomMargin = Ui.dp(this, 8);
        navCard.setLayoutParams(lp);
        return navCard;
    }

    private View buildNowPlayingCard() {
        LinearLayout card = Ui.row(this);
        card.setBackground(Ui.card(this, theme.surface, 20f));
        int p = Ui.dp(this, 16);
        card.setPadding(p, p, p, p);

        artView = new ImageView(this);
        artView.setBackground(Ui.card(this, theme.surfaceAlt, 12f));
        artView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        int artSize = Ui.dp(this, Tokens.ART);
        card.addView(artView, Ui.lp(artSize, artSize));

        LinearLayout texts = Ui.column(this);
        LinearLayout.LayoutParams textsLp = Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textsLp.setMarginStart(Ui.dp(this, 12));
        texts.setLayoutParams(textsLp);
        texts.addView(Ui.label(this, res.getString(R.string.media_title), theme.muted));
        trackView = Ui.text(this, "", Tokens.HEADING, theme.text, false);
        trackView.setMaxLines(1);
        trackView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        artistView = Ui.text(this, "", Tokens.BODY, theme.muted, false);
        artistView.setMaxLines(1);
        artistView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mediaHint = Ui.text(this, res.getString(R.string.media_grant), Tokens.CAPTION, theme.accent, false);
        mediaHint.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(Media.accessSettingsIntent());
                } catch (Exception ignored) {
                    // settings screen missing on some units
                }
            }
        });
        texts.addView(trackView);
        texts.addView(artistView);
        texts.addView(mediaHint);
        card.addView(texts);

        LinearLayout buttons = Ui.row(this);
        int size = Ui.dp(this, Tokens.KEY);
        buttons.addView(mediaKey(R.drawable.ic_prev, R.string.prev_track,
                android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS, size, 0));
        buttons.addView(mediaKey(R.drawable.ic_play, R.string.play_pause,
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, size, 8));
        buttons.addView(mediaKey(R.drawable.ic_next, R.string.next_track,
                android.view.KeyEvent.KEYCODE_MEDIA_NEXT, size, 8));
        card.addView(buttons);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        card.setLayoutParams(lp);
        return card;
    }

    private View mediaKey(int icon, final int description, final int keyCode, int size, int marginStartDp) {
        ImageButton b = Ui.key(this, icon, res.getString(description), theme.text,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        onMediaKey(keyCode);
                    }
                });
        b.setTag(keyCode);
        LinearLayout.LayoutParams lp = Ui.lp(size, size);
        lp.setMarginStart(Ui.dp(this, marginStartDp));
        b.setLayoutParams(lp);
        return b;
    }

    private View buildFavouritesStrip() {
        LinearLayout wrapper = Ui.column(this);
        LinearLayout labelRow = Ui.row(this);
        labelRow.addView(Ui.label(this, res.getString(R.string.favourites), theme.muted));
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.bottomMargin = Ui.dp(this, 4);
        wrapper.addView(labelRow, labelLp);

        favouritesStrip = Ui.row(this);
        wrapper.addView(favouritesStrip);
        return wrapper;
    }

    private View buildAppsPage() {
        LinearLayout page = Ui.column(this);
        int p = Ui.dp(this, 0);
        page.setPadding(p, 0, p, 0);

        LinearLayout labelRow = Ui.row(this);
        labelRow.addView(Ui.label(this, res.getString(R.string.apps_title), theme.muted),
                Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        labelRow.addView(Ui.text(this, res.getString(R.string.apps_pin_hint), Tokens.CAPTION, theme.muted, false));
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.bottomMargin = Ui.dp(this, 4);
        page.addView(labelRow, labelLp);

        grid = new GridView(this);
        grid.setNumColumns(columnCount());
        grid.setVerticalSpacing(Ui.dp(this, 4));
        grid.setHorizontalSpacing(Ui.dp(this, 0));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(android.R.color.transparent);
        grid.setClipToPadding(false);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < apps.size()) {
                    launch(apps.get(position).packageName);
                }
            }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                if (position < 0 || position >= apps.size()) return false;
                AppEntry app = apps.get(position);
                boolean nowFavourite = !Prefs.isFavourite(LauncherActivity.this, app.packageName);
                Prefs.setFavourite(LauncherActivity.this, app.packageName, nowFavourite);
                Toast.makeText(LauncherActivity.this,
                        res.getString(nowFavourite ? R.string.pinned : R.string.unpinned,
                                app.label), Toast.LENGTH_SHORT).show();
                reloadApps();
                return true;
            }
        });
        adapter = new AppAdapter();
        grid.setAdapter(adapter);
        page.addView(grid, Ui.fillWeighted(1f));
        return page;
    }

    private View buildFooter() {
        LinearLayout footer = Ui.row(this);
        LinearLayout.LayoutParams footerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footerLp.topMargin = Ui.dp(this, 8);
        footer.setLayoutParams(footerLp);

        dots = Ui.row(this);
        for (int i = 0; i < 2; i++) {
            final int page = i;
            View dot = new View(this);
            dot.setBackground(Ui.card(this, i == 0 ? theme.accent : theme.surfaceAlt, 4f));
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    snapTo(page);
                }
            });
            LinearLayout.LayoutParams dotLp = Ui.lp(Ui.dp(this, 8), Ui.dp(this, 8));
            dotLp.setMarginEnd(Ui.dp(this, 4));
            dots.addView(dot, dotLp);
        }
        LinearLayout.LayoutParams dotsLp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        dotsLp.setMarginEnd(Ui.dp(this, 12));
        footer.addView(dots, dotsLp);

        footer.addView(seekBox(R.string.brightness, true), Ui.weighted(
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        footer.addView(seekBox(R.string.volume, false), Ui.weighted(
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        footer.addView(pill(R.string.music_title, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LauncherActivity.this, MusicActivity.class));
            }
        }));
        footer.addView(pill(R.string.wifi, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Nav.openWifiSettings(LauncherActivity.this);
            }
        }));
        footer.addView(pill(R.string.bluetooth, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LauncherActivity.this, BluetoothActivity.class));
            }
        }));
        if (Nav.cameraIntent(getPackageManager()) != null) {
            footer.addView(pill(R.string.camera, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        startActivity(Nav.cameraIntent(getPackageManager()));
                    } catch (Exception ignored) {
                        // camera app refused the intent
                    }
                }
            }));
        }
        return footer;
    }

    private View seekBox(int labelRes, final boolean brightness) {
        LinearLayout box = Ui.column(this);
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        boxLp.setMarginEnd(Ui.dp(this, 16));
        box.setLayoutParams(boxLp);
        box.addView(Ui.label(this, res.getString(labelRes), theme.muted));

        SeekBar bar = new SeekBar(this);
        bar.setProgressTintList(ColorStateList.valueOf(theme.accent));
        bar.setThumbTintList(ColorStateList.valueOf(theme.accent));
        bar.setMax(100);
        if (brightness) {
            brightnessBar = bar;
            bar.setProgress(currentBrightness());
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int value, boolean fromUser) {
                    if (fromUser) applyBrightness(value);
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                }
            });
        } else {
            volumeBar = bar;
            final AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (audio != null) {
                int max = Math.max(1, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                bar.setProgress(Math.round(100f * audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max));
            }
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int value, boolean fromUser) {
                    if (!fromUser) return;
                    AudioManager manager = (AudioManager) getSystemService(AUDIO_SERVICE);
                    if (manager == null) return;
                    int max = Math.max(1, manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                    manager.setStreamVolume(AudioManager.STREAM_MUSIC,
                            Math.round(value * max / 100f), 0);
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                }
            });
        }
        box.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 32)));
        return box;
    }

    private TextView pill(int labelRes, View.OnClickListener listener) {
        TextView t = Ui.text(this, res.getString(labelRes), Tokens.CAPTION, theme.text, false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.card(this, theme.surfaceAlt, 12f));
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        t.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(Ui.dp(this, 8));
        t.setLayoutParams(lp);
        return t;
    }

    private int columnCount() {
        int widthDp = getResources().getConfiguration().screenWidthDp;
        if (widthDp <= 0) widthDp = 800;
        return Math.max(4, Math.min(8, widthDp / 110));
    }

    // ------------------------------------------------------------- layout variants

    private LinearLayout tile(int fill) {
        LinearLayout t = Ui.column(this);
        t.setBackground(Ui.card(this, fill, Tokens.R_CARD));
        int p = Ui.dp(this, Tokens.S4);
        t.setPadding(p, p, p, p);
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    private LinearLayout.LayoutParams tileLp(int weight, int marginStart) {
        // height must be MATCH_PARENT: a tile inside a horizontal row takes the row's height
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, weight);
        lp.setMarginStart(Ui.dp(this, marginStart));
        lp.bottomMargin = Ui.dp(this, Tokens.S3);
        return lp;
    }

    private View iconTile(int icon, String label, String value, View.OnClickListener listener) {
        LinearLayout t = tile(theme.surface);
        ImageView image = new ImageView(this);
        image.setImageResource(icon);
        image.setColorFilter(theme.accent);
        t.addView(image, Ui.lp(Ui.dp(this, 28), Ui.dp(this, 28)));
        TextView title = Ui.text(this, label, Tokens.HEADING, theme.text, false);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(this, Tokens.S2);
        t.addView(title, titleLp);
        if (value != null) {
            TextView sub = Ui.text(this, value, Tokens.CAPTION, theme.muted, false);
            Ui.ellipsize(sub);
            t.addView(sub);
        }
        t.setOnClickListener(listener);
        return t;
    }

    private View buildTilesPage() {
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), Ui.dp(this, 4));

        LinearLayout row1 = Ui.row(this);
        LinearLayout clockTile = tile(theme.surface);
        clockTile.addView(Ui.label(this, res.getString(R.string.app_name), theme.accent));
        int heightDp = getResources().getConfiguration().screenHeightDp;
        if (heightDp <= 0) heightDp = 600;
        timeView = Ui.text(this, "--:--",
                Math.max(44f, Math.min(Tokens.DISPLAY, heightDp * 0.14f)), theme.text, true);
        dateView = Ui.text(this, "", Tokens.CAPTION, theme.muted, false);
        LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        timeLp.topMargin = Ui.dp(this, Tokens.S1);
        clockTile.addView(timeView, timeLp);
        clockTile.addView(dateView);
        row1.addView(clockTile, tileLp(2, 0));

        LinearLayout dashTile = tile(theme.surfaceAlt);
        dashTile.addView(Ui.label(this, res.getString(R.string.dashboard), theme.muted));
        speedView = Ui.text(this, "-- km/h", Tokens.TITLE, theme.text, true);
        headingView = Ui.text(this, "--", Tokens.HEADING, theme.muted, false);
        LinearLayout.LayoutParams speedLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        speedLp.topMargin = Ui.dp(this, Tokens.S2);
        dashTile.addView(speedView, speedLp);
        dashTile.addView(headingView);
        row1.addView(dashTile, tileLp(1, Tokens.S3));
        page.addView(row1, Ui.fillWeighted(1f));

        LinearLayout row2 = Ui.row(this);
        PackageManager pm = getPackageManager();
        String projectionPkg = Projection.resolvePackage(this, pm, apps);
        row2.addView(iconTile(R.drawable.ic_nav,
                res.getString(R.string.projection_title),
                projectionPkg == null ? res.getString(R.string.projection_none)
                        : AppEntry.labelOf(pm, projectionPkg),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openProjection();
                    }
                }), tileLp(1, 0));
        String navPkg = Nav.resolveNavigation(pm);
        row2.addView(iconTile(R.drawable.ic_map,
                res.getString(R.string.nav_title),
                navPkg == null ? res.getString(R.string.nav_none) : Nav.navigationLabel(pm, navPkg),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openNavigation();
                    }
                }), tileLp(1, Tokens.S3));
        row2.addView(iconTile(R.drawable.ic_play, res.getString(R.string.music_title),
                res.getString(R.string.music_open), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(LauncherActivity.this, MusicActivity.class));
                    }
                }), tileLp(1, Tokens.S3));
        page.addView(row2, Ui.fillWeighted(1f));

        LinearLayout row3 = Ui.row(this);
        row3.addView(iconTile(R.drawable.ic_map, res.getString(R.string.map_title), null,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(LauncherActivity.this, MapActivity.class));
                    }
                }), tileLp(1, 0));
        row3.addView(iconTile(R.drawable.ic_bluetooth, res.getString(R.string.bluetooth),
                Bt.enabled() ? res.getString(R.string.bt_on) : res.getString(R.string.bt_off),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(LauncherActivity.this, BluetoothActivity.class));
                    }
                }), tileLp(1, Tokens.S3));
        row3.addView(iconTile(R.drawable.ic_grid, res.getString(R.string.apps_title), null,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        snapTo(1);
                    }
                }), tileLp(1, Tokens.S3));
        page.addView(row3, Ui.fillWeighted(1f));
        return page;
    }

    private View buildFocusPage() {
        LinearLayout page = Ui.column(this);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), Ui.dp(this, 8));

        View top = new View(this);
        page.addView(top, Ui.fillWeighted(0.8f));

        int heightDp = getResources().getConfiguration().screenHeightDp;
        if (heightDp <= 0) heightDp = 600;
        timeView = Ui.text(this, "--:--",
                Math.max(64f, Math.min(Tokens.DISPLAY * 1.6f, heightDp * 0.28f)), theme.text, true);
        timeView.setGravity(Gravity.CENTER_HORIZONTAL);
        page.addView(timeView);
        dateView = Ui.text(this, "", Tokens.HEADING, theme.muted, false);
        dateView.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams dateLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dateLp.topMargin = Ui.dp(this, Tokens.S1);
        page.addView(dateView, dateLp);

        LinearLayout statusLine = Ui.row(this);
        statusLine.setGravity(Gravity.CENTER_HORIZONTAL);
        speedView = Ui.text(this, "-- km/h", Tokens.BODY, theme.muted, false);
        headingView = Ui.text(this, "--", Tokens.BODY, theme.muted, false);
        statusLine.addView(speedView);
        LinearLayout.LayoutParams gap = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        gap.setMarginStart(Ui.dp(this, Tokens.S4));
        statusLine.addView(headingView, gap);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = Ui.dp(this, Tokens.S2);
        page.addView(statusLine, statusLp);

        View middle = new View(this);
        page.addView(middle, Ui.fillWeighted(1f));

        LinearLayout dock = Ui.row(this);
        dock.setGravity(Gravity.CENTER);
        int size = Ui.dp(this, 72);
        dock.addView(dockButton(R.drawable.ic_nav, R.string.projection_title,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openProjection();
                    }
                }, size));
        dock.addView(dockButton(R.drawable.ic_map, R.string.nav_title,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        openNavigation();
                    }
                }, size));
        dock.addView(dockButton(R.drawable.ic_play, R.string.music_title,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(LauncherActivity.this, MusicActivity.class));
                    }
                }, size));
        dock.addView(dockButton(R.drawable.ic_bluetooth, R.string.bluetooth,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(LauncherActivity.this, BluetoothActivity.class));
                    }
                }, size));
        dock.addView(dockButton(R.drawable.ic_grid, R.string.apps_title,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        snapTo(1);
                    }
                }, size));
        page.addView(dock);
        return page;
    }

    private View dockButton(int icon, int labelRes, View.OnClickListener listener, int size) {
        LinearLayout box = Ui.column(this);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageButton button = Ui.key(this, icon, res.getString(labelRes), theme.text, listener);
        box.addView(button, Ui.lp(size, size));
        TextView label = Ui.text(this, res.getString(labelRes), Tokens.LABEL, theme.muted, false);
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                Ui.dp(this, 100), ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(Ui.dp(this, Tokens.S3));
        lp.setMarginEnd(Ui.dp(this, Tokens.S3));
        box.setLayoutParams(lp);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.topMargin = Ui.dp(this, Tokens.S1);
        box.addView(label, labelLp);
        return box;
    }

    // ------------------------------------------------------------- data

    private void reloadApps() {
        PackageManager pm = getPackageManager();
        List<AppEntry> loaded = AppEntry.load(this, pm, Prefs.locale(this));
        final java.util.Set<String> favourites = Prefs.favourites(this);
        List<AppEntry> sorted = new ArrayList<>(loaded);
        Collections.sort(sorted, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                boolean fa = favourites.contains(a.packageName);
                boolean fb = favourites.contains(b.packageName);
                if (fa == fb) return a.label.compareToIgnoreCase(b.label);
                return fa ? -1 : 1;
            }
        });
        apps.clear();
        apps.addAll(sorted);
        if (adapter != null) adapter.notifyDataSetChanged();
        refreshFavourites();
    }

    private void refreshFavourites() {
        if (favouritesStrip == null) return;
        favouritesStrip.removeAllViews();
        java.util.Set<String> favourites = Prefs.favourites(this);
        int shown = 0;
        for (AppEntry app : apps) {
            if (!favourites.contains(app.packageName)) continue;
            favouritesStrip.addView(favouriteCell(app));
            shown++;
            if (shown >= 7) break;
        }
        if (shown == 0) {
            favouritesStrip.addView(Ui.text(this, res.getString(R.string.favourites_empty),
                    13f, theme.muted, false));
        }
    }

    private View favouriteCell(final AppEntry app) {
        LinearLayout cell = Ui.column(this);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        ImageView icon = new ImageView(this);
        if (app.icon != null) icon.setImageDrawable(app.icon);
        int size = Ui.dp(this, Tokens.ICON);
        cell.addView(icon, Ui.lp(size, size));
        TextView label = Ui.text(this, app.label, Tokens.LABEL, theme.text, false);
        label.setMaxLines(1);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.addView(label);
        cell.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch(app.packageName);
            }
        });
        LinearLayout.LayoutParams lp = Ui.lp(Ui.dp(this, 84), ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(this, 4));
        cell.setLayoutParams(lp);
        return cell;
    }

    private void fillActionCard(LinearLayout card, Drawable icon, String overline,
                                String title, String hint) {
        card.removeAllViews();
        ImageView iconView = new ImageView(this);
        if (icon != null) {
            iconView.setImageDrawable(icon);
        } else {
            iconView.setImageResource(R.drawable.ic_launcher);
        }
        int iconSize = Ui.dp(this, Tokens.ICON);
        card.addView(iconView, Ui.lp(iconSize, iconSize));

        LinearLayout texts = Ui.column(this);
        LinearLayout.LayoutParams textsLp = Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textsLp.setMarginStart(Ui.dp(this, 16));
        texts.setLayoutParams(textsLp);
        texts.addView(Ui.label(this, overline, theme.accent));
        TextView titleView = Ui.text(this, title, Tokens.HEADING, theme.text, false);
        LinearLayout.LayoutParams titleLp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.dp(this, 4);
        texts.addView(titleView, titleLp);
        if (hint != null) {
            texts.addView(Ui.text(this, hint, Tokens.CAPTION, theme.muted, false));
        }
        card.addView(texts);
    }

    private void refreshProjection() {
        if (projectionCard == null) return;
        PackageManager pm = getPackageManager();
        String pkg = Projection.resolvePackage(this, pm, apps);
        if (pkg == null) {
            fillActionCard(projectionCard, null, res.getString(R.string.projection_title),
                    res.getString(R.string.projection_none),
                    res.getString(R.string.projection_none_hint));
        } else {
            fillActionCard(projectionCard, AppEntry.iconOf(pm, pkg),
                    res.getString(R.string.projection_title), AppEntry.labelOf(pm, pkg), null);
        }
    }

    private void refreshNavigation() {
        if (navCard == null) return;
        PackageManager pm = getPackageManager();
        String pkg = Nav.resolveNavigation(pm);
        if (pkg == null) {
            fillActionCard(navCard, null, res.getString(R.string.nav_title),
                    res.getString(R.string.nav_none), res.getString(R.string.nav_none_hint));
        } else {
            fillActionCard(navCard, AppEntry.iconOf(pm, pkg), res.getString(R.string.nav_title),
                    Nav.navigationLabel(pm, pkg), res.getString(R.string.nav_hint));
        }
    }

    private void updateClock() {
        Locale locale = Prefs.locale(this);
        SimpleDateFormat time = new SimpleDateFormat(Prefs.clock24(this) ? "HH:mm" : "h:mm", locale);
        SimpleDateFormat date = new SimpleDateFormat("EEEE d MMMM", locale);
        Date now = new Date();
        if (timeView != null) timeView.setText(Tokens.latinDigits(time.format(now)));
        if (dateView != null) dateView.setText(Tokens.latinDigits(date.format(now)));
    }

    private void updateMedia() {
        if (trackView == null) return;
        boolean access = Media.hasAccess(this);
        Media.Now now = access ? Media.read(this) : null;
        if (now == null || now.isEmpty()) {
            trackView.setText(access ? res.getString(R.string.media_nothing) : "");
            artistView.setText(access ? "" : res.getString(R.string.media_no_access));
            mediaHint.setVisibility(access ? View.GONE : View.VISIBLE);
            artView.setImageDrawable(null);
            return;
        }
        mediaHint.setVisibility(View.GONE);
        trackView.setText(now.title == null ? res.getString(R.string.media_nothing) : now.title);
        artistView.setText(now.artist == null ? "" : now.artist);
        if (now.art != null) {
            artView.setImageBitmap(now.art);
        } else {
            artView.setImageDrawable(null);
        }
    }

    // ------------------------------------------------------------- sensors and location

    private void startSensors() {
        if (!Prefs.dashboard(this) || sensors != null) return;
        sensors = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensors == null) return;
        rotationSensor = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (rotationSensor == null) rotationSensor = sensors.getDefaultSensor(Sensor.TYPE_ORIENTATION);
        if (rotationSensor != null) {
            sensors.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    private void stopSensors() {
        if (sensors != null) {
            sensors.unregisterListener(this);
            sensors = null;
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float degrees = -1f;
        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            float[] rotation = new float[9];
            float[] orientation = new float[3];
            SensorManager.getRotationMatrixFromVector(rotation, event.values);
            SensorManager.getOrientation(rotation, orientation);
            degrees = (float) Math.toDegrees(orientation[0]);
        } else if (event.sensor.getType() == Sensor.TYPE_ORIENTATION) {
            degrees = event.values[0];
        }
        if (degrees < 0f) degrees += 360f;
        heading = degrees % 360f;
        if (headingView != null) {
            String[] cardinals = res.getStringArray(R.array.cardinals);
            int index = Math.round(heading / 45f) % 8;
            int bearing = Math.round(heading) % 360;
            headingView.setText(cardinals[index] + " " + bearing + "\u00B0");
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // nothing to do
    }

    private boolean hasLocationPermission() {
        if (Build.VERSION.SDK_INT < 23) return true;
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void updateLocation() {
        if (!Prefs.dashboard(this) || speedView == null) return;
        if (!hasLocationPermission()) {
            speedView.setText("-- km/h");
            speedView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (Build.VERSION.SDK_INT >= 23) {
                        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                                REQ_LOCATION);
                    }
                }
            });
            return;
        }
        Location location = lastKnown();
        if (location == null) {
            speedView.setText("-- km/h");
            return;
        }
        lastLocation = location;
        float kmh = location.hasSpeed() ? location.getSpeed() * 3.6f : -1f;
        speedView.setText(kmh < 0 ? "-- km/h"
                : Tokens.latinDigits(res.getString(R.string.speed, Math.round(kmh))));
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

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_LOCATION) {
            updateLocation();
        }
    }

    // ------------------------------------------------------------- brightness

    private int currentBrightness() {
        try {
            int value = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS);
            return Math.max(5, Math.min(100, Math.round(value * 100f / 255f)));
        } catch (Exception e) {
            return 60;
        }
    }

    private void applyWindowBrightness() {
        try {
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.screenBrightness = currentBrightness() / 100f;
            getWindow().setAttributes(lp);
        } catch (Exception ignored) {
            // some units refuse window overrides
        }
    }

    private void applyBrightness(int percent) {
        boolean system = Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(this);
        if (system) {
            try {
                Settings.System.putInt(getContentResolver(),
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS,
                        Math.round(percent * 255f / 100f));
                return;
            } catch (Exception ignored) {
                // fall through to the window override
            }
        }
        try {
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.screenBrightness = Math.max(0.05f, percent / 100f);
            getWindow().setAttributes(lp);
        } catch (Exception ignored) {
            // nothing else to try
        }
    }

    // ------------------------------------------------------------- actions

    private void openProjection() {
        PackageManager pm = getPackageManager();
        String pkg = Projection.resolvePackage(this, pm, apps);
        if (pkg == null) {
            Toast.makeText(this, R.string.projection_none_toast, Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, SettingsActivity.class)
                    .putExtra(SettingsActivity.EXTRA_PICK_PROJECTION, true));
            return;
        }
        launch(pkg);
    }

    private void openNavigation() {
        PackageManager pm = getPackageManager();
        String pkg = Nav.resolveNavigation(pm);
        if (pkg == null) {
            Toast.makeText(this, R.string.nav_none_toast, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = Nav.navigationIntent(pm, pkg, hasLocationPermission() ? lastKnown() : null);
        try {
            if (intent != null) startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.nav_none_toast, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.nav_none_toast, Toast.LENGTH_SHORT).show();
        }
    }

    private void launch(String pkg) {
        Intent intent = Projection.launchIntent(getPackageManager(), pkg);
        if (intent == null) return;
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.projection_none_toast, Toast.LENGTH_SHORT).show();
        }
    }

    private void onMediaKey(int keyCode) {
        try {
            AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (audio == null) return;
            if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP
                    || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                        keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP
                                ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI);
                return;
            }
            audio.dispatchMediaKeyEvent(new android.view.KeyEvent(
                    android.view.KeyEvent.ACTION_DOWN, keyCode));
            audio.dispatchMediaKeyEvent(new android.view.KeyEvent(
                    android.view.KeyEvent.ACTION_UP, keyCode));
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    updateMedia();
                }
            }, 700L);
        } catch (Exception e) {
            Toast.makeText(this, R.string.media_no_response, Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------- grid

    private final class AppAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return apps.size();
        }

        @Override
        public Object getItem(int position) {
            return apps.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout cell;
            ImageView icon;
            TextView label;
            if (convertView instanceof LinearLayout && convertView.getTag() instanceof View[]) {
                cell = (LinearLayout) convertView;
                View[] parts = (View[]) convertView.getTag();
                icon = (ImageView) parts[0];
                label = (TextView) parts[1];
            } else {
                cell = Ui.column(LauncherActivity.this);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(Ui.dp(LauncherActivity.this, 4), Ui.dp(LauncherActivity.this, 4),
                        Ui.dp(LauncherActivity.this, 4), Ui.dp(LauncherActivity.this, 4));
                icon = new ImageView(LauncherActivity.this);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                int iconSize = Ui.dp(LauncherActivity.this, 48);
                cell.addView(icon, Ui.lp(iconSize, iconSize));
                label = Ui.text(LauncherActivity.this, "", Tokens.CAPTION, theme.text, false);
                label.setGravity(Gravity.CENTER_HORIZONTAL);
                label.setMaxLines(1);
                label.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                labelLp.topMargin = Ui.dp(LauncherActivity.this, 4);
                cell.addView(label, labelLp);
                cell.setLayoutParams(new AbsListView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                cell.setTag(new View[]{icon, label});
            }
            AppEntry app = apps.get(position);
            if (app.icon != null) {
                icon.setImageDrawable(app.icon);
            } else {
                icon.setImageResource(R.drawable.ic_launcher);
            }
            label.setText(app.label);
            return cell;
        }
    }
}
