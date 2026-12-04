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
 * 배경은 눈 덮인 산골 마을의 밤(1920x720), 카드 그림은 트리·산타·벽난로·펭귄 같은 스무 장면이다.
 */
public final class ChristmasArt {
    private ChristmasArt() {}

    /** 홈의 배경과 카드 그림, 그리고 글자가 많은 앱 화면에 까는 배경(마을 없이 하늘과 산만)의 이름. */
    public static final String NAME = "christmas", SKY = "christmas_sky";

    static final int CARDS = 20;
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

    /** 배경 그림에서 깜빡일 수 있는 불빛(집 창문과 트리 전구): x, y, 반지름, 위상, 빠르기. 홈의 움직이는 배경이 쓴다. */
    public static float[][] lights() {
        java.util.ArrayList<float[]> l = new java.util.ArrayList<float[]>();
        Random r = new Random(5);
        for (int i = 0; i < HOUSE_X.length; i++) {
            float x = HOUSE_X[i], s = HOUSE_S[i], y = hill(x, 592, 12, 0.004f, 1f) + 22;
            l.add(new float[]{x, y - s * 0.25f, s * 1.1f, r.nextFloat() * 6.28f, 0.5f + r.nextFloat() * 0.5f});
            if (i % 3 == 1) for (int j = 0; j < 12; j++) {
                float v = 0.15f + 0.85f * r.nextFloat(), u = r.nextFloat() * 2 - 1;
                l.add(new float[]{x + s + u * 62 * 0.27f * v, y + 4 - 62 * 0.93f + 62 * 0.84f * v, 3.5f + r.nextFloat() * 2, r.nextFloat() * 6.28f, 1.5f + r.nextFloat() * 2.5f});
            }
        }
        return l.toArray(new float[0][]);
    }

    private static final float[] HOUSE_X = {262, 344, 442, 700, 778, 868, 1150, 1236, 1330, 1570, 1656};
    private static final float[] HOUSE_S = {46, 56, 44, 42, 54, 46, 48, 58, 44, 44, 52};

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
        float[] hx = HOUSE_X, hs = HOUSE_S;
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

    /** 앱 이름에 든 말과 장면. 위에서부터 처음 맞는 것을 쓴다. 홈의 기본 순서에서 가까운 앱끼리는 겹치지 않는다. */
    private static final Object[][] SCENES = {
            {"manual", 6}, {"projection", 19}, {"dipo", 18}, {"carplay", 18}, {"payment", 4}, {"notification", 11}, {"iot", 8},
            {"valet", 10}, {"climate", 5}, {"weather", 14}, {"profile", 13}, {"bluelink", 11}, {"nature", 17}, {"quiet", 2}, {"talk", 15},
            {"dvrs", 17}, {"voice", 6}, {"memo", 6}, {"phone", 2}, {"dial", 2}, {"btaudio", 10}, {"usbmusic", 9}, {"streaming", 18},
            {"genie", 18}, {"melon", 9}, {"video", 12}, {"dmb", 16}, {"radio", 7}, {"media", 0}, {"music", 0}, {"navi", 3},
            {"setting", 1}, {"hev", 12}, {".ev", 12}, {"nemesis", 19}, {"favmenu", 16}};

    /** 앱마다 어울리는 장면. 정하지 않은 앱은 이름으로 나눠 늘 같은 장면이 나온다. */
    static int cardFor(String key) {
        String k = key.toLowerCase(java.util.Locale.US);
        for (Object[] s : SCENES) if (k.contains((String) s[0])) return (Integer) s[1];
        return (k.hashCode() & 0x7fffffff) % CARDS;
    }

