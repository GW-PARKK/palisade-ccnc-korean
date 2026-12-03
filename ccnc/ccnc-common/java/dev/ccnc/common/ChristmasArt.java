package dev.ccnc.common;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Random;

/**
 * 한글판: 크리스마스 테마의 그림. 그림 파일 없이 전부 코드로 그린다.
 * 배경은 눈 덮인 산골 마을의 밤(1920x720), 카드 그림은 트리·눈사람·스노볼 같은 여덟 장면이다.
 */
public final class ChristmasArt {
    private ChristmasArt() {}

    /** 홈의 배경과 카드 그림, 그리고 글자가 많은 앱 화면에 까는 배경(마을 없이 하늘과 산만)의 이름. */
    public static final String NAME = "christmas", SKY = "christmas_sky";

    static final int CARDS = 8;
    private static final int CW = 280, CH = 504;
    private static final int GOLD = 0xFFFFD27A, RED = 0xFFC8323C;

    // ---- 배경 ----

    /** 1920x720 배경. 그리는 데 시간이 걸리므로 처음 한 번만 그리고 앱의 캐시 폴더에 둔다. */
    static Bitmap wallpaper(Context c, String name) {
        File f = null;
        try {
            f = new File(c.getCacheDir(), name + "_1.jpg");
            if (f.length() > 0) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inScaled = false;
                Bitmap b = BitmapFactory.decodeFile(f.getPath(), o);
                if (b != null) return b;
            }
        } catch (Throwable ignored) {}
        final Bitmap b = scene(NAME.equals(name));
        final File to = f;
        if (to != null) new Thread("christmas-art") {
            @Override public void run() {
                File t = new File(to.getPath() + ".tmp");
                try {
                    FileOutputStream out = new FileOutputStream(t);
                    boolean ok;
                    try { ok = b.compress(Bitmap.CompressFormat.JPEG, 94, out); } finally { out.close(); }
                    if (!ok || !t.renameTo(to)) t.delete();
                } catch (Throwable e) { t.delete(); }
            }
        }.start();
        return b;
    }

    static Bitmap scene(boolean village) {
        int w = 1920, h = 720;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Random r = new Random(1225);
        c.drawBitmap(sky(240, 90), null, new RectF(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
        Paint p = paint(0);
        for (int i = 0; i < 1500; i++) {                              // 은하수 쪽에 별이 더 많다
            float x = r.nextFloat() * w, y = r.nextFloat() * 560;
            float m = milky(x / w, y / h);
            if (r.nextFloat() > 0.28f + m) continue;
            float s = 0.5f + r.nextFloat() * r.nextFloat() * 1.5f;
            p.setColor(Palette.alpha(r.nextInt(5) == 0 ? 0xFFE2B8 : 0xDCE8FF, (int) ((60 + r.nextInt(170)) * (1 - y / 800f))));
            c.drawCircle(x, y, s, p);
        }
        for (int i = 0; i < 16; i++) twinkle(c, r.nextFloat() * w, 20 + r.nextFloat() * 330, (5 + r.nextFloat() * 8) * (village ? 1f : 0.6f), village ? 200 : 110);
        if (village) {
            meteor(c, 1010, 92, 190, 1f);
            meteor(c, 1420, 210, 120, 0.7f);
            meteor(c, 500, 190, 90, 0.5f);
        }

        glow(c, 1010, 640, 900, 0x28527CC0);                           // 지평선의 옅은 빛
        ridge(c, r, w, h, 500, 120, 0xFF14264A, 0xFF0D1A36, true);
        ridge(c, r, w, h, 560, 70, 0xFF12213F, 0xFF0C1730, false);
        for (int i = 0; i < 90; i++) {                                 // 먼 숲
            float x = r.nextFloat() * w;
            pine(c, x, hill(x, 592, 12, 0.004f, 1f) + 8, 34 + r.nextFloat() * 34, 0xFF0B1730, 0xFF1D3156);
        }
        hillFill(c, w, h, 592, 12, 0.004f, 1f, 0xFF1C3159, 0xFF101E3C);
        float[] hx = {262, 344, 442, 700, 778, 868, 1150, 1236, 1330, 1570, 1656};
        float[] hs = {46, 56, 44, 42, 54, 46, 48, 58, 44, 44, 52};
        if (village) for (int i = 0; i < hx.length; i++) {
            house(c, hx[i], hill(hx[i], 592, 12, 0.004f, 1f) + 22, hs[i], i);
            if (i % 3 == 1) tree(c, hx[i] + hs[i] * 1.0f, hill(hx[i], 592, 12, 0.004f, 1f) + 26, 62, r, 0.8f);
        }
        hillFill(c, w, h, 652, 16, 0.0032f, 2.6f, 0xFF233B68, 0xFF14254A);
        for (int i = 0; i < 26; i++) {                                 // 앞쪽 나무는 양 끝에 모은다
            float x = i % 2 == 0 ? r.nextFloat() * 180 : w - r.nextFloat() * 180;
            float s = 80 + r.nextFloat() * 90;
            pine(c, x, hill(x, 652, 16, 0.0032f, 2.6f) + 14 + r.nextFloat() * 26, s, 0xFF0A152B, 0xFF2A4270);
        }
        if (village) snowman(c, 1462, 676, 62);
        for (int i = 0; i < 170; i++) {                                // 내리는 눈
            float s = 0.8f + r.nextFloat() * r.nextFloat() * 3.2f;
            p.setColor(Palette.alpha(0xEAF2FF, (int) (150 - s * 28)));
            c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, s, p);
        }
        if (!village) c.drawColor(0x4D050B1A);
        grain(c, w, h);
        return b;
    }

    /** 은하수의 짙기(0~1). 화면 왼쪽 아래에서 오른쪽 위로 비스듬히 지난다. */
    private static float milky(float u, float v) {
        float d = (v - (0.78f - 0.62f * u)) / 0.20f;
        return (float) Math.exp(-d * d) * 0.9f;
    }

    /** 작은 크기로 계산한 밤하늘. 늘려 그리면 부드러운 성운이 된다. */
    private static Bitmap sky(int w, int h) {
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float u = x / (float) w, v = y / (float) h;
            float n = noise(u * 9, v * 3.4f) * 0.5f + noise(u * 21, v * 8) * 0.3f + noise(u * 47, v * 18) * 0.2f;
            float m = milky(u + (n - 0.5f) * 0.12f, v + (n - 0.5f) * 0.2f) * Math.max(0, n * 2.1f - 0.45f);
            float g = v * v;
            float cr = 5 + 13 * g + 44 * m, cg = 11 + 24 * g + 54 * m, cb = 27 + 42 * g + 78 * m;
            px[y * w + x] = 0xFF000000 | clamp(cr) << 16 | clamp(cg) << 8 | clamp(cb);
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
    }

    private static int clamp(float f) { return f < 0 ? 0 : f > 255 ? 255 : Math.round(f); }

    private static float rnd(int x, int y) {
        int n = x * 374761393 + y * 668265263;
        n = (n ^ (n >>> 13)) * 1274126177;
        return ((n ^ (n >>> 16)) & 0xFFFF) / 65535f;
    }

    private static float noise(float x, float y) {
        int xi = (int) x, yi = (int) y;
        float fx = x - xi, fy = y - yi;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
        float a = rnd(xi, yi), b = rnd(xi + 1, yi), c = rnd(xi, yi + 1), d = rnd(xi + 1, yi + 1);
        return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
    }

    /** 어두운 그러데이션에 생기는 띠를 없애는 아주 옅은 잡티. */
    private static void grain(Canvas c, int w, int h) {
        int n = 128;
        int[] px = new int[n * n];
        Random r = new Random(7);
        for (int i = 0; i < px.length; i++) px[i] = Palette.alpha(r.nextBoolean() ? 0xFFFFFF : 0x000000, r.nextInt(5));
        Paint p = new Paint();
        p.setShader(new BitmapShader(Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        c.drawRect(0, 0, w, h, p);
    }

    private static float hill(float x, float y, float amp, float f, float ph) {
        return y + (float) (Math.sin(x * f + ph) * amp + Math.sin(x * f * 2.3 + ph * 2) * amp * 0.45);
    }

    private static void hillFill(Canvas c, int w, int h, float y, float amp, float f, float ph, int top, int bottom) {
        Path s = new Path();
        s.moveTo(0, h);
        for (int x = 0; x <= w + 12; x += 12) s.lineTo(x, hill(x, y, amp, f, ph));
        s.lineTo(w, h);
        s.close();
        Paint p = paint(top);
        p.setShader(new LinearGradient(0, y - amp, 0, h, top, bottom, Shader.TileMode.CLAMP));
        c.drawPath(s, p);
    }

    /** 산줄기. 꼭대기에서 흘러내린 눈을 함께 그린다. */
    private static void ridge(Canvas c, Random r, int w, int h, float base, float amp, int top, int bottom, boolean snow) {
        Path m = new Path(), s = new Path();
        m.moveTo(-60, h);
        float x = -60, y = base;
        while (x < w + 60) {
            float px = x + 90 + r.nextFloat() * 110, py = base - amp * (0.45f + r.nextFloat() * 0.55f);
            float vx = px + 80 + r.nextFloat() * 100, vy = base - amp * r.nextFloat() * 0.25f;
            m.lineTo(x, y);
            slope(m, r, x, y, px, py);
            slope(m, r, px, py, vx, vy);
            if (snow) {
                float d = (base - py) * 0.5f;
                s.moveTo(px, py);
                s.lineTo(px + d * 0.75f, py + d * 0.8f); s.lineTo(px + d * 0.42f, py + d * 0.68f);
                s.lineTo(px + d * 0.22f, py + d * 1.15f); s.lineTo(px + d * 0.02f, py + d * 0.6f);
                s.lineTo(px - d * 0.3f, py + d * 0.85f); s.lineTo(px - d * 0.38f, py + d * 0.42f);
                s.close();
            }
            x = vx; y = vy;
        }
        m.lineTo(w + 260, h);
        m.close();
        Paint p = paint(top);
        p.setShader(new LinearGradient(0, base - amp, 0, base + 60, top, bottom, Shader.TileMode.CLAMP));
        c.drawPath(m, p);
        if (snow) c.drawPath(s, paint(0xFF2E4674));
    }

    /** 곧지 않고 조금씩 꺾이는 비탈. */
    private static void slope(Path m, Random r, float x, float y, float tx, float ty) {
        for (int i = 1; i < 6; i++) {
            float k = i / 6f;
            m.lineTo(x + (tx - x) * k + (r.nextFloat() - 0.5f) * 9, y + (ty - y) * k + (r.nextFloat() - 0.4f) * 13);
        }
        m.lineTo(tx, ty);
    }

    // ---- 카드 ----

    /** 앱마다 어울리는 장면. 정하지 않은 앱은 이름으로 나눠 늘 같은 장면이 나온다. */
    static int cardFor(String key) {
        String k = key.toLowerCase(java.util.Locale.US);
        String[][] m = {{"manual", "profile", "bluelink", "payment", "projection", "carplay"}, {"setting"}, {"phone", "dial", "iot"}, {"navi", "search"},
                {"climate", "weather", "valet"}, {"memo", "voice", "quiet", "nature"}, {"radio", "dmb", "video", "vrm"}, {"media", "music", "genie", "melon", "talk"}};
        int[] to = {4, 1, 2, 3, 5, 6, 7, 0};
        for (int i = 0; i < m.length; i++) for (String s : m[i]) if (k.contains(s)) return to[i];
        return (k.hashCode() & 0x7fffffff) % CARDS;
    }

    static Bitmap card(int n) {
        Bitmap b = Bitmap.createBitmap(CW, CH, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Random r = new Random(40 + n);
        boolean warm = n == 4 || n == 6 || n == 7;                     // 실내 장면은 따뜻한 불빛, 나머지는 바깥의 밤
        Paint p = paint(0);
        p.setShader(new LinearGradient(0, 0, 0, CH, warm ? 0xFF2B1714 : 0xFF0A1733, warm ? 0xFF140B10 : 0xFF22406F, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, CW, CH, p);
        if (warm) bokeh(c, r); else {
            p = paint(0);
            for (int i = 0; i < 90; i++) {
                p.setColor(Palette.alpha(0xE2ECFF, 50 + r.nextInt(170)));
                c.drawCircle(r.nextFloat() * CW, r.nextFloat() * 270, 0.5f + r.nextFloat() * r.nextFloat() * 1.5f, p);
            }
        }
        switch (n) {
            case 0: snowGround(c, r); glow(c, 140, 190, 170, 0x50FFC060); tree(c, 140, 300, 220, r, 1f); break;
            case 1: meteor(c, 268, 34, 72, 0.9f); snowGround(c, r); snowman(c, 140, 296, 190); break;
            case 2: globe(c, r); break;
            case 3: sleigh(c); break;
            case 4: gift(c); break;
            case 5: snowGround(c, r); pine(c, 40, 290, 150, 0xFF0C1A34, 0xFF6F8DBE); pine(c, 246, 296, 180, 0xFF0C1A34, 0xFF6F8DBE);
                house(c, 140, 300, 130, 1); break;
            case 6: lantern(c); break;
            default: baubles(c);
        }
        if (!warm) {
            p = paint(0);
            for (int i = 0; i < 34; i++) {
                float s = 0.8f + r.nextFloat() * 2.2f;
                p.setColor(Palette.alpha(0xF2F7FF, 170 - (int) (s * 30)));
                c.drawCircle(r.nextFloat() * CW, r.nextFloat() * 330, s, p);
            }
        }
        return b;
    }

    private static void snowGround(Canvas c, Random r) {
        for (int i = 0; i < 9; i++) pine(c, i * 35 + r.nextFloat() * 14, 262, 46 + r.nextFloat() * 40, 0xFF0C1A36, 0xFF233C69);
        Path g = new Path();
        g.moveTo(0, 262); g.cubicTo(70, 240, 180, 284, CW, 256); g.lineTo(CW, CH); g.lineTo(0, CH); g.close();
        Paint p = paint(0);
        p.setShader(new LinearGradient(0, 246, 0, 400, 0xFF8FAAD6, 0xFF2B4778, Shader.TileMode.CLAMP));
        c.drawPath(g, p);
    }

    private static void bokeh(Canvas c, Random r) {
        int[] col = {0xFFC36A, 0xFFE0A0, 0xFF8A4A, 0xFFB454};
        for (int i = 0; i < 26; i++) {
            float s = 9 + r.nextFloat() * 24;
            int k = col[r.nextInt(col.length)], a = 22 + r.nextInt(48);
            float x = r.nextFloat() * CW, y = r.nextFloat() * 330;
            c.drawCircle(x, y, s, paint(Palette.alpha(k, a)));
            Paint e = paint(Palette.alpha(k, a / 2 + 10));
            e.setStyle(Paint.Style.STROKE); e.setStrokeWidth(1.2f);
            c.drawCircle(x, y, s, e);
        }
    }

    private static void globe(Canvas c, Random r) {
        glow(c, 140, 170, 190, 0x46A8C8FF);
        Path base = new Path();
        base.moveTo(74, 246); base.lineTo(206, 246); base.lineTo(222, 296); base.lineTo(58, 296); base.close();
        float cx = 140, cy = 162, rad = 98;
        c.save();
        Path ball = new Path();
        ball.addCircle(cx, cy, rad, Path.Direction.CW);
        c.clipPath(ball);
        Paint p = paint(0);
        p.setShader(new LinearGradient(0, cy - rad, 0, cy + rad, 0xFF142B58, 0xFF4B6DA6, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, rad, p);
        pine(c, 82, 226, 62, 0xFF10233F, 0xFF9DB8E2);
        pine(c, 204, 224, 54, 0xFF10233F, 0xFF9DB8E2);
        c.drawOval(new RectF(20, 216, 260, 330), paint(0xFFD3E1F7));
        tree(c, 140, 232, 118, r, 0.75f);
        for (int i = 0; i < 46; i++) c.drawCircle(cx - rad + r.nextFloat() * rad * 2, 70 + r.nextFloat() * 175, 1 + r.nextFloat() * 1.8f, paint(0xD8FFFFFF));
        c.restore();
        Paint e = paint(0x8CDCE9FF);
        e.setStyle(Paint.Style.STROKE); e.setStrokeWidth(2.4f);
        c.drawCircle(cx, cy, rad, e);
        e.setColor(0x90FFFFFF); e.setStrokeWidth(6); e.setStrokeCap(Paint.Cap.ROUND);
        c.drawArc(new RectF(cx - 82, cy - 82, cx + 82, cy + 82), 196, 46, false, e);
        p = paint(0);
        p.setShader(new LinearGradient(58, 0, 222, 0, new int[]{0xFF4A2418, 0xFFA05A34, 0xFF3C1C14}, null, Shader.TileMode.CLAMP));
        c.drawPath(base, p);
        c.drawRoundRect(new RectF(70, 240, 210, 252), 6, 6, paint(0xFFDDAF5C));
        c.drawRoundRect(new RectF(54, 290, 226, 302), 6, 6, paint(0xFF2A130D));
    }

    private static void sleigh(Canvas c) {
        glow(c, 150, 160, 220, 0x50C8DCFF);
        Paint p = paint(0);
        p.setShader(new RadialGradient(128, 130, 130, 0xFFFFF8E4, 0xFFC9D3E4, Shader.TileMode.CLAMP));
        c.drawCircle(150, 156, 92, p);
        c.drawCircle(116, 130, 14, paint(0x22708098)); c.drawCircle(176, 116, 9, paint(0x22708098));
        c.drawCircle(190, 186, 18, paint(0x1C708098)); c.drawCircle(132, 200, 10, paint(0x1C708098));
        c.save();
        c.translate(34, 190);
        c.rotate(-12);
        int ink = 0xFF0B1428;
        Paint l = paint(ink);
        l.setStyle(Paint.Style.STROKE); l.setStrokeCap(Paint.Cap.ROUND); l.setStrokeJoin(Paint.Join.ROUND);
        Path s = new Path();                                           // 썰매
        s.moveTo(0, -26); s.quadTo(6, -6, 18, -6); s.lineTo(50, -6); s.quadTo(64, -8, 66, -24); s.quadTo(54, -18, 42, -20);
        s.lineTo(16, -20); s.quadTo(8, -20, 0, -26); s.close();
        c.drawPath(s, paint(ink));
        l.setStrokeWidth(2.4f);
        c.drawLine(14, -6, 14, 2, l); c.drawLine(48, -6, 48, 2, l);
        Path run = new Path(); run.moveTo(2, 3); run.lineTo(60, 3); run.quadTo(74, 2, 72, -8);
        c.drawPath(run, l);
        c.drawOval(new RectF(4, -50, 30, -16), paint(ink));            // 선물 자루와 산타
        c.drawOval(new RectF(32, -40, 52, -12), paint(ink));
        c.drawCircle(43, -44, 7, paint(ink));
        Path hat = new Path(); hat.moveTo(36, -46); hat.lineTo(50, -48); hat.lineTo(32, -60); hat.close();
        c.drawPath(hat, paint(ink)); c.drawCircle(31, -60, 2.8f, paint(ink));
        l.setStrokeWidth(1.2f);
        c.drawLine(52, -28, 196, -30, l);
        for (int i = 0; i < 3; i++) deer(c, 92 + i * 46, -18, 0.82f, ink);
        c.restore();
        Path g = new Path();
        g.moveTo(0, 288); g.cubicTo(80, 262, 190, 304, CW, 272); g.lineTo(CW, CH); g.lineTo(0, CH); g.close();
        for (int i = 0; i < 10; i++) pine(c, i * 31 + 4, 292, 34 + (i * 17) % 30, 0xFF0B1833, 0xFF3A5688);
        p = paint(0);
        p.setShader(new LinearGradient(0, 270, 0, 400, 0xFF5B79AC, 0xFF1F3766, Shader.TileMode.CLAMP));
        c.drawPath(g, p);
    }

    /** 뛰는 순록의 그림자. x, y는 몸의 가운데. */
    private static void deer(Canvas c, float x, float y, float k, int ink) {
        c.save();
        c.translate(x, y); c.scale(k, k);
        Paint f = paint(ink), l = paint(ink);
        l.setStyle(Paint.Style.STROKE); l.setStrokeCap(Paint.Cap.ROUND); l.setStrokeJoin(Paint.Join.ROUND);
        c.drawOval(new RectF(-16, -7, 15, 7), f);
        Path n = new Path(); n.moveTo(6, -5); n.lineTo(17, -22); n.lineTo(23, -19); n.lineTo(15, 3); n.close();
        c.drawPath(n, f);
        c.save(); c.rotate(22, 23, -22); c.drawOval(new RectF(15, -27, 34, -17), f); c.restore();
        l.setStrokeWidth(2.6f);
        Path g = new Path();
        g.moveTo(11, 4); g.lineTo(22, 9); g.lineTo(27, 18);
        g.moveTo(8, 5); g.lineTo(15, 14); g.lineTo(13, 22);
        g.moveTo(-13, 4); g.lineTo(-22, 11); g.lineTo(-30, 16);
        g.moveTo(-10, 5); g.lineTo(-16, 15); g.lineTo(-24, 22);
        g.moveTo(-15, -4); g.lineTo(-20, -8);
        c.drawPath(g, l);
        l.setStrokeWidth(1.7f);
        Path a = new Path();
        a.moveTo(19, -26); a.quadTo(12, -32, 14, -42); a.moveTo(14, -33); a.lineTo(7, -38);
        a.moveTo(22, -27); a.quadTo(20, -35, 25, -42); a.moveTo(21, -35); a.lineTo(17, -40);
        c.drawPath(a, l);
        c.restore();
    }

    private static void gift(Canvas c) {
        glow(c, 140, 230, 180, 0x50FFB050);
        c.drawOval(new RectF(30, 282, 250, 318), paint(0x70000000));
        box(c, 52, 170, 118, 128, RED, 0xFF8A1D28, GOLD);
        box(c, 138, 214, 94, 84, 0xFF1F5A46, 0xFF123A2E, 0xFFF3E3C2);
        box(c, 150, 158, 66, 56, 0xFFE9DFCC, 0xFFB7A98E, RED);
    }

    private static void box(Canvas c, float x, float y, float w, float h, int top, int bottom, int rib) {
        Paint p = paint(0);
        p.setShader(new LinearGradient(x, y, x + w, y + h, top, bottom, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(x, y, x + w, y + h), 4, 4, p);
        c.drawRect(x + w * 0.43f, y, x + w * 0.57f, y + h, paint(rib));
        float lid = h * 0.2f;
        c.drawRoundRect(new RectF(x - 5, y - 2, x + w + 5, y + lid), 4, 4, p);
        c.drawRect(x - 5, y + lid, x + w + 5, y + lid + 3, paint(0x30000000));
        c.drawRect(x + w * 0.42f, y - 2, x + w * 0.58f, y + lid, paint(rib));
        bow(c, x + w / 2, y - 2, w * 0.24f, rib);
    }

    private static void bow(Canvas c, float x, float y, float s, int col) {
        for (int d = -1; d <= 1; d += 2) {
            Path b = new Path();
            b.moveTo(x, y); b.cubicTo(x + d * s * 0.6f, y - s * 1.3f, x + d * s * 1.7f, y - s * 0.9f, x + d * s * 1.3f, y - s * 0.1f); b.close();
            c.drawPath(b, paint(col));
            Path in = new Path();
            in.moveTo(x + d * s * 0.2f, y - s * 0.12f);
            in.cubicTo(x + d * s * 0.7f, y - s * 0.85f, x + d * s * 1.3f, y - s * 0.65f, x + d * s * 1.08f, y - s * 0.16f); in.close();
            c.drawPath(in, paint(0x38000000));
        }
        c.drawCircle(x, y - s * 0.1f, s * 0.24f, paint(col));
    }

    private static void lantern(Canvas c) {
        glow(c, 140, 200, 210, 0x80FFAE48);
        c.drawOval(new RectF(46, 284, 234, 316), paint(0x70000000));
        int iron = 0xFF1B1416, edge = 0xFF5A4238;
        Paint l = paint(edge);
        l.setStyle(Paint.Style.STROKE); l.setStrokeWidth(5);
        c.drawArc(new RectF(112, 40, 168, 100), 180, 180, false, l);
        Path roof = new Path(); roof.moveTo(112, 72); roof.lineTo(168, 72); roof.lineTo(206, 124); roof.lineTo(74, 124); roof.close();
        Paint p = paint(0);
        p.setShader(new LinearGradient(74, 0, 206, 0, new int[]{0xFF2A1F20, 0xFF6A4E42, 0xFF1C1416}, null, Shader.TileMode.CLAMP));
        c.drawPath(roof, p);
        p = paint(0);
        p.setShader(new RadialGradient(140, 214, 110, 0xFFFFD98A, 0xFF8A4218, Shader.TileMode.CLAMP));
        c.drawRect(88, 124, 192, 282, p);
        c.drawRoundRect(new RectF(116, 214, 164, 282), 5, 5, paint(0xFFFFF0D2));
        glow(c, 140, 190, 56, 0xF0FFF3C8);
        Path f = new Path(); f.moveTo(140, 162); f.cubicTo(158, 188, 152, 210, 140, 210); f.cubicTo(128, 210, 122, 188, 140, 162); f.close();
        c.drawPath(f, paint(0xFFFFFDF2));
        for (float x : new float[]{86, 136.5f, 187}) c.drawRect(x, 122, x + 7, 286, paint(iron));
        c.drawRoundRect(new RectF(72, 280, 208, 300), 4, 4, p = paint(0xFF2A1F20));
        c.drawRoundRect(new RectF(70, 118, 210, 128), 4, 4, paint(edge));
        bow(c, 140, 120, 30, RED);
    }

    private static void baubles(Canvas c) {
        Paint l = paint(0xFF16382C);
        l.setStyle(Paint.Style.STROKE); l.setStrokeCap(Paint.Cap.ROUND);
        Random r = new Random(5);
        for (int i = 0; i < 520; i++) {                                // 위쪽에 걸친 전나무 가지
            float x = r.nextFloat() * CW, y = 22 + (float) Math.sin(x * 0.022f + 0.4f) * 15;
            double a = Math.PI * (0.1 + 0.8 * r.nextFloat());
            float s = 18 + r.nextFloat() * 22;
            l.setColor(r.nextInt(3) == 0 ? 0xFF2F6650 : r.nextBoolean() ? 0xFF1F4A3A : 0xFF12302A);
            l.setStrokeWidth(1.8f + r.nextFloat());
            c.drawLine(x, y, x + (float) Math.cos(a) * s, y + (float) Math.sin(a) * s * 0.8f, l);
            c.drawLine(x, y, x + (float) Math.cos(a) * s, y - (float) Math.sin(a) * s, l);
        }
        bauble(c, 84, 168, 48, 0xFFE4505A, 0xFF7A1420);
        bauble(c, 200, 142, 38, 0xFFFFDC8C, 0xFF9A6420);
        bauble(c, 170, 244, 42, 0xFF4E86C8, 0xFF152F62);
        for (int i = 0; i < 12; i++) glow(c, 12 + i * 24, 34 + (float) Math.sin(i * 1.3) * 16, 14, 0xE0FFD88C);
    }

    private static void bauble(Canvas c, float x, float y, float r, int hi, int lo) {
        Paint l = paint(0xFFD8B46A);
        l.setStrokeWidth(1.6f);
        c.drawLine(x, 26, x, y - r, l);
        Paint p = paint(0);
        p.setShader(new RadialGradient(x - r * 0.35f, y - r * 0.4f, r * 1.45f, hi, lo, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        c.drawRoundRect(new RectF(x - r * 0.2f, y - r * 1.18f, x + r * 0.2f, y - r * 0.92f), 3, 3, l);
        glow(c, x - r * 0.38f, y - r * 0.42f, r * 0.42f, 0xD0FFFFFF);
        for (int i = -2; i <= 2; i++) twinkle(c, x + i * r * 0.34f, y + r * 0.24f + (i % 2 == 0 ? 0 : r * 0.12f), r * 0.14f, 190);
    }

    // ---- 배경과 카드가 같이 쓰는 것 ----

    private static Paint paint(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        p.setColor(color == 0 ? 0xFF000000 : color);
        return p;
    }

    private static void glow(Canvas c, float x, float y, float r, int color) {
        Paint p = paint(0);
        p.setShader(new RadialGradient(x, y, r, new int[]{color, Palette.alpha(color, (color >>> 24) * 2 / 7), color & 0xFFFFFF},
                new float[]{0, 0.4f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
    }

    private static void twinkle(Canvas c, float x, float y, float s, int a) {
        Path p = new Path();
        float k = s * 0.12f;
        p.moveTo(x, y - s); p.lineTo(x + k, y - k); p.lineTo(x + s, y); p.lineTo(x + k, y + k);
        p.lineTo(x, y + s); p.lineTo(x - k, y + k); p.lineTo(x - s, y); p.lineTo(x - k, y - k); p.close();
        c.drawPath(p, paint(Palette.alpha(0xF4F8FF, a)));
        glow(c, x, y, s * 0.7f, Palette.alpha(0xDCE8FF, a / 2));
    }

    /** 왼쪽 아래로 떨어지는 별똥별. x, y는 꼬리의 끝. */
    private static void meteor(Canvas c, float x, float y, float len, float k) {
        float ex = x - len, ey = y + len * 0.62f;
        Path t = new Path();
        t.moveTo(x, y); t.lineTo(ex - 1.4f * k, ey - 2f * k); t.lineTo(ex + 1.4f * k, ey + 2f * k); t.close();
        Paint p = paint(0);
        p.setShader(new LinearGradient(x, y, ex, ey, 0x00DCE8FF, Palette.alpha(0xFFF6E0, (int) (235 * k)), Shader.TileMode.CLAMP));
        c.drawPath(t, p);
        glow(c, ex, ey, 11 * k, Palette.alpha(0xFFF6E0, (int) (230 * k)));
    }

    /** 눈이 얹힌 전나무. 왼쪽 가장자리에 눈이 더 밝다. */
    private static void pine(Canvas c, float x, float y, float h, int body, int snow) {
        Path a = new Path(), s = new Path();
        int n = 5;
        for (int i = 0; i < n; i++) {
            float t = y - h + h * 0.80f * i / n, b = y - h + h * 0.80f * (i + 1.55f) / n;
            float w = h * 0.07f + h * 0.22f * (i + 1) / n;
            a.moveTo(x, t); a.quadTo(x + w * 0.35f, (t + b) / 2, x + w, b); a.quadTo(x, b - h * 0.05f, x - w, b);
            a.quadTo(x - w * 0.35f, (t + b) / 2, x, t); a.close();
            s.moveTo(x, t); s.quadTo(x - w * 0.35f, (t + b) / 2, x - w, b); s.quadTo(x - w * 0.5f, b - h * 0.05f, x - w * 0.18f, b - h * 0.075f);
            s.quadTo(x - w * 0.12f, (t + b) / 2, x, t); s.close();
        }
        c.drawRect(x - h * 0.02f, y - h * 0.12f, x + h * 0.02f, y, paint(body));
        c.drawPath(a, paint(body));
        c.drawPath(s, paint(snow));
    }

    /** 전구를 감고 별을 단 트리. */
    private static void tree(Canvas c, float x, float y, float h, Random r, float k) {
        glow(c, x, y - h * 0.45f, h * 0.75f, Palette.alpha(0xFFC870, (int) (90 * k)));
        c.drawRect(x - h * 0.03f, y - h * 0.14f, x + h * 0.03f, y, paint(0xFF2A1A14));
        int n = 6;
        for (int i = n - 1; i >= 0; i--) {
            float t = y - h * 0.93f + h * 0.82f * i / n, b = y - h * 0.93f + h * 0.82f * (i + 1.5f) / n;
            float w = h * 0.06f + h * 0.27f * (i + 1) / n;
            Path a = new Path();
            a.moveTo(x, t); a.quadTo(x + w * 0.35f, (t + b) / 2, x + w, b);
            for (int j = 1; j <= 6; j++) a.quadTo(x + w - w * 2 * (j - 0.5f) / 6, b + h * 0.035f, x + w - w * 2 * j / 6, b);
            a.quadTo(x - w * 0.35f, (t + b) / 2, x, t); a.close();
            Paint p = paint(0);
            p.setShader(new LinearGradient(0, t, 0, b, 0xFF2C6A52, 0xFF0D2A26, Shader.TileMode.CLAMP));
            c.drawPath(a, p);
        }
        int[] col = {0xFFE9B0, 0xFFD27A, 0xFFE9B0, 0xFF6A5A, 0x9CC8FF};
        int rows = 7;
        for (int i = 0; i < rows; i++) {                               // 비스듬히 감긴 전구 줄
            float v = (i + 0.8f) / (rows + 0.2f), w = h * 0.31f * v, yy = y - h * 0.93f + h * 0.86f * v;
            int m = 3 + i * 2;
            for (int j = 0; j < m; j++) {
                float u = m == 1 ? 0 : j / (m - 1f) * 2 - 1;
                float px = x + u * w * 0.92f, py = yy + u * h * 0.028f - (1 - u * u) * -h * 0.02f;
                int q = col[r.nextInt(col.length)];
                glow(c, px, py, h * 0.035f + 1, Palette.alpha(q, 190));
                c.drawCircle(px, py, h * 0.0085f + 0.3f, paint(Palette.alpha(0xFFFBF0, 255)));
            }
        }
        star(c, x, y - h * 0.94f, h * 0.075f);
    }

    private static void star(Canvas c, float x, float y, float s) {
        glow(c, x, y, s * 3.2f, 0xB0FFE09A);
        Path p = new Path();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + Math.PI * i / 5;
            float r = i % 2 == 0 ? s : s * 0.45f;
            if (i == 0) p.moveTo(x, y - r); else p.lineTo(x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r);
        }
        p.close();
        c.drawPath(p, paint(0xFFFFE9B0));
    }

    /** 창에 불이 켜진 눈 덮인 집. x는 가운데, y는 바닥, s는 벽의 폭. */
    private static void house(Canvas c, float x, float y, float s, int n) {
        float h = s * 0.62f, l = x - s / 2, t = y - h;
        glow(c, x, y - h * 0.4f, s * 1.5f, 0x4CFFB454);
        float chx = n % 2 == 0 ? l + s * 0.16f : l + s * 0.68f;
        c.drawRect(chx, t - s * 0.50f, chx + s * 0.13f, t, paint(0xFF2B2230));
        c.drawRect(chx - s * 0.02f, t - s * 0.53f, chx + s * 0.15f, t - s * 0.48f, paint(0xFFB7CAEA));
        for (int i = 0; i < 4; i++) c.drawCircle(chx + s * (0.07f + i * 0.06f), t - s * (0.62f + i * 0.13f), s * (0.05f + i * 0.022f), paint(Palette.alpha(0xC8D6EE, 46 - i * 9)));
        Paint p = paint(0);
        p.setShader(new LinearGradient(0, t - s * 0.3f, 0, y, 0xFF4C3434, 0xFF2E2230, Shader.TileMode.CLAMP));
        Path wall = new Path();
        wall.moveTo(l, y); wall.lineTo(l, t); wall.lineTo(x, t - s * 0.42f); wall.lineTo(l + s, t); wall.lineTo(l + s, y); wall.close();
        c.drawPath(wall, p);
        Path roof = new Path();
        roof.moveTo(l - s * 0.14f, t + s * 0.07f); roof.lineTo(x, t - s * 0.52f); roof.lineTo(l + s * 1.14f, t + s * 0.07f);
        roof.quadTo(l + s * 1.08f, t + s * 0.12f, l + s * 0.99f, t + s * 0.05f); roof.lineTo(x, t - s * 0.36f);
        roof.lineTo(l + s * 0.01f, t + s * 0.05f); roof.quadTo(l - s * 0.08f, t + s * 0.12f, l - s * 0.14f, t + s * 0.07f); roof.close();
        p = paint(0);
        p.setShader(new LinearGradient(0, t - s * 0.5f, 0, t + s * 0.1f, 0xFFC4D5F2, 0xFF7E9AC8, Shader.TileMode.CLAMP));
        c.drawPath(roof, p);
        window(c, l + s * 0.13f, t + h * 0.22f, s * 0.24f, h * 0.40f);
        window(c, l + s * 0.63f, t + h * 0.22f, s * 0.24f, h * 0.40f);
        c.drawRoundRect(new RectF(x - s * 0.085f, y - h * 0.62f, x + s * 0.085f, y), s * 0.03f, s * 0.03f, paint(0xFF7C2A2C));
        c.drawCircle(x, t - s * 0.14f, s * 0.07f, paint(0xFFFFD98A));
        glow(c, x, t - s * 0.14f, s * 0.16f, 0x90FFD98A);
    }

    private static void window(Canvas c, float x, float y, float w, float h) {
        glow(c, x + w / 2, y + h / 2, w * 1.5f, 0x80FFC060);
        Paint p = paint(0);
        p.setShader(new LinearGradient(0, y, 0, y + h, 0xFFFFE8A8, 0xFFFFB44E, Shader.TileMode.CLAMP));
        c.drawRect(x, y, x + w, y + h, p);
        Paint l = paint(0xFF5A3428);
        l.setStrokeWidth(Math.max(1, w * 0.08f));
        c.drawLine(x + w / 2, y, x + w / 2, y + h, l);
        c.drawLine(x, y + h / 2, x + w, y + h / 2, l);
        c.drawRect(x - w * 0.1f, y + h, x + w * 1.1f, y + h * 1.14f, paint(0xFFB7CAEA));
    }

    /** 모자와 목도리를 한 눈사람. x는 가운데, y는 바닥, h는 키. */
    private static void snowman(Canvas c, float x, float y, float h) {
        c.drawOval(new RectF(x - h * 0.34f, y - h * 0.05f, x + h * 0.40f, y + h * 0.05f), paint(0x50081430));
        Paint arm = paint(0xFF3A2620);
        arm.setStrokeWidth(Math.max(1.2f, h * 0.018f)); arm.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x - h * 0.2f, y - h * 0.40f, x - h * 0.42f, y - h * 0.54f, arm);
        c.drawLine(x - h * 0.36f, y - h * 0.50f, x - h * 0.38f, y - h * 0.59f, arm);
        c.drawLine(x + h * 0.2f, y - h * 0.40f, x + h * 0.42f, y - h * 0.50f, arm);
        c.drawLine(x + h * 0.36f, y - h * 0.47f, x + h * 0.41f, y - h * 0.56f, arm);
        snowball(c, x, y - h * 0.23f, h * 0.26f);
        snowball(c, x, y - h * 0.56f, h * 0.185f);
        Path tail = new Path();                                        // 목도리
        tail.moveTo(x + h * 0.06f, y - h * 0.68f); tail.lineTo(x + h * 0.15f, y - h * 0.67f);
        tail.lineTo(x + h * 0.17f, y - h * 0.42f); tail.lineTo(x + h * 0.07f, y - h * 0.43f); tail.close();
        c.drawPath(tail, paint(0xFFA8242E));
        snowball(c, x, y - h * 0.79f, h * 0.135f);
        c.drawRoundRect(new RectF(x - h * 0.15f, y - h * 0.715f, x + h * 0.15f, y - h * 0.645f), h * 0.035f, h * 0.035f, paint(RED));
        Paint k = paint(0xFF141A26);
        c.drawCircle(x - h * 0.045f, y - h * 0.82f, h * 0.015f, k);
        c.drawCircle(x + h * 0.055f, y - h * 0.82f, h * 0.015f, k);
        Path nose = new Path();
        nose.moveTo(x, y - h * 0.80f); nose.lineTo(x, y - h * 0.765f); nose.lineTo(x - h * 0.10f, y - h * 0.765f); nose.close();
        c.drawPath(nose, paint(0xFFF08A3C));
        for (int i = 0; i < 3; i++) c.drawCircle(x - h * 0.01f, y - h * (0.57f - i * 0.085f), h * 0.014f, k);
        c.drawRoundRect(new RectF(x - h * 0.155f, y - h * 0.905f, x + h * 0.155f, y - h * 0.875f), h * 0.012f, h * 0.012f, k);
        c.drawRoundRect(new RectF(x - h * 0.095f, y - h * 1.04f, x + h * 0.095f, y - h * 0.88f), h * 0.015f, h * 0.015f, k);
        c.drawRect(x - h * 0.095f, y - h * 0.935f, x + h * 0.095f, y - h * 0.905f, paint(RED));
    }

    private static void snowball(Canvas c, float x, float y, float r) {
        Paint p = paint(0);
        p.setShader(new RadialGradient(x - r * 0.35f, y - r * 0.4f, r * 1.6f, 0xFFF6FAFF, 0xFF7C98C8, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
    }
}
