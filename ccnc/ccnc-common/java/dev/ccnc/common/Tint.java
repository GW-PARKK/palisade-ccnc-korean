package dev.ccnc.common;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 한글판: ccNC 원본 그림(검은 카드, 청록 선택 표시, 푸른 아래 막대)을 고른 테마에 맞춘다.
 * 기본 테마인 ccNC Nebula와 Starfield는 원본 그대로 두고, 나머지 테마와 설치한 테마 묶음에서만 색을 바꾼다.
 */
public final class Tint {
    private Tint() {}

    /** 원본 그림과 짝이 맞는 기본 테마인지. */
    public static boolean stock() {
        return !Palette.LIGHT && ("nebula".equals(Palette.WALLPAPER) || "starfield".equals(Palette.WALLPAPER));
    }

    private static int mix(int a, int b, float f) {
        int r = Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * f);
        int g = Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * f);
        int bl = Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    /** 화면 위에 뜨는 판(퀵 컨트롤, 시트, 알림 창)의 색. dark와 light는 기본 테마에서 쓰던 색이고 투명도는 그대로 지킨다. */
    public static int panel(int dark, int light) {
        if (Palette.LIGHT) return Palette.WALLPAPER == null ? light : Palette.alpha(mix(Palette.BG[1], 0xFFFFFFFF, 0.5f), light >>> 24);
        return stock() ? dark : Palette.alpha(mix(Palette.BG[1], Palette.BG[2], 0.4f), dark >>> 24);
    }

    /** 강조 색 바탕 위의 글자와 아이콘 색: 흰색이 묻히는 밝은 강조 색(모노의 흰색, 연두 등)에서는 어두운 색. */
    public static int onAccent() { return Palette.lum(Palette.ACCENT) > 0.68f ? 0xFF10161C : 0xFFFFFFFF; }

    /** 원본의 연한 하늘색(#85BAFF) 막대와 테두리. */
    public static int bar(int alpha) { return Palette.alpha(stock() ? 0x85BAFF : Palette.SUBTEXT, alpha); }

    /** 테마의 카드 색으로 된 둥근 카드. 누르면 밝아진다. */
    public static Drawable card(float radius) {
        StateListDrawable s = new StateListDrawable();
        GradientDrawable p = plain(radius);
        p.setColor(over(Palette.PRESS, Palette.CARD));
        s.addState(new int[]{android.R.attr.state_pressed}, p);
        s.addState(new int[]{}, plain(radius));
        return s;
    }

    public static GradientDrawable plain(float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(radius);
        g.setColor(Palette.CARD);
        g.setStroke(1, Palette.BORDER);
        return g;
    }

    /** 반투명한 두 색을 겹친 색. */
    private static int over(int top, int bottom) {
        float a = (top >>> 24) / 255f, b = (bottom >>> 24) / 255f, o = a + b * (1 - a);
        if (o <= 0) return 0;
        float f = a / o;
        return Palette.alpha(mix(bottom, top, f), Math.round(o * 255));
    }

    private static final Map<String, Bitmap> done = new HashMap<String, Bitmap>();

    /**
     * 원본의 청록 부분(선택 표시, 체크, 슬라이더)을 강조 색으로, 연한 하늘색 부분을 테마의 보조 색으로 바꾼 그림.
     * 흰색·회색·검은색은 그대로다. 강조 색이 원래 파란 계열이거나 바꿀 부분이 없으면 b를 그대로 돌려준다.
     */
    public static Bitmap accent(Bitmap b) {
        if (b == null) return null;
        float[] ac = new float[3];
        Color.colorToHSV(Palette.ACCENT, ac);
        boolean blue = ac[1] > 0.35f && ac[0] >= 180 && ac[0] <= 222;
        if (blue && stock()) return b;
        String key = System.identityHashCode(b) + "/" + Palette.ACCENT + "/" + Palette.SUBTEXT;
        synchronized (done) {
            Bitmap d = done.get(key);
            if (d != null) return d;
        }
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        float[] v = new float[3];
        boolean any = false;
        for (int i = 0; i < px.length; i++) {
            int c = px[i], a = c >>> 24;
            if (a == 0) continue;
            Color.colorToHSV(c, v);
            if (v[0] < 170 || v[0] > 225 || v[1] < 0.15f) continue;
            if (v[1] < 0.6f && v[2] > 0.85f) {                       // 연한 하늘색
                if (v[1] < 0.35f) continue;
                px[i] = (a << 24) | (Palette.SUBTEXT & 0xFFFFFF);
                any = true;
            } else if (!blue && v[2] > 0.2f) {                        // 청록: 채도와 밝기의 비율은 지킨다
                boolean under = v[2] < 0.7f;                           // 흰 글자나 체크가 올라가는 바탕
                v[0] = ac[0];
                v[1] = ac[1] * Math.min(1f, v[1] / 0.85f);
                v[2] = under ? v[2] * 0.45f + ac[2] * 0.5f : v[2] * 0.3f + ac[2] * 0.7f;
                int n = Color.HSVToColor(a, v);
                float l = Palette.lum(n);
                if (under && l > 0.55f) { v[2] *= 0.55f / l; n = Color.HSVToColor(a, v); }
                px[i] = n;
                any = true;
            }
        }
        Bitmap out = b;
        if (any) {
            out = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
            out.setDensity(b.getDensity());
        }
        synchronized (done) { done.put(key, out); }
        return out;
    }

    private static final Map<Drawable, Boolean> white = new WeakHashMap<Drawable, Boolean>();

    /** 순정 앱의 흰색 아이콘은 밝은 테마의 흰 카드에서 보이지 않는다: 한 가지 밝은 색으로만 된 아이콘이면 글자 색으로 그리게 한다. */
    public static void icon(Drawable d, boolean light, int ink) {
        if (d == null) return;
        Boolean w = white.get(d);
        if (w == null) {
            if (!light) return;
            w = onlyWhite(d);
            white.put(d, w);
        }
        if (w) d.setColorFilter(light ? new PorterDuffColorFilter(ink, PorterDuff.Mode.SRC_IN) : null);
    }

    private static boolean onlyWhite(Drawable d) {
        try {
            int n = 48, seen = 0;
            Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
            android.graphics.Rect old = new android.graphics.Rect(d.getBounds());
            d.setBounds(0, 0, n, n);
            d.draw(new Canvas(b));
            d.setBounds(old);
            int[] px = new int[n * n];
            b.getPixels(px, 0, n, 0, 0, n, n);
            for (int c : px) {
                if ((c >>> 24) < 160) continue;
                int hi = Math.max(Color.red(c), Math.max(Color.green(c), Color.blue(c)));
                int lo = Math.min(Color.red(c), Math.min(Color.green(c), Color.blue(c)));
                if (lo < 170 || hi - lo > 40) return false;
                seen++;
            }
            return seen > 0 && seen < n * n * 9 / 10;                // 화면을 꽉 채운 흰 판은 아이콘의 바탕이다
        } catch (Throwable t) { return false; }
    }
}
