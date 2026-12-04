package dev.ccnc.home;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;

import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;

/**
 * Runs as root (app_process, started by {@link MapNowPlaying}): tells ccNC Home whether the stock map's themed
 * bottom bar is on screen. The map engine draws its buttons, lists and pop-ups inside one surface and its screen
 * number stays 1 for all of them, so the only way to know is to look: a one-eighth-size picture of the screen, four
 * points of it. Nothing is kept or sent, only one byte: 0 = no bar, otherwise 1 (day) or 2 (night) + 4 * the number
 * of buttons the map has put at the bar's right end (the split-view button beside the turn list, for one).
 * One answer per byte asked; it ends when ccNC Home's socket closes. ccNC's volume bar covers the points for a few
 * seconds: a byte of {@link #HOLD} + the last answer asks whether that bar is still there, judged beside the volume bar.
 */
public final class BarProbe {
    static final String SOCKET = "ccnc.mapbar";
    static final int MAP_W = 1920, MAP_H = 720, DIV = 8;
    /**
     * The button at the bar's right end is this wide and moves the pill's end and the free space left by as much.
     * More isn't looked for: while the car's split screen (weather, media ...) is open the map is 1280 wide, the theme's
     * pill takes the whole bar and there's no card. The points for one button then fall on the other app's half.
     */
    static final int BUTTON_W = 147, MAX_BUTTONS = 1, HOLD = 16;

    /** Points of the 1920x720 map: {x, y}; the first two are inside the address pill, the others on the bar around it. */
    private static final int[][] AT = {{1300, 652}, {1372, 652}, {1430, 674}, {1430, 702}};
    /** In the card's empty right margin, clear of the volume bar: compared with the last two colours. */
    private static final int[][] HELD_AT = {{1908, 674}, {1908, 702}};
    /** The bar's colours in the map theme (bar.py): {pill, bar at y 674, bar at y 702}, day then night. */
    private static final int[][] DAY = {{44, 58, 70}, {44, 58, 70}, {58, 75, 88}, {57, 73, 85}};
    private static final int[][] NIGHT = {{14, 22, 31}, {14, 22, 31}, {24, 34, 45}, {23, 33, 42}};

    public static void main(String[] args) {
        int top = args.length > 0 ? Integer.parseInt(args[0]) : 0, screenH = args.length > 1 ? Integer.parseInt(args[1]) : MAP_H;
        if (args.length > 2) rotation = Integer.parseInt(args[2]);   // bench
        try {
            LocalSocket s = new LocalSocket();
            s.connect(new LocalSocketAddress(SOCKET));
            InputStream in = s.getInputStream();
            OutputStream out = s.getOutputStream();
            for (int q; (q = in.read()) >= 0; ) { out.write(look(top, screenH, q >= HOLD ? q - HOLD : 0)); out.flush(); }
        } catch (Throwable t) {
            System.err.println("BarProbe: " + t);
        }
        System.exit(0);
    }

    private static int rotation, lines;
    private static String last = "";

    /** What was seen, when it changes: goes to /data/ccnc/map-bar.log (a few hundred lines at most per start). */
    private static void note(String s) {
        if (s.equals(last) || lines >= 300) return;
        last = s; lines++;
        System.err.println(android.os.SystemClock.uptimeMillis() / 1000 + " " + s);
    }

    private static int look(int top, int screenH, int held) {
        Bitmap b = null;
        try {
            b = shoot(MAP_W / DIV, screenH / DIV);
            if (b == null) { note("no picture"); return 0; }
            int r = 0;
            for (int n = 0; n <= MAX_BUTTONS && r == 0; n++) {
                int c = near(b, top, n, AT, DAY, 0) ? 1 : near(b, top, n, AT, NIGHT, 0) ? 2 : 0;
                if (c != 0) r = c + 4 * n;
            }
            boolean kept = r == 0 && held != 0 && near(b, top, held >> 2, HELD_AT, (held & 3) == 1 ? DAY : NIGHT, 2);
            if (kept) r = held;
            StringBuilder o = new StringBuilder().append(kept ? "held " : "").append(r).append(' ').append(b.getWidth()).append('x').append(b.getHeight());
            for (int n = 0; n <= MAX_BUTTONS; n++) {
                for (int[] p : AT) o.append(' ').append(Integer.toHexString(b.getPixel((p[0] - n * BUTTON_W) / DIV, (p[1] + top) / DIV) & 0xFFFFFF));
                o.append(" |");
            }
            note(o.toString());
            return r;
        } catch (Throwable t) {
            note("failed: " + t + (t.getCause() != null ? " / " + t.getCause() : ""));
            return 0;
        } finally { if (b != null) b.recycle(); }
    }

    private static boolean near(Bitmap b, int top, int buttons, int[][] at, int[][] want, int from) {
        for (int i = 0; i < at.length; i++) {
            int c = b.getPixel((at[i][0] - buttons * BUTTON_W) / DIV, (at[i][1] + top) / DIV);
            int[] w = want[from + i];
            if (Math.abs((c >> 16 & 255) - w[0]) > 4 || Math.abs((c >> 8 & 255) - w[1]) > 4 || Math.abs((c & 255) - w[2]) > 4) return false;
        }
        return true;
    }

    private static Bitmap shoot(int w, int h) throws Exception {
        Class<?> k = Class.forName("android.view.SurfaceControl");
        Method m;
        try {
            m = k.getMethod("screenshot", int.class, int.class);   // Android 4.4 (the car)
        } catch (NoSuchMethodException e) {                       // newer Android (bench)
            Bitmap hw = (Bitmap) k.getMethod("screenshot", Rect.class, int.class, int.class, int.class).invoke(null, new Rect(), w, h, rotation);
            if (hw == null) return null;
            Bitmap c = hw.copy(Bitmap.Config.ARGB_8888, false);
            hw.recycle();
            return c;
        }
        return (Bitmap) m.invoke(null, w, h);
    }
}
