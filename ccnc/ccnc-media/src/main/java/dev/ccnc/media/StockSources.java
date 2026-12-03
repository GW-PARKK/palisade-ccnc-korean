package dev.ccnc.media;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

import dev.ccnc.common.CarMedia;

/**
 * The sources the stock media list (HKMC_MediaGate) has on Korean units and ccNC Media didn't: DMB, USB video,
 * genie music, Melon and Sounds of Nature, shown under the stock list's own conditions and opened the way it does
 * (ModeManager.launchMode). ccNC has no screen of its own for them: the stock one opens.
 */
final class StockSources {
    private StockSources() {}

    private static final String TAG = "ccncMedia";
    private static final String GATE = "com.hkmc.av.app.mediagate";
    private static final String STREAM = "com.daudio.app.musicstreaming";

    /** Name shown, package, activity, icon ("*" = drawn here, see {@link #icon}), mode (ModeConstants.ModeType). */
    private static final String[] DMB = {"DMB", "com.daudio.av.app.dmb", ".ui.DMBActivity", "*dmb", "22"};
    private static final String[] VIDEO = {"USB Video", "com.daudio.av.app.usbvideo", ".ui.VideoActivity", "*video", "50"};
    private static final String[] GENIE = {"Genie Music", STREAM, ".UI.genie.GenieActivity", "*genie", "131"};
    private static final String[] MELON = {"Melon", STREAM, ".UI.melon.MelonActivity", "*melon", "132"};
    private static final String[] NATURE = {"Sounds of Nature", "com.hkmc.av.app.naturesound", ".ui.NatureSoundActivity", "*nature", "129"};
    private static final String[] AUTO = {"Android Auto", "com.google.android.projection.sink", ".ui.MainActivity", "me_ic_mode_aa_n.png", "116"};

    /** ccNC's sources (radio, USB music, Bluetooth, CarPlay) with the car's other ones, in the stock order. */
    static String[][] list(Context c, String[][] own, boolean car) {
        if (car && !korean()) return own;
        List<String[]> out = new ArrayList<String[]>();
        out.add(own[0]);
        if (!car || installed(c, DMB[1]) && feature("com.hkmc.hardware.broadcast.dmb")) out.add(DMB);
        out.add(own[2]);
        out.add(own[1]);
        if (!car || installed(c, VIDEO[1]) && feature("com.hkmc.software.media.video") && option(c, 7) != 2) out.add(VIDEO);
        if (!car || installed(c, STREAM) && feature("com.hkmc.software.music.streaming") && step() >= 55) { out.add(GENIE); out.add(MELON); }
        if (!car || installed(c, NATURE[1]) && feature("com.hkmc.software.naturesound")) out.add(NATURE);
        out.add(own[3]);
        if (!car || installed(c, AUTO[1]) && feature("com.hkmc.software.connectivity.androidauto")) out.add(AUTO);
        return out.toArray(new String[0][]);
    }

    static boolean is(String[] s) { return s != null && s.length > 4; }

