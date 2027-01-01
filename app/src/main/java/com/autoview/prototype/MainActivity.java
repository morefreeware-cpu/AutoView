package com.autoview.prototype;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.browse.MediaBrowser;
import android.media.session.MediaController;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;

public class MainActivity extends Activity {
    private static final int PICK_VIDEO = 101;
    private static final int BG = Color.rgb(16, 23, 35);
    private static final int PANEL = Color.rgb(31, 44, 61);
    private static final int BLUE = Color.rgb(116, 199, 255);
    private TextView status;
    private Button playAudio, stopAudio;
    private VideoView video;
    private MediaBrowser browser;
    private MediaController controller;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(24), dp(20), dp(24));
        scroll.addView(page);
        page.addView(text("AutoView", 34, Color.WHITE, true));
        page.addView(text("v0.1  /  COMPATIBILITY PROTOTYPE", 12, BLUE, true));
        page.addView(text("Android Auto audio test + phone video player", 16, Color.LTGRAY, false));
        LinearLayout audioPanel = panel(page);
        audioPanel.addView(text("01  /  Android Auto", 22, Color.WHITE, true));
        audioPanel.addView(text("Connect your USB cable. On the Toyota screen, look for AutoView in the audio app launcher. Open Compatibility tests, then Audio test.", 15, Color.LTGRAY, false));
        status = text("Phone media service: connecting...", 14, BLUE, true);
        audioPanel.addView(status);
        playAudio = button(audioPanel, "Play sample audio on phone", v -> {
            if (controller != null) controller.getTransportControls().playFromMediaId(TestMediaService.SAMPLE, null);
        });
        stopAudio = button(audioPanel, "Stop sample audio", v -> {
            if (controller != null) controller.getTransportControls().stop();
        });
        playAudio.setEnabled(false);
        stopAudio.setEnabled(false);
        LinearLayout videoPanel = panel(page);
        videoPanel.addView(text("02  /  Phone video", 22, Color.WHITE, true));
        videoPanel.addView(text("Phone screen only. Park before playing video. This app does not provide an Android Auto video surface.", 15, Color.LTGRAY, false));
        video = new VideoView(this);
        video.setVisibility(View.GONE);
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, dp(210));
        vp.topMargin = dp(12);
        videoPanel.addView(video, vp);
        android.widget.MediaController controls = new android.widget.MediaController(this);
        controls.setAnchorView(video);
        video.setMediaController(controls);
        video.setOnErrorListener((mp, what, extra) -> {
            new AlertDialog.Builder(this).setTitle("Video could not play")
                .setMessage("Try a local MP4 with H.264 video and AAC audio.")
                .setPositiveButton("OK", null).show();
            video.setVisibility(View.GONE);
            return true;
        });
        button(videoPanel, "Play built-in test video", v -> confirmParked(() ->
            playVideo(Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.test_video))));
        button(videoPanel, "Choose a local video", v -> confirmParked(() -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.setType("video/*");
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(pick, PICK_VIDEO);
        }));
        button(videoPanel, "Close video", v -> closeVideo());
        page.addView(text("No root. No network access. No storage-wide permissions. The local service status does not prove Toyota recognition.", 13, Color.LTGRAY, false));
        setContentView(scroll);
        browser = new MediaBrowser(this, new ComponentName(this, TestMediaService.class),
            new MediaBrowser.ConnectionCallback() {
                @Override public void onConnected() {
                    controller = new MediaController(MainActivity.this, browser.getSessionToken());
                    setMediaController(controller);
                    status.setText("Phone media service: connected. Test the Toyota separately.");
                    playAudio.setEnabled(true);
                    stopAudio.setEnabled(true);
                }
                @Override public void onConnectionSuspended() { disconnected("Phone media service: suspended"); }
                @Override public void onConnectionFailed() { disconnected("Phone media service: connection failed"); }
            }, null);
    }
    @Override protected void onStart() {
        super.onStart();
        if (!browser.isConnected()) browser.connect();
    }
    @Override protected void onStop() {
        closeVideo();
        browser.disconnect();
        disconnected("Phone media service: disconnected");
        super.onStop();
    }
    @Override protected void onPause() {
        if (video != null && video.isPlaying()) video.pause();
        super.onPause();
    }
    private void disconnected(String message) {
        controller = null;
        setMediaController(null);
        status.setText(message);
        playAudio.setEnabled(false);
        stopAudio.setEnabled(false);
    }
    private void confirmParked(Runnable action) {
        new AlertDialog.Builder(this).setTitle("Phone video only")
            .setMessage("Play video only while safely parked. This confirmation does not detect vehicle motion.")
            .setNegativeButton("Cancel", null).setPositiveButton("I am parked", (d, w) -> action.run()).show();
    }
    private void playVideo(Uri uri) {
        if (controller != null) controller.getTransportControls().stop();
        video.setVisibility(View.VISIBLE);
        video.setVideoURI(uri);
        video.start();
    }
    private void closeVideo() {
        if (video != null) { video.stopPlayback(); video.setVisibility(View.GONE); }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_VIDEO && result == RESULT_OK && data != null && data.getData() != null) {
            Uri selected = data.getData();
            confirmParked(() -> playVideo(selected));
        }
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        t.setPadding(0, dp(4), 0, dp(7));
        return t;
    }
    private LinearLayout panel(LinearLayout page) {
        LinearLayout p = new LinearLayout(this); p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable shape = new GradientDrawable(); shape.setColor(PANEL); shape.setCornerRadius(dp(16));
        p.setBackground(shape);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(16);
        page.addView(p, lp); return p;
    }
    private Button button(LinearLayout p, String label, View.OnClickListener listener) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false);
        b.setTextColor(Color.WHITE); b.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(37, 91, 133)));
        b.setOnClickListener(listener);
        p.addView(b, new LinearLayout.LayoutParams(-1, -2)); return b;
    }
}