    static Bitmap card(int n) {
        Bitmap b = Bitmap.createBitmap(CW, CH, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Random r = new Random(40 + n);
        boolean warm = " 4 6 7 8 9 10 11 15 16 19 ".contains(" " + n + " ");               // 실내 장면은 따뜻한 불빛, 나머지는 바깥의 밤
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
            case 7: baubles(c); break;
            case 8: fireplace(c, r); break;
            case 9: gingerbread(c); break;
            case 10: canes(c); break;
            case 11: bells(c); break;
            case 12: snowGround(c, r); reindeer(c); break;
            case 13: snowGround(c, r); santa(c); break;
            case 14: aurora(c); break;
            case 15: cocoa(c); break;
            case 16: wreath(c, r); break;
            case 17: snowflakes(c, r); break;
            case 18: snowGround(c, r); penguin(c); break;
            default: train(c);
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

    private static Paint line(int color, float w) {
        Paint l = paint(color);
        l.setStyle(Paint.Style.STROKE); l.setStrokeWidth(w); l.setStrokeCap(Paint.Cap.ROUND); l.setStrokeJoin(Paint.Join.ROUND);
        return l;
    }

    private static Paint grad(float x0, float y0, float x1, float y1, int a, int b) {
        Paint p = paint(0);
        p.setShader(new LinearGradient(x0, y0, x1, y1, a, b, Shader.TileMode.CLAMP));
        return p;
    }

    private static void oval(Canvas c, float x, float y, float rx, float ry, float deg, Paint p) {
        c.save(); c.rotate(deg, x, y); c.drawOval(new RectF(x - rx, y - ry, x + rx, y + ry), p); c.restore();
    }

    /** 인물 앞에 쌓인 눈. 아래쪽을 자연스럽게 가린다. */
    private static void frontSnow(Canvas c, float y) {
        Path g = new Path();
        g.moveTo(0, y); g.cubicTo(70, y - 18, 190, y + 14, CW, y - 8); g.lineTo(CW, CH); g.lineTo(0, CH); g.close();
        c.drawPath(g, grad(0, y - 12, 0, y + 110, 0xFFB4C8EA, 0xFF2B4778));
    }

    /** 벽난로와 양말. */
    private static void fireplace(Canvas c, Random r) {
        c.drawColor(0xFF1E0F10);
        int[] brick = {0xFF4A251F, 0xFF542B23, 0xFF43211D, 0xFF5C3128};
        for (int y = 0; y * 20 < CH; y++) for (int x = -1; x < 7; x++)
            c.drawRoundRect(new RectF(x * 46 + (y % 2) * 23 + 1.5f, y * 20 + 1.5f, x * 46 + (y % 2) * 23 + 44.5f, y * 20 + 18.5f), 2, 2, paint(brick[r.nextInt(4)]));
        glow(c, 140, 250, 230, 0x80FF9A3C);
        c.drawRect(40, 108, 240, 300, grad(40, 0, 240, 0, 0xFFD8C8B4, 0xFFA08C7C));
        c.drawRect(40, 108, 240, 116, paint(0x40000000));
        Path hole = new Path();
        hole.moveTo(74, 300); hole.lineTo(74, 190); hole.quadTo(140, 136, 206, 190); hole.lineTo(206, 300); hole.close();
        c.drawPath(hole, grad(0, 150, 0, 300, 0xFF140A0A, 0xFF5A2410));
        glow(c, 140, 262, 76, 0xE0FF8A2A);
        Paint wood = grad(0, 268, 0, 292, 0xFF7A4A2A, 0xFF3A1E12);
        c.save(); c.rotate(9, 140, 280); c.drawRoundRect(new RectF(92, 272, 188, 288), 8, 8, wood); c.restore();
        c.save(); c.rotate(-9, 140, 280); c.drawRoundRect(new RectF(92, 274, 188, 290), 8, 8, wood); c.restore();
        float[][] f = {{140, 276, 74}, {116, 278, 46}, {165, 278, 52}, {140, 278, 50}, {118, 279, 26}, {163, 279, 30}, {140, 279, 26}};
        int[] fc = {0xFFF2701E, 0xFFF2701E, 0xFFF2701E, 0xFFFFB63C, 0xFFFFB63C, 0xFFFFB63C, 0xFFFFF0B4};
        for (int i = 0; i < f.length; i++) flame(c, f[i][0], f[i][1], f[i][2], fc[i]);
        c.drawRoundRect(new RectF(22, 92, 258, 110), 4, 4, grad(0, 92, 0, 110, 0xFF8A5634, 0xFF4E2C1C));
        tree(c, 62, 92, 66, r, 0.7f);
        for (int i = 0; i < 3; i++) {                                  // 선반 위의 초
            float x = 178 + i * 24, t = 70 - (i % 2) * 14;
            c.drawRoundRect(new RectF(x - 6, t, x + 6, 92), 2, 2, grad(x - 6, 0, x + 6, 0, 0xFFFFF4DC, 0xFFD8BC94));
            glow(c, x, t - 8, 22, 0xC0FFD070);
            flame(c, x, t, 15, 0xFFFFF4C8);
        }
        stocking(c, 92, 108, 38, RED);
        stocking(c, 144, 108, 38, 0xFF23654E);
        stocking(c, 196, 108, 38, RED);
    }

    private static void flame(Canvas c, float x, float y, float h, int col) {
        Path p = new Path();
        p.moveTo(x, y - h); p.cubicTo(x + h * 0.10f, y - h * 0.6f, x + h * 0.40f, y - h * 0.45f, x + h * 0.28f, y - h * 0.08f);
        p.quadTo(x, y + h * 0.10f, x - h * 0.28f, y - h * 0.08f); p.cubicTo(x - h * 0.42f, y - h * 0.42f, x - h * 0.06f, y - h * 0.6f, x, y - h); p.close();
        c.drawPath(p, paint(col));
    }

    private static void stocking(Canvas c, float x, float y, float s, int col) {
        Path p = new Path();
        p.moveTo(x - s * 0.28f, y + s * 0.15f); p.lineTo(x + s * 0.28f, y + s * 0.15f); p.lineTo(x + s * 0.28f, y + s * 0.95f);
        p.quadTo(x + s * 0.28f, y + s * 1.38f, x - s * 0.2f, y + s * 1.40f); p.quadTo(x - s * 0.80f, y + s * 1.42f, x - s * 0.76f, y + s * 1.14f);
        p.quadTo(x - s * 0.70f, y + s * 0.94f, x - s * 0.28f, y + s * 0.90f); p.close();
        c.save(); c.translate(3, 4); c.drawPath(p, paint(0x50000000)); c.restore();
        c.drawPath(p, paint(col));
        c.save(); c.clipPath(p); c.drawCircle(x - s * 0.80f, y + s * 1.22f, s * 0.34f, paint(0xFFF2E6D2)); c.drawCircle(x + s * 0.32f, y + s * 1.30f, s * 0.30f, paint(0xFFF2E6D2)); c.restore();
        c.drawRoundRect(new RectF(x - s * 0.36f, y, x + s * 0.36f, y + s * 0.30f), s * 0.1f, s * 0.1f, paint(0xFFF8F0E2));
    }

    /** 생강 쿠키. */
    private static void gingerbread(Canvas c) {
        glow(c, 140, 180, 190, 0x58FFB868);
        c.drawOval(new RectF(54, 288, 226, 314), paint(0x70000000));
        for (int k = 0; k < 2; k++) {                                  // 어두운 테두리를 먼저, 그 위에 반죽
            float g = k == 0 ? 5 : 0;
            Paint l = line(0xFF000000, 38 + g * 2), f = paint(0);
            LinearGradient s = k == 0 ? new LinearGradient(0, 60, 0, 300, 0xFF7A431C, 0xFF56290F, Shader.TileMode.CLAMP)
                    : new LinearGradient(90, 60, 190, 300, 0xFFDC9850, 0xFFA8632C, Shader.TileMode.CLAMP);
            l.setShader(s); f.setShader(s);
            c.drawCircle(140, 108, 45 + g, f);
            c.drawLine(82, 172, 198, 172, l);
            c.drawRoundRect(new RectF(104 - g, 144 - g, 176 + g, 244 + g), 30, 30, f);
            l.setStrokeWidth(40 + g * 2);
            c.drawLine(124, 226, 110, 272, l); c.drawLine(156, 226, 170, 272, l);
        }
        Paint w = line(0xFFFFF8EC, 4);
        Path z = new Path();
        for (int d = -1; d <= 1; d += 2) {
            z.moveTo(140 + d * 46, 156); z.quadTo(140 + d * 52, 162, 140 + d * 46, 167); z.quadTo(140 + d * 40, 172, 140 + d * 46, 177); z.quadTo(140 + d * 52, 183, 140 + d * 46, 188);
            float x = 140 + d * 24;
            z.moveTo(x - 18, 260); z.quadTo(x - 13, 254, x - 9, 260); z.quadTo(x - 4, 266, x, 260); z.quadTo(x + 4, 254, x + 9, 260); z.quadTo(x + 13, 266, x + 18, 260);
        }
        c.drawPath(z, w);
        c.drawArc(new RectF(117, 92, 163, 134), 25, 130, false, w);
        c.drawCircle(124, 100, 6, paint(0xFF35180C)); c.drawCircle(156, 100, 6, paint(0xFF35180C));
        c.drawCircle(122, 98, 2, paint(0xFFFFFFFF)); c.drawCircle(154, 98, 2, paint(0xFFFFFFFF));
        c.drawCircle(112, 116, 7, paint(0x60E8685A)); c.drawCircle(168, 116, 7, paint(0x60E8685A));
        int[] b = {RED, 0xFF2C8060, RED};
        for (int i = 0; i < 3; i++) { c.drawCircle(140, 180 + i * 23, 7, paint(b[i])); c.drawCircle(138, 178 + i * 23, 2.2f, paint(0xB0FFFFFF)); }
        bow(c, 140, 158, 17, RED);
    }

    /** 지팡이 사탕. x, y는 아래 끝, dir은 고리가 굽는 쪽. 줄무늬는 사탕 위에만 칠한다. */
    private static void cane(Canvas c, float x, float y, float h, float w, float deg, int dir) {
        c.save();
        c.rotate(deg, x, y);
        float q = h * 0.20f;
        Path p = new Path();
        p.moveTo(x, y); p.lineTo(x, y - h + q);
        p.arcTo(new RectF(dir > 0 ? x : x - q * 2, y - h, dir > 0 ? x + q * 2 : x, y - h + q * 2), dir > 0 ? 180 : 0, dir > 0 ? 185 : -185);
        c.save(); c.translate(4, 5); c.drawPath(p, line(0x48000000, w)); c.restore();
        c.saveLayer(x - h, y - h - w, x + h, y + w, null, Canvas.ALL_SAVE_FLAG);
        c.drawPath(p, line(0xFFFFF8F0, w));
        Paint s = paint(RED);
        s.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP));
        s.setStrokeWidth(w * 0.42f);
        for (float t = -w; t < h + w * 2; t += w * 0.95f) c.drawLine(x - h, y - t + h * 0.6f, x + h, y - t - h * 0.6f, s);
        Paint e = line(0x38000000, w * 0.3f);
        e.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP));
        c.save(); c.translate(w * 0.42f, 0); c.drawPath(p, e); c.restore();
        e.setColor(0x80FFFFFF); e.setStrokeWidth(w * 0.14f);
        c.save(); c.translate(-w * 0.22f, 0); c.drawPath(p, e); c.restore();
        c.restore();
        c.restore();
    }

    private static void canes(Canvas c) {
        glow(c, 140, 180, 190, 0x58FFA070);
        cane(c, 196, 286, 232, 25, -27, -1);
        cane(c, 84, 286, 232, 25, 27, 1);
        holly(c, 108, 224, 46, 200); holly(c, 172, 224, 46, -20);
        Path t = new Path();
        t.moveTo(138, 214); t.lineTo(112, 274); t.lineTo(126, 268); t.lineTo(134, 280); t.lineTo(146, 216); t.close();
        t.moveTo(142, 214); t.lineTo(168, 274); t.lineTo(154, 268); t.lineTo(146, 280); t.lineTo(134, 216); t.close();
        c.drawPath(t, paint(0xFFD8A23C));
        bow(c, 140, 216, 34, GOLD);
    }

    /** 호랑가시 잎. x, y는 잎자루 쪽 끝에서 잎의 가운데로 잡는다. */
    private static void holly(Canvas c, float x, float y, float s, float deg) {
        c.save(); c.translate(x, y); c.rotate(deg);
        Path p = new Path();
        p.moveTo(-s * 0.5f, 0);
        for (int d = -1; d <= 1; d += 2) {
            float q = d < 0 ? -0.5f : 0.5f, e = -q;
            for (int i = 1; i <= 4; i++) {
                float a = q + (e - q) * i / 4f, m = q + (e - q) * (i - 0.5f) / 4f, w = i == 4 ? 0 : 0.27f;
                p.quadTo(m * s, d * s * 0.13f, a * s, d * s * w);
            }
        }
        p.close();
        c.drawPath(p, grad(0, -s * 0.25f, 0, s * 0.25f, 0xFF3C8A64, 0xFF154034));
        c.drawLine(-s * 0.45f, 0, s * 0.42f, 0, line(0x60D8F0D0, 1.4f));
        c.restore();
    }

    private static void berry(Canvas c, float x, float y, float s) {
        Paint p = paint(0);
        p.setShader(new RadialGradient(x - s * 0.3f, y - s * 0.4f, s * 1.5f, 0xFFF4606A, 0xFF8A1420, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, s, p);
        c.drawCircle(x - s * 0.3f, y - s * 0.35f, s * 0.22f, paint(0xC0FFFFFF));
    }

    /** 금색 종 두 개. */
    private static void bells(Canvas c) {
        glow(c, 140, 190, 190, 0x60FFC060);
        bell(c, 150, 100, 150, -24);
        bell(c, 130, 100, 150, 22);
        holly(c, 92, 96, 66, 200); holly(c, 188, 96, 66, -20); holly(c, 140, 66, 56, -90);
        Path t = new Path();
        t.moveTo(134, 100); t.lineTo(116, 152); t.lineTo(130, 146); t.lineTo(138, 156); t.lineTo(146, 100); t.close();
        c.drawPath(t, paint(0xFF9A1E2A));
        bow(c, 140, 106, 34, RED);
        berry(c, 128, 84, 9); berry(c, 150, 82, 9); berry(c, 139, 72, 9);
    }

    private static void bell(Canvas c, float x, float y, float h, float deg) {
        c.save(); c.translate(x, y); c.rotate(deg);
        Path b = new Path();
        b.moveTo(0, 0); b.cubicTo(h * 0.26f, 0, h * 0.28f, h * 0.22f, h * 0.30f, h * 0.48f); b.quadTo(h * 0.32f, h * 0.78f, h * 0.47f, h * 0.92f);
        b.lineTo(-h * 0.47f, h * 0.92f); b.quadTo(-h * 0.32f, h * 0.78f, -h * 0.30f, h * 0.48f); b.cubicTo(-h * 0.28f, h * 0.22f, -h * 0.26f, 0, 0, 0); b.close();
        Paint clap = paint(0);
        clap.setShader(new RadialGradient(-h * 0.03f, h * 0.97f, h * 0.14f, 0xFFE8B858, 0xFF6A3E10, Shader.TileMode.CLAMP));
        c.drawCircle(0, h, h * 0.085f, clap);
        Paint p = paint(0);
        p.setShader(new LinearGradient(-h * 0.42f, 0, h * 0.42f, 0, new int[]{0xFF9A6420, 0xFFFFE9A8, 0xFFE0A840, 0xFF8A5418}, new float[]{0, 0.32f, 0.6f, 1}, Shader.TileMode.CLAMP));
        c.drawPath(b, p);
        c.drawRoundRect(new RectF(-h * 0.49f, h * 0.87f, h * 0.49f, h * 0.96f), h * 0.045f, h * 0.045f, p);
        Paint e = line(0x60704410, 2);
        c.drawArc(new RectF(-h * 0.30f, h * 0.50f, h * 0.30f, h * 0.64f), 10, 160, false, e);
        c.restore();
    }

    /** 빨간 코 순록. */
    private static void reindeer(Canvas c) {
        glow(c, 140, 170, 170, 0x40FFC890);
        Paint a = line(0xFFC8A070, 9);
        for (int d = -1; d <= 1; d += 2) {
            Path h = new Path();
            h.moveTo(140 + d * 20, 138); h.cubicTo(140 + d * 26, 108, 140 + d * 66, 104, 140 + d * 70, 50);
            h.moveTo(140 + d * 34, 112); h.quadTo(140 + d * 26, 92, 140 + d * 32, 66);
            h.moveTo(140 + d * 59, 92); h.quadTo(140 + d * 80, 88, 140 + d * 92, 68);
            c.drawPath(h, a);
            oval(c, 140 + d * 62, 154, 27, 13, d * -18, paint(0xFF7C4C2C));
            oval(c, 140 + d * 62, 155, 18, 7, d * -18, paint(0xFFD8A484));
        }
        Path body = new Path();
        body.moveTo(104, 214); body.quadTo(70, 260, 66, 320); body.lineTo(214, 320); body.quadTo(210, 260, 176, 214); body.close();
        c.drawPath(body, grad(0, 214, 0, 310, 0xFF80502E, 0xFF5E3820));
        oval(c, 140, 292, 34, 48, 0, paint(0xFFC89A70));
        Path head = new Path();
        head.moveTo(140, 122); head.cubicTo(188, 122, 194, 168, 182, 204); head.cubicTo(174, 240, 106, 240, 98, 204); head.cubicTo(86, 168, 92, 122, 140, 122); head.close();
        c.drawPath(head, grad(100, 122, 180, 240, 0xFFA87044, 0xFF7A4A2A));
        oval(c, 140, 208, 36, 27, 0, paint(0xFFE4C09A));
        for (int d = -1; d <= 1; d += 2) {
            oval(c, 140 + d * 24, 166, 9, 11, 0, paint(0xFF1C1210));
            c.drawCircle(140 + d * 24 - 3, 162, 3.2f, paint(0xFFFFFFFF));
            c.drawCircle(140 + d * 34, 188, 8, paint(0x50F07A6A));
        }
        c.drawArc(new RectF(126, 204, 154, 224), 20, 140, false, line(0xFF6A3E28, 2.6f));
        glow(c, 140, 196, 44, 0xC0FF4A40);
        berry(c, 140, 196, 14);
        c.drawRoundRect(new RectF(92, 232, 188, 256), 12, 12, paint(RED));
        Path t = new Path(); t.moveTo(158, 246); t.lineTo(182, 244); t.lineTo(188, 294); t.lineTo(164, 296); t.close();
        c.drawPath(t, paint(0xFFA8242E));
        c.drawLine(166, 282, 187, 280, line(0xFFF4E4CC, 5));
        frontSnow(c, 290);
    }

    /** 손을 흔드는 산타. */
    private static void santa(Canvas c) {
        glow(c, 140, 170, 180, 0x48FFD0A0);
        c.drawLine(196, 250, 232, 190, line(0xFFB8283A, 34));            // 흔드는 팔
        c.drawLine(225, 202, 231, 192, line(0xFFF8FAFF, 38));
        c.drawCircle(238, 176, 16, paint(0xFF2C6A52));
        c.drawLine(228, 178, 222, 168, line(0xFF2C6A52, 10));
        Path body = new Path();
        body.moveTo(140, 196); body.cubicTo(206, 196, 222, 250, 226, 330); body.lineTo(54, 330); body.cubicTo(58, 250, 74, 196, 140, 196); body.close();
        c.drawPath(body, grad(60, 200, 220, 320, 0xFFD23A48, 0xFF8E1C2A));
        c.drawRect(60, 278, 220, 296, paint(0xFF1C1618));
        c.drawRoundRect(new RectF(122, 273, 158, 301), 5, 5, paint(GOLD)); c.drawRoundRect(new RectF(130, 280, 150, 294), 3, 3, paint(0xFF1C1618));
        Path hat = new Path();
        hat.moveTo(90, 122); hat.cubicTo(92, 70, 130, 44, 168, 52); hat.cubicTo(206, 58, 218, 92, 214, 122); hat.cubicTo(204, 106, 194, 100, 184, 100); hat.lineTo(190, 124); hat.close();
        c.drawPath(hat, grad(90, 50, 200, 124, 0xFFE0404E, 0xFF9A1E2C));
        snowball(c, 214, 130, 15);
        c.drawCircle(140, 148, 48, grad(100, 100, 180, 196, 0xFFFFDCC0, 0xFFE8AC8C));
        Paint w = paint(0);
        w.setShader(new LinearGradient(0, 150, 0, 256, 0xFFFFFFFF, 0xFFC4D2EA, Shader.TileMode.CLAMP));
        Path beard = new Path();
        beard.moveTo(90, 142); beard.cubicTo(84, 200, 104, 250, 140, 256); beard.cubicTo(176, 250, 196, 200, 190, 142);
        beard.quadTo(180, 174, 140, 168); beard.quadTo(100, 174, 90, 142); beard.close();
        c.drawPath(beard, w);
        for (int d = -1; d <= 1; d += 2) {
            c.drawCircle(140 + d * 20, 144, 5, paint(0xFF241A1C)); c.drawCircle(140 + d * 20 - 1.6f, 142, 1.7f, paint(0xFFFFFFFF));
            c.drawCircle(140 + d * 32, 158, 9, paint(0x60F0707A));
            oval(c, 140 + d * 20, 131, 10, 4, d * 8, paint(0xFFFFFFFF));
            Path m = new Path();
            m.moveTo(140, 166); m.cubicTo(140 + d * 16, 156, 140 + d * 34, 164, 140 + d * 44, 178); m.cubicTo(140 + d * 28, 186, 140 + d * 8, 186, 140, 174); m.close();
            c.drawPath(m, paint(0xFFFFFFFF));
            c.drawPath(m, line(0x285070A0, 1.4f));
        }
        oval(c, 140, 188, 8, 6, 0, paint(0xFFA83A40));
        c.drawCircle(140, 160, 9, paint(0xFFEE9480));
        c.drawRoundRect(new RectF(82, 104, 198, 130), 13, 13, w = paint(0xFFF6F9FF));
        c.drawRoundRect(new RectF(82, 119, 198, 130), 6, 6, paint(0x24506C9C));
        frontSnow(c, 300);
    }

    /** 오로라 아래의 텐트. */
    private static void aurora(Canvas c) {
        int[][] col = {{0x50F0A8, 0x7A6CF0}, {0x46E0D0, 0xB060E0}};
        for (int k = 0; k < 2; k++) for (int x = 0; x < CW; x += 2) {
            float u = x / (float) CW;
            float b = 176 - k * 46 + (float) Math.sin(u * 5.2 + k * 2.1) * 26 + (float) Math.sin(u * 13 + k) * 7;
            float h = 108 + (float) Math.sin(u * 9 + k * 3) * 26 + noise(u * 26 + k * 9, 3) * 34;
            int a = (int) ((k == 0 ? 170 : 110) * (0.55f + 0.45f * noise(u * 34 + k * 5, 8)));
            Paint p = paint(0);
            p.setShader(new LinearGradient(0, b - h, 0, b + 10, new int[]{col[k][1], Palette.alpha(col[k][1], a / 3), Palette.alpha(col[k][0], a), col[k][0]},
                    new float[]{0, 0.4f, 0.88f, 1}, Shader.TileMode.CLAMP));
            c.drawRect(x, b - h, x + 2, b + 10, p);
        }
        glow(c, 140, 250, 170, 0x4050E0B0);
        Path m = new Path();
        m.moveTo(0, 252); m.lineTo(44, 208); m.lineTo(78, 236); m.lineTo(126, 190); m.lineTo(176, 238); m.lineTo(226, 202); m.lineTo(CW, 244); m.lineTo(CW, 320); m.lineTo(0, 320); m.close();
        c.drawPath(m, grad(0, 190, 0, 300, 0xFF1C3A5C, 0xFF12244A));
        for (int i = 0; i < 12; i++) pine(c, i * 26 - 4, 276, 44 + (i * 29) % 40, 0xFF0A1830, 0xFF2C5468);
        frontSnow(c, 270);
        glow(c, 140, 286, 110, 0x90FFB050);
        Path t = new Path(); t.moveTo(140, 216); t.lineTo(206, 300); t.lineTo(74, 300); t.close();
        c.drawPath(t, grad(74, 0, 206, 0, 0xFFF2A03C, 0xFFB85A22));
        Path d = new Path(); d.moveTo(140, 222); d.lineTo(160, 300); d.lineTo(120, 300); d.close();
        c.drawPath(d, paint(0xFFFFF0B8));
        Path flap = new Path(); flap.moveTo(140, 222); flap.lineTo(120, 300); flap.lineTo(108, 300); flap.close();
        c.drawPath(flap, paint(0xFF8A4018));
        c.drawLine(140, 216, 146, 208, line(0xFF5A3018, 3)); c.drawLine(140, 216, 134, 208, line(0xFF5A3018, 3));
    }

    /** 마시멜로를 띄운 코코아. */
    private static void cocoa(Canvas c) {
        glow(c, 140, 200, 190, 0x5CFFB060);
        c.drawOval(new RectF(40, 278, 250, 312), paint(0x70000000));
        for (int i = 0; i < 3; i++) {                                  // 김
            float x = 104 + i * 30, y = 128 - (i % 2) * 14;
            Path s = new Path(); s.moveTo(x, y); s.cubicTo(x - 18, y - 24, x + 18, y - 40, x, y - 70);
            c.drawPath(s, line(0x2CFFF4E0, 11)); c.drawPath(s, line(0x34FFF4E0, 5));
        }
        c.drawArc(new RectF(170, 184, 238, 258), -95, 190, false, line(0xFF7E1824, 19));
        c.drawArc(new RectF(170, 184, 238, 258), -95, 190, false, line(0xFFC23040, 13));
        cane(c, 166, 190, 132, 13, 14, 1);
        Path cup = new Path();
        cup.moveTo(66, 160); cup.lineTo(74, 270); cup.quadTo(78, 294, 100, 296); cup.lineTo(168, 296); cup.quadTo(190, 294, 194, 270); cup.lineTo(202, 160); cup.close();
        Paint p = paint(0);
        p.setShader(new LinearGradient(66, 0, 202, 0, new int[]{0xFF9A1E2C, 0xFFE04A58, 0xFFC8303E, 0xFF84182A}, new float[]{0, 0.28f, 0.62f, 1}, Shader.TileMode.CLAMP));
        Path back = new Path(); back.addOval(new RectF(66, 144, 202, 178), Path.Direction.CW);
        c.drawPath(cup, p);
        c.drawPath(back, paint(0xFFF2D8C8));
        Path in = new Path(); in.addOval(new RectF(72, 148, 196, 175), Path.Direction.CW);
        c.drawPath(in, grad(72, 0, 196, 0, 0xFF5C3018, 0xFF8A5230));
        cane(c, 160, 168, 112, 13, 14, 1);
        float[][] mm = {{92, 152, -12}, {116, 158, 14}, {138, 150, -6}, {110, 144, 24}};
        for (float[] q : mm) {
            c.save(); c.rotate(q[2], q[0] + 11, q[1]);
            c.drawRoundRect(new RectF(q[0], q[1] - 11, q[0] + 23, q[1] + 8), 6, 6, grad(0, q[1] - 11, 0, q[1] + 8, 0xFFFFFFFF, 0xFFE8D2C4));
            c.restore();
        }
        flake(c, 134, 234, 32, 4, 0xFFFFF4EC);
    }

    /** 문에 건 리스. */
    private static void wreath(Canvas c, Random r) {
        for (int i = 0; i < 6; i++) {
            c.drawRect(i * 47, 0, i * 47 + 47, CH, grad(i * 47, 0, i * 47 + 47, 0, 0xFF6A3A26, 0xFF4C2618));
            c.drawRect(i * 47 + 45, 0, i * 47 + 47, CH, paint(0xFF24100C));
            for (int j = 0; j < 4; j++) { float x = i * 47 + 6 + r.nextFloat() * 32, y = r.nextFloat() * 420; c.drawLine(x, y, x + 1, y + 50 + r.nextFloat() * 60, line(0x30200C08, 1.6f)); }
        }
        glow(c, 140, 170, 200, 0x60FFB868);
        float cx = 140, cy = 168;
        Paint sh = line(0x58000000, 46);
        c.drawCircle(cx + 6, cy + 9, 80, sh);
        c.drawCircle(cx, cy, 80, line(0xFF12302A, 38));
        int[] g = {0xFF12352C, 0xFF1F4F3E, 0xFF2F6E54, 0xFF3F8664};
        for (int i = 0; i < 1100; i++) {
            double a = r.nextFloat() * Math.PI * 2, d = a + 0.5 + (r.nextFloat() - 0.5) * 2.0;
            float rad = 62 + r.nextFloat() * 36, x = cx + (float) Math.cos(a) * rad, y = cy + (float) Math.sin(a) * rad, s = 10 + r.nextFloat() * 12;
            c.drawLine(x, y, x + (float) Math.cos(d) * s, y + (float) Math.sin(d) * s, line(g[Math.min(3, r.nextInt(3) + i / 800)], 1.8f + r.nextFloat()));
        }
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9 + 0.35;
            float x = cx + (float) Math.cos(a) * 80, y = cy + (float) Math.sin(a) * 80;
            if (i % 3 == 0) bauble0(c, x, y, 13, 0xFFFFDC8C, 0xFF9A6420); else { berry(c, x - 6, y, 7); berry(c, x + 6, y + 3, 7); berry(c, x, y - 8, 7); }
        }
        for (int i = 0; i < 18; i++) {
            double a = i * Math.PI * 2 / 18;
            glow(c, cx + (float) Math.cos(a) * (i % 2 == 0 ? 92 : 68), cy + (float) Math.sin(a) * (i % 2 == 0 ? 92 : 68), 10, 0xE0FFE0A0);
        }
        Path t = new Path();
        t.moveTo(134, 248); t.lineTo(104, 300); t.lineTo(120, 296); t.lineTo(130, 308); t.lineTo(148, 250); t.close();
        t.moveTo(146, 248); t.lineTo(176, 300); t.lineTo(160, 296); t.lineTo(150, 308); t.lineTo(132, 250); t.close();
        c.drawPath(t, paint(0xFFA8242E));
        bow(c, 140, 250, 38, RED);
    }

    private static void bauble0(Canvas c, float x, float y, float r, int hi, int lo) {
        Paint p = paint(0);
        p.setShader(new RadialGradient(x - r * 0.35f, y - r * 0.4f, r * 1.45f, hi, lo, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        glow(c, x - r * 0.35f, y - r * 0.4f, r * 0.5f, 0xD0FFFFFF);
    }

    /** 눈 결정. */
    private static void flake(Canvas c, float x, float y, float s, float w, int col) {
        Paint l = line(col, w);
        Path p = new Path();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i - Math.PI / 2;
            float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
            p.moveTo(x, y); p.lineTo(x + dx * s, y + dy * s);
            float[] at = {0.36f, 0.60f, 0.82f}, len = {0.20f, 0.28f, 0.17f};
            for (int j = 0; j < 3; j++) for (int d = -1; d <= 1; d += 2) {
                double b = a + d * Math.PI / 3.4;
                float qx = x + dx * s * at[j], qy = y + dy * s * at[j];
                p.moveTo(qx, qy); p.lineTo(qx + (float) Math.cos(b) * s * len[j], qy + (float) Math.sin(b) * s * len[j]);
            }
        }
        c.drawPath(p, l);
    }

    private static void snowflakes(Canvas c, Random r) {
        glow(c, 140, 168, 200, 0x7080B4FF);
        float[][] f = {{42, 64, 24}, {236, 84, 30}, {50, 268, 30}, {232, 262, 22}, {150, 30, 15}, {262, 178, 14}, {16, 166, 15}};
        for (float[] q : f) flake(c, q[0], q[1], q[2], q[2] * 0.09f, 0x80B4D2FF);
        flake(c, 143, 173, 106, 9, 0x50081838);
        flake(c, 140, 168, 106, 8, 0xFFA8CCFA);
        flake(c, 140, 168, 104, 3.6f, 0xFFF8FCFF);
        Path h = new Path();
        for (int i = 0; i < 6; i++) { double a = Math.PI / 3 * i; float x = 140 + (float) Math.cos(a) * 21, y = 168 + (float) Math.sin(a) * 21; if (i == 0) h.moveTo(x, y); else h.lineTo(x, y); }
        h.close();
        c.drawPath(h, paint(0x909CC4F8)); c.drawPath(h, line(0xFFF8FCFF, 3));
        twinkle(c, 140, 62, 15, 240); twinkle(c, 232, 222, 11, 210); twinkle(c, 48, 222, 11, 210);
        frontSnow(c, 318);
    }

    /** 털모자를 쓴 펭귄. */
    private static void penguin(Canvas c) {
        c.drawOval(new RectF(66, 286, 226, 310), paint(0x50081430));
        for (int d = -1; d <= 1; d += 2) oval(c, 140 + d * 28, 294, 24, 10, 0, paint(0xFFF09A38));
        int dark = 0xFF17243E;
        oval(c, 76, 216, 15, 46, 24, paint(dark)); oval(c, 204, 216, 15, 46, -24, paint(dark));
        c.drawOval(new RectF(74, 150, 206, 298), grad(80, 150, 200, 298, 0xFF2C4064, 0xFF121C32));
        c.drawCircle(140, 138, 54, grad(92, 90, 190, 190, 0xFF2C4064, 0xFF16223A));
        oval(c, 140, 232, 46, 60, 0, grad(0, 170, 0, 292, 0xFFFFFFFF, 0xFFC6D6EE));
        oval(c, 121, 142, 24, 28, 8, paint(0xFFFFFFFF)); oval(c, 159, 142, 24, 28, -8, paint(0xFFFFFFFF)); oval(c, 140, 160, 30, 20, 0, paint(0xFFFFFFFF));
        for (int d = -1; d <= 1; d += 2) {
            oval(c, 140 + d * 18, 138, 6.5f, 8, 0, paint(0xFF101828)); c.drawCircle(140 + d * 18 - 2, 135, 2.4f, paint(0xFFFFFFFF));
            c.drawCircle(140 + d * 29, 156, 7, paint(0x60F08A8A));
        }
        Path k = new Path(); k.moveTo(126, 150); k.quadTo(140, 142, 154, 150); k.quadTo(146, 168, 140, 168); k.quadTo(134, 168, 126, 150); k.close();
        c.drawPath(k, grad(0, 144, 0, 168, 0xFFFFB84A, 0xFFE07C20));
        Path hat = new Path(); hat.moveTo(86, 112); hat.cubicTo(88, 52, 192, 52, 194, 112); hat.close();
        c.drawPath(hat, grad(86, 60, 194, 112, 0xFF2E8064, 0xFF164838));
        c.save(); c.clipPath(hat);
        for (int i = -1; i < 7; i++) { Path z = new Path(); z.moveTo(80 + i * 20, 92); z.lineTo(90 + i * 20, 80); z.lineTo(100 + i * 20, 92); c.drawPath(z, line(0xFFF4E8D0, 4)); }
        c.restore();
        c.drawRoundRect(new RectF(80, 102, 200, 122), 10, 10, paint(0xFFF2F6FF)); c.drawRoundRect(new RectF(80, 114, 200, 122), 4, 4, paint(0x20506C9C));
        snowball(c, 140, 62, 14);
        c.drawRoundRect(new RectF(88, 180, 192, 204), 12, 12, paint(RED));
        Path t = new Path(); t.moveTo(94, 194); t.lineTo(118, 196); t.lineTo(114, 250); t.lineTo(90, 246); t.close();
        c.drawPath(t, paint(0xFFA8242E)); c.drawLine(93, 234, 113, 237, line(0xFFF4E4CC, 5));
    }

    /** 선물을 싣고 가는 장난감 기차. */
    private static void train(Canvas c) {
        glow(c, 150, 200, 200, 0x5CFFB060);
        for (int i = 0; i < 5; i++) c.drawCircle(222 - i * 25, 112 - i * 17 + (i % 2) * 6, 12 + i * 5, paint(Palette.alpha(0xFFF0E0, 120 - i * 20)));
        c.drawOval(new RectF(4, 286, 276, 314), paint(0x60000000));
        for (int i = 0; i < 10; i++) c.drawRoundRect(new RectF(6 + i * 28, 292, 20 + i * 28, 302), 2, 2, paint(0xFF5C3620));
        c.drawRect(0, 288, CW, 293, grad(0, 288, 0, 293, 0xFFE8C078, 0xFF8A5C24));
        box(c, 22, 182, 40, 44, GOLD, 0xFFB47C2C, RED);                // 짐칸의 선물
        box(c, 60, 194, 34, 32, 0xFF3C74B4, 0xFF1C3E70, 0xFFF4ECDC);
        c.drawRoundRect(new RectF(10, 222, 106, 264), 5, 5, grad(0, 222, 0, 264, 0xFF2E8064, 0xFF164838));
        c.drawRect(10, 230, 106, 235, paint(GOLD));
        c.drawRect(104, 254, 128, 260, paint(0xFF3A2A20));
        c.drawRoundRect(new RectF(124, 164, 178, 264), 4, 4, grad(124, 0, 178, 0, 0xFF3A8C6C, 0xFF1A5040));   // 운전실
        c.drawRoundRect(new RectF(116, 152, 186, 168), 6, 6, grad(0, 152, 0, 168, 0xFFE04A58, 0xFF8E1C2A));
        glow(c, 151, 194, 34, 0x90FFD070);
        c.drawRoundRect(new RectF(134, 178, 168, 210), 5, 5, paint(0xFFFFE6A0)); c.drawRoundRect(new RectF(134, 178, 168, 210), 5, 5, line(GOLD, 3));
        c.drawRoundRect(new RectF(172, 194, 254, 252), 18, 18, grad(0, 194, 0, 252, 0xFFE8505E, 0xFF861A28));   // 보일러
        for (float x : new float[]{190, 214, 238}) c.drawRect(x, 194, x + 5, 252, paint(GOLD));
        c.drawRect(124, 250, 258, 266, grad(0, 250, 0, 266, 0xFF4A3428, 0xFF241814));
        Path ch = new Path(); ch.moveTo(216, 196); ch.lineTo(212, 148); ch.lineTo(240, 148); ch.lineTo(236, 196); ch.close();
        c.drawPath(ch, grad(212, 0, 240, 0, 0xFF2E221E, 0xFF5E483C)); c.drawRoundRect(new RectF(206, 138, 246, 152), 4, 4, paint(GOLD));
        c.drawCircle(196, 190, 9, paint(GOLD));
        glow(c, 258, 214, 30, 0xC0FFE08A); c.drawCircle(256, 214, 8, paint(0xFFFFF4C8));
        Path cow = new Path(); cow.moveTo(254, 262); cow.lineTo(276, 288); cow.lineTo(246, 288); cow.close();
        c.drawPath(cow, paint(0xFFB88638));
        float[][] w = {{34, 272, 16}, {84, 272, 16}, {150, 266, 22}, {198, 272, 16}, {236, 272, 16}};
        for (float[] q : w) wheel(c, q[0], q[1], q[2]);
        c.drawLine(150, 270, 236, 274, line(0xFFD8B46A, 5));
    }

    private static void wheel(Canvas c, float x, float y, float r) {
        c.drawCircle(x, y, r, paint(0xFF2A1814));
        c.drawCircle(x, y, r * 0.80f, line(GOLD, r * 0.16f));
        for (int i = 0; i < 3; i++) {
            double a = Math.PI / 3 * i + 0.3;
            float dx = (float) Math.cos(a) * r * 0.74f, dy = (float) Math.sin(a) * r * 0.74f;
            c.drawLine(x - dx, y - dy, x + dx, y + dy, line(0xFFD09A44, r * 0.13f));
        }
        c.drawCircle(x, y, r * 0.24f, paint(0xFFFFE4A4));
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