    /** Opens one of these sources. Returns what to tell the driver, or null when it opened. */
    static String open(Context c, String[] s) {
        if (recording(c)) return "Not available while recording";
        int r = CarMedia.launchMode(c, Integer.parseInt(s[4]));
        if (r == CarMedia.LAUNCHED) return null;
        if (s == VIDEO) return "Connect a USB device with videos first";
        if (s == AUTO) return "Connect a phone to use Android Auto";
        // Not ready as a source yet (no account linked, no channels): its own screen says what to do.
        try {
            c.startActivity(new Intent(Intent.ACTION_MAIN).setComponent(new ComponentName(s[1], s[1] + s[2]))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return null;
        } catch (Throwable t) {
            Log.w(TAG, "open " + s[1], t);
            return "Not available right now";
        }
    }

    // ---- Conditions (those of the stock list) ----

    private static boolean korean() {
        try { return Class.forName("com.hkmc.BuildInfo").getField("REGION").getInt(null) == 0; }
        catch (Throwable t) { return false; }
    }

    private static boolean installed(Context c, String pkg) {
        try { c.getPackageManager().getPackageInfo(pkg, 0); return true; } catch (Exception e) { return false; }
    }

    private static boolean feature(String f) {
        try { return Boolean.TRUE.equals(Class.forName("com.hkmc.Feature").getMethod("hasFeature", String.class).invoke(null, f)); }
        catch (Throwable t) { return false; }
    }

    private static int step() {
        try {
            return Integer.parseInt(((String) Class.forName("android.os.SystemProperties").getMethod("get", String.class)
                    .invoke(null, "ro.product.opt.stepofspec")).trim());
        } catch (Throwable t) { return 0; }
    }

    private static int option(Context c, int n) {
        try {
            Class<?> k = Class.forName("com.hkmc.vehicleoption.VehicleOptionManager");
            return (Integer) k.getMethod("getVehicleOption", int.class).invoke(k.getConstructor(Context.class).newInstance(c), n);
        } catch (Throwable t) { return -1; }
    }

    private static boolean recording(Context c) {
        try {
            Object m = c.getApplicationContext().getSystemService("voicememo");
            return m != null && (Integer) m.getClass().getMethod("getVoiceMemoAppStatus").invoke(m) == 3;
        } catch (Throwable t) { return false; }
    }

    // ---- Icons ----

    /** 148 px line art like ccNC's own source icons. genie and Melon: the mark in the unit's own media list, when it's there. */
    static Bitmap icon(Context c, String name) {
        if (name.equals("*genie") || name.equals("*melon")) {
            try {
                Resources r = c.getPackageManager().getResourcesForApplication(GATE);
                Bitmap b = BitmapFactory.decodeResource(r, r.getIdentifier("hom_" + name.substring(1) + "_66", "drawable", GATE));
                if (b != null) return b;
            } catch (Throwable ignored) { }
        }
        Bitmap b = Bitmap.createBitmap(148, 148, Bitmap.Config.ARGB_8888);
        Canvas v = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFD2D2D2);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5f);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        Path t = new Path();
        if (name.equals("*dmb")) {                  // a television with its aerial
            v.drawRoundRect(new RectF(22, 48, 126, 122), 8, 8, p);
            v.drawLine(74, 48, 50, 20, p);
            v.drawLine(74, 48, 98, 20, p);
            v.drawLine(104, 70, 104, 70.1f, p);
            v.drawLine(104, 86, 104, 86.1f, p);
            v.drawRoundRect(new RectF(36, 62, 90, 108), 4, 4, p);
        } else if (name.equals("*video")) {         // the USB stick of "USB Music" with a play mark
            v.drawRoundRect(new RectF(39, 44, 109, 136), 7, 7, p);
            v.drawRect(47, 12, 101, 44, p);
            t.moveTo(64, 72); t.lineTo(64, 108); t.lineTo(92, 90); t.close();
            v.drawPath(t, p);
        } else if (name.equals("*nature")) {        // a leaf
            t.moveTo(30, 112);
            t.cubicTo(20, 58, 62, 26, 122, 24);
            t.cubicTo(124, 84, 92, 124, 44, 108);
            v.drawPath(t, p);
            v.drawLine(24, 128, 92, 56, p);
        } else {                                    // a note over a cloud: streaming
            t.moveTo(44, 110);
            t.cubicTo(12, 110, 12, 66, 42, 66);
            t.cubicTo(46, 26, 102, 26, 106, 62);
            t.cubicTo(138, 62, 138, 110, 106, 110);
            t.close();
            v.drawPath(t, p);
            v.drawCircle(66, 92, 8, p);
            v.drawLine(74, 92, 74, 58, p);
            v.drawLine(74, 58, 88, 68, p);
        }
        return b;
    }
}
