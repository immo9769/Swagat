package com.imran.swagat;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.MediaPlayer;
import android.media.ToneGenerator;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.TranslateAnimation;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pure Native Android Java Car Infotainment Dashboard (Zero WebView).
 * Guaranteed to work instantaneously on every Android car head unit (API 23+).
 */
public class MainActivity extends Activity {
    private static final int REQ_PHOTO = 101;
    private static final int REQ_AUDIO = 102;
    private static final long MAX_CUSTOM_AUDIO_MS = 30000L;

    private static final String[] SOUND_IDS = {"chime_voice", "airline", "cabin", "voice", "chime", "audio", "off"};
    private static final String[] SOUND_LABELS = {"Chime + voice", "Airline sound", "Flight style", "Voice", "Chime", "My audio", "Off"};
    private static final String[] VOICE_IDS = {"default", "female", "male", "captain", "warm"};
    private static final String[] VOICE_LABELS = {"Natural", "Female", "Male", "Captain", "Warm"};
    private static final int[] SAVER_OPTS = {0, 5, 10, 15, 30, 120, 300};
    private static final int[] GAP_OPTS = {0, 1, 5, 30};
    private static final int[] SPEED_OPTS = {40, 60, 80, 100, 120};

    private SharedPreferences prefs;
    private AudioManager audio;
    private Handler handler;
    private MediaPlayer mediaPlayer;
    private TextToSpeech tts;
    private boolean ttsReady;
    private boolean ttsFailed;
    private String pendingSpeech;
    private Runnable pendingSpeakTask;
    private ToneGenerator toneGen;

    private Themes theme = Themes.ALL[0];
    private int panelOpacity = 70;
    private int uiBrightness = 95;
    private JSONObject cfg;

    // UI state
    private FrameLayout root;
    private LinearLayout mainColumn;
    private LinearLayout homeGrid;
    private LinearLayout settingsScreen;
    private LinearLayout settingsDetail;
    private LinearLayout dockBar;
    private FrameLayout overlayLayer;
    private FrameLayout visualizerLayer;
    private FrameLayout appsDrawerLayer;
    private FrameLayout themeModalLayer;

    // Dynamic widgets
    private TextView greetView, clockView, dateView, settingsBtn;
    private TextView trackBadge, trackTitle, trackArtist, playPauseBtn;
    private TextView btTab, ytTab, svTab;
    private SpeedometerView speedoView;
    private PlatformCarView carView;
    private WaveVisualizerView waveView;
    private TextView visTitle, visArtist, visPlayBtn;
    private SeekBar volSeek;
    private Bitmap carBitmap;

    // Runtime state
    private String musicSource = "bluetooth";
    private String activeSettingsCat = "bluetooth";
    private boolean isPlaying;
    private float gpsSpeedMps;
    private int testSpeedKmh;
    private long screenOffAt;
    private boolean resumed;
    private long lastInteraction = SystemClock.elapsedRealtime();
    private long lastBeepAt;
    private boolean alertShaking;
    private String lastTrackTitle = "";
    private String lastTrackArtist = "";
    private boolean overlayShowing;
    private boolean settingsOpen;

    private final Runnable stopLongClip = new Runnable() {
        @Override public void run() { stopSound(); }
    };

    private final Runnable dismissOverlayTask = new Runnable() {
        @Override public void run() { hideOverlay(); }
    };

