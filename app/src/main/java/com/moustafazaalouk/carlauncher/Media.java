package com.moustafazaalouk.carlauncher;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;
import android.text.TextUtils;

import java.util.List;

/**
 * Reads the current track from the media session.
 *
 * Reading sessions needs notification access, which only an app that declares a
 * notification listener can be granted. {@link Access} is that declaration and does
 * nothing else: all reading happens here, from the screen that is in front.
 */
public final class Media {

    /** Declared only so Android will list the app under Settings, Notification access. */
    public static class Access extends NotificationListenerService {
    }

    public static final class Now {
        public final String title;
        public final String artist;
        public final Bitmap art;
        public final boolean playing;

        Now(String title, String artist, Bitmap art, boolean playing) {
            this.title = title;
            this.artist = artist;
            this.art = art;
            this.playing = playing;
        }

        public boolean isEmpty() {
            return TextUtils.isEmpty(title) && TextUtils.isEmpty(artist);
        }
    }

    private Media() {
    }

    public static boolean hasAccess(Context c) {
        String flat = android.provider.Settings.Secure.getString(
                c.getContentResolver(), "enabled_notification_listeners");
        if (flat == null) return false;
        String component = new ComponentName(c, Access.class).flattenToString();
        String shortComponent = new ComponentName(c, Access.class).flattenToShortString();
        return flat.contains(component) || flat.contains(shortComponent);
    }

    public static Now read(Context c) {
        if (!hasAccess(c)) return null;
        try {
            MediaSessionManager manager =
                    (MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (manager == null) return null;
            List<MediaController> sessions = manager.getActiveSessions(
                    new ComponentName(c, Access.class));
            if (sessions == null) return null;
            MediaController chosen = null;
            for (MediaController controller : sessions) {
                PlaybackState state = controller.getPlaybackState();
                if (state != null && state.getState() == PlaybackState.STATE_PLAYING) {
                    chosen = controller;
                    break;
                }
            }
            if (chosen == null && !sessions.isEmpty()) chosen = sessions.get(0);
            if (chosen == null) return null;
            MediaMetadata meta = chosen.getMetadata();
            if (meta == null) return null;
            String title = meta.getString(MediaMetadata.METADATA_KEY_TITLE);
            String artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST);
            if (artist == null) artist = meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
            Bitmap art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = meta.getBitmap(MediaMetadata.METADATA_KEY_ART);
            PlaybackState state = chosen.getPlaybackState();
            boolean playing = state != null && state.getState() == PlaybackState.STATE_PLAYING;
            return new Now(title, artist, art, playing);
        } catch (SecurityException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Opens the system screen where the user grants notification access. */
    public static android.content.Intent accessSettingsIntent() {
        return new android.content.Intent(
                android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}
