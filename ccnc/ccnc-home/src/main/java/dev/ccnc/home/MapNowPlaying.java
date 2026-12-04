package dev.ccnc.home;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import dev.ccnc.common.Art;
import dev.ccnc.common.DevMenu;
import dev.ccnc.common.Fonts;

import java.io.File;

/**
 * The playing track at the right end of the stock map's bottom bar, as on a ccNC car. The ccNC map theme leaves the
 * bar's right 500 px empty for it; this is a small window over that space. It shows only while the map is in front,
 * a track is known and {@link BarProbe} sees the themed bar, so it never covers the map's own buttons, lists and
 * pop-ups or the rear camera. Off unless the map theme is installed (it leaves {@link #MARKS}).
 */
final class MapNowPlaying {
    private static final String TAG = "ccncMapBar", MAP_PKG = "com.mnsoft.navi", MEDIA_PKG = "dev.ccnc.media";
    /** Left by the map theme's install; the second one is for bench tests over adb. */
    private static final String[] MARKS = {"/data/ccnc/map-bar", "/data/local/tmp/ccnc-map-bar"};
    private static final int X = 1444, W = 1920 - X, H = 92;
    /** How often the bar is looked for: at rest, for a moment after a touch, and while the map isn't in front. */
    private static final int EVERY_MS = 250, FAST_MS = 30, AWAY_MS = 500, FAST_FOR_MS = 1500;
    /** The system-alert layer: the car keeps it under the rear camera. */
    private static final int WINDOW = android.os.Build.VERSION.SDK_INT >= 26 ? 2038 : WindowManager.LayoutParams.TYPE_SYSTEM_ALERT;

    private final Context ctx;
    private final NowPlaying np;
    private final Handler ui = new Handler(android.os.Looper.getMainLooper());
    private final WindowManager wm;
    private final CardView view;
    private Handler bg;
    private HandlerThread thread;
    private volatile boolean stopped, hasTrack;
    /** attached: the window is there (map in front, track known); shown: the card is drawn and takes touches. */
    private boolean attached, shown;
    private volatile long touchedAt;
    private long tookMs;
    /** While ccNC's volume bar is up (it covers the points BarProbe looks at). */
    private volatile long volumeFrom, volumeUntil;
    private boolean front;
    private WindowManager.LayoutParams lp;
    private int screenH, top, buttons;

    private LocalServerSocket server;
    private volatile LocalSocket probe;
    private long startedProbe;
    private int tries;

    MapNowPlaying(Context c, NowPlaying np) {
        ctx = c; this.np = np;
        wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        view = new CardView(c);
    }

    void start() {
        boolean on = false;
        for (String m : MARKS) on |= new File(m).exists();
        if (!on) return;
        Point p = new Point();
        wm.getDefaultDisplay().getRealSize(p);
        if (p.x != BarProbe.MAP_W) return;
        screenH = p.y; top = (p.y - BarProbe.MAP_H) / 2;   // 0 in the car; the map sits in the middle of a taller bench screen
        try { server = new LocalServerSocket(BarProbe.SOCKET); } catch (Throwable t) { Log.w(TAG, "no socket", t); return; }
        new Thread(new Runnable() { @Override public void run() {
            while (!stopped) try {
                LocalSocket s = server.accept();
                int uid = s.getPeerCredentials().getUid();
                if (uid != 0 && uid != 2000) { s.close(); continue; }   // only root (or adb's shell)
                s.setSoTimeout(1500);
                probe = s; tries = 0;
                Log.i(TAG, "probe connected");
            } catch (Throwable t) { if (!stopped) SystemClock.sleep(1000); }
        } }, "ccncMapBarAccept").start();
        thread = new HandlerThread("ccncMapBar"); thread.start();
        bg = new Handler(thread.getLooper());
        bg.post(tick);
        Log.i(TAG, "on, map at y " + top);
    }

    void stop() {
        stopped = true;
        if (bg != null) { bg.removeCallbacksAndMessages(null); thread.quit(); }
        try { if (server != null) server.close(); } catch (Throwable ignored) { }
        dropProbe();
        show(false, false);
    }

    /** From the now-playing feed (main thread). */
    void onTrack() {
        hasTrack = np.valid && np.title != null;
        if (attached) { if (hasTrack) view.invalidate(); else show(false, false); }
    }

