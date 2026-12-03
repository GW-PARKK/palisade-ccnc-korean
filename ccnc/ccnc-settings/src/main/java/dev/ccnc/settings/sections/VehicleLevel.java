package dev.ccnc.settings.sections;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

/**
 * 순정 앱의 스마트 컨트롤 방송이 답하지 않는 단계 항목(운전 스타일, HUD 영상 조정, 속도 오프셋, 음량, 무드 조명 밝기)과
 * 서비스 시기 알림의 거리·기간. 순정 화면이 부르는 차량 함수를 그대로 부르고, 순정 화면이 보내는 값만 보낸다.
 * 근거: 순정 차량 설정 앱(LX2PE 260902)을 에뮬레이터에서 한 단계씩 눌러 기록한 함수와 값.
 * 쓰기 전에 시동과 변경 가능 여부를 보고, 2초 뒤 실제 값을 다시 읽어 다르면 알린다.
 */
final class VehicleLevel {
    static final int STYLE = 15, DISTANCE = 40017, REACTION = 40018, ACCEL = 40019;
    static final int HUD = 456, HUD_HEIGHT = 40457, HUD_TILT = 40458, HUD_BRIGHT = 40459;
    static final int OFFSET = 40029, WARNING = 40041, VOICE = 40531;
    /** 무드 조명 밝기. 순정 표에서는 켜기/끄기 항목(30752)이라 겹치지 않는 번호를 따로 쓴다. */
    static final int LAMP_ROW = 30752, LAMP = 49752;
    /** 기능은 있지만 지금은 바꿀 수 없음. */
    static final int LOCKED = 99;

    private static final String USM = "com.hkmc.usm.USMManager", MICOM = "com.hkmc.micom.VehicleInfoManager";
    private static final String SML = "com.mobis.intent.action.SML_STATUS_CHANGED", SML_DATA = "com.mobis.intent.extra.SML_STATUS";

    /** 단계별 차량 값과 화면 글자. 이 표에 없는 값은 보내지 않는다. */
    private static final Map<Integer, int[]> RAW = new HashMap<Integer, int[]>();
    private static final Map<Integer, String[]> TEXT = new HashMap<Integer, String[]>();

    private static void row(int key, int[] raw, String... text) { RAW.put(key, raw); TEXT.put(key, text); }

    private static void count(int key, int from, int n, int shown) {
        int[] raw = new int[n];
        String[] text = new String[n];
        for (int i = 0; i < n; i++) { raw[i] = from + i; text[i] = String.valueOf(shown + i); }
        row(key, raw, text);
    }

    static {
        count(DISTANCE, 1, 4, 1);
        count(REACTION, 1, 5, 1);
        count(ACCEL, 1, 5, 1);
        count(HUD_HEIGHT, 0, 20, 1);
        count(HUD_BRIGHT, 0, 20, 1);
        row(HUD_TILT, new int[] {5, 4, 3, 2, 1, 0, 17, 18, 19, 20, 21},
                "-5", "-4", "-3", "-2", "-1", "0", "+1", "+2", "+3", "+4", "+5");
        row(OFFSET, new int[] {1, 2, 3, 4, 5}, "-10", "-5", "0", "+5", "+10");
        row(WARNING, new int[] {6, 1, 2, 3}, "끄기", "1", "2", "3");
        row(VOICE, new int[] {1, 2, 3, 4}, "끄기", "작게", "중간", "크게");
        count(LAMP, 1, 11, 0);
        TEXT.get(LAMP)[0] = "끄기";
    }

    private final Context app;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable changed;
    private Object usm;
    private volatile int lamp = -1;
    /** 보낸 뒤 차량의 확인을 기다리는 값과 그 확인 작업. */
    private final Map<Integer, Integer> sent = new HashMap<Integer, Integer>();
    private final Map<Integer, Runnable> checks = new HashMap<Integer, Runnable>();

