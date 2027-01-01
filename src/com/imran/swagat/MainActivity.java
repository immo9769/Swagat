package com.imran.swagat;

import android.app.Activity;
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
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.media.ExifInterface;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.text.format.DateFormat;
import android.util.Base64;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** One screen: a bundled web UI, plus the few things only Android can do. */
public class MainActivity extends Activity {

    private static final int PICK_PHOTO = 1;
    private static final int PICK_AUDIO = 2;
    private static final int PICK_SPIN = 3;
    private static final int MAX_CUSTOM_AUDIO_MS = 30000;

    private final Handler handler = new Handler();
    private SharedPreferences prefs;
    private AudioManager audio;
    private WebView web;
    private BroadcastReceiver screenOffReceiver;

    private MediaPlayer player;
    private TextToSpeech tts;
    private boolean ttsReady;
    private boolean ttsFailed;
    private String pendingSpeech;

    private volatile boolean welcomePending;
    private boolean resumed;
    private boolean pageReady;
    private boolean editing;
    private long screenOffAt;

    private final Runnable stopLongClip = new Runnable() {
        @Override public void run() {
            stopSound();
        }
    };

    private final AudioManager.OnAudioFocusChangeListener focusListener =
            new AudioManager.OnAudioFocusChangeListener() {
                @Override public void onAudioFocusChange(int change) {
                }
            };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        prefs = getSharedPreferences("swagat", MODE_PRIVATE);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        welcomePending = welcomeDueOnStart(getIntent());

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#080E1A"));
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setAllowFileAccessFromFileURLs(true);
        ws.setAllowUniversalAccessFromFileURLs(true);
        ws.setTextZoom(100);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return true; // only the bundled page is ever shown
            }

            @Override public void onPageFinished(WebView view, String url) {
                pageReady = true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Native");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");

        initTts();

        screenOffReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                screenOffAt = SystemClock.elapsedRealtime();
                stopSound();
            }
        };
        registerReceiver(screenOffReceiver, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        applyFullscreen();
        web.onResume();
        if (pageReady) js("window.App && App.resume()");

        PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
        if (screenOffAt > 0 && power.isInteractive()) {
            if (SystemClock.elapsedRealtime() - screenOffAt >= welcomeGapMs()) {
                if (pageReady) js("window.App && App.welcome()");
                else welcomePending = true;
            }
            screenOffAt = 0;
        }
    }

    @Override
    protected void onPause() {
        resumed = false;
        if (pageReady) js("window.App && App.pause()");
        web.onPause();
        prefs.edit()
                .putLong("lastSeen", SystemClock.elapsedRealtime())
                .putInt("bootCount", bootCount())
                .apply();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(screenOffReceiver);
        stopSound();
        if (tts != null) tts.shutdown();
        ViewGroup parent = (ViewGroup) web.getParent();
        if (parent != null) parent.removeView(web);
        web.destroy();
        web = null;
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyFullscreen();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.hasCategory(Intent.CATEGORY_HOME)) js("window.App && App.home()");
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.App ? App.back() : false", new ValueCallback<String>() {
            @Override public void onReceiveValue(String handled) {
                if (!"true".equals(handled) && !isDefaultHome()) finish();
            }
        });
    }

    // ---- welcome timing ---------------------------------------------------

    private boolean welcomeDueOnStart(Intent intent) {
        if (intent != null && (intent.hasCategory(Intent.CATEGORY_LAUNCHER)
                || intent.hasCategory(Intent.CATEGORY_HOME))) return true;
        long last = prefs.getLong("lastSeen", -1);
        long now = SystemClock.elapsedRealtime();
        if (last < 0 || now < last || bootCount() != prefs.getInt("bootCount", -1)) return true;
        return now - last >= welcomeGapMs();
    }

    private long welcomeGapMs() {
        return settings().optInt("welcomeGap", 1) * 60000L;
    }

    private int bootCount() {
        return Settings.Global.getInt(getContentResolver(), "boot_count", 0);
    }

    private JSONObject settings() {
        try {
            return new JSONObject(prefs.getString("settings", "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private void applyFullscreen() {
        int flags = View.SYSTEM_UI_FLAG_VISIBLE;
        // System bars stay visible while typing so the keyboard can resize the page.
        if (!editing && settings().optBoolean("fullscreen", true)) {
            flags = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    // ---- sound ------------------------------------------------------------

    private void initTts() {
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS) {
                    ttsFailed = true;
                    if (pendingSpeech != null) toast("Voice engine nahi mila. Text-to-speech settings check karo.");
                    pendingSpeech = null;
                    return;
                }
                int lang = tts.setLanguage(new Locale("en", "IN"));
                if (lang == TextToSpeech.LANG_MISSING_DATA || lang == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.getDefault());
                }
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) {
                    }

                    @Override public void onDone(String id) {
                        releaseFocusLater();
                    }

                    @Override public void onError(String id) {
                        releaseFocusLater();
                    }
                });
                ttsReady = true;
                if (pendingSpeech != null) {
                    String text = pendingSpeech;
                    pendingSpeech = null;
                    say(text);
                }
            }
        });
    }

    private Runnable pendingSpeakTask;

    private void applyVoiceStyle() {
        if (!ttsReady || tts == null) return;
        String style = settings().optString("voiceStyle", "default");
        float pitch = 1.0f;
        float rate = 1.0f;
        if ("female".equals(style)) {
            pitch = 1.18f;
            rate = 0.98f;
        } else if ("male".equals(style)) {
            pitch = 0.85f;
            rate = 0.96f;
        } else if ("captain".equals(style)) {
            pitch = 0.78f;
            rate = 0.90f;
        } else if ("warm".equals(style)) {
            pitch = 1.06f;
            rate = 0.92f;
        }
        try {
            tts.setPitch(pitch);
            tts.setSpeechRate(rate);
            if ("female".equals(style) || "male".equals(style) || "captain".equals(style)) {
                java.util.Set<android.speech.tts.Voice> voices = tts.getVoices();
                if (voices != null) {
                    boolean wantFemale = "female".equals(style);
                    for (android.speech.tts.Voice v : voices) {
                        if (v == null || v.getLocale() == null) continue;
                        String n = v.getName() == null ? "" : v.getName().toLowerCase(Locale.US);
                        if (!"en".equalsIgnoreCase(v.getLocale().getLanguage())) continue;
                        boolean isFem = n.contains("female") || n.contains("-f") || n.contains("sfg") || n.contains("iom");
                        boolean isMal = n.contains("male") || n.contains("-m") || n.contains("iol") || n.contains("iob");
                        if ((wantFemale && isFem) || (!wantFemale && isMal)) {
                            tts.setVoice(v);
                            break;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // keep default engine voice if selection fails
        }
    }

    private void play(String mode, final String text) {
        stopSound();
        Runnable speak = new Runnable() {
            @Override public void run() {
                pendingSpeakTask = null;
                say(text);
            }
        };
        if ("chime_voice".equals(mode)) {
            // Start welcome message immediately after the chime attack (no trailing silence delay)
            playClip(R.raw.chime, null, null);
            pendingSpeakTask = speak;
            handler.postDelayed(speak, 260);
        } else if ("cabin".equals(mode) || "airline".equals(mode)) {
            // Play airline ding-dong chime and begin greeting immediately without delay
            playClip(R.raw.cabin, null, null);
            pendingSpeakTask = speak;
            handler.postDelayed(speak, 320);
        } else if ("voice".equals(mode)) {
            say(text);
        } else if ("chime".equals(mode)) {
            playClip(R.raw.chime, null, null);
        } else if ("audio".equals(mode)) {
            if (audioFile().exists()) {
                playClip(0, audioFile(), null);
                handler.postDelayed(stopLongClip, MAX_CUSTOM_AUDIO_MS);
            } else {
                say(text);
            }
        }
    }

    private void say(String text) {
        if (ttsReady) {
            applyVoiceStyle();
            requestFocus();
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "swagat");
        } else if (ttsFailed) {
            // engine may have been installed after start: try again
            ttsFailed = false;
            if (tts != null) tts.shutdown();
            pendingSpeech = text;
            initTts();
        } else {
            pendingSpeech = text;
        }
    }

    /** Plays a bundled clip (resId) or a file, then runs {@code then} if given. */
    private void playClip(int resId, File file, final Runnable then) {
        MediaPlayer mp = new MediaPlayer();
        try {
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
            if (file != null) {
                FileInputStream in = new FileInputStream(file);
                try {
                    mp.setDataSource(in.getFD());
                } finally {
                    in.close();
                }
            } else {
                AssetFileDescriptor fd = getResources().openRawResourceFd(resId);
                try {
                    mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
                } finally {
                    fd.close();
                }
            }
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer done) {
                    releasePlayer();
                    if (then != null) then.run();
                    else abandonFocus();
                }
            });
            mp.prepare();
            player = mp;
            requestFocus();
            mp.start();
        } catch (Exception e) {
            mp.release();
            player = null;
            abandonFocus();
            toast("Audio play nahi hui");
        }
    }

    private void stopSound() {
        handler.removeCallbacks(stopLongClip);
        if (pendingSpeakTask != null) {
            handler.removeCallbacks(pendingSpeakTask);
            pendingSpeakTask = null;
        }
        pendingSpeech = null;
        releasePlayer();
        if (ttsReady) tts.stop();
        abandonFocus();
    }

    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
    }

    // "May duck": music gets quieter during the welcome instead of pausing.
    private void requestFocus() {
        audio.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK);
    }

    private void abandonFocus() {
        audio.abandonAudioFocus(focusListener);
    }

    private void releaseFocusLater() {
        handler.post(new Runnable() {
            @Override public void run() {
                abandonFocus();
            }
        });
    }

    // ---- files ------------------------------------------------------------

    private File photoFile() {
        return new File(getFilesDir(), "car.img");
    }

    private File audioFile() {
        return new File(getFilesDir(), "welcome.audio");
    }

    private void copyUri(Uri uri, File dest, long max) throws IOException {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("file open nahi hui");
        try {
            OutputStream out = new FileOutputStream(dest);
            try {
                byte[] buf = new byte[65536];
                long total = 0;
                int n;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > max) throw new IOException("file bahut badi hai");
                    out.write(buf, 0, n);
                }
            } finally {
                out.close();
            }
        } finally {
            in.close();
        }
    }

    /** Stores the picked photo upright and no larger than 1280px. */
    private void importPhoto(Uri uri) throws IOException {
        File tmp = new File(getCacheDir(), "pick.tmp");
        try {
            copyUri(uri, tmp, 40L * 1024 * 1024);
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(tmp.getPath(), bounds);
            if (bounds.outWidth <= 0) throw new IOException("ye image nahi hai");

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / (opts.inSampleSize * 2) >= 1280) {
                opts.inSampleSize *= 2;
            }
            Bitmap src = BitmapFactory.decodeFile(tmp.getPath(), opts);
            if (src == null) throw new IOException("ye image nahi hai");

            int turn = 0;
            try {
                int o = new ExifInterface(tmp.getPath())
                        .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                if (o == ExifInterface.ORIENTATION_ROTATE_90) turn = 90;
                else if (o == ExifInterface.ORIENTATION_ROTATE_180) turn = 180;
                else if (o == ExifInterface.ORIENTATION_ROTATE_270) turn = 270;
            } catch (IOException ignored) {
                // no orientation data: keep as is
            }

            float scale = Math.min(1f, 1280f / Math.max(src.getWidth(), src.getHeight()));
            Matrix m = new Matrix();
            m.postScale(scale, scale);
            m.postRotate(turn);
            Bitmap out = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);

            boolean png = out.hasAlpha(); // keep cut-out backgrounds transparent
            File next = new File(getFilesDir(), "car.tmp");
            FileOutputStream os = new FileOutputStream(next);
            try {
                out.compress(png ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 88, os);
            } finally {
                os.close();
            }
            if (!next.renameTo(photoFile())) throw new IOException("save nahi hui");
            prefs.edit().putString("photoMime", png ? "image/png" : "image/jpeg").apply();
        } finally {
            tmp.delete();
        }
    }

    private File spinDir() {
        File dir = new File(getFilesDir(), "spin");
        dir.mkdirs();
        return dir;
    }

    private void clearSpin() {
        File[] files = spinDir().listFiles();
        if (files != null) for (File f : files) f.delete();
    }

    /** 360 view: photos taken walking around the car, ordered by file name (camera order). */
    private void importSpin(Uri single, android.content.ClipData clip) throws IOException {
        List<Uri> uris = new java.util.ArrayList<Uri>();
        if (clip != null) for (int i = 0; i < clip.getItemCount(); i++) uris.add(clip.getItemAt(i).getUri());
        else uris.add(single);
        if (uris.size() < 8 || uris.size() > 36) throw new IOException("8 se 36 photos select karo");
        Collections.sort(uris, new java.util.Comparator<Uri>() {
            @Override public int compare(Uri a, Uri b) {
                return displayName(a).compareTo(displayName(b));
            }
        });
        clearSpin();
        for (int i = 0; i < uris.size(); i++) {
            File tmp = new File(getCacheDir(), "spin.tmp");
            copyUri(uris.get(i), tmp, 40L * 1024 * 1024);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(tmp.getPath(), o);
            o.inSampleSize = 1;
            while (Math.max(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= 800) o.inSampleSize *= 2;
            o.inJustDecodeBounds = false;
            Bitmap src = BitmapFactory.decodeFile(tmp.getPath(), o);
            if (src == null) throw new IOException("ek file image nahi hai");
            int turn = 0;
            try {
                int e = new ExifInterface(tmp.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
                turn = e == 6 ? 90 : e == 3 ? 180 : e == 8 ? 270 : 0;
            } catch (IOException ignored) {
                // keep as is
            }
            float scale = Math.min(1f, 800f / Math.max(src.getWidth(), src.getHeight()));
            Matrix m = new Matrix();
            m.postScale(scale, scale);
            m.postRotate(turn);
            Bitmap out = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
            boolean png = out.hasAlpha();
            FileOutputStream os = new FileOutputStream(
                    new File(spinDir(), String.format(Locale.US, "%02d%s", i, png ? ".png" : ".jpg")));
            try {
                out.compress(png ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 85, os);
            } finally {
                os.close();
            }
            tmp.delete();
        }
    }

    private String displayName(Uri uri) {
        android.database.Cursor c = getContentResolver().query(uri,
                new String[] {android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null);
        try {
            if (c != null && c.moveToFirst() && c.getString(0) != null) return c.getString(0);
        } finally {
            if (c != null) c.close();
        }
        return uri.toString();
    }

    private void importAudio(Uri uri) throws IOException {
        File tmp = new File(getFilesDir(), "welcome.tmp");
        copyUri(uri, tmp, 25L * 1024 * 1024);
        MediaPlayer probe = new MediaPlayer();
        try {
            FileInputStream in = new FileInputStream(tmp);
            try {
                probe.setDataSource(in.getFD());
            } finally {
                in.close();
            }
            probe.prepare();
        } catch (Exception e) {
            tmp.delete();
            throw new IOException("ye audio file nahi hai");
        } finally {
            probe.release();
        }
        if (!tmp.renameTo(audioFile())) throw new IOException("save nahi hui");
    }

    private void pick(String type, int request) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType(type);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, request);
        } catch (Exception e) {
            toast("Is device pe file picker nahi hai. File manager app install karo.");
        }
    }

    @Override
    protected void onActivityResult(final int request, int result, Intent data) {
        if (result != RESULT_OK || data == null) return;
        final Uri uri = data.getData();
        final android.content.ClipData clip = data.getClipData();
        if (uri == null && clip == null) return;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    if (request == PICK_SPIN) {
                        importSpin(uri, clip);
                        js("window.App && App.spinChanged()");
                    } else if (request == PICK_PHOTO) {
                        importPhoto(uri);
                        js("window.App && App.photoChanged()");
                    } else if (request == PICK_AUDIO) {
                        importAudio(uri);
                        js("window.App && App.audioChanged()");
                    }
                } catch (Throwable e) {
                    toast("File load nahi hui: " + e.getMessage());
                }
            }
        }).start();
    }

    /** The playing (else most recent) media session; null if none or no notification access. */
    private android.media.session.MediaController player() {
        try {
            android.media.session.MediaSessionManager m =
                    (android.media.session.MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
            List<android.media.session.MediaController> all =
                    m.getActiveSessions(new ComponentName(this, MediaListener.class));
            for (android.media.session.MediaController c : all) {
                if (c.getPlaybackState() != null
                        && c.getPlaybackState().getState() == android.media.session.PlaybackState.STATE_PLAYING) {
                    return c;
                }
            }
            return all.isEmpty() ? null : all.get(0);
        } catch (SecurityException e) {
            return null;
        }
    }

    private boolean hasMediaAccess() {
        String on = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return on != null && on.contains(getPackageName() + "/");
    }

    private String drawableData(Drawable d) {
        Bitmap b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, 96, 96);
        d.draw(new Canvas(b));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.PNG, 100, out);
        return "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    // ---- helpers ----------------------------------------------------------

    private void js(final String code) {
        handler.post(new Runnable() {
            @Override public void run() {
                if (web != null) web.evaluateJavascript(code, null);
            }
        });
    }

    private void toast(final String message) {
        handler.post(new Runnable() {
            @Override public void run() {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean isDefaultHome() {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo info = getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        return info != null && info.activityInfo != null
                && getPackageName().equals(info.activityInfo.packageName);
    }

    private void safeStart(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            toast("Is device pe ye app nahi mila");
        }
    }

    // ---- called from app.js -----------------------------------------------

    private class Bridge {

        @JavascriptInterface
        public String load() {
            return prefs.getString("settings", "{}");
        }

        @JavascriptInterface
        public void save(String json) {
            prefs.edit().putString("settings", json).apply();
        }

        @JavascriptInterface
        public boolean consumeWelcome() {
            boolean due = welcomePending;
            welcomePending = false;
            return due;
        }

        @JavascriptInterface
        public void play(final String mode, final String text) {
            handler.post(new Runnable() {
                @Override public void run() {
                    if (resumed) MainActivity.this.play(mode, text);
                }
            });
        }

        @JavascriptInterface
        public void stop() {
            handler.post(new Runnable() {
                @Override public void run() {
                    stopSound();
                }
            });
        }

        @JavascriptInterface
        public void pickPhoto() {
            handler.post(new Runnable() {
                @Override public void run() {
                    pick("image/*", PICK_PHOTO);
                }
            });
        }

        @JavascriptInterface
        public void pickAudio() {
            handler.post(new Runnable() {
                @Override public void run() {
                    pick("audio/*", PICK_AUDIO);
                }
            });
        }

        @JavascriptInterface
        public void pickSpin() {
            handler.post(new Runnable() {
                @Override public void run() {
                    Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                    i.setType("image/*");
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                    try {
                        startActivityForResult(i, PICK_SPIN);
                    } catch (Exception e) {
                        toast("File picker nahi mila");
                    }
                }
            });
        }

        @JavascriptInterface
        public String spin() {
            JSONArray out = new JSONArray();
            File[] files = spinDir().listFiles();
            if (files != null) {
                java.util.Arrays.sort(files);
                for (File f : files) out.put(Uri.fromFile(f).toString() + "?v=" + f.lastModified());
            }
            return out.toString();
        }

        @JavascriptInterface
        public void removeSpin() {
            clearSpin();
        }

        @JavascriptInterface
        public String photo() {
            if (!photoFile().exists()) return "";
            try {
                FileInputStream in = new FileInputStream(photoFile());
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                try {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                } finally {
                    in.close();
                }
                return "data:" + prefs.getString("photoMime", "image/jpeg") + ";base64,"
                        + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
            } catch (IOException e) {
                return "";
            }
        }

        @JavascriptInterface
        public boolean hasAudio() {
            return audioFile().exists();
        }

        @JavascriptInterface
        public void removePhoto() {
            photoFile().delete();
        }

        @JavascriptInterface
        public void removeAudio() {
            audioFile().delete();
        }

        @JavascriptInterface
        public String apps() {
            PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> found = pm.queryIntentActivities(main, 0);
            Collections.sort(found, new ResolveInfo.DisplayNameComparator(pm));
            JSONArray out = new JSONArray();
            for (ResolveInfo info : found) {
                if (getPackageName().equals(info.activityInfo.packageName)) continue;
                try {
                    out.put(new JSONObject()
                            .put("p", info.activityInfo.packageName)
                            .put("c", info.activityInfo.name)
                            .put("n", info.loadLabel(pm).toString()));
                } catch (Exception ignored) {
                    // skip an entry we cannot describe
                }
            }
            return out.toString();
        }

        @JavascriptInterface
        public String icon(String pkg, String cls) {
            try {
                Drawable d = getPackageManager().getActivityIcon(new ComponentName(pkg, cls));
                Bitmap b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
                d.setBounds(0, 0, 96, 96);
                d.draw(new Canvas(b));
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                b.compress(Bitmap.CompressFormat.PNG, 100, out);
                return "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
            } catch (Exception e) {
                return "";
            }
        }

        @JavascriptInterface
        public void openApp(String pkg, String cls) {
            safeStart(new Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(pkg, cls)
                    .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        }

        @JavascriptInterface
        public void open(String what) {
            if ("maps".equals(what)) {
                Intent maps = getPackageManager().getLaunchIntentForPackage("com.google.android.apps.maps");
                safeStart(maps != null ? maps : new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")));
            } else if ("music".equals(what)) {
                safeStart(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC));
            } else if ("phone".equals(what)) {
                safeStart(new Intent(Intent.ACTION_DIAL));
            } else if ("wifi".equals(what)) {
                safeStart(new Intent(Settings.ACTION_WIFI_SETTINGS));
            } else if ("bluetooth".equals(what)) {
                safeStart(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
            } else if ("android".equals(what)) {
                safeStart(new Intent(Settings.ACTION_SETTINGS));
            }
        }

        @JavascriptInterface
        public void setVolume(int percent) {
            try {
                int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                int clamped = Math.max(0, Math.min(100, percent));
                int target = Math.round((clamped / 100f) * max);
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0);
            } catch (Exception ignored) {
                // ignore volume errors
            }
        }

        @JavascriptInterface
        public void media(String action) {
            int key = "next".equals(action) ? KeyEvent.KEYCODE_MEDIA_NEXT
                    : "prev".equals(action) ? KeyEvent.KEYCODE_MEDIA_PREVIOUS
                    : KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
            android.media.session.MediaController c = player();
            if (c != null) {
                android.media.session.MediaController.TransportControls t = c.getTransportControls();
                if (key == KeyEvent.KEYCODE_MEDIA_NEXT) t.skipToNext();
                else if (key == KeyEvent.KEYCODE_MEDIA_PREVIOUS) t.skipToPrevious();
                else if (c.getPlaybackState() != null && c.getPlaybackState().getState()
                        == android.media.session.PlaybackState.STATE_PLAYING) t.pause();
                else t.play();
                return;
            }
            audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
            audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        }

        @JavascriptInterface
        public String now() {
            JSONObject o = new JSONObject();
            try {
                o.put("access", hasMediaAccess());
                android.media.session.MediaController c = player();
                boolean playing = c != null && c.getPlaybackState() != null
                        && c.getPlaybackState().getState() == android.media.session.PlaybackState.STATE_PLAYING;
                o.put("playing", playing);
                android.media.MediaMetadata m = c == null ? null : c.getMetadata();
                if (m != null) {
                    CharSequence t = m.getText(android.media.MediaMetadata.METADATA_KEY_TITLE);
                    if (t == null) t = m.getText(android.media.MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
                    CharSequence a = m.getText(android.media.MediaMetadata.METADATA_KEY_ARTIST);
                    o.put("t", t == null ? "" : t.toString());
                    o.put("a", a == null ? "" : a.toString());
                }
            } catch (Exception ignored) {
                // nothing to show
            }
            return o.toString();
        }

        @JavascriptInterface
        public void mediaAccess() {
            safeStart(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        }

        @JavascriptInterface
        public String kindIcon(String kind) {
            try {
                Intent i = "music".equals(kind)
                        ? new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC)
                        : "phone".equals(kind) ? new Intent(Intent.ACTION_DIAL)
                        : new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0"));
                ResolveInfo r = getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
                return r == null ? "" : drawableData(r.loadIcon(getPackageManager()));
            } catch (Exception e) {
                return "";
            }
        }

        @JavascriptInterface
        public boolean isHome() {
            return isDefaultHome();
        }

        @JavascriptInterface
        public void setHome(final boolean on) {
            handler.post(new Runnable() {
                @Override public void run() {
                    getPackageManager().setComponentEnabledSetting(
                            new ComponentName(MainActivity.this, getPackageName() + ".HomeAlias"),
                            on ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                                    : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP);
                    if (on) safeStart(new Intent(Settings.ACTION_HOME_SETTINGS));
                }
            });
        }

        @JavascriptInterface
        public void editing(final boolean on) {
            handler.post(new Runnable() {
                @Override public void run() {
                    editing = on;
                    applyFullscreen();
                }
            });
        }

        @JavascriptInterface
        public boolean is24h() {
            return DateFormat.is24HourFormat(MainActivity.this);
        }

        @JavascriptInterface
        public String version() {
            try {
                return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            } catch (PackageManager.NameNotFoundException e) {
                return "";
            }
        }

        @JavascriptInterface
        public String bluetoothInfo() {
            JSONObject out = new JSONObject();
            JSONArray devs = new JSONArray();
            try {
                android.bluetooth.BluetoothAdapter bt = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
                if (bt == null) {
                    out.put("available", false);
                    out.put("enabled", false);
                    out.put("name", "");
                    out.put("devices", devs);
                    return out.toString();
                }
                out.put("available", true);
                out.put("enabled", bt.isEnabled());
                String adapterName = "";
                try {
                    adapterName = bt.getName() == null ? "" : bt.getName();
                } catch (SecurityException ignored) {
                    adapterName = "";
                }
                out.put("name", adapterName);
                try {
                    java.util.Set<android.bluetooth.BluetoothDevice> bonded = bt.getBondedDevices();
                    if (bonded != null) {
                        for (android.bluetooth.BluetoothDevice d : bonded) {
                            JSONObject item = new JSONObject();
                            item.put("id", d.getAddress());
                            item.put("name", d.getName() == null || d.getName().isEmpty() ? d.getAddress() : d.getName());
                            item.put("role", "Bluetooth Device");
                            item.put("status", "Paired");
                            devs.put(item);
                        }
                    }
                } catch (SecurityException ignored) {
                    // Android 12+ may restrict bonded device enumeration without BLUETOOTH_CONNECT
                }
                out.put("devices", devs);
            } catch (Exception ignored) {
                // return partial/empty JSON safely
            }
            return out.toString();
        }
    }
}