    private final Runnable tick = new Runnable() { @Override public void run() {
        bg.removeCallbacks(this);
        check();
        if (stopped) return;
        boolean fast = front && SystemClock.uptimeMillis() - touchedAt < FAST_FOR_MS;
        // Never more than a quarter of the time spent looking, whatever the unit's speed.
        bg.postDelayed(this, Math.max(!front ? AWAY_MS : fast ? FAST_MS : EVERY_MS, 3 * tookMs));
    } };

    private boolean lastFront;
    private int lastBar;

    private void check() {
        front = hasTrack && mapInFront();
        long t = SystemClock.uptimeMillis();
        int b = front ? barSeen(held()) : 0;
        if (b == 0 && front && held() != 0) b = barSeen(held());   // the volume bar may have come up during the look
        final int bar = b;
        final boolean f = front;
        tookMs = front ? SystemClock.uptimeMillis() - t : 0;
        if (bar == lastBar && f == lastFront) return;
        if (bar != lastBar) Log.i(TAG, "bar " + bar + ", " + (touchedAt == 0 ? -1 : SystemClock.uptimeMillis() - touchedAt) + " ms after the last touch, look " + tookMs + " ms");
        lastBar = bar; lastFront = f;
        ui.post(new Runnable() { @Override public void run() { if (!stopped) show(f && hasTrack, bar > 0, bar > 0 ? bar >> 2 : buttons); } });
    }

    /** The volume bar is up (main thread); for ms. Called before it's drawn. */
    void volumeUp(long ms) {
        long now = SystemClock.uptimeMillis();
        if (now >= volumeUntil) volumeFrom = now;
        volumeUntil = now + ms;
    }

    /** Where a w wide volume bar goes so that it doesn't cover the card: x, or further left beside a moved card. */
    int volumeX(int x, int w) { return attached && shown ? Math.min(x, X - buttons * BarProbe.BUTTON_W - w) : x; }

    /** The answer to hold on to behind the volume bar; none once the map has been touched, as its
     *  button may have come up under the card. With the button already there the card stands beside it and can stay. */
    private int held() {
        return SystemClock.uptimeMillis() < volumeUntil && (lastBar >> 2 > 0 || touchedAt < volumeFrom - 700) ? lastBar : 0;
    }

    private boolean mapInFront() {
        if (android.os.Build.VERSION.SDK_INT > 20) return true;   // bench: other apps' tasks aren't visible there
        try {
            java.util.List<ActivityManager.RunningTaskInfo> l = ((ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE)).getRunningTasks(1);
            return l != null && !l.isEmpty() && l.get(0).topActivity != null && MAP_PKG.equals(l.get(0).topActivity.getPackageName());
        } catch (Throwable t) { return false; }
    }

    /** What BarProbe answers: 0 = no bar. */
    private int barSeen(int held) {
        LocalSocket s = probe;
        if (s == null) { startProbe(); return 0; }
        try {
            s.getOutputStream().write(held != 0 ? BarProbe.HOLD + held : 1);
            int r = s.getInputStream().read();
            if (r < 0) throw new java.io.IOException("closed");
            return r;
        } catch (Throwable t) { Log.w(TAG, "probe lost: " + t); dropProbe(); return 0; }
    }

    private void dropProbe() {
        LocalSocket s = probe;
        probe = null;
        if (s != null) try { s.close(); } catch (Throwable ignored) { }
    }

    /** Root helper; a few attempts, 30 s apart, then it stays off until the next start. */
    private void startProbe() {
        long now = SystemClock.uptimeMillis();
        if (tries >= 5 || (startedProbe != 0 && now - startedProbe < 30000)) return;
        startedProbe = now; tries++;
        final String cmd = "(CLASSPATH=" + ctx.getApplicationInfo().sourceDir + " app_process /system/bin " + BarProbe.class.getName()
                + " " + top + " " + screenH + " >/data/ccnc/map-bar.log 2>&1 </dev/null &)";
        new Thread(new Runnable() { @Override public void run() { Log.i(TAG, DevMenu.root(cmd, 8000)); } }, "ccncMapBarRoot").start();
    }

    /**
     * The window stays while the map is in front, so the card appears and goes without the delay of adding a window,
     * and touches on the map are noticed (FLAG_WATCH_OUTSIDE_TOUCH) also while the card is hidden. Hidden, it's empty
     * and lets every touch through.
     */
    private void show(boolean window, boolean card) { show(window, card, buttons); }

