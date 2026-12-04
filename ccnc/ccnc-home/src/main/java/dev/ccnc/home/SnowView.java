package dev.ccnc.home;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import dev.ccnc.common.ChristmasArt;
import dev.ccnc.common.Snow;

/** 한글판: 홈의 움직이는 배경. 배경 그림과 카드 사이에 있고, 홈이 앞에 있고 테마가 크리스마스이고 설정이 켜져 있을 때만 그린다. */
final class SnowView extends View {
    static final String PREF = Snow.PREF;
    private final Snow snow = new Snow(this, true);
    private boolean front;

    SnowView(Context c) { super(c); }

    /** 홈이 앞에 왔거나(true) 물러났을 때(false). */
    void front(boolean f) {
        removeCallbacks(away);
        if (f) { front = true; check(); } else postDelayed(away, 900);   // 화면이 겹치며 바뀌는 동안은 계속 내린다
    }

    private final Runnable away = new Runnable() { @Override public void run() { front = false; check(); } };

    /** 테마나 설정이 바뀌었을 수 있을 때. */
    void check() {
        boolean on = ChristmasArt.NAME.equals(Theme.current.wallpaper) && HomePrefs.get(getContext()).getInt(PREF, 1) != 0;
        snow.run(front && on, on);
    }

    @Override protected void onDraw(Canvas c) { snow.draw(c, getWidth(), getHeight()); }
}
