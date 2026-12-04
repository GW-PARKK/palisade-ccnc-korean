package dev.ccnc.common;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.Choreographer;
import android.view.View;

import java.util.Random;

/**
 * 한글판: 크리스마스 테마의 움직이는 배경(내리는 눈, 깜빡이는 별과 마을 불빛). 홈은 SnowView, 다른 ccNC 화면은 {@link Bg}가
 * 자기 그림 위에 그린다. run(true)인 동안에만 화면을 다시 그리게 하고, 그 밖에는 아무 일도 하지 않는다.
 */
public final class Snow implements Choreographer.FrameCallback {
    /** 설정 이름(HomePrefs, ThemeProvider의 열). 1 켬, 0 끔. */
    public static final String PREF = "motion";
    /** 홈이 아닌 앱에서: 설정에서 켜져 있는지(Themes.apply가 홈에서 읽는다). */
    static volatile boolean on = true;

    private static Bitmap dot, glow, warm;

    private final View host;
    private final boolean home;
    private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF r = new RectF();
    /** 눈송이: x, y(0~1920, 0~720), 깊이 0~1(1이 가장 가까움), 흔들림 위상. */
    private final float[] fx, fy, fz, fp;
    /** 깜빡이는 빛: x, y, 반지름, 위상, 빠르기. */
    private final float[][] stars, lights;
    private boolean running;
    private float alpha, time;
    private long last;

    /** home: 홈의 배경(마을이 있다). 다른 화면은 글자가 잘 읽히게 눈이 적고 흐리며 마을 불빛이 없다. */
    public Snow(View host, boolean home) {
        this.host = host; this.home = home;
        int n = home ? 170 : 95;
        fx = new float[n]; fy = new float[n]; fz = new float[n]; fp = new float[n];
        Random q = new Random(24);
        for (int i = 0; i < n; i++) {
            fx[i] = q.nextFloat() * 1920; fy[i] = q.nextFloat() * 720; fp[i] = q.nextFloat() * 6.28f;
            float z = q.nextFloat(); fz[i] = z * (float) Math.sqrt(z);
        }
        stars = new float[home ? 16 : 10][];
        for (int i = 0; i < stars.length; i++) stars[i] = new float[]{q.nextFloat() * 1920, 14 + q.nextFloat() * 300, 7 + q.nextFloat() * 8, q.nextFloat() * 6.28f, 0.8f + q.nextFloat() * 1.4f};
        lights = home ? ChristmasArt.lights() : new float[0][];
        if (dot == null) { dot = soft(32, 0xFFFFFF, 0.35f); glow = soft(64, 0xFFFFFF, 0f); warm = soft(64, 0xFFC870, 0f); }
    }

    /** go: 움직인다. 아니면 멈추는데, keep이면 그려 둔 눈을 남긴다(화면이 바뀌는 동안이나 다시 돌아왔을 때 갑자기 사라지지 않게). */
    public void run(boolean go, boolean keep) {
        if (!go && !keep && alpha > 0) { alpha = 0; host.invalidate(); }
        if (go == running) return;
        running = go;
        Choreographer.getInstance().removeFrameCallback(this);
        last = 0;
        if (go) Choreographer.getInstance().postFrameCallback(this);
    }

    @Override public void doFrame(long ns) {
        if (!running) return;
        long now = ns / 1000000;
        float dt = last == 0 ? 0 : Math.min(100, now - last) / 1000f;
        if (last == 0 || now - last >= 30) {                           // 1초에 30번이면 눈은 충분히 부드럽다
            last = now;
            alpha = Math.min(1, alpha + dt / 1.2f);                    // 서서히 나타난다
            step(dt);
            host.invalidate();
        }
        Choreographer.getInstance().postFrameCallback(this);
    }

    private void step(float dt) {
        time += dt;
        float wind = (float) Math.sin(time * 0.11) * 14 + 6;
        for (int i = 0; i < fx.length; i++) {
            float z = fz[i];
            fy[i] += (20 + 62 * z) * dt;
            fx[i] += (wind * (0.4f + z) + (float) Math.sin(time * (0.5 + 0.5 * z) + fp[i]) * 13) * dt;
            if (fy[i] > 732) { fy[i] = -12; fx[i] = (fx[i] + 611) % 1920; }
            if (fx[i] > 1932) fx[i] -= 1944; else if (fx[i] < -12) fx[i] += 1944;
        }
    }

    public void draw(Canvas c, int w, int h) {
        if (alpha <= 0) return;
        float k = Math.max(w / 1920f, h / 720f), dim = home ? 1f : 0.6f;   // 배경 그림과 같은 맞춤
        c.save();
        c.translate((w - 1920 * k) / 2, (h - 720 * k) / 2);
        c.scale(k, k);
        for (float[] s : stars) {
            float v = (float) Math.sin(time * s[4] + s[3]);
            if (v > 0) spot(c, glow, s[0], s[1], s[2] * (0.7f + 0.5f * v), 0.85f * v * v * dim);
        }
        for (float[] s : lights) {
            float v = (float) (Math.sin(time * s[4] + s[3]) * 0.5 + 0.5);
            spot(c, warm, s[0], s[1], s[2], s[2] < 10 ? 0.95f * v * v : 0.10f + 0.28f * v);
        }
        for (int i = 0; i < fx.length; i++) {
            float z = fz[i];
            spot(c, dot, fx[i], fy[i], 1.9f + (home ? 5.2f : 4f) * z, (0.9f - 0.35f * z) * dim);
        }
        c.restore();
    }

    private void spot(Canvas c, Bitmap b, float x, float y, float rad, float a) {
        p.setAlpha((int) (255 * a * alpha));
        r.set(x - rad, y - rad, x + rad, y + rad);
        c.drawBitmap(b, null, r, p);
    }

    /** 가장자리가 부드러운 원. core까지는 꽉 차 있다. */
    private static Bitmap soft(int n, int rgb, float core) {
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setShader(new RadialGradient(n / 2f, n / 2f, n / 2f, new int[]{0xFF000000 | rgb, 0xFF000000 | rgb, 0x55000000 | rgb, rgb},
                new float[]{0, core, core + (1 - core) * 0.45f, 1}, Shader.TileMode.CLAMP));
        new Canvas(b).drawCircle(n / 2f, n / 2f, n / 2f, q);
        return b;
    }
}
