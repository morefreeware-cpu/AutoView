package com.autoview.prototype;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaDescription;
import android.media.MediaMetadata;
import android.media.MediaPlayer;
import android.media.browse.MediaBrowser;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.SystemClock;
import android.service.media.MediaBrowserService;
import java.util.ArrayList;
import java.util.List;

/** Exposes only a generated audio test through the official Android media browser API. */
public class TestMediaService extends MediaBrowserService {
    public static final String SAMPLE = "audio_test";
    private static final String ROOT = "root", FOLDER = "compatibility_tests", CHANNEL = "autoview_audio";
    private static final int NOTIFICATION_ID = 11;
    private MediaSession session;
    private MediaPlayer player;
    private AudioManager audioManager;
    private AudioFocusRequest focusRequest;
    private boolean focusHeld;
    private int duration = 10000;

    @Override public void onCreate() {
        super.onCreate();
        audioManager = getSystemService(AudioManager.class);
        AudioAttributes attributes = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes).setOnAudioFocusChangeListener(change -> {
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                    || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) pauseAudio();
            }).build();
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel(CHANNEL, "AutoView audio test", NotificationManager.IMPORTANCE_LOW));
        session = new MediaSession(this, "AutoViewTest");
        session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setSessionActivity(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        session.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { playAudio(); }
            @Override public void onPlayFromMediaId(String mediaId, Bundle extras) { if (SAMPLE.equals(mediaId)) playAudio(); }
            @Override public void onPlayFromSearch(String query, Bundle extras) { playAudio(); }
            @Override public void onPause() { pauseAudio(); }
            @Override public void onStop() { stopAudio(); }
            @Override public void onSeekTo(long position) {
                if (player != null) {
                    player.seekTo((int)Math.max(0, Math.min(position, duration)));
                    publish(player.isPlaying() ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED);
                }
            }
        });
        session.setActive(true);
        setSessionToken(session.getSessionToken());
        setMetadata();
        publish(PlaybackState.STATE_STOPPED);
    }
    @Override public BrowserRoot onGetRoot(String clientPackageName, int clientUid, Bundle rootHints) {
        return new BrowserRoot(ROOT, null);
    }
    @Override public void onLoadChildren(String parentId, Result<List<MediaBrowser.MediaItem>> result) {
        List<MediaBrowser.MediaItem> items = new ArrayList<>();
        if (ROOT.equals(parentId)) items.add(item(FOLDER, "Compatibility tests", "AutoView", MediaBrowser.MediaItem.FLAG_BROWSABLE));
        else if (FOLDER.equals(parentId)) items.add(item(SAMPLE, "Audio test", "AutoView sample tone", MediaBrowser.MediaItem.FLAG_PLAYABLE));
        result.sendResult(items);
    }
    private MediaBrowser.MediaItem item(String id, String title, String subtitle, int flags) {
        return new MediaBrowser.MediaItem(new MediaDescription.Builder().setMediaId(id).setTitle(title).setSubtitle(subtitle).build(), flags);
    }
    private void setMetadata() {
        session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_MEDIA_ID, SAMPLE)
            .putString(MediaMetadata.METADATA_KEY_TITLE, "Audio test")
            .putString(MediaMetadata.METADATA_KEY_ARTIST, "AutoView")
            .putLong(MediaMetadata.METADATA_KEY_DURATION, duration).build());
    }
    private void publish(int state) {
        long position = player == null ? 0 : player.getCurrentPosition();
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
            | PlaybackState.ACTION_STOP | PlaybackState.ACTION_PLAY_FROM_MEDIA_ID | PlaybackState.ACTION_PLAY_FROM_SEARCH
            | PlaybackState.ACTION_SEEK_TO;
        session.setPlaybackState(new PlaybackState.Builder().setActions(actions)
            .setState(state, position, state == PlaybackState.STATE_PLAYING ? 1f : 0f, SystemClock.elapsedRealtime()).build());
    }
    private void playAudio() {
        if (!focusHeld) {
            if (audioManager.requestAudioFocus(focusRequest) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return;
            focusHeld = true;
        }
        if (player == null) {
            player = MediaPlayer.create(this, R.raw.test_audio);
            if (player == null) { abandonFocus(); return; }
            duration = player.getDuration(); setMetadata();
            player.setOnCompletionListener(mp -> stopAudio());
            player.setOnErrorListener((mp, what, extra) -> { stopAudio(); return true; });
        }
        if (player.isPlaying()) return;
        try {
            startForeground(NOTIFICATION_ID, notification());
            player.start();
            publish(PlaybackState.STATE_PLAYING);
        } catch (RuntimeException ex) {
            stopAudio();
        }
    }
    private Notification notification() {
        Intent stop = new Intent(this, TestMediaService.class).setAction("com.autoview.prototype.STOP");
        PendingIntent stopIntent = PendingIntent.getService(this, 1, stop, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_media)
            .setContentTitle("AutoView audio test").setContentText("Compatibility sample")
            .setContentIntent(session.getController().getSessionActivity())
            .addAction(new Notification.Action.Builder(R.drawable.ic_media, "Stop", stopIntent).build())
            .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0))
            .setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).build();
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "com.autoview.prototype.STOP".equals(intent.getAction())) { stopAudio(); stopSelf(startId); }
        return START_NOT_STICKY;
    }
    private void abandonFocus() {
        if (focusHeld) { focusHeld = false; audioManager.abandonAudioFocusRequest(focusRequest); }
    }
    private void pauseAudio() {
        if (player != null && player.isPlaying()) player.pause();
        publish(PlaybackState.STATE_PAUSED);
        abandonFocus();
        stopForeground(STOP_FOREGROUND_REMOVE);
    }
    private void stopAudio() {
        if (player != null) { player.release(); player = null; }
        publish(PlaybackState.STATE_STOPPED);
        abandonFocus();
        stopForeground(STOP_FOREGROUND_REMOVE);
    }
    @Override public void onDestroy() {
        stopAudio();
        session.setActive(false); session.release();
        super.onDestroy();
    }
}
