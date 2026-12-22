package com.moustafazaalouk.carlauncher;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The home screen. One activity, no fragments, no services, no background work beyond a
 * once-a-minute clock tick while the screen is in front.
 */
public class LauncherActivity extends Activity {

    private Resources res;
    private String appliedState;
    private LinearLayout root;
    private TextView timeView;
    private TextView dateView;
    private LinearLayout projectionCard;
    private GridView grid;
    private final List<AppEntry> apps = new ArrayList<>();
    private AppAdapter adapter;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            handler.postDelayed(this, 20000L);
        }
    };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        res = Prefs.resources(this);
        appliedState = stateKey();
        setContentView(buildRoot());
        hideSystemUi();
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
        updateClock();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 20000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private String stateKey() {
        return Prefs.language(this) + "|" + Prefs.clock24(this);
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

    // ---------------------------------------------------------------- layout

    private View buildRoot() {
        int bg = res.getColor(R.color.bg);
        int text = res.getColor(R.color.text);
        int muted = res.getColor(R.color.text_muted);
        int accent = res.getColor(R.color.accent);

        root = Ui.column(this);
        root.setBackgroundColor(bg);
        root.setLayoutDirection(Prefs.isRtl(this) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int pad = Ui.dp(this, 24);
        root.setPadding(pad, Ui.dp(this, 20), pad, Ui.dp(this, 12));

        root.addView(buildHeader(text, muted, accent));
        root.addView(buildProjectionCard(text, muted, accent));
        root.addView(buildMediaCard(text, muted, accent));
        root.addView(buildAppsSection(text, muted));

        return root;
    }

    private View buildHeader(int text, int muted, int accent) {
        LinearLayout header = Ui.row(this);

        LinearLayout clockBox = Ui.column(this);
        int heightDp = getResources().getConfiguration().screenHeightDp;
        if (heightDp <= 0) heightDp = 600;
        float clockSp = Math.max(42f, Math.min(104f, heightDp * 0.15f));
        float dateSp = Math.max(14f, Math.min(28f, heightDp * 0.034f));
        timeView = Ui.text(this, "--:--", clockSp, text, true);
        dateView = Ui.text(this, "", dateSp, muted, false);
        clockBox.addView(timeView);
        LinearLayout.LayoutParams dateLp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dateLp.topMargin = Ui.dp(this, 4);
        clockBox.addView(dateView, dateLp);
        header.addView(clockBox, Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageButton settings = Ui.key(this, R.drawable.ic_sliders,
                res.getString(R.string.settings), muted, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(LauncherActivity.this, SettingsActivity.class));
                    }
                });
        int keySize = Ui.dp(this, 60);
        header.addView(settings, Ui.lp(keySize, keySize));

        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headerLp.bottomMargin = Ui.dp(this, 20);
        header.setLayoutParams(headerLp);
        return header;
    }

    private View buildProjectionCard(int text, int muted, int accent) {
        projectionCard = Ui.row(this);
        projectionCard.setBackground(Ui.card(this, res.getColor(R.color.surface), 22f));
        int p = Ui.dp(this, 20);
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
        projectionCard.setMinimumHeight(Ui.dp(this, 104));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 104));
        lp.bottomMargin = Ui.dp(this, 16);
        projectionCard.setLayoutParams(lp);
        return projectionCard;
    }

    private View buildMediaCard(int text, int muted, int accent) {
        LinearLayout card = Ui.row(this);
        card.setBackground(Ui.card(this, res.getColor(R.color.surface), 22f));
        int p = Ui.dp(this, 16);
        card.setPadding(p, p, p, p);

        LinearLayout titleBox = Ui.column(this);
        titleBox.addView(Ui.label(this, res.getString(R.string.media_title), 13f, muted));
        card.addView(titleBox, Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout buttons = Ui.row(this);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        int size = Ui.dp(this, 56);
        buttons.addView(mediaKey(R.drawable.ic_prev, R.string.prev_track,
                android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS, text, 4, size));
        buttons.addView(mediaKey(R.drawable.ic_play, R.string.play_pause,
                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, text, 4, size));
        buttons.addView(mediaKey(R.drawable.ic_next, R.string.next_track,
                android.view.KeyEvent.KEYCODE_MEDIA_NEXT, text, 4, size));
        buttons.addView(mediaKey(R.drawable.ic_vol_down, R.string.vol_down,
                android.view.KeyEvent.KEYCODE_VOLUME_DOWN, muted, 8, size));
        buttons.addView(mediaKey(R.drawable.ic_vol_up, R.string.vol_up,
                android.view.KeyEvent.KEYCODE_VOLUME_UP, muted, 0, size));
        card.addView(buttons);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 20);
        card.setLayoutParams(lp);
        return card;
    }

    private View mediaKey(int icon, final int description, final int keyCode, int tint,
                          int marginStartDp, int size) {
        ImageButton b = Ui.key(this, icon, res.getString(description), tint,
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

    private View buildAppsSection(int text, int muted) {
        LinearLayout section = Ui.column(this);
        LinearLayout labelRow = Ui.row(this);
        labelRow.addView(Ui.label(this, res.getString(R.string.apps_title), 13f, muted));
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.bottomMargin = Ui.dp(this, 8);
        section.addView(labelRow, labelLp);

        grid = new GridView(this);
        grid.setNumColumns(columnCount());
        grid.setVerticalSpacing(Ui.dp(this, 6));
        grid.setHorizontalSpacing(Ui.dp(this, 2));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(android.R.color.transparent);
        grid.setPadding(0, 0, 0, Ui.dp(this, 8));
        grid.setClipToPadding(false);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < apps.size()) {
                    launch(apps.get(position).packageName);
                }
            }
        });
        adapter = new AppAdapter();
        grid.setAdapter(adapter);
        section.addView(grid, Ui.fillWeighted(1f));
        return section;
    }

    private int columnCount() {
        int widthDp = getResources().getConfiguration().screenWidthDp;
        if (widthDp <= 0) widthDp = 800;
        return Math.max(4, Math.min(8, widthDp / 110));
    }

    // ---------------------------------------------------------------- data

    private void reloadApps() {
        PackageManager pm = getPackageManager();
        List<AppEntry> loaded = AppEntry.load(this, pm, Prefs.locale(this));
        apps.clear();
        apps.addAll(loaded);
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private void refreshProjection() {
        if (projectionCard == null) return;
        PackageManager pm = getPackageManager();
        String pkg = Projection.resolvePackage(this, pm, apps);
        projectionCard.removeAllViews();

        ImageView icon = new ImageView(this);
        Drawable d = pkg == null ? null : AppEntry.iconOf(pm, pkg);
        if (d != null) {
            icon.setImageDrawable(d);
        } else {
            icon.setImageResource(R.drawable.ic_launcher);
        }
        int iconSize = Ui.dp(this, 56);
        projectionCard.addView(icon, Ui.lp(iconSize, iconSize));

        LinearLayout textBox = Ui.column(this);
        LinearLayout.LayoutParams textLp = Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textLp.setMarginStart(Ui.dp(this, 20));
        textBox.setLayoutParams(textLp);

        textBox.addView(Ui.label(this, res.getString(R.string.projection_title), 13f,
                res.getColor(R.color.accent)));
        String name;
        String hint = null;
        if (pkg == null) {
            name = res.getString(R.string.projection_none);
            hint = res.getString(R.string.projection_none_hint);
        } else {
            name = AppEntry.labelOf(pm, pkg);
        }
        TextView nameView = Ui.text(this, name, 28f, res.getColor(R.color.text), false);
        LinearLayout.LayoutParams nameLp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        nameLp.topMargin = Ui.dp(this, 6);
        textBox.addView(nameView, nameLp);
        if (hint != null) {
            textBox.addView(Ui.text(this, hint, 15f, res.getColor(R.color.text_muted), false));
        }
        projectionCard.addView(textBox);
    }

    private void updateClock() {
        Locale locale = Prefs.locale(this);
        boolean clock24 = Prefs.clock24(this);
        String timePattern = clock24 ? "HH:mm" : "h:mm";
        SimpleDateFormat time = new SimpleDateFormat(timePattern, locale);
        SimpleDateFormat date = new SimpleDateFormat("EEEE d MMMM", locale);
        Date now = new Date();
        if (timeView != null) timeView.setText(time.format(now));
        if (dateView != null) dateView.setText(date.format(now));
    }

    // ---------------------------------------------------------------- actions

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

    private void launch(String pkg) {
        Intent intent = Projection.launchIntent(getPackageManager(), pkg);
        if (intent == null) return;
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.projection_none_toast, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.projection_none_toast, Toast.LENGTH_SHORT).show();
        }
    }

    private void onMediaKey(int keyCode) {
        try {
            android.media.AudioManager audio =
                    (android.media.AudioManager) getSystemService(AUDIO_SERVICE);
            if (audio == null) return;
            if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP
                    || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) {
                audio.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC,
                        keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP
                                ? android.media.AudioManager.ADJUST_RAISE
                                : android.media.AudioManager.ADJUST_LOWER,
                        android.media.AudioManager.FLAG_SHOW_UI);
                return;
            }
            audio.dispatchMediaKeyEvent(new android.view.KeyEvent(
                    android.view.KeyEvent.ACTION_DOWN, keyCode));
            audio.dispatchMediaKeyEvent(new android.view.KeyEvent(
                    android.view.KeyEvent.ACTION_UP, keyCode));
        } catch (Exception e) {
            Toast.makeText(this, R.string.media_no_response, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------------------------------------------------------- grid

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
                cell = Ui.column(parent.getContext());
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(Ui.dp(LauncherActivity.this, 6), Ui.dp(LauncherActivity.this, 8),
                        Ui.dp(LauncherActivity.this, 6), Ui.dp(LauncherActivity.this, 8));
                icon = new ImageView(LauncherActivity.this);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                int iconSize = Ui.dp(LauncherActivity.this, 52);
                cell.addView(icon, Ui.lp(iconSize, iconSize));
                label = Ui.text(LauncherActivity.this, "", 13f,
                        res.getColor(R.color.text), false);
                label.setGravity(Gravity.CENTER_HORIZONTAL);
                label.setMaxLines(1);
                label.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                labelLp.topMargin = Ui.dp(LauncherActivity.this, 6);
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
