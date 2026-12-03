package dev.ccnc.settings.sections;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import dev.ccnc.settings.api.Car;
import dev.ccnc.settings.api.Fn;
import dev.ccnc.settings.api.Page;

/**
 * 클러스터/스위치 조명 밝기(순정 DisplayRheostat, 차량 설정의 클러스터 화면 밝기도 같은 화면을 연다).
 * 근거: 순정 DisplaySettings(LX2PE 260902)의 DisplayRheostat, DisplaySetting.N(), a.s(com.hkmc.micom.VehicleInfoManager).
 * getAvailableRheostatLevel()이 1이면 1~20단계, 2면 1~21단계이고 화면에는 하나 적은 수를 보여 준다.
 * 순정처럼 시동이 켜져 있을 때만, setRhestatLevelWithReason(단계, 2)로 쓰고, 초기화는 (12, 11)이다.
 */
final class DisplayCluster {
    private DisplayCluster() { }

    private static final String PKG = "com.android.displaysettings";

    private static Object micom(Context x) { return Car.manager(x, "com.hkmc.micom.VehicleInfoManager"); }

    /** 최대 단계. 이 기능이 없거나 값이 범위 밖이면 0. */
    private static int max(Context x) {
        Object m = micom(x);
        if (m == null) return 0;
        int kind = Car.getInt(m, "getAvailableRheostatLevel", -1), now = Car.getInt(m, "getRheostatLevel", -1);
        int max = kind == 1 ? 20 : kind == 2 ? 21 : 0;
        return now >= 1 && now <= max ? max : 0;
    }

    static boolean ok(Context x) { return max(x) > 0; }

    /** 순정 탭 이름: 클러스터도 함께 조절되는 차는 '클러스터/스위치 조명'. */
    static String title(Context x) {
        int b = Car.getInt(micom(x), "getClusterBrightness", -1);
        return b == 0 || b == 1 ? Car.str(x, PKG, "cluster_switch_brightness", "클러스터/스위치 조명")
                : Car.str(x, PKG, "displaysetting_illumination_rheostat", "클러스터 조명 밝기");
    }

    static void build(final Page p, final Context x) {
        final int max = max(x);
        if (max == 0) { p.note("지금은 변경할 수 없습니다"); return; }
        p.slider(Car.str(x, PKG, "displaysetting_illumination_rheostat", "클러스터 조명 밝기"), 0, max - 1,
                new Fn.Int() { @Override public int get() { return Car.getInt(micom(x), "getRheostatLevel", 1) - 1; } },
                new Fn.SetInt() { @Override public void set(int v) { write(p, x, v + 1, 2); } });
        p.button(Car.str(x, PKG, "common_setting_reset_text", "초기화"), new Fn.Act() {
            @Override public void run(dev.ccnc.settings.api.Host h) { write(p, x, 12, 11); }
        });
    }

    private static void write(final Page p, final Context x, int level, int reason) {
        if (!VehicleLevel.ignition(x)) {
            Toast.makeText(x.getApplicationContext(), "시동을 켠 상태에서 변경할 수 있습니다", Toast.LENGTH_SHORT).show();
        } else if (level >= 1 && level <= max(x) && Car.getInt(micom(x), "getRheostatLevel", -1) != level) {
            Car.call(micom(x), "setRhestatLevelWithReason", new Class<?>[] {int.class, int.class}, level, reason);
        }
        // 실제로 바뀐 값을 다시 읽어 보여 준다.
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() { try { p.host().refresh(); } catch (Throwable ignored) { } }
        }, 1500);
    }
}
