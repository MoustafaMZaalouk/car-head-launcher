package com.moustafazaalouk.carlauncher;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.net.Uri;
import android.provider.MediaStore;

import java.util.ArrayList;
import java.util.List;

/** Plays audio files already on the unit. No streaming, no service, one MediaPlayer. */
public final class Music {

    public static final class Track {
        public final long id;
        public final String title;
        public final String artist;
        public final long durationMs;

        Track(long id, String title, String artist, long durationMs) {
            this.id = id;
            this.title = title;
            this.artist = artist;
            this.durationMs = durationMs;
        }
    }

    private static MediaPlayer player;
    private static Context appContext;
    private static List<Track> queue = new ArrayList<>();
    private static int index = -1;

    private Music() {
    }

    public static List<Track> load(Context c) {
        List<Track> out = new ArrayList<>();
        try {
            ContentResolver resolver = c.getContentResolver();
            String[] projection = {
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.DURATION
            };
            String selection = MediaStore.Audio.Media.IS_MUSIC + "!=0";
            Cursor cursor = resolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection, selection, null, MediaStore.Audio.Media.TITLE + " ASC");
            if (cursor == null) return out;
            while (cursor.moveToNext() && out.size() < 300) {
                long id = cursor.getLong(0);
                String title = cursor.getString(1);
                String artist = cursor.getString(2);
                long duration = cursor.getLong(3);
                out.add(new Track(id, title == null ? "?" : title,
                        artist == null ? "" : artist, duration));
            }
            cursor.close();
        } catch (Exception ignored) {
            // no media permission or no store on this unit
        }
        return out;
    }

    public static void setQueue(List<Track> tracks) {
        queue = new ArrayList<>(tracks);
    }

    public static Track current() {
        if (index < 0 || index >= queue.size()) return null;
        return queue.get(index);
    }

    public static boolean isPlaying() {
        try {
            return player != null && player.isPlaying();
        } catch (Exception e) {
            return false;
        }
    }

    public static int positionMs() {
        try {
            return player == null ? 0 : player.getCurrentPosition();
        } catch (Exception e) {
            return 0;
        }
    }

    public static void play(Context c, List<Track> tracks, int at) {
        appContext = c.getApplicationContext();
        queue = new ArrayList<>(tracks);
        index = Math.max(0, Math.min(tracks.size() - 1, at));
        start(c);
    }

    public static void toggle(Context c) {
        try {
            if (player == null) {
                if (!queue.isEmpty()) start(c);
                return;
            }
            if (player.isPlaying()) player.pause(); else player.start();
        } catch (Exception ignored) {
            // player in a bad state; rebuild on next play
        }
    }

    public static void next(Context c) {
        if (queue.isEmpty()) return;
        index = (index + 1) % queue.size();
        start(c);
    }

    public static void previous(Context c) {
        if (queue.isEmpty()) return;
        index = (index - 1 + queue.size()) % queue.size();
        start(c);
    }

    private static void start(Context c) {
        if (c != null) appContext = c.getApplicationContext();
        Track track = current();
        if (track == null) return;
        try {
            if (player != null) {
                player.release();
                player = null;
            }
            Uri uri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, track.id);
            player = new MediaPlayer();
            player.setDataSource(appContext, uri);
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    // advance through the queue without another tap
                    if (!queue.isEmpty()) {
                        index = (index + 1) % queue.size();
                        start(appContext);
                    }
                }
            });
            player.prepare();
            player.start();
        } catch (Exception ignored) {
            // unreadable file or unsupported codec
        }
    }

    public static void stop() {
        try {
            if (player != null) {
                player.release();
                player = null;
            }
        } catch (Exception ignored) {
            // already gone
        }
    }
}