    /** n: the map's buttons at the bar's right end; the card stands to the left of them. */
    private void show(boolean window, boolean card, int n) {
        if (!window) {
            if (attached) try { wm.removeViewImmediate(view); } catch (Throwable ignored) { }
            attached = shown = false;
            return;
        }
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | (card ? 0 : WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        if (attached && card == shown && n == buttons) return;
        shown = card; buttons = n;
        view.invalidate();
        try {
            if (lp == null) {
                lp = new WindowManager.LayoutParams(W, H, WINDOW, flags, PixelFormat.TRANSLUCENT);
                lp.gravity = Gravity.TOP | Gravity.LEFT;
                lp.y = top + BarProbe.MAP_H - H;
                lp.windowAnimations = R.style.OsdNoAnim;
                try {   // PRIVATE_FLAG_NO_MOVE_ANIMATION: it should jump, not slide across the map's button
                    java.lang.reflect.Field pf = WindowManager.LayoutParams.class.getField("privateFlags");
                    pf.setInt(lp, pf.getInt(lp) | 0x40);
                } catch (Throwable ignored) { }
            }
            lp.x = X - n * BarProbe.BUTTON_W;
            lp.flags = flags;
            if (attached) wm.updateViewLayout(view, lp); else { wm.addView(view, lp); attached = true; }
        } catch (Throwable t) { Log.w(TAG, "window", t); }
    }

    /** A touch on the map may bring up its buttons or take them away: look often for a moment. */
    private void touchedMap() {
        touchedAt = SystemClock.uptimeMillis();
        if (bg != null) bg.post(tick);
    }

    private final class CardView extends View {
        private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), bmp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF r = new RectF();
        private boolean down;

        CardView(Context c) { super(c); tp.setTypeface(Fonts.get(c, Fonts.REGULAR)); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_OUTSIDE: touchedMap(); return false;
                case MotionEvent.ACTION_DOWN: down = true; invalidate(); return true;
                case MotionEvent.ACTION_UP:
                    boolean in = e.getX() >= 0 && e.getY() >= 0 && e.getX() < getWidth() && e.getY() < getHeight();
                    if (down && in) openMedia();
                    // fall through
                case MotionEvent.ACTION_CANCEL: down = false; invalidate(); return true;
                default: return true;
            }
        }

        private void openMedia() {
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(MEDIA_PKG);
            if (i == null) return;
            try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable t) { Log.w(TAG, "media", t); }
        }

        @Override protected void onDraw(Canvas c) {
            if (!shown) return;
            // The bar is dark navy by day and night, so the text is white in every ccNC theme.
            if (down) { fill.setColor(0x22FFFFFF); r.set(0, 6, W - 8, 88); c.drawRoundRect(r, 16, 16, fill); }
            r.set(8, 11, 80, 83);
            Bitmap art = np.art;
            if (art != null && !art.isRecycled()) {
                BitmapShader sh = new BitmapShader(art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                Matrix m = new Matrix();
                float k = Math.max(r.width() / art.getWidth(), r.height() / art.getHeight());
                m.setScale(k, k);
                m.postTranslate(r.centerX() - art.getWidth() * k / 2, r.centerY() - art.getHeight() * k / 2);
                sh.setLocalMatrix(m);
                bmp.setShader(sh);
                c.drawRoundRect(r, 10, 10, bmp);
                bmp.setShader(null);
            } else {
                fill.setColor(0x26FFFFFF);
                c.drawRoundRect(r, 10, 10, fill);
                Bitmap mi = Art.icon(ctx, icon());
                if (mi != null) { r.set(22, 25, 66, 69); c.drawBitmap(mi, null, r, bmp); }
            }
            float tx = 98, room = W - tx - 24;
            if (np.title == null) return;
            boolean two = np.artist != null;
            tp.setTextSize(28); tp.setColor(0xFFFFFFFF);
            c.drawText(TextUtils.ellipsize(np.title, tp, room, TextUtils.TruncateAt.END).toString(), tx, two ? 42 : 57, tp);
            if (two) {
                tp.setTextSize(24); tp.setColor(0xB3FFFFFF);
                c.drawText(TextUtils.ellipsize(np.artist, tp, room, TextUtils.TruncateAt.END).toString(), tx, 75, tp);
            }
        }

        private String icon() {
            String a = np.action;
            return a.contains("dipoaudio") ? "carplay" : a.contains("usb") ? "usb_music" : a.contains("btaudio") ? "bt_audio"
                    : a.contains("radio") ? "media_radio" : "media";
        }
    }
}