    private final BroadcastReceiver screenOffReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) {
                screenOffAt = SystemClock.elapsedRealtime();
                stopSound();
            }
        }
    };

    private final AudioManager.OnAudioFocusChangeListener focusListener =
            new AudioManager.OnAudioFocusChangeListener() {
                @Override public void onAudioFocusChange(int change) { }
            };

    private final LocationListener gpsListener = new LocationListener() {
        @Override public void onLocationChanged(Location loc) {
            if (loc != null && loc.hasSpeed()) {
                gpsSpeedMps = Math.max(0f, loc.getSpeed());
            }
        }
        @Override public void onStatusChanged(String p, int s, Bundle b) { }
        @Override public void onProviderEnabled(String p) { }
        @Override public void onProviderDisabled(String p) { }
    };

    private final Runnable animTick = new Runnable() {
        @Override public void run() {
            if (resumed) {
                if (speedoView != null) speedoView.tickWave();
                if (carView != null) carView.tick();
                if (waveView != null && visualizerLayer.getVisibility() == View.VISIBLE) {
                    waveView.tick();
                }
            }
            handler.postDelayed(this, 45);
        }
    };

    private final Runnable secTick = new Runnable() {
        @Override public void run() {
            if (resumed) {
                updateClock();
                pollMedia();
                updateSpeedUI();
                checkScreensaver();
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        prefs = getSharedPreferences("swagat", MODE_PRIVATE);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        handler = new Handler(Looper.getMainLooper());
        try {
            toneGen = new ToneGenerator(AudioManager.STREAM_ALARM, 85);
        } catch (Throwable ignored) {
            toneGen = null;
        }

        loadConfig();
        theme = Themes.byId(cfg.optString("themeId", "electro"));
        panelOpacity = cfg.optInt("panelOpacity", 70);
        uiBrightness = cfg.optInt("uiBrightness", 95);
        loadCarBitmap();

        buildUI();
        applyFullscreen();
        initTts();
        registerReceiver(screenOffReceiver, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        tryStartGps();

        // Always greet on fresh car key-on / launcher start
        if (welcomeDueOnStart(getIntent())) {
            handler.postDelayed(new Runnable() {
                @Override public void run() { showWelcome(false); }
            }, 250);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        applyFullscreen();
        updateClock();
        pollMedia();
        updateSpeedUI();
        handler.removeCallbacks(animTick);
        handler.removeCallbacks(secTick);
        handler.post(animTick);
        handler.post(secTick);

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (screenOffAt > 0 && pm != null && pm.isInteractive()) {
            if (SystemClock.elapsedRealtime() - screenOffAt >= welcomeGapMs()) {
                showWelcome(false);
            }
            screenOffAt = 0;
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        handler.removeCallbacks(animTick);
        handler.removeCallbacks(secTick);
        prefs.edit().putLong("lastSeen", SystemClock.elapsedRealtime())
                .putInt("bootCount", bootCount()).apply();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.hasCategory(Intent.CATEGORY_HOME)) {
            closeModals();
            if (settingsOpen) toggleSettings();
        }
    }

    @Override
    public void onBackPressed() {
        if (overlayShowing) { hideOverlay(); return; }
        if (themeModalLayer.getVisibility() == View.VISIBLE) { themeModalLayer.setVisibility(View.GONE); return; }
        if (appsDrawerLayer.getVisibility() == View.VISIBLE) { appsDrawerLayer.setVisibility(View.GONE); return; }
        if (visualizerLayer.getVisibility() == View.VISIBLE) { visualizerLayer.setVisibility(View.GONE); return; }
        if (settingsOpen) { toggleSettings(); return; }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(screenOffReceiver); } catch (Exception ignored) { }
        stopSound();
        if (tts != null) tts.shutdown();
        if (toneGen != null) toneGen.release();
        try {
            LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (lm != null) lm.removeUpdates(gpsListener);
        } catch (Throwable ignored) { }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        lastInteraction = SystemClock.elapsedRealtime();
        return super.dispatchTouchEvent(ev);
    }

    private void applyFullscreen() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    // ---- Config & Persistence ---------------------------------------------

    private void loadConfig() {
        try {
            cfg = new JSONObject(prefs.getString("settings", "{}"));
        } catch (Exception e) {
            cfg = new JSONObject();
        }
        if (!cfg.has("name")) put("name", "Imran");
        if (!cfg.has("message")) put("message", "{greeting}, {name}. Welcome back!");
        if (!cfg.has("sound")) put("sound", "airline");
        if (!cfg.has("voiceStyle")) put("voiceStyle", "default");
        if (!cfg.has("carName")) put("carName", "Maruti Suzuki Ritz");
        if (!cfg.has("plate")) put("plate", "MH04ED4198");
        if (!cfg.has("welcomeGap")) put("welcomeGap", 0);
        if (!cfg.has("saverAfter")) put("saverAfter", 120);
        if (!cfg.has("saverMessage")) put("saverMessage", "Hello {name}.");
        if (!cfg.has("byeMessage")) put("byeMessage", "Bye {name}, see you soon.");
        if (!cfg.has("speedLimit")) put("speedLimit", 80);
        if (!cfg.has("speedAlertSound")) put("speedAlertSound", true);
        if (!cfg.has("themeId")) put("themeId", "electro");
        if (!cfg.has("panelOpacity")) put("panelOpacity", 70);
        if (!cfg.has("uiBrightness")) put("uiBrightness", 95);
        if (!cfg.has("dockApps")) put("dockApps", defaultDockApps());
    }

    private void put(String k, Object v) {
        try { cfg.put(k, v); } catch (Exception ignored) { }
    }

    private void saveConfig() {
        prefs.edit().putString("settings", cfg.toString()).apply();
    }

    private JSONArray defaultDockApps() {
        JSONArray arr = new JSONArray();
        addDockJson(arr, "music", "Music", "builtin", "", "");
        addDockJson(arr, "youtube", "YouTube", "builtin", "", "");
        addDockJson(arr, "maps", "Maps", "builtin", "", "");
        addDockJson(arr, "phone", "Phone", "builtin", "", "");
        addDockJson(arr, "settings", "Settings", "builtin", "", "");
        addDockJson(arr, "apps", "All Apps", "builtin", "", "");
        return arr;
    }

    private void addDockJson(JSONArray arr, String id, String label, String kind, String pkg, String cls) {
        try {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("label", label);
            o.put("kind", kind);
            o.put("pkg", pkg);
            o.put("cls", cls);
            arr.put(o);
        } catch (Exception ignored) { }
    }

    // ---- Welcome timing ---------------------------------------------------

    private boolean welcomeDueOnStart(Intent intent) {
        if (intent != null && (intent.hasCategory(Intent.CATEGORY_LAUNCHER)
                || intent.hasCategory(Intent.CATEGORY_HOME))) return true;
        long last = prefs.getLong("lastSeen", -1);
        long now = SystemClock.elapsedRealtime();
        if (last < 0 || now < last || bootCount() != prefs.getInt("bootCount", -1)) return true;
        return now - last >= welcomeGapMs();
    }

    private long welcomeGapMs() {
        return cfg.optInt("welcomeGap", 0) * 60000L;
    }

    private int bootCount() {
        try {
            return Settings.Global.getInt(getContentResolver(), "boot_count", 0);
        } catch (Exception e) {
            return 0;
        }
    }

    private void checkScreensaver() {
        if (overlayShowing || settingsOpen || appsDrawerLayer.getVisibility() == View.VISIBLE
                || themeModalLayer.getVisibility() == View.VISIBLE
                || visualizerLayer.getVisibility() == View.VISIBLE) return;
        int sec = cfg.optInt("saverAfter", 120);
        if (sec > 0 && SystemClock.elapsedRealtime() - lastInteraction >= sec * 1000L) {
            showSaver();
        }
    }

    // ---- UI Building Helpers ----------------------------------------------

    private int dp(float v) {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        return Math.round(v * dm.density);
    }

    private TextView txt(String s, float sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.create(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    private TextView pillBtn(String label, boolean active, View.OnClickListener click) {
        TextView b = txt(label, 12, theme.textPrimary, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), dp(6), dp(12), dp(6));
        b.setBackground(theme.pill(dp(18), active, panelOpacity));
        b.setOnClickListener(click);
        return b;
    }

    private LinearLayout.LayoutParams lp(int w, int h, float weight, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    private void buildUI() {
        root = new FrameLayout(this);
        root.setBackgroundColor(theme.bgBase);

        mainColumn = new LinearLayout(this);
        mainColumn.setOrientation(LinearLayout.VERTICAL);
        mainColumn.setPadding(dp(12), dp(8), dp(12), dp(0));
        root.addView(mainColumn, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mainColumn.addView(buildTopBar(), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 8));

        // 3-column cockpit: Left (Music 34%) | Center (Speedometer 28%) | Right (Extra-Large Car 38%)
        homeGrid = new LinearLayout(this);
        homeGrid.setOrientation(LinearLayout.HORIZONTAL);
        homeGrid.addView(buildMusicCard(), lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 34f, 0, 0, 8, 0));
        homeGrid.addView(buildSpeedCard(), lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 28f, 0, 0, 8, 0));
        homeGrid.addView(buildCarCard(), lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 38f, 0, 0, 0, 0));
        mainColumn.addView(homeGrid, lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f, 0, 0, 0, 6));

        // Settings Hub (2-column, hidden initially)
        settingsScreen = buildSettingsHub();
        settingsScreen.setVisibility(View.GONE);
        mainColumn.addView(settingsScreen, lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f, 0, 0, 0, 8));

        // Bottom Floating Dock (hidden while on Settings)
        dockBar = new LinearLayout(this);
        dockBar.setOrientation(LinearLayout.HORIZONTAL);
        dockBar.setGravity(Gravity.CENTER);
        dockBar.setPadding(dp(14), dp(6), dp(14), dp(6));
        rebuildDock();
        LinearLayout dockWrap = new LinearLayout(this);
        dockWrap.setGravity(Gravity.CENTER);
        dockWrap.addView(dockBar);
        mainColumn.addView(dockWrap, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 0));

        // Overlay layers
        visualizerLayer = new FrameLayout(this);
        visualizerLayer.setVisibility(View.GONE);
        root.addView(visualizerLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        appsDrawerLayer = new FrameLayout(this);
        appsDrawerLayer.setVisibility(View.GONE);
        root.addView(appsDrawerLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        themeModalLayer = new FrameLayout(this);
        themeModalLayer.setVisibility(View.GONE);
        root.addView(themeModalLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        overlayLayer = new FrameLayout(this);
        overlayLayer.setVisibility(View.GONE);
        root.addView(overlayLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        applyThemeAll();
    }

    private LinearLayout buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);

        // Left: Avatar + Greeting + 5G
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.HORIZONTAL);
        left.setGravity(Gravity.CENTER_VERTICAL);
        TextView avatar = txt("I", 16, theme.textPrimary, true);
        avatar.setGravity(Gravity.CENTER);
        GradientDrawable avBg = theme.gradientButton(dp(20));
        avatar.setBackground(avBg);
        left.addView(avatar, lp(dp(36), dp(36), 0, 0, 0, 8, 0));

        LinearLayout greetCol = new LinearLayout(this);
        greetCol.setOrientation(LinearLayout.VERTICAL);
        greetView = txt("", 15, theme.textPrimary, true);
        TextView conn = txt("5G • Connected", 11, theme.readyColor, false);
        greetCol.addView(greetView);
        greetCol.addView(conn);
        left.addView(greetCol);
        bar.addView(left, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f, 0, 0, 0, 0));

        // Center: Live Clock + Date + Weather
        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        clockView = txt("", 21, theme.textPrimary, true);
        dateView = txt("", 10, theme.textMuted, false);
        center.addView(clockView);
        center.addView(dateView);
        bar.addView(center, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8, 0, 8, 0));

        // Right: Wi-Fi, BT, Theme, All Apps, Settings/Home
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.HORIZONTAL);
        right.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        right.addView(pillBtn("Wi-Fi", false, new View.OnClickListener() {
            @Override public void onClick(View v) { safeStart(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
        }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 6, 0));
        right.addView(pillBtn("BT", false, new View.OnClickListener() {
            @Override public void onClick(View v) { safeStart(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
        }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 6, 0));
        right.addView(pillBtn("Theme", false, new View.OnClickListener() {
            @Override public void onClick(View v) { openThemeModal(); }
        }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 6, 0));
        right.addView(pillBtn("Apps", false, new View.OnClickListener() {
            @Override public void onClick(View v) { openAppsDrawer(); }
        }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 6, 0));
        settingsBtn = pillBtn("Settings", false, new View.OnClickListener() {
            @Override public void onClick(View v) { toggleSettings(); }
        });
        right.addView(settingsBtn);
        bar.addView(right, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.25f, 0, 0, 0, 0));
        return bar;
    }

    private LinearLayout buildMusicCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setTag("glowCard");

        // Tabs: Bluetooth | YouTube | Saavn
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        btTab = tabBtn("Bluetooth", "bluetooth");
        ytTab = tabBtn("YouTube", "youtube");
        svTab = tabBtn("Saavn", "saavn");
        tabs.addView(btTab, lp(0, dp(32), 1f, 0, 0, 4, 0));
        tabs.addView(ytTab, lp(0, dp(32), 1f, 0, 0, 4, 0));
        tabs.addView(svTab, lp(0, dp(32), 1f, 0, 0, 0, 0));
        card.addView(tabs, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 8));

        // Center clickable stage -> opens Full-Screen 3D Wave Visualizer
        LinearLayout stage = new LinearLayout(this);
        stage.setOrientation(LinearLayout.VERTICAL);
        stage.setGravity(Gravity.CENTER);
        stage.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openVisualizer(); }
        });
        trackBadge = txt("BLUETOOTH AUDIO", 10, theme.accentPrimary, true);
        trackTitle = txt("Bluetooth Ready", 17, theme.textPrimary, true);
        trackTitle.setGravity(Gravity.CENTER);
        trackTitle.setMaxLines(2);
        trackTitle.setEllipsize(TextUtils.TruncateAt.END);
        trackArtist = txt("Tap here for 3D Waves", 12, theme.textMuted, false);
        trackArtist.setGravity(Gravity.CENTER);
        TextView connectBtn = pillBtn("Connect Bluetooth", true, new View.OnClickListener() {
            @Override public void onClick(View v) { safeStart(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
        });
        stage.addView(trackBadge);
        stage.addView(trackTitle, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 4, 0, 2));
        stage.addView(trackArtist, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 10));
        stage.addView(connectBtn);
        card.addView(stage, lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f, 0, 0, 0, 8));

        // Controls: Prev | Play/Pause | Next
        LinearLayout ctrls = new LinearLayout(this);
        ctrls.setOrientation(LinearLayout.HORIZONTAL);
        ctrls.setGravity(Gravity.CENTER);
        TextView prev = pillBtn("⏮", false, new View.OnClickListener() {
            @Override public void onClick(View v) { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS); }
        });
        playPauseBtn = pillBtn("▶", true, new View.OnClickListener() {
            @Override public void onClick(View v) { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); }
        });
        TextView next = pillBtn("⏭", false, new View.OnClickListener() {
            @Override public void onClick(View v) { sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT); }
        });
        ctrls.addView(prev, lp(dp(48), dp(38), 0, 0, 0, 10, 0));
        ctrls.addView(playPauseBtn, lp(dp(58), dp(42), 0, 0, 0, 10, 0));
        ctrls.addView(next, lp(dp(48), dp(38), 0, 0, 0, 0, 0));
        card.addView(ctrls, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 6));

        // Volume SeekBar
        volSeek = new SeekBar(this);
        int maxV = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int curV = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
        volSeek.setMax(Math.max(1, maxV));
        volSeek.setProgress(curV);
        volSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) audio.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });
        card.addView(volSeek, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 0));
        return card;
    }

    private TextView tabBtn(String label, final String id) {
        TextView b = txt(label, 12, theme.textMuted, true);
        b.setGravity(Gravity.CENTER);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                musicSource = id;
                updateMusicTabs();
                if ("youtube".equals(id)) launchByKeyword("youtube");
                else if ("saavn".equals(id)) launchByKeyword("saavn");
            }
        });
        return b;
    }

    private void updateMusicTabs() {
        btTab.setBackground(theme.pill(dp(10), "bluetooth".equals(musicSource), panelOpacity));
        ytTab.setBackground(theme.pill(dp(10), "youtube".equals(musicSource), panelOpacity));
        svTab.setBackground(theme.pill(dp(10), "saavn".equals(musicSource), panelOpacity));
        btTab.setTextColor("bluetooth".equals(musicSource) ? theme.textPrimary : theme.textMuted);
        ytTab.setTextColor("youtube".equals(musicSource) ? theme.textPrimary : theme.textMuted);
        svTab.setTextColor("saavn".equals(musicSource) ? theme.textPrimary : theme.textMuted);
    }

    private LinearLayout buildSpeedCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8), dp(8), dp(8), dp(8));
        card.setTag("glassCard");
        speedoView = new SpeedometerView(this);
        card.addView(speedoView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return card;
    }

    private LinearLayout buildCarCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(4), dp(4), dp(4), dp(4));
        card.setTag("glassCard");
        carView = new PlatformCarView(this);
        carView.setCarBitmap(carBitmap);
        card.addView(carView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return card;
    }

    private void rebuildDock() {
        dockBar.removeAllViews();
        dockBar.setBackground(theme.glassCard(dp(20), Math.min(92, panelOpacity + 12), 2, Themes.withAlpha(theme.accentPrimary, 95)));
        JSONArray arr = cfg.optJSONArray("dockApps");
        if (arr == null || arr.length() == 0) arr = defaultDockApps();

        for (int i = 0; i < arr.length(); i++) {
            final JSONObject it = arr.optJSONObject(i);
            if (it == null) continue;
            String label = it.optString("label", "App");
            String kind = it.optString("kind", "builtin");
            final String id = it.optString("id", "");
            final String pkg = it.optString("pkg", "");
            final String cls = it.optString("cls", "");

            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(10), dp(4), dp(10), dp(2));

            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Drawable icon = null;
            if ("android".equals(kind) && !pkg.isEmpty()) {
                icon = loadAppIcon(pkg, cls);
            }
            if (icon != null) {
                iv.setImageDrawable(icon);
            } else {
                TextView badge = txt(label.isEmpty() ? "•" : label.substring(0, 1).toUpperCase(), 14, theme.textPrimary, true);
                badge.setGravity(Gravity.CENTER);
                badge.setBackground(theme.pill(dp(10), "music".equals(id), panelOpacity));
                tile.addView(badge, new LinearLayout.LayoutParams(dp(34), dp(34)));
                iv = null;
            }
            if (iv != null) {
                tile.addView(iv, new LinearLayout.LayoutParams(dp(34), dp(34)));
            }
            TextView tv = txt(label, 10, theme.textPrimary, true);
            tv.setMaxLines(1);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tile.addView(tv, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 2, 0, 0));

            tile.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if ("android".equals(it.optString("kind")) && !pkg.isEmpty()) {
                        openAndroidApp(pkg, cls);
                    } else {
                        launchBuiltin(id);
                    }
                }
            });
            dockBar.addView(tile);
        }
    }

    private void launchBuiltin(String id) {
        if ("music".equals(id)) {
            musicSource = "bluetooth";
            updateMusicTabs();
        } else if ("youtube".equals(id)) {
            launchByKeyword("youtube");
        } else if ("saavn".equals(id)) {
            launchByKeyword("saavn");
        } else if ("maps".equals(id)) {
            Intent m = getPackageManager().getLaunchIntentForPackage("com.google.android.apps.maps");
            safeStart(m != null ? m : new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")));
        } else if ("phone".equals(id)) {
            safeStart(new Intent(Intent.ACTION_DIAL));
        } else if ("settings".equals(id)) {
            if (!settingsOpen) toggleSettings();
        } else if ("apps".equals(id)) {
            openAppsDrawer();
        } else if ("visualizer".equals(id)) {
            openVisualizer();
        }
    }

    private void launchByKeyword(String kw) {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(i, 0);
        for (ResolveInfo ri : list) {
            String p = ri.activityInfo.packageName.toLowerCase(Locale.US);
            if (p.contains(kw)) {
                openAndroidApp(ri.activityInfo.packageName, ri.activityInfo.name);
                return;
            }
        }
        toast(kw + " app not installed");
    }

    // ---- Settings Hub (2-Column) ------------------------------------------

    private LinearLayout buildSettingsHub() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.HORIZONTAL);

        ScrollView sideScroll = new ScrollView(this);
        sideScroll.setBackground(theme.glassCard(dp(18), panelOpacity, 2, Themes.withAlpha(theme.accentPrimary, 120)));
        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setPadding(dp(10), dp(10), dp(10), dp(10));
        String[][] cats = {
                {"bluetooth", "Bluetooth & Devices"},
                {"dock", "App Menu (Dock CRUD)"},
                {"admin", "Welcome & Admin"},
                {"theme", "Theme & Appearance"},
                {"vehicle", "Vehicle Profile"},
                {"system", "System & Updates"}
        };
        for (final String[] c : cats) {
            TextView item = pillBtn(c[1], c[0].equals(activeSettingsCat), new View.OnClickListener() {
                @Override public void onClick(View v) {
                    activeSettingsCat = c[0];
                    renderSettingsDetail();
                }
            });
            item.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            item.setPadding(dp(12), dp(10), dp(12), dp(10));
            side.addView(item, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 6));
        }
        sideScroll.addView(side);
        wrap.addView(sideScroll, lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 29f, 0, 0, 10, 0));

        ScrollView detScroll = new ScrollView(this);
        detScroll.setBackground(theme.glassCard(dp(18), panelOpacity, 2, Themes.withAlpha(theme.accentSecondary, 110)));
        settingsDetail = new LinearLayout(this);
        settingsDetail.setOrientation(LinearLayout.VERTICAL);
        settingsDetail.setPadding(dp(16), dp(14), dp(16), dp(18));
        detScroll.addView(settingsDetail);
        wrap.addView(detScroll, lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 71f, 0, 0, 0, 0));
        return wrap;
    }

    private void renderSettingsDetail() {
        settingsDetail.removeAllViews();
        if ("bluetooth".equals(activeSettingsCat)) {
            settingsDetail.addView(txt("Bluetooth & Devices", 20, theme.textPrimary, true));
            settingsDetail.addView(txt("Real device Bluetooth system (no hardcoded names)", 12, theme.textMuted, false), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 2, 0, 12));
            settingsDetail.addView(pillBtn("+ Open System Bluetooth Settings", true, new View.OnClickListener() {
                @Override public void onClick(View v) { safeStart(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 12));
            try {
                BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
                if (bt != null) {
                    String name = "";
                    try { name = bt.getName(); } catch (SecurityException ignored) { }
                    settingsDetail.addView(txt("Adapter: " + (TextUtils.isEmpty(name) ? "System Bluetooth" : name)
                            + " (" + (bt.isEnabled() ? "ON" : "OFF") + ")", 14, theme.textPrimary, true));
                    try {
                        Set<BluetoothDevice> bonded = bt.getBondedDevices();
                        if (bonded != null && !bonded.isEmpty()) {
                            for (BluetoothDevice d : bonded) {
                                String dn = d.getName();
                                settingsDetail.addView(txt("• " + (TextUtils.isEmpty(dn) ? d.getAddress() : dn), 13, theme.textMuted, false),
                                        lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 6, 0, 0));
                            }
                        } else {
                            settingsDetail.addView(txt("No paired devices listed yet.", 12, theme.textMuted, false));
                        }
                    } catch (SecurityException ignored) {
                        settingsDetail.addView(txt("Open System Bluetooth to manage paired devices.", 12, theme.textMuted, false));
                    }
                }
            } catch (Throwable ignored) { }
        } else if ("dock".equals(activeSettingsCat)) {
            settingsDetail.addView(txt("App Menu (Dock CRUD)", 20, theme.textPrimary, true));
            settingsDetail.addView(txt("Add or remove apps shown in the Home screen bottom dock", 12, theme.textMuted, false), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 2, 0, 10));
            final JSONArray arr = cfg.optJSONArray("dockApps") != null ? cfg.optJSONArray("dockApps") : defaultDockApps();
            for (int i = 0; i < arr.length(); i++) {
                final int idx = i;
                final JSONObject it = arr.optJSONObject(i);
                if (it == null) continue;
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.addView(txt(it.optString("label", "App"), 14, theme.textPrimary, true), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f, 0, 0, 8, 0));
                row.addView(pillBtn("Remove", false, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (arr.length() <= 1) return;
                        JSONArray next = new JSONArray();
                        for (int j = 0; j < arr.length(); j++) if (j != idx) next.put(arr.opt(j));
                        put("dockApps", next);
                        saveConfig();
                        rebuildDock();
                        renderSettingsDetail();
                    }
                }));
                settingsDetail.addView(row, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 6));
            }
            settingsDetail.addView(pillBtn("Reset Default Dock", false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    put("dockApps", defaultDockApps());
                    saveConfig();
                    rebuildDock();
                    renderSettingsDetail();
                }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0, 12));
            settingsDetail.addView(txt("Tap any installed app to add to Dock:", 13, theme.accentPrimary, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 4, 0, 8));
            for (final ResolveInfo ri : installedApps()) {
                final String label = String.valueOf(ri.loadLabel(getPackageManager()));
                settingsDetail.addView(pillBtn("+ " + label, false, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        addDockJson(arr, "pkg-" + ri.activityInfo.packageName, label, "android",
                                ri.activityInfo.packageName, ri.activityInfo.name);
                        put("dockApps", arr);
                        saveConfig();
                        rebuildDock();
                        renderSettingsDetail();
                        toast("Added " + label);
                    }
                }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 5));
            }
        } else if ("admin".equals(activeSettingsCat)) {
            settingsDetail.addView(txt("Welcome & Admin", 20, theme.textPrimary, true));
            addTextField("Your Name", "name");
            addTextField("Welcome Message ({greeting}, {name})", "message");
            addTextField("Goodbye Message", "byeMessage");
            addTextField("Screensaver Voice Line", "saverMessage");

            settingsDetail.addView(txt("Welcome Sound", 13, theme.accentPrimary, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0, 6));
            addChipsRow(SOUND_IDS, SOUND_LABELS, "sound");

            settingsDetail.addView(txt("Person Voice", 13, theme.accentPrimary, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0, 6));
            addChipsRow(VOICE_IDS, VOICE_LABELS, "voiceStyle");

            LinearLayout audioBtns = new LinearLayout(this);
            audioBtns.setOrientation(LinearLayout.HORIZONTAL);
            audioBtns.addView(pillBtn("Choose My Audio", false, new View.OnClickListener() {
                @Override public void onClick(View v) { pickFile(REQ_AUDIO, "audio/*"); }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8, 0));
            audioBtns.addView(pillBtn("Preview Welcome", true, new View.OnClickListener() {
                @Override public void onClick(View v) { showWelcome(false); }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 8, 0));
            audioBtns.addView(pillBtn("Preview Goodbye", false, new View.OnClickListener() {
                @Override public void onClick(View v) { showWelcome(true); }
            }));
            settingsDetail.addView(audioBtns, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0, 8));

            settingsDetail.addView(txt("Welcome Gap (min, 0 = Always)", 13, theme.accentPrimary, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0, 4));
            addIntChipsRow(GAP_OPTS, "welcomeGap", "m");

            settingsDetail.addView(txt("Screensaver After (seconds)", 13, theme.accentPrimary, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0, 4));
            addIntChipsRow(SAVER_OPTS, "saverAfter", "s");

            settingsDetail.addView(txt("High-Speed Alert Limit (km/h)", 13, theme.accentPrimary, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0, 4));
            addIntChipsRow(SPEED_OPTS, "speedLimit", " km/h");

            final boolean alertOn = cfg.optBoolean("speedAlertSound", true);
            settingsDetail.addView(pillBtn("High-Speed Alert Sound: " + (alertOn ? "ON" : "OFF"), alertOn, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    put("speedAlertSound", !alertOn);
                    saveConfig();
                    renderSettingsDetail();
                }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0, 6));

            settingsDetail.addView(txt("Test Speed Simulator: " + testSpeedKmh + " km/h (0 = live GPS)", 12, theme.textMuted, false));
            SeekBar testSb = new SeekBar(this);
            testSb.setMax(140);
            testSb.setProgress(testSpeedKmh);
            testSb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar sb, int p, boolean u) {
                    testSpeedKmh = p;
                    updateSpeedUI();
                }
                @Override public void onStartTrackingTouch(SeekBar sb) { }
                @Override public void onStopTrackingTouch(SeekBar sb) { }
            });
            settingsDetail.addView(testSb, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 4, 0, 8));
        } else if ("theme".equals(activeSettingsCat)) {
            settingsDetail.addView(txt("Theme & Appearance", 20, theme.textPrimary, true));
            for (final Themes t : Themes.ALL) {
                settingsDetail.addView(pillBtn(t.name + (t.id.equals(theme.id) ? " (ACTIVE)" : ""),
                        t.id.equals(theme.id), new View.OnClickListener() {
                            @Override public void onClick(View v) {
                                theme = t;
                                put("themeId", t.id);
                                saveConfig();
                                applyThemeAll();
                                renderSettingsDetail();
                            }
                        }), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 6));
            }
        } else if ("vehicle".equals(activeSettingsCat)) {
            settingsDetail.addView(txt("Vehicle Profile", 20, theme.textPrimary, true));
            addTextField("Car Name", "carName");
            addTextField("Number Plate", "plate");
            LinearLayout row = new LinearLayout(this);
            row.addView(pillBtn("Choose Car Photo", true, new View.OnClickListener() {
                @Override public void onClick(View v) { pickFile(REQ_PHOTO, "image/*"); }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 8, 0));
            row.addView(pillBtn("Use Default Ritz", false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    photoFile().delete();
                    loadCarBitmap();
                    carView.setCarBitmap(carBitmap);
                    toast("Default Ritz restored");
                }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0, 0));
            settingsDetail.addView(row);
        } else {
            settingsDetail.addView(txt("System & Updates", 20, theme.textPrimary, true));
            settingsDetail.addView(pillBtn("Set as Default Home Screen", true, new View.OnClickListener() {
                @Override public void onClick(View v) { setDefaultHome(true); }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0, 8));
            settingsDetail.addView(pillBtn("Media Access (Track Info)", false, new View.OnClickListener() {
                @Override public void onClick(View v) { safeStart(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 8));
            settingsDetail.addView(pillBtn("Android System Settings", false, new View.OnClickListener() {
                @Override public void onClick(View v) { safeStart(new Intent(Settings.ACTION_SETTINGS)); }
            }));
        }
    }

    private void addTextField(String label, final String key) {
        settingsDetail.addView(txt(label, 12, theme.textMuted, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0, 2));
        EditText et = new EditText(this);
        et.setText(cfg.optString(key, ""));
        et.setTextColor(theme.textPrimary);
        et.setBackground(theme.pill(dp(10), false, panelOpacity));
        et.setPadding(dp(10), dp(8), dp(10), dp(8));
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                put(key, s.toString());
                saveConfig();
                updateClock();
            }
        });
        settingsDetail.addView(et, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 4));
    }

    private void addChipsRow(String[] ids, String[] labels, final String key) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String cur = cfg.optString(key, ids[0]);
        ScrollView hs = new ScrollView(this);
        android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(this);
        for (int i = 0; i < ids.length; i++) {
            final String id = ids[i];
            row.addView(pillBtn(labels[i], id.equals(cur), new View.OnClickListener() {
                @Override public void onClick(View v) {
                    put(key, id);
                    saveConfig();
                    renderSettingsDetail();
                }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 6, 0));
        }
        hsv.addView(row);
        settingsDetail.addView(hsv, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 4));
        hs = null;
    }

    private void addIntChipsRow(int[] vals, final String key, String unit) {
        android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(this);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int cur = cfg.optInt(key, vals[0]);
        for (final int v : vals) {
            String lbl = (v == 0) ? ("welcomeGap".equals(key) ? "Always" : "Off") : (v + unit);
            row.addView(pillBtn(lbl, cur == v, new View.OnClickListener() {
                @Override public void onClick(View view) {
                    put(key, v);
                    saveConfig();
                    renderSettingsDetail();
                }
            }), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 6, 0));
        }
        hsv.addView(row);
        settingsDetail.addView(hsv, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 4));
    }

    private void toggleSettings() {
        settingsOpen = !settingsOpen;
        homeGrid.setVisibility(settingsOpen ? View.GONE : View.VISIBLE);
        settingsScreen.setVisibility(settingsOpen ? View.VISIBLE : View.GONE);
        dockBar.setVisibility(settingsOpen ? View.GONE : View.VISIBLE);
        settingsBtn.setText(settingsOpen ? "Home" : "Settings");
        if (settingsOpen) renderSettingsDetail();
    }

    // ---- Modals: Theme, All Apps Slide-Down, 3D Visualizer, Welcome -------

    private void openThemeModal() {
        themeModalLayer.removeAllViews();
        themeModalLayer.setBackgroundColor(0xBB040812);
        themeModalLayer.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { themeModalLayer.setVisibility(View.GONE); }
        });
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(16), dp(20), dp(16));
        box.setBackground(theme.glassCard(dp(22), 92, 3, theme.accentPrimary));
        box.addView(txt("Customize Theme", 20, theme.textPrimary, true), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 12));
        for (final Themes t : Themes.ALL) {
            box.addView(pillBtn(t.name + (t.id.equals(theme.id) ? "  • ACTIVE" : ""), t.id.equals(theme.id), new View.OnClickListener() {
                @Override public void onClick(View v) {
                    theme = t;
                    put("themeId", t.id);
                    saveConfig();
                    applyThemeAll();
                    themeModalLayer.setVisibility(View.GONE);
                }
            }), lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 8));
        }
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(dp(420), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        themeModalLayer.addView(box, fp);
        themeModalLayer.setVisibility(View.VISIBLE);
    }

    private void openAppsDrawer() {
        appsDrawerLayer.removeAllViews();
        appsDrawerLayer.setBackgroundColor(0xAA040812);
        appsDrawerLayer.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { appsDrawerLayer.setVisibility(View.GONE); }
        });
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(16), dp(14), dp(16), dp(16));
        sheet.setBackground(theme.glassCard(dp(22), 92, 2, theme.accentPrimary));

        LinearLayout hdr = new LinearLayout(this);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(txt("All Apps", 19, theme.textPrimary, true), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f, 0, 0, 0, 0));
        hdr.addView(pillBtn("Close", false, new View.OnClickListener() {
            @Override public void onClick(View v) { appsDrawerLayer.setVisibility(View.GONE); }
        }));
        sheet.addView(hdr, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0, 10));

        ScrollView sv = new ScrollView(this);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(5);
        for (final ResolveInfo ri : installedApps()) {
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(8), dp(8), dp(8), dp(8));
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(ri.loadIcon(getPackageManager()));
            tile.addView(iv, new LinearLayout.LayoutParams(dp(44), dp(44)));
            TextView tv = txt(String.valueOf(ri.loadLabel(getPackageManager())), 11, theme.textPrimary, false);
            tv.setGravity(Gravity.CENTER);
            tv.setMaxLines(1);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tile.addView(tv, new LinearLayout.LayoutParams(dp(88), ViewGroup.LayoutParams.WRAP_CONTENT));
            tile.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    appsDrawerLayer.setVisibility(View.GONE);
                    openAndroidApp(ri.activityInfo.packageName, ri.activityInfo.name);
                }
            });
            grid.addView(tile);
        }
        sv.addView(grid);
        sheet.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(320)));

        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        appsDrawerLayer.addView(sheet, fp);
        appsDrawerLayer.setVisibility(View.VISIBLE);
        TranslateAnimation anim = new TranslateAnimation(0, 0, -dp(360), 0);
        anim.setDuration(260);
        sheet.startAnimation(anim);
    }

    private void openVisualizer() {
        visualizerLayer.removeAllViews();
        waveView = new WaveVisualizerView(this);
        waveView.setTheme(theme);
        waveView.setPlaying(isPlaying);
        visualizerLayer.addView(waveView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout ov = new LinearLayout(this);
        ov.setOrientation(LinearLayout.VERTICAL);
        ov.setGravity(Gravity.CENTER);
        ov.setPadding(dp(24), dp(24), dp(24), dp(24));

        visTitle = txt(TextUtils.isEmpty(lastTrackTitle) ? "Music Visualizer" : lastTrackTitle, 26, theme.textPrimary, true);
        visTitle.setGravity(Gravity.CENTER);
        visArtist = txt(TextUtils.isEmpty(lastTrackArtist) ? "3D Waves • Tap Close to return" : lastTrackArtist, 14, theme.textMuted, false);
        visArtist.setGravity(Gravity.CENTER);
        ov.addView(visTitle);
        ov.addView(visArtist, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 6, 0, 22));

        LinearLayout ctrls = new LinearLayout(this);
        ctrls.setGravity(Gravity.CENTER);
        ctrls.addView(pillBtn("⏮", false, new View.OnClickListener() {
            @Override public void onClick(View v) { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS); }
        }), lp(dp(54), dp(44), 0, 0, 0, 12, 0));
        visPlayBtn = pillBtn(isPlaying ? "⏸" : "▶", true, new View.OnClickListener() {
            @Override public void onClick(View v) { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); }
        });
        ctrls.addView(visPlayBtn, lp(dp(64), dp(48), 0, 0, 0, 12, 0));
        ctrls.addView(pillBtn("⏭", false, new View.OnClickListener() {
            @Override public void onClick(View v) { sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT); }
        }));
        ov.addView(ctrls);
        visualizerLayer.addView(ov, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView close = pillBtn("✕ Close", false, new View.OnClickListener() {
            @Override public void onClick(View v) { visualizerLayer.setVisibility(View.GONE); }
        });
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        cp.setMargins(0, dp(16), dp(18), 0);
        visualizerLayer.addView(close, cp);
        visualizerLayer.setVisibility(View.VISIBLE);
    }

    private void showWelcome(boolean isBye) {
        String tpl = isBye ? cfg.optString("byeMessage", "Bye {name}!") : cfg.optString("message", "{greeting}, {name}. Welcome back!");
        String line = fillTemplate(tpl);
        String sound = cfg.optString("sound", "airline");
        String voiceLine = ("cabin".equals(sound) || "airline".equals(sound)) && !isBye
                ? "Attention please. Welcome aboard, Captain " + cfg.optString("name", "Imran") + ". Please fasten your seat belt, and enjoy the ride."
                : line;
        showOverlayScreen(line, cfg.optString("carName", "Maruti Suzuki Ritz"), false);
        if (!"off".equals(sound)) playSound(isBye ? "chime_voice" : sound, voiceLine);
        handler.removeCallbacks(dismissOverlayTask);
        handler.postDelayed(dismissOverlayTask, isBye ? 5500 : 6500);
    }

    private void showSaver() {
        showOverlayScreen(cfg.optString("name", "Imran"), cfg.optString("carName", "Tap to return"), true);
        String msg = cfg.optString("saverMessage", "");
        if (!TextUtils.isEmpty(msg)) playSound("voice", fillTemplate(msg));
    }

    private void showOverlayScreen(String headline, String sub, boolean showClock) {
        overlayLayer.removeAllViews();
        overlayLayer.setBackgroundColor(theme.bgBase);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(dp(20), dp(16), dp(20), dp(16));
        if (showClock) {
            col.addView(txt(formatClock(), 38, theme.textPrimary, true));
        }
        PlatformCarView cv = new PlatformCarView(this);
        cv.setTheme(theme);
        cv.setCarBitmap(carBitmap);
        col.addView(cv, new LinearLayout.LayoutParams(dp(360), dp(190)));
        TextView hl = txt(headline, 24, theme.textPrimary, true);
        hl.setGravity(Gravity.CENTER);
        col.addView(hl, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 8, 0, 4));
        col.addView(txt(sub, 14, theme.accentPrimary, true));
        col.addView(txt("Tap anywhere to continue", 11, theme.textMuted, false), lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 10, 0, 0));
        overlayLayer.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlayLayer.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hideOverlay(); }
        });
        overlayLayer.setVisibility(View.VISIBLE);
        overlayShowing = true;
    }

    private void hideOverlay() {
        handler.removeCallbacks(dismissOverlayTask);
        stopSound();
        overlayLayer.setVisibility(View.GONE);
        overlayShowing = false;
        lastInteraction = SystemClock.elapsedRealtime();
    }

    private void closeModals() {
        hideOverlay();
        themeModalLayer.setVisibility(View.GONE);
        appsDrawerLayer.setVisibility(View.GONE);
        visualizerLayer.setVisibility(View.GONE);
    }

    // ---- Theme Refresh ----------------------------------------------------

    private void applyThemeAll() {
        root.setBackgroundColor(theme.bgBase);
        updateViewTags(mainColumn);
        updateMusicTabs();
        if (speedoView != null) speedoView.setTheme(theme);
        if (carView != null) carView.setTheme(theme);
        if (waveView != null) waveView.setTheme(theme);
        rebuildDock();
        updateClock();
    }

    private void updateViewTags(View v) {
        if ("glowCard".equals(v.getTag())) {
            v.setBackground(theme.glassCard(dp(20), panelOpacity, 3, theme.accentPrimary));
        } else if ("glassCard".equals(v.getTag())) {
            v.setBackground(theme.glassCard(dp(20), panelOpacity, 2, Themes.withAlpha(theme.accentPrimary, 95)));
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) updateViewTags(vg.getChildAt(i));
        }
    }

    // ---- Clock, Speed, Media & Alerts -------------------------------------

    private String formatClock() {
        String pat = DateFormat.is24HourFormat(this) ? "HH:mm" : "h:mm a";
        return new SimpleDateFormat(pat, Locale.getDefault()).format(new Date());
    }

    private void updateClock() {
        int h = Integer.parseInt(new SimpleDateFormat("H", Locale.US).format(new Date()));
        String g = h >= 4 && h < 12 ? "Good morning" : h >= 12 && h < 17 ? "Good afternoon" : "Good evening";
        greetView.setText(g + ", " + cfg.optString("name", "Imran"));
        clockView.setText(formatClock());
        dateView.setText(new SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).format(new Date()) + " • 24°C Clear");
    }

    private void updateSpeedUI() {
        float effMps = testSpeedKmh > 0 ? testSpeedKmh / 3.6f : gpsSpeedMps;
        int limit = cfg.optInt("speedLimit", 80);
        if (speedoView != null) speedoView.setSpeed(effMps, limit);
        int kmh = Math.round(effMps * 3.6f);
        boolean over = kmh > limit;
        if (over) {
            if (!alertShaking) {
                alertShaking = true;
                TranslateAnimation shake = new TranslateAnimation(-8, 8, 0, 0);
                shake.setDuration(75);
                shake.setRepeatCount(TranslateAnimation.INFINITE);
                shake.setRepeatMode(TranslateAnimation.REVERSE);
                mainColumn.startAnimation(shake);
            }
            if (cfg.optBoolean("speedAlertSound", true) && toneGen != null
                    && SystemClock.elapsedRealtime() - lastBeepAt > 950) {
                lastBeepAt = SystemClock.elapsedRealtime();
                try { toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 180); } catch (Throwable ignored) { }
            }
        } else if (alertShaking) {
            alertShaking = false;
            mainColumn.clearAnimation();
        }
    }

    private void pollMedia() {
        try {
            MediaController c = activeMediaController();
            if (c != null) {
                PlaybackState ps = c.getPlaybackState();
                isPlaying = ps != null && ps.getState() == PlaybackState.STATE_PLAYING;
                MediaMetadata m = c.getMetadata();
                if (m != null) {
                    CharSequence t = m.getText(MediaMetadata.METADATA_KEY_TITLE);
                    if (t == null) t = m.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
                    CharSequence a = m.getText(MediaMetadata.METADATA_KEY_ARTIST);
                    lastTrackTitle = t == null ? "" : t.toString();
                    lastTrackArtist = a == null ? "" : a.toString();
                }
            }
        } catch (Throwable ignored) { }

        if (speedoView != null) speedoView.setPlaying(isPlaying);
        if (waveView != null) waveView.setPlaying(isPlaying);
        playPauseBtn.setText(isPlaying ? "⏸" : "▶");
        if (visPlayBtn != null) visPlayBtn.setText(isPlaying ? "⏸" : "▶");
        if (!TextUtils.isEmpty(lastTrackTitle)) {
            trackBadge.setText("LIVE AUDIO");
            trackTitle.setText(lastTrackTitle);
            trackArtist.setText(TextUtils.isEmpty(lastTrackArtist) ? "Playing now" : lastTrackArtist);
            if (visTitle != null) visTitle.setText(lastTrackTitle);
            if (visArtist != null) visArtist.setText(TextUtils.isEmpty(lastTrackArtist) ? "Playing now" : lastTrackArtist);
        }
        if (volSeek != null) {
            volSeek.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        }
    }

    private MediaController activeMediaController() {
        try {
            if (Build.VERSION.SDK_INT < 21) return null;
            MediaSessionManager msm = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
            List<MediaController> list = msm.getActiveSessions(new ComponentName(this, MediaListener.class));
            if (list == null || list.isEmpty()) return null;
            for (MediaController mc : list) {
                PlaybackState ps = mc.getPlaybackState();
                if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) return mc;
            }
            return list.get(0);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void sendMediaKey(int key) {
        try {
            MediaController c = activeMediaController();
            if (c != null) {
                MediaController.TransportControls t = c.getTransportControls();
                if (key == KeyEvent.KEYCODE_MEDIA_NEXT) t.skipToNext();
                else if (key == KeyEvent.KEYCODE_MEDIA_PREVIOUS) t.skipToPrevious();
                else if (isPlaying) t.pause();
                else t.play();
                handler.postDelayed(new Runnable() { @Override public void run() { pollMedia(); } }, 250);
                return;
            }
        } catch (Throwable ignored) { }
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        handler.postDelayed(new Runnable() { @Override public void run() { pollMedia(); } }, 250);
    }

    private void tryStartGps() {
        try {
            LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (lm != null && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, gpsListener);
            }
        } catch (Throwable ignored) {
            // Location permission may not be granted; Test Speed simulator works anytime
        }
    }

    // ---- Sound & TTS (No delay after chime + Airline + Person Voices) -----

    private void initTts() {
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS) { ttsFailed = true; return; }
                int lang = tts.setLanguage(new Locale("en", "IN"));
                if (lang == TextToSpeech.LANG_MISSING_DATA || lang == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.getDefault());
                }
                ttsReady = true;
                if (pendingSpeech != null) {
                    String s = pendingSpeech;
                    pendingSpeech = null;
                    say(s);
                }
            }
        });
    }

    private void applyVoiceStyle() {
        if (!ttsReady || tts == null) return;
        String style = cfg.optString("voiceStyle", "default");
        float pitch = 1.0f, rate = 1.0f;
        if ("female".equals(style)) { pitch = 1.18f; rate = 0.98f; }
        else if ("male".equals(style)) { pitch = 0.85f; rate = 0.96f; }
        else if ("captain".equals(style)) { pitch = 0.78f; rate = 0.90f; }
        else if ("warm".equals(style)) { pitch = 1.06f; rate = 0.92f; }
        try {
            tts.setPitch(pitch);
            tts.setSpeechRate(rate);
            if ("female".equals(style) || "male".equals(style) || "captain".equals(style)) {
                Set<Voice> voices = tts.getVoices();
                if (voices != null) {
                    boolean wantFem = "female".equals(style);
                    for (Voice v : voices) {
                        if (v == null || v.getLocale() == null) continue;
                        if (!"en".equalsIgnoreCase(v.getLocale().getLanguage())) continue;
                        String n = v.getName() == null ? "" : v.getName().toLowerCase(Locale.US);
                        boolean isFem = n.contains("female") || n.contains("-f") || n.contains("sfg") || n.contains("iom");
                        boolean isMal = n.contains("male") || n.contains("-m") || n.contains("iol") || n.contains("iob");
                        if ((wantFem && isFem) || (!wantFem && isMal)) { tts.setVoice(v); break; }
                    }
                }
            }
        } catch (Exception ignored) { }
    }

    private void playSound(String mode, final String text) {
        stopSound();
        Runnable speak = new Runnable() {
            @Override public void run() { pendingSpeakTask = null; say(text); }
        };
        if ("chime_voice".equals(mode)) {
            playClip(R.raw.chime, null);
            pendingSpeakTask = speak;
            handler.postDelayed(speak, 260);
        } else if ("airline".equals(mode) || "cabin".equals(mode)) {
            playClip(R.raw.cabin, null);
            pendingSpeakTask = speak;
            handler.postDelayed(speak, 320);
        } else if ("voice".equals(mode)) {
            say(text);
        } else if ("chime".equals(mode)) {
            playClip(R.raw.chime, null);
        } else if ("audio".equals(mode)) {
            if (audioFile().exists()) {
                playClip(0, audioFile());
                handler.postDelayed(stopLongClip, MAX_CUSTOM_AUDIO_MS);
            } else {
                say(text);
            }
        }
    }

    private void say(String text) {
        if (ttsReady) {
            applyVoiceStyle();
            audio.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK);
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "swagat");
        } else if (ttsFailed) {
            ttsFailed = false;
            if (tts != null) tts.shutdown();
            pendingSpeech = text;
            initTts();
        } else {
            pendingSpeech = text;
        }
    }

    private void playClip(int resId, File file) {
        MediaPlayer mp = new MediaPlayer();
        try {
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
            if (file != null) {
                FileInputStream in = new FileInputStream(file);
                try { mp.setDataSource(in.getFD()); } finally { in.close(); }
            } else {
                AssetFileDescriptor fd = getResources().openRawResourceFd(resId);
                try { mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength()); }
                finally { fd.close(); }
            }
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer done) {
                    done.release();
                    if (mediaPlayer == done) mediaPlayer = null;
                }
            });
            mp.prepare();
            mediaPlayer = mp;
            mp.start();
        } catch (Exception e) {
            mp.release();
        }
    }

    private void stopSound() {
        handler.removeCallbacks(stopLongClip);
        if (pendingSpeakTask != null) {
            handler.removeCallbacks(pendingSpeakTask);
            pendingSpeakTask = null;
        }
        pendingSpeech = null;
        if (mediaPlayer != null) {
            try { mediaPlayer.release(); } catch (Exception ignored) { }
            mediaPlayer = null;
        }
        if (ttsReady) tts.stop();
        try { audio.abandonAudioFocus(focusListener); } catch (Exception ignored) { }
    }

    // ---- Assets & Files ---------------------------------------------------

    private File photoFile() { return new File(getFilesDir(), "car.jpg"); }
    private File audioFile() { return new File(getFilesDir(), "welcome.audio"); }

    private void loadCarBitmap() {
        try {
            if (photoFile().exists()) {
                carBitmap = BitmapFactory.decodeFile(photoFile().getAbsolutePath());
                if (carBitmap != null) return;
            }
        } catch (Throwable ignored) { }
        try {
            InputStream is = getAssets().open("ritz.png");
            carBitmap = BitmapFactory.decodeStream(is);
            is.close();
        } catch (Throwable ignored) { }
    }

    private void pickFile(int req, String mime) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime);
        try { startActivityForResult(i, req); }
        catch (Exception e) { toast("File picker not available"); }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        File dst = (req == REQ_PHOTO) ? photoFile() : audioFile();
        try {
            InputStream in = getContentResolver().openInputStream(data.getData());
            FileOutputStream out = new FileOutputStream(dst);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            out.close();
            if (req == REQ_PHOTO) {
                loadCarBitmap();
                if (carView != null) carView.setCarBitmap(carBitmap);
                toast("Car photo updated");
            } else {
                put("sound", "audio");
                saveConfig();
                toast("Custom welcome audio saved");
            }
        } catch (Exception e) {
            toast("Could not save file");
        }
    }

    // ---- System Helpers ---------------------------------------------------

    private List<ResolveInfo> installedApps() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(i, 0);
        Collections.sort(list, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo a, ResolveInfo b) {
                return String.valueOf(a.loadLabel(getPackageManager()))
                        .compareToIgnoreCase(String.valueOf(b.loadLabel(getPackageManager())));
            }
        });
        return list;
    }

    private Drawable loadAppIcon(String pkg, String cls) {
        try {
            return getPackageManager().getActivityIcon(new ComponentName(pkg, cls));
        } catch (Exception e) {
            try { return getPackageManager().getApplicationIcon(pkg); }
            catch (Exception ignored) { return null; }
        }
    }

    private void openAndroidApp(String pkg, String cls) {
        safeStart(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(pkg, cls).addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
    }

    private void setDefaultHome(boolean on) {
        getPackageManager().setComponentEnabledSetting(
                new ComponentName(this, getPackageName() + ".HomeAlias"),
                on ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
        if (on) safeStart(new Intent(Settings.ACTION_HOME_SETTINGS));
    }

    private String fillTemplate(String tpl) {
        int h = Integer.parseInt(new SimpleDateFormat("H", Locale.US).format(new Date()));
        String g = h >= 4 && h < 12 ? "Good morning" : h >= 12 && h < 17 ? "Good afternoon" : "Good evening";
        return tpl.replace("{greeting}", g).replace("{name}", cfg.optString("name", "Imran"));
    }

    private void safeStart(Intent i) {
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception e) { toast("Cannot open screen"); }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
