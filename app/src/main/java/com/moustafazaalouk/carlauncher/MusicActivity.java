package com.moustafazaalouk.carlauncher;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Local audio: pick a track, play it, and keep the media keys working. */
public class MusicActivity extends Activity {

    private static final int REQ_READ = 51;

    private Theme theme;
    private Resources res;
    private List<Music.Track> tracks = new ArrayList<>();
    private TrackAdapter adapter;
    private TextView nowTitle;
    private TextView nowArtist;
    private ImageButton playButton;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refreshNowPlaying();
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        theme = Theme.of(this);
        Ui.theme(theme);
        res = Prefs.resources(this);
        setContentView(buildRoot());
        hideSystemUi();
        ensurePermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        refreshNowPlaying();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 1000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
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

    private String readPermission() {
        return Build.VERSION.SDK_INT >= 33
                ? "android.permission.READ_MEDIA_AUDIO"
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    private void ensurePermission() {
        if (Build.VERSION.SDK_INT < 23) {
            loadTracks();
            return;
        }
        if (checkSelfPermission(readPermission()) == PackageManager.PERMISSION_GRANTED) {
            loadTracks();
        } else {
            requestPermissions(new String[]{readPermission()}, REQ_READ);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        loadTracks();
    }

    private View buildRoot() {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(theme.bg);
        root.setLayoutDirection(Prefs.isRtl(this) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int pad = Ui.dp(this, 24);
        root.setPadding(pad, Ui.dp(this, 16), pad, Ui.dp(this, 8));

        LinearLayout header = Ui.row(this);
        header.addView(Ui.text(this, res.getString(R.string.music_title), Tokens.TITLE, theme.text, true),
                Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView done = Ui.text(this, res.getString(R.string.done), Tokens.BODY, theme.bg, false);
        done.setGravity(Gravity.CENTER);
        done.setBackground(Ui.card(this, theme.accent, Tokens.R_SMALL));
        done.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 8));
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        header.addView(done);
        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headerLp.bottomMargin = Ui.dp(this, 12);
        root.addView(header, headerLp);

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setSelector(android.R.color.transparent);
        adapter = new TrackAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Music.play(MusicActivity.this, tracks, position);
                refreshNowPlaying();
            }
        });
        root.addView(list, Ui.fillWeighted(1f));

        root.addView(buildNowBar());
        return root;
    }

    private View buildNowBar() {
        LinearLayout bar = Ui.row(this);
        bar.setBackground(Ui.card(this, theme.surface, Tokens.R_CARD));
        int p = Ui.dp(this, 16);
        bar.setPadding(p, p, p, p);

        LinearLayout texts = Ui.column(this);
        texts.setLayoutParams(Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        nowTitle = Ui.text(this, res.getString(R.string.music_nothing), Tokens.HEADING, theme.text, false);
        Ui.ellipsize(nowTitle);
        nowArtist = Ui.text(this, "", Tokens.CAPTION, theme.muted, false);
        Ui.ellipsize(nowArtist);
        texts.addView(nowTitle);
        texts.addView(nowArtist);
        bar.addView(texts);

        int size = Ui.dp(this, Tokens.KEY);
        bar.addView(key(R.drawable.ic_prev, R.string.prev_track, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Music.previous(MusicActivity.this);
                refreshNowPlaying();
            }
        }), Ui.lp(size, size));
        playButton = key(R.drawable.ic_play, R.string.play_pause, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Music.toggle(MusicActivity.this);
                refreshNowPlaying();
            }
        });
        LinearLayout.LayoutParams playLp = Ui.lp(size, size);
        playLp.setMarginStart(Ui.dp(this, 8));
        bar.addView(playButton, playLp);
        ImageButton next = key(R.drawable.ic_next, R.string.next_track, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Music.next(MusicActivity.this);
                refreshNowPlaying();
            }
        });
        LinearLayout.LayoutParams nextLp = Ui.lp(size, size);
        nextLp.setMarginStart(Ui.dp(this, 8));
        bar.addView(next, nextLp);

        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.topMargin = Ui.dp(this, 8);
        bar.setLayoutParams(barLp);
        return bar;
    }

    private ImageButton key(int icon, int description, View.OnClickListener listener) {
        return Ui.key(this, icon, res.getString(description), theme.text, listener);
    }

    private void loadTracks() {
        tracks = Music.load(this);
        Music.setQueue(tracks);
        if (adapter != null) adapter.notifyDataSetChanged();
        if (tracks.isEmpty()) {
            nowTitle.setText(res.getString(R.string.music_empty));
            nowArtist.setText(res.getString(R.string.music_empty_hint));
        }
    }

    private void refreshNowPlaying() {
        if (nowTitle == null) return;
        Music.Track track = Music.current();
        if (track == null) {
            if (tracks.isEmpty()) {
                nowTitle.setText(res.getString(R.string.music_empty));
                nowArtist.setText(res.getString(R.string.music_empty_hint));
            }
            return;
        }
        nowTitle.setText(track.title);
        nowArtist.setText(track.artist);
        if (playButton != null) {
            playButton.setImageResource(Music.isPlaying() ? R.drawable.ic_pause : R.drawable.ic_play);
        }
    }

    private String duration(long ms) {
        long total = Math.max(0, ms) / 1000L;
        return Tokens.latinDigits(String.format(Locale.US, "%d:%02d", total / 60, total % 60));
    }

    private final class TrackAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return tracks.size();
        }

        @Override
        public Object getItem(int position) {
            return tracks.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout row = Ui.row(MusicActivity.this);
            row.setPadding(Ui.dp(MusicActivity.this, 8), Ui.dp(MusicActivity.this, 12),
                    Ui.dp(MusicActivity.this, 8), Ui.dp(MusicActivity.this, 12));
            LinearLayout texts = Ui.column(MusicActivity.this);
            texts.setLayoutParams(Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Music.Track track = tracks.get(position);
            TextView title = Ui.text(MusicActivity.this, track.title, Tokens.BODY, theme.text, false);
            Ui.ellipsize(title);
            TextView artist = Ui.text(MusicActivity.this,
                    track.artist == null || track.artist.isEmpty()
                            ? res.getString(R.string.music_unknown_artist) : track.artist,
                    Tokens.CAPTION, theme.muted, false);
            Ui.ellipsize(artist);
            texts.addView(title);
            texts.addView(artist);
            row.addView(texts);
            row.addView(Ui.text(MusicActivity.this, duration(track.durationMs), Tokens.CAPTION,
                    theme.muted, false));
            return row;
        }
    }
}