    VehicleLevel(Context app, Runnable changed) {
        this.app = app;
        this.changed = changed;
        // 무드 조명은 값을 읽는 함수가 없고, 요청하면 차량이 방송으로 알려 준다.
        try {
            app.registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) { lamp(i.getByteArrayExtra(SML_DATA)); }
            }, new IntentFilter(SML));
            micom("requestSMLStatus", new Class<?>[0]);
        } catch (Throwable t) { Log.w(VehicleSectionUsm.TAG, "lamp: " + t); }
    }

    static boolean has(int key) { return RAW.containsKey(key); }

    /** 표에 있는 단계인지. 없음(-1)과 변경 불가(LOCKED)는 아니다. */
    static boolean level(int key, int v) { return index(key, v) >= 0; }

    static int index(int key, int v) {
        int[] raw = RAW.get(key);
        if (raw != null) for (int i = 0; i < raw.length; i++) if (raw[i] == v) return i;
        return -1;
    }

    static String text(int key, int v) { int i = index(key, v); return i < 0 ? null : TEXT.get(key)[i]; }

    /** 지금 고를 수 있는 단계. 경고 음량의 끄기는 순정처럼 핸들·시트 진동 경고가 켜져 있을 때만 있다. */
    int[] steps(int key) {
        int[] raw = RAW.get(key);
        if (key != WARNING || value(key) == 6 || get("Assistance_ICUHapticOption") == 2 || get("Assistance_SCMHapticOption") == 2) return raw;
        return new int[] {1, 2, 3};
    }

    // ---- 차량 함수 ----

    private Object manager() throws Exception {
        if (usm == null) usm = Class.forName(USM).getConstructor(Context.class).newInstance(app);
        return usm;
    }

    private int get(String m) {
        try {
            Object u = manager();
            return ((Number) u.getClass().getMethod("get" + m).invoke(u)).intValue();
        } catch (Throwable t) { Log.w(VehicleSectionUsm.TAG, "level get " + m + ": " + t); return -1; }
    }

    private void put(String m, int v) throws Exception {
        Object u = manager();
        u.getClass().getMethod("set" + m, int.class).invoke(u, v);
    }

    private Object micom(String m, Class<?>[] types, Object... args) throws Exception {
        Class<?> c = Class.forName(MICOM);
        return c.getMethod(m, types).invoke(c.getConstructor(Context.class).newInstance(app), args);
    }

    // ---- 단계 읽기 ----

    /** 순정 DriverAsstUtils.co(): 운전 스타일 연동(학습) 사양이면 단계를 다른 함수에서 읽는다. */
    private boolean learning() {
        int on = get("Assistance_SCC_ML_OnOffEquipSta");
        return on >= 1 && on <= 3 || there(DISTANCE, get("Assistance_SCC_Char2Sta"))
                || there(ACCEL, get("Assistance_SCC_Char1Sta")) || there(REACTION, get("Assistance_SCC_Char3Sta"));
    }

    private static boolean there(int key, int v) { return level(key, v) || v == 7; }

    private static String name(int key) {
        switch (key) {
            case DISTANCE: return "Assistance_SCCDistance";
            case ACCEL: return "Assistance_SCCAcceleration";
            case REACTION: return "Assistance_SCCReactionSpeed";
            case HUD_HEIGHT: return "HUD_Height";
            case HUD_TILT: return "HUD_Rotation";
            case HUD_BRIGHT: return "HUD_Brightness";
            case OFFSET: return "Assistance_SpeedLimitOffset";
            case WARNING: return "Assistance_WarningVolume";
            default: return "Cluster_VoiceGuidanceVolume";
        }
    }

    private int read(int key) {
        int v;
        if (key == LAMP) v = lamp;
        else if (key == DISTANCE || key == ACCEL || key == REACTION)
            v = get(!learning() ? name(key) : key == DISTANCE ? "Assistance_SCC_Char2Sta" : key == ACCEL ? "Assistance_SCC_Char1Sta" : "Assistance_SCC_Char3Sta");
        else if (key == OFFSET) {
            v = get("Assistance_SpeedLimitOffsetUS");
            if (!there(key, v)) v = get(name(key));
        } else v = get(name(key));
        // 운전자 보조 항목은 7이 '지금은 바꿀 수 없음'이고, HUD와 무드 조명은 7도 단계이다.
        if (v == 7 && !level(key, v) && key != VOICE) return LOCKED;
        return level(key, v) ? v : -1;
    }

    /** 차량 값, LOCKED(지금은 바꿀 수 없음), -1(이 차에 없음). */
    synchronized int value(int key) {
        Integer s = sent.get(key);
        return s != null ? s : read(key);
    }

    // ---- 단계 쓰기 ----

    void set(final int key, final int v) {
        if (!level(key, v) || value(key) == v || !ready(key)) return;
        try {
            if (key == LAMP) micom("setSMLConfiguration", new Class<?>[] {int.class, int.class}, 5, v);
            else put(name(key), v);
        } catch (Throwable t) { Log.w(VehicleSectionUsm.TAG, "level set " + key + ": " + t); fail(); return; }
        Runnable old, check = new Runnable() {
            @Override public void run() {
                synchronized (VehicleLevel.this) { sent.remove(key); checks.remove(key); }
                if (read(key) != v) fail();
            }
        };
        synchronized (this) { sent.put(key, v); old = checks.put(key, check); }
        if (old != null) ui.removeCallbacks(old);
        ui.postDelayed(check, 2000);
        if (key == LAMP) ui.postDelayed(new Runnable() {
            @Override public void run() { try { micom("requestSMLStatus", new Class<?>[0]); } catch (Throwable ignored) { } }
        }, 1000);
    }

    /** 운전 스타일 화면의 초기화: 세 단계를 차량 기본값으로 되돌린다. */
    void reset() {
        if (!ready(DISTANCE, ACCEL, REACTION)) return;
        synchronized (this) {
            for (int k : new int[] {DISTANCE, ACCEL, REACTION}) {
                Runnable r = checks.remove(k);
                if (r != null) ui.removeCallbacks(r);
                sent.remove(k);
            }
        }
        try {
            Object u = manager();
            u.getClass().getMethod("setAssistance_SCCReset").invoke(u);
        } catch (Throwable t) { Log.w(VehicleSectionUsm.TAG, "style reset: " + t); fail(); return; }
        later();
    }

    /** 시동이 꺼져 있거나 차량이 변경 불가를 알리면 보내지 않는다. */
    private boolean ready(int... keys) {
        if (!running()) return false;
        for (int k : keys) if (level(k, read(k))) return true;
        fail();
        return false;
    }

    private boolean running() {
        if (ignition()) return true;
        tell("시동을 켠 상태에서 변경할 수 있습니다");
        ui.post(changed);
        return false;
    }

    /** 순정 화면은 시동이 꺼지면 닫힌다. 시동 상태를 읽지 못하면 차량이 알려 준 단계 값만으로 판단한다. */
    private boolean ignition() { return ignition(app); }

    static boolean ignition(Context app) {
        try {
            Class<?> c = Class.forName("com.hkmc.VehicleInfoManager");
            Object m = c.getMethod("getInstance", Context.class).invoke(null, app);
            Object bcm = c.getMethod("getService", String.class).invoke(m, c.getField("BCM_SERVICE").get(null));
            return (Boolean) bcm.getClass().getMethod("getIGNStatus").invoke(bcm);
        } catch (Throwable t) { Log.w(VehicleSectionUsm.TAG, "ignition: " + t); return true; }
    }

    // ---- HUD 영상 조정 ----

    private boolean adjusting;

    /** 순정 조정 화면과 같이 열려 있는 동안 1, 벗어나면 2를 보낸다(HUD가 조정용 화면을 띄운다). */
    void adjust(final boolean open) {
        ui.removeCallbacks(close);
        if (!open) { if (adjusting) ui.postDelayed(close, 400); return; } // 값이 바뀌어 화면을 다시 그릴 때는 유지
        if (adjusting || !ignition()) return;
        adjusting = true;
        control(1);
    }

    private final Runnable close = new Runnable() {
        @Override public void run() { adjusting = false; control(2); }
    };

    private void control(int v) {
        try { put("HUD_ControlState", v); } catch (Throwable t) { Log.w(VehicleSectionUsm.TAG, "hud control: " + t); }
    }

    // ---- 무드 조명 ----

    /** 순정 LightService.ag(): 밝기 자리는 차량 통신 세대에 따라 다르다. */
    private void lamp(byte[] b) {
        if (b == null || b.length < 5) return;
        try {
            boolean next = ((Number) micom("getCANDBGeneration", new Class<?>[0])).intValue() > 0;
            if (next && b.length < 9) return;
            int v = next ? b[6] : b[4] & 15;
            if (v == lamp) return;
            lamp = level(LAMP, v) ? v : -1;
            ui.post(changed);
        } catch (Throwable t) { Log.w(VehicleSectionUsm.TAG, "lamp status: " + t); }
    }

    // ---- 서비스 시기 알림 (편의 > 서비스 시기 알림) ----

    static final int SERVICE = 966;

    /** 0 = 이 차에 없음, 1 = 바꿀 수 있음, 2 = 보기만 가능. */
    int serviceMode() { int m = get("Cluster_ServiceReminderMode"); return m == 1 || m == 2 ? m : 0; }

    boolean serviceOn() { return get("Cluster_EnableServiceinterval") == 2; }

    private boolean miles() { return get("Cluster_ServiceReminderUnit") == 1; }

    String unit() { return miles() ? "mi" : "km"; }

    /** 거리 입력은 순정처럼 100 단위이다. */
    int distanceMax() { return miles() ? 600 : 999; }

    String distanceLeft() {
        int v = get("Cluster_DistanceReminder");
        return v < 0 || v > (miles() ? 60000 : 99900) ? "-" : String.format(java.util.Locale.US, "%,d %s", v, unit());
    }

    String daysLeft() { int v = get("Cluster_DurationReminder"); return v < 0 || v > 99 * 31 ? "-" : v + "일"; }

    void serviceDistance(int hundreds) {
        if (hundreds < 2 || hundreds > distanceMax()) return;
        service("Cluster_Distance", hundreds * 100);
    }

    void serviceMonths(int months) {
        if (months < 0 || months > 99) return;
        service("Cluster_Duration", months);
    }

    void serviceReset() { service("Cluster_Reset", 1); }

    private void service(String name, int v) {
        if (!running()) return;
        if (serviceMode() != 1 || !serviceOn()) { fail(); return; }
        try { put(name, v); } catch (Throwable t) { Log.w(VehicleSectionUsm.TAG, "service " + name + ": " + t); fail(); return; }
        later();
    }

    // ---- 알림 ----

    private void later() {
        ui.postDelayed(changed, 1000);
        ui.postDelayed(changed, 2500);
    }

    private void fail() { tell("차량에서 설정이 변경되지 않았습니다"); ui.post(changed); }

    private void tell(final String msg) {
        ui.post(new Runnable() {
            @Override public void run() { Toast.makeText(app, msg, Toast.LENGTH_SHORT).show(); }
        });
    }
}
