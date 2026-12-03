package dev.ccnc.settings.sections;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.ccnc.settings.api.Host;

/**
 * Stock Vehicle Settings (com.android.vehiclesettings) data for VehicleSection:
 *  - the item tree from the stock app's own VehicleSettingsProvider (the table its search uses; rows carry the
 *    stock wording per locale, keyid/parentid and spc; keyid ranges: <10000 group, 1xxxx radio group,
 *    2xxxx radio option, 3xxxx check box, 4xxxx level). Only spc == 0 rows are shown (as the stock search does).
 *  - values and changes through the stock app's exported VehicleSettingsSearchReceiver ("smart control"):
 *    SCONTROL_GET_REQ(type,keyID) -> SCONTROL_GET_RES(keyID,statusValue); SCONTROL_SET_REQ(type,keyID,statusValue).
 *    Check box: 0/1; radio group: keyID of the selected option; -1 unknown.
 *  - the stock left-menu feature checks (ui.uiUtils.checkFirstViewType) called through the stock class loader.
 */
final class VehicleSectionUsm {
    static final String PKG = "com.android.vehiclesettings";
    private static final Uri URI = Uri.parse("content://com.android.vehiclesettings.provider.VehicleSettingsProvider/VehicleSettingsDB.db/VehicleSettings");
    private static final String GET_REQ = "com.mobis.intent.action.SCONTROL_GET_REQ";
    private static final String GET_RES = "com.mobis.intent.action.SCONTROL_GET_RES";
    private static final String SET_REQ = "com.mobis.intent.action.SCONTROL_SET_REQ";
    private static final String SET_RES = "com.mobis.intent.action.SCONTROL_SET_RES";
    static final int ROOT_MAJOR = 3313;
    static final String TAG = "ccncVeh";

    static final class Node {
        int key, parent, type, major, minor, spc;
        long id;
        String text, name;
        final List<Node> kids = new ArrayList<Node>();
    }

    private static VehicleSectionUsm one, ev;
    static synchronized VehicleSectionUsm get(Context c) {
        dev.ccnc.settings.api.Demo.init(c);
        if (one == null) one = new VehicleSectionUsm(c.getApplicationContext(), PKG, URI, ROOT_MAJOR);
        return one;
    }

    /**
     * The stock EV app (HKMC_TAppEV3) uses the same search table helper (com.hkmc.ssearch, type 16) and answers the
     * same smart-control broadcasts (ssearch.b: SCONTROL_SET_REQ type 16 -> its own HEVManager/USMManager writes).
     */
    static final String EV_PKG = "com.hkmc.daudio.app.ev3";
    private static final Uri EV_URI = Uri.parse("content://com.hkmc.daudio.app.ev3.ssearch.EvSettingsProvider/settingDB.db");
    static synchronized VehicleSectionUsm ev(Context c) {
        dev.ccnc.settings.api.Demo.init(c);
        if (ev == null) ev = new VehicleSectionUsm(c.getApplicationContext(), EV_PKG, EV_URI, -1);
        return ev;
    }

    final String pkg;
    private final Uri uri;
    private final int rootMajor;

