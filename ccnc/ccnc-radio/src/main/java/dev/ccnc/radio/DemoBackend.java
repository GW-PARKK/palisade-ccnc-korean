package dev.ccnc.radio;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Off-car stand-in so the screen can be previewed and used on an emulator. */
final class DemoBackend implements Radio.Backend {
    private final Radio.State s = new Radio.State();
    private Radio.Listener out;
    private static final int[] FM = {8910, 9190, 9310, 9390, 9590, 9730, 10350, 10450, 10770};
    private static final String[] NAMES = {"KBS 쿨FM", "MBC FM4U", "KBS 클래식FM", "CBS 음악FM", "MBC 표준FM", "KBS 1라디오", "SBS 러브FM", "EBS FM", "SBS 파워FM"};
    private static final int[] AM = {711, 792, 900};
    private static final String[] AM_NAMES = {"KBS 1라디오", "SBS 러브FM", "MBC 표준FM"};

    DemoBackend(StationArt art) {
        s.live = true;
        s.band = Radio.FM1;
        s.frequency = FM[1];
        s.signal = 4;
        s.signalSeen = true;
        s.stereo = true;
        s.station = NAMES[1];
    }

    /** Seeds the demo's favourites the first time (the car starts from the stock radio's list). */
    static void seed(Favorites f) {
        if (f.count() > 0) return;
        for (int i = 0; i < FM.length; i += 2) f.add(Radio.KIND_FM, FM[i], NAMES[i]);
        f.add(Radio.KIND_AM, AM[0], AM_NAMES[0]);
    }

    static java.util.List<Radio.Preset> stations() {
        java.util.List<Radio.Preset> l = new java.util.ArrayList<Radio.Preset>();
        for (int i = 0; i < FM.length + AM.length; i++) {
            Radio.Preset p = new Radio.Preset();
            boolean am = i >= FM.length;
            p.kind = am ? Radio.KIND_AM : Radio.KIND_FM;
            p.value = am ? AM[i - FM.length] : FM[i];
            p.name = am ? AM_NAMES[i - FM.length] : NAMES[i];
            l.add(p);
        }
        return l;
    }

    static Bitmap logo(String a, String b, int c1, int c2) {
        Bitmap bm = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, 240, 240, c1, c2, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 240, 240, p);
        p.setShader(null);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setTextSize(78);
        c.drawText(a, 120, 130, p);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        p.setTextSize(30);
        c.drawText(b, 120, 180, p);
        return bm;
    }

    @Override public void start(Radio.Listener l) { out = l; l.onRadio(s); }
    @Override public void stop() { out = null; }

    @Override public void seek(boolean up) {
        int i = 0;
        for (; i < FM.length; i++) if (FM[i] == s.frequency) break;
        i = Math.max(0, Math.min(FM.length - 1, i + (up ? 1 : -1)));
        s.frequency = FM[i];
        s.station = NAMES[i];
        if (out != null) out.onRadio(s);
    }

    @Override public void band(int band) {
        s.band = band;
        s.frequency = Radio.isAm(band) ? AM[0] : FM[1];
        s.station = Radio.isAm(band) ? AM_NAMES[0] : NAMES[1];
        s.text = "";
        if (out != null) out.onRadio(s);
    }

    @Override public void selectPreset(Radio.Preset p) {
        if (p.isSxm()) return;
        s.band = p.isAm() ? Radio.AM1 : Radio.FM1;
        s.frequency = Radio.raw(p.isAm(), p.value, p.isAm() ? 0 : FM[0]);
        s.station = p.name;
        if (out != null) out.onRadio(s);
    }

    @Override public void tune(int raw) {
        s.frequency = raw;
        s.station = "";
        s.text = "";
        if (out != null) out.onRadio(s);
    }

    @Override public boolean isDemo() { return true; }
}