    final Context app;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Map<Integer, Integer> vals = new java.util.concurrent.ConcurrentHashMap<Integer, Integer>();
    private volatile long lastAnswer;
    private final Map<Integer, Long> asked = new java.util.concurrent.ConcurrentHashMap<Integer, Long>();
    private final Map<Integer, Integer> types = new java.util.concurrent.ConcurrentHashMap<Integer, Integer>();
    /** keyIDs of this app's table: answers for other keys (the other stock app's) are ignored. */
    private final java.util.Set<Integer> known = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<Integer, Boolean>());
    private volatile Host host;
    private final Runnable refresh = new Runnable() {
        @Override public void run() { Host h = host; if (h != null) try { h.refresh(); } catch (Throwable ignored) { } }
    };

    private VehicleSectionUsm(Context app, String pkg, Uri uri, int rootMajor) {
        this.app = app;
        this.pkg = pkg;
        this.uri = uri;
        this.rootMajor = rootMajor;
        level = rootMajor < 0 ? null : new VehicleLevel(app, new Runnable() {
            @Override public void run() { ui.removeCallbacks(refresh); ui.post(refresh); }
        });
        try {
            IntentFilter f = new IntentFilter(GET_RES);
            f.addAction(SET_RES);
            app.registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) { onResult(i); }
            }, f, null, bg());
        } catch (Throwable ignored) { }
    }

    private void onResult(Intent i) {
        try {
            int key = i.getIntExtra("keyID", -1);
            if (key < 0 || !known.contains(key)) return; // not a key of this app's table
            // Vehicle Settings and EV3 both answer on these actions and their keyIDs can overlap: the "type" tells them apart.
            int t = i.getIntExtra("type", -1);
            Integer mine = types.get(key);
            if (t >= 0 && mine != null && mine != t) return;
            if (SET_RES.equals(i.getAction())) {
                if (pending.remove(key) != null) failed(i.getIntExtra("result", 0));
                asked.remove(key); ask(key); return;
            }
            if (!i.hasExtra("statusValue") || leveled(key)) return;
            int v = i.getIntExtra("statusValue", -1);
            Log.w(TAG, "res " + key + "=" + v);
            lastAnswer = System.currentTimeMillis();
            Integer old = vals.put(key, v);
            if (old == null && v >= 0) dev.ccnc.settings.MainActivity.late();
            if (old == null || old != v) { ui.removeCallbacks(refresh); ui.postDelayed(refresh, 150); }
        } catch (Throwable ignored) { }
    }

    void attach(Host h) { host = h; }

    /** 순정 방송이 답하지 않는 단계 항목. 순정 차량 설정(EV 제외)에만 있다. */
    final VehicleLevel level;
    private boolean leveled(int key) { return level != null && VehicleLevel.has(key); }

    /** 바꾸기를 요청하고 결과를 기다리는 항목. */
    private final Map<Integer, Boolean> pending = new java.util.concurrent.ConcurrentHashMap<Integer, Boolean>();

    /** 순정 앱의 변경 결과: 0 성공, 3 값이 그대로, 5 주행 중 제한, 7 시동 꺼짐, 8 미지원. */
    private void failed(int result) {
        if (result == 0) return;
        final String msg = result == 7 ? "시동을 켠 상태에서 변경할 수 있습니다"
                : result == 5 ? "주행 중에는 변경할 수 없습니다" : "차량에서 설정이 변경되지 않았습니다";
        ui.post(new Runnable() {
            @Override public void run() { android.widget.Toast.makeText(app, msg, android.widget.Toast.LENGTH_SHORT).show(); }
        });
    }

    private static Handler bg() {
        android.os.HandlerThread t = new android.os.HandlerThread("ccncVeh");
        t.start();
        return new Handler(t.getLooper());
    }

    /** First open: wait (max 2.5 s) until the stock app has answered the prefetch and gone quiet for 300 ms. */
    void awaitFirstAnswers() {
        long start = System.currentTimeMillis();
        while (System.currentTimeMillis() - start < 2500) {
            long la = lastAnswer;
            if (la > 0 && System.currentTimeMillis() - la > 300) break;
            try { Thread.sleep(50); } catch (InterruptedException e) { break; }
        }
        settled = lastAnswer > 0;
        Log.w(TAG, "answers: " + vals.size() + " after " + (System.currentTimeMillis() - start) + " ms");
    }

    private volatile boolean settled;
    /** 첫 응답을 다 기다렸는지. 요청을 보내는 사이 일부만 도착했을 때 메뉴를 만들면 나머지 메뉴가 빠진다. */
    boolean anyAnswer() { return settled || dev.ccnc.settings.api.Demo.on() && !vals.isEmpty(); }

    /** Last value the stock app reported for keyID, -1 if none yet; asks for a fresh one. */
    int value(int key) { ask(key); Integer v = vals.get(key); return v == null ? -1 : v; }

    private void ask(int key) {
        if (dev.ccnc.settings.api.Demo.on()) return; // emulator demo: values are seeded with the demo tree
        if (leveled(key)) { vals.put(key, level.value(key)); return; }
        Long t = asked.get(key);
        long now = System.currentTimeMillis();
        if (t != null && now - t < 10000) return;
        asked.put(key, now);
        try {
            Integer type = types.get(key);
            app.sendBroadcast(new Intent(GET_REQ).setPackage(pkg).putExtra("type", type == null ? 0 : type).putExtra("keyID", key));
        } catch (Throwable ignored) { }
    }

    /** Not tested on car. */
    void set(final int key, int status) {
        if (dev.ccnc.settings.api.Demo.on()) { vals.put(key, status); return; }
        if (leveled(key)) { level.set(key, status); return; }
        try {
            Integer type = types.get(key);
            app.sendBroadcast(new Intent(SET_REQ).setPackage(pkg).putExtra("type", type == null ? 0 : type)
                    .putExtra("keyID", key).putExtra("statusValue", status));
            vals.put(key, status);
            pending.put(key, true);
            ui.removeCallbacks(refresh);
            ui.postDelayed(refresh, 150);
            // 순정 앱은 1~2초 뒤 결과를 알리고, 연달아 바꾸면 앞 항목의 결과를 생략한다: 실제 값을 다시 읽는다.
            ui.postDelayed(new Runnable() {
                @Override public void run() { asked.remove(key); ask(key); }
            }, 3000);
        } catch (Throwable ignored) { }
    }

    // ---- item tree (stock provider) ----

    private List<Node> menus;
    private long menusAt;

    /** Top-level stock menus (major 3313) with their trees; empty when the provider isn't there. */
    synchronized List<Node> menus() {
        if (dev.ccnc.settings.api.Demo.on()) { // emulator demo: the invented tree instead of the stock provider's table
            if (menus == null) {
                Map<Integer, Integer> seed = new HashMap<Integer, Integer>();
                menus = DemoData.menus(rootMajor < 0, seed);
                vals.putAll(seed);
            }
            return menus;
        }
        if (menus != null && System.currentTimeMillis() - menusAt < 10000) return menus;
        List<Node> out = new ArrayList<Node>();
        Map<Integer, Node> byKey = new HashMap<Integer, Node>();
        List<Node> all = new ArrayList<Node>();
        Cursor c = null;
        try {
            c = app.getContentResolver().query(uri, null, null, null, "_id");
            // The ssearch table (com.hkmc.ssearch.DataBaseHelperBase) numbers its rows "no", not "_id": a provider
            // that passes the sort straight to SQLite (the EV3 app's EvSettingsProvider) fails on "_id" and answers
            // null, which read as "no EV settings". Its natural order is the same row order.
            if (c == null) c = app.getContentResolver().query(uri, null, null, null, null);
            if (c != null) {
                Locale l = Locale.getDefault();
                int txt = c.getColumnIndex(l.getLanguage() + "_" + l.getCountry());
                if (txt < 0 || "ko".equals(l.getLanguage()) && !"KR".equals(l.getCountry())) txt = c.getColumnIndex("en_US");
                int en = c.getColumnIndex("en_US");
                int ck = c.getColumnIndex("keyid"), cp = c.getColumnIndex("parentid"), ct = c.getColumnIndex("type"),
                    cma = c.getColumnIndex("major"), cmi = c.getColumnIndex("minor"), cs = c.getColumnIndex("spc"), cl = c.getColumnIndex("lid");
                while (c.moveToNext()) {
                    Node n = new Node();
                    n.id = c.getPosition(); n.key = c.getInt(ck); n.parent = c.getInt(cp); n.type = c.getInt(ct);
                    n.major = c.getInt(cma); n.minor = c.getInt(cmi); n.spc = cs < 0 ? 0 : c.getInt(cs);
                    n.text = txt >= 0 ? c.getString(txt) : null;
                    if ((n.text == null || n.text.length() == 0) && en >= 0) n.text = c.getString(en);
                    n.name = cl >= 0 ? c.getString(cl) : null;
                    if (n.text == null || n.text.trim().length() == 0) continue;
                    n.text = n.text.trim();
                    all.add(n);
                }
            }
        } catch (Throwable t) { Log.w(TAG, "item table: " + t);
        } finally { if (c != null) try { c.close(); } catch (Throwable ignored) { } }
        if (rootMajor > 0) VehicleFix.rows(all, rootMajor);
        // menus: major 3313 rows that are real menus (key 1 = root, key 0 = Reset/title rows, 2xxxx = options)
        Map<Integer, Node> menuByKey = new HashMap<Integer, Node>();
        if (rootMajor > 0) {
            for (Node n : all)
                if (n.major == rootMajor && n.key > 1 && n.key < 20000) { out.add(n); if (!menuByKey.containsKey(n.key)) menuByKey.put(n.key, n); }
        } else {
            // No fixed root (EV): top-level groups are the menus; loose top-level settings go in a first, untitled one.
            Map<Integer, Node> first = new HashMap<Integer, Node>();
            for (Node n : all) if (n.key > 1 && !first.containsKey(n.key)) first.put(n.key, n);
            Node loose = new Node();
            loose.key = 0; loose.id = -1;
            for (Node n : all) {
                if (first.get(n.key) != n) continue;
                boolean top = n.parent <= 1 || n.parent == n.key || !first.containsKey(n.parent);
                if (!top) continue;
                if (n.key < 10000) { out.add(n); menuByKey.put(n.key, n); }
                else if (n.key < 20000 || n.key >= 30000) loose.kids.add(n);
            }
            if (!loose.kids.isEmpty()) { out.add(0, loose); }
        }
        // items: first row per key wins (later rows with the same key are the same setting under another trim's label)
        for (Node n : all) {
            if (out.contains(n) || n.key <= 1) continue;
            if (byKey.containsKey(n.key) || menuByKey.containsKey(n.key) && n.key < 10000) continue;
            byKey.put(n.key, n);
            types.put(n.key, n.type);
        }
        for (Node n : byKey.values()) {
            Node p = n.parent == n.key ? null : byKey.get(n.parent);
            if (p == null) p = menuByKey.get(n.parent);
            if (p != null && p != n) p.kids.add(n);
        }
        for (Node m : out) types.put(m.key, m.type);
        if (rootMajor < 0) for (Node n : all) if (!types.containsKey(n.key)) types.put(n.key, n.type);
        known.clear();
        known.addAll(types.keySet());
        sortKids(out);
        if (rootMajor > 0) VehicleFix.tree(out);
        Log.w(TAG, "items " + byKey.size() + " menus " + out.size() + " (" + pkg + ")");
        menus = out;
        menusAt = System.currentTimeMillis();
        return out;
    }

    /** Value the stock app reported (no new request); -2 = no answer yet. */
    int known(int key) { Integer v = vals.get(key); return v == null ? -2 : v; }

    /** Leaf (check/radio group/level) the stock getter answers with a real value on this car. */
    boolean leafOk(Node n) { return known(n.key) >= 0; }

    /** Keep table order (_id) for children: byKey iteration is unordered. */
    private void sortKids(List<Node> ms) {
        for (Node m : ms) sortRec(m);
    }
    private void sortRec(Node n) {
        java.util.Collections.sort(n.kids, new java.util.Comparator<Node>() {
            @Override public int compare(Node a, Node b) { return a.id < b.id ? -1 : a.id > b.id ? 1 : 0; }
        });
        for (Node k : n.kids) sortRec(k);
    }

    /** Children this car has: leaves the stock getter answers (-1 = not supported), groups holding one. */
    List<Node> visible(Node n) {
        List<Node> l = new ArrayList<Node>();
        for (Node k : n.kids) if (has(k)) l.add(k);
        return l;
    }

    private boolean has(Node k) {
        if (k.key >= 20000 && k.key < 30000) return true; // radio option: shown with its group
        if (k.key >= 10000) return leafOk(k);
        for (Node c : k.kids) if (has(c)) return true;
        return k.kids.isEmpty() && false;
    }

    /** Ask the stock app for every leaf value (once per 10 s); pages redraw as answers arrive. */
    void prefetch(List<Node> ms) {
        for (Node m : ms) prefetch(m);
    }
    private void prefetch(Node n) {
        if ((n.key >= 10000 && n.key < 20000) || (n.key >= 30000 && n.key < 50000)) ask(n.key);
        for (Node c : n.kids) prefetch(c);
    }

    // ---- stock feature checks ----

    private ClassLoader cl;
    private Context stockCtx;
    private final Map<String, Boolean> checks = new HashMap<String, Boolean>();
    private long checksAt;

    private ClassLoader loader() {
        if (cl != null) return cl;
        try {
            stockCtx = app.createPackageContext(PKG, Context.CONTEXT_INCLUDE_CODE | Context.CONTEXT_IGNORE_SECURITY);
            cl = stockCtx.getClassLoader();
            Class<?> u = cl.loadClass(PKG + ".util.Utils");
            Field f = u.getDeclaredField("mContext");
            f.setAccessible(true);
            if (f.get(null) == null) f.set(null, stockCtx);
        } catch (Throwable t) { cl = null; }
        return cl;
    }

    /** Static boolean check of the stock app (cls under com.android.vehiclesettings.util); null if it can't run. */
    private Boolean call(String cls, String m, boolean withCtx) {
        String id = cls + "." + m;
        if (System.currentTimeMillis() - checksAt > 10000) { checks.clear(); checksAt = System.currentTimeMillis(); }
        if (checks.containsKey(id)) return checks.get(id);
        Boolean r = null;
        try {
            ClassLoader l = loader();
            if (l != null) {
                Class<?> c = l.loadClass(PKG + ".util." + cls);
                Object v;
                if (withCtx) { Method mm = c.getMethod(m, Context.class, boolean.class); v = mm.invoke(null, stockCtx, false); }
                else v = c.getMethod(m).invoke(null);
                r = (Boolean) v;
            }
        } catch (Throwable t) { r = null; Log.w(TAG, "stock check " + id + " failed: " + t); }
        Log.w(TAG, "check " + id + " = " + r);
        checks.put(id, r);
        return r;
    }

    private static Boolean or(Boolean a, Boolean b) {
        if (Boolean.TRUE.equals(a) || Boolean.TRUE.equals(b)) return Boolean.TRUE;
        return a == null || b == null ? null : Boolean.FALSE;
    }

    /**
     * 순정 앱의 검사 함수 이름은 난독화되어 펌웨어마다 다르고, 같은 이름이 다른 뜻으로 남아 있기도 하다
     * (예: Pk는 공식판 차에서는 시트, LX2PE 260902에서는 사용자 드라이브 모드). 빌드를 확인한 뒤에만 부른다.
     * 1 = LX2PE.KOR 260902, 2 = 공식 ccNC 기준(KVT49L), 0 = 모르는 빌드(검사하지 않고 값 응답으로 판단).
     */
    private int names = -1;

    private int names() {
        if (names >= 0) return names;
        if (loader() == null) return 0; // 다음에 다시 시도
        if (there("Utils", "Pb", "PB", "Pn", "tl", "Qe", "Qf", "to") && there("HeadUpUtils", "qe")
                && there("ClusterUtils", "tn") && there("DoorTrunkUtils", "Ch") && !there("DoorTrunkUtils", "Cd")) names = 1;
        else if (there("Utils", "OY", "Py", "Pk", "tj", "Qb", "Qc", "tm") && there("HeadUpUtils", "qc")
                && there("ClusterUtils", "tl") && there("DoorTrunkUtils", "Cd")) names = 2;
        else names = 0;
        Log.w(TAG, "stock build names = " + names);
        return names;
    }

    private boolean there(String cls, String... ms) {
        try {
            Class<?> c = loader().loadClass(PKG + ".util." + cls);
            for (String m : ms) if (c.getMethod(m).getReturnType() != boolean.class) return false;
            return true;
        } catch (Throwable t) { return false; }
    }

    /** The stock left-menu check for a menu (by its minor id); null when it can't be evaluated. */
    Boolean menuSupported(int minor) {
        if (dev.ccnc.settings.api.Demo.on()) return null; // demo: a menu shows when it has items
        int b = names();
        if (b == 0) return null;
        boolean lx2 = b == 1; // 이름은 순정 ui/aw "checkFirstViewType"에서 확인
        switch (minor) {
            case 3315: return call("Utils", "isSupportDriverAssistance", false);
            case 3316: return call("Utils", lx2 ? "Pb" : "OY", false);
            case 3318: return call("EcoUtils", "c", true);
            case 3326: return call("Utils", lx2 ? "PB" : "Py", false);
            case 3314: return call("HeadUpUtils", lx2 ? "qe" : "qc", false);
            case 3321: return call("ClusterUtils", lx2 ? "tn" : "tl", false);
            case 3317: return climate(lx2 ? "B" : "A", lx2 ? "vh" : "vf");
            case 3323: return call("Utils", lx2 ? "Pn" : "Pk", false);
            case 3319: return call("Utils", lx2 ? "tl" : "tj", false);
            case 3320: return call("DoorTrunkUtils", lx2 ? "Ch" : "Cd", false);
            case 3324: return or(call("Utils", lx2 ? "Qe" : "Qb", false), call("Utils", lx2 ? "Qf" : "Qc", false));
            case 3322: return call("Utils", lx2 ? "to" : "tm", false);
            default: return null;
        }
    }

    /** 순정 주차 안전의 '카메라 설정' 화면. 항목 번호가 펌웨어마다 달라 확인한 빌드에서만 연다. */
    Intent camera() {
        if (dev.ccnc.settings.api.Demo.on() || names() != 1) return null;
        try {
            int id = stockCtx.getResources().getIdentifier("camera_setting", "string", PKG);
            Intent i = new Intent().setClassName(PKG, PKG + ".rearcamera.RearCameraSecondDepth")
                    .putExtra("rearcamera_item", id).putExtra("rearcamera_position", 0);
            return id == 0 || app.getPackageManager().resolveActivity(i, 0) == null ? null : i;
        } catch (Throwable t) { return null; }
    }

    /** util.o.A(ctx).vf() (이름은 빌드마다 다름) */
    private Boolean climate(String get, String check) {
        try {
            ClassLoader l = loader();
            if (l == null) return null;
            Class<?> c = l.loadClass(PKG + ".util.o");
            Object o = c.getMethod(get, Context.class).invoke(null, stockCtx);
            return (Boolean) c.getMethod(check).invoke(o);
        } catch (Throwable t) { Log.w(TAG, "stock check util.o." + get + "/" + check + " failed: " + t); return null; }
    }
}
