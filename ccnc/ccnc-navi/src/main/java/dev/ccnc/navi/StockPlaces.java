package dev.ccnc.navi;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 한글판: 순정 내비에 등록한 집, 회사, 즐겨찾기를 읽는다(쓰지 않는다).
 *
 * 순정 음성 인식이 "집으로 가자"에 쓰는 것과 같은 저장소다: content://com.mnsoft.navi/RegistPnt_Special_Table.
 * Info_ListType 1 = 집, 2 = 회사, 3~5 = 즐겨찾기. 좌표는 1/360000도다.
 *
 * 순정 내비는 켜질 때마다 이 표를 비웠다가 준비가 끝나면 다시 채운다. 그래서 마지막으로 읽은 값을 앱 안에 보관해 두고,
 * 표가 비어 있으면 State_Table의 등록 여부를 보고 지운 것인지 아직 채우는 중인지 가린다.
 */
final class StockPlaces {
    private StockPlaces() {}

    private static final Uri POINTS = Uri.parse("content://com.mnsoft.navi/RegistPnt_Special_Table"),
            STATE = Uri.parse("content://com.mnsoft.navi/State_Table");
    private static final String PREFS = "stock_places", HOME = "home", WORK = "work", FAV = "favorites";
    private static final int TYPE_HOME = 1, TYPE_WORK = 2, TYPE_FAV_FIRST = 3, TYPE_FAV_LAST = 5;

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static Place home(Context c) { return one(c, HOME); }

    static Place work(Context c) { return one(c, WORK); }

    static List<Place> favorites(Context c) {
        List<Place> out = new ArrayList<Place>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString(FAV, "[]"));
            for (int i = 0; i < a.length(); i++) {
                Place p = Place.from(a.optJSONObject(i));
                if (p != null) out.add(p);
            }
        } catch (Exception ignored) {}
        return out;
    }

    private static Place one(Context c, String key) {
        try {
            String s = prefs(c).getString(key, null);
            return s == null ? null : Place.from(new JSONObject(s));
        } catch (Exception e) {
            return null;
        }
    }

    /** 화면이 보이는 동안 순정 쪽 값을 읽고, 바뀌면 changed를 부른다(메인 스레드). */
    static final class Watch {
        private static final long SETTLE_MS = 400;   // 순정은 한 건씩 넣으므로 잠잠해진 뒤에 한 번만 읽는다
        private final Context app;
        private final Runnable changed;
        private final Handler main = new Handler(Looper.getMainLooper());
        private boolean stopped;
        private final Runnable read = new Runnable() {
            @Override public void run() {
                new Thread("stock-places") {
                    @Override public void run() {
                        if (!refresh(app)) return;
                        main.post(new Runnable() { @Override public void run() { if (!stopped) changed.run(); } });
                    }
                }.start();
            }
        };
        private final ContentObserver observer = new ContentObserver(main) {
            @Override public void onChange(boolean self) {
                main.removeCallbacks(read);
                main.postDelayed(read, SETTLE_MS);
            }
        };

        Watch(Context c, Runnable changed) {
            app = c.getApplicationContext();
            this.changed = changed;
            try { app.getContentResolver().registerContentObserver(POINTS, true, observer); } catch (Throwable t) { Log.w(StockNavi.TAG, "stock places: " + t); }
            main.post(read);
        }

        void stop() {
            stopped = true;
            main.removeCallbacks(read);
            try { app.getContentResolver().unregisterContentObserver(observer); } catch (Throwable ignored) {}
        }
    }

    /** 순정 값을 읽어 보관한다. 보관한 값이 바뀌었으면 true. */
    private static synchronized boolean refresh(Context c) {
        Place home = null, work = null;
        List<Place> favs = new ArrayList<Place>();
        int rows = 0;
        Cursor q = null;
        try {
            q = c.getContentResolver().query(POINTS, null, null, null, null);
            if (q == null) { Log.w(StockNavi.TAG, "stock places: no answer"); return false; }
            int type = q.getColumnIndexOrThrow("Info_ListType"), name = q.getColumnIndexOrThrow("Info_Name"),
                    addr = q.getColumnIndexOrThrow("Info_Address"), tel = q.getColumnIndex("Info_Tel"),
                    lon = q.getColumnIndexOrThrow("Info_Longitude"), lat = q.getColumnIndexOrThrow("Info_Latitude");
            while (q.moveToNext()) {
                int t = q.getInt(type);
                if (t < TYPE_HOME || t > TYPE_FAV_LAST) continue;
                rows++;
                Place p = new Place(q.getString(name), q.getString(addr), StockNavi.deg(q.getDouble(lat), 90), StockNavi.deg(q.getDouble(lon), 180));
                if (tel >= 0) p.phone = Place.nz(q.getString(tel));
                if (!p.valid()) continue;
                if (t == TYPE_HOME) home = p;
                else if (t == TYPE_WORK) work = p;
                else favs.add(p);
            }
        } catch (Throwable t) {
            Log.w(StockNavi.TAG, "stock places: " + t);
            return false;
        } finally {
            if (q != null) q.close();
        }
        boolean keepHome = false, keepWork = false;
        if (home == null || work == null) {
            boolean[] set = registered(c);
            keepHome = home == null && set[0];
            keepWork = work == null && set[1];
        }
        SharedPreferences.Editor e = prefs(c).edit();
        boolean changed = false;
        if (!keepHome) changed |= put(c, e, HOME, home == null ? null : home.json().toString());
        if (!keepWork) changed |= put(c, e, WORK, work == null ? null : work.json().toString());
        if (rows > 0 || !(keepHome || keepWork)) {
            JSONArray a = new JSONArray();
            for (Place p : favs) a.put(p.json());
            changed |= put(c, e, FAV, a.length() == 0 ? null : a.toString());
        }
        if (changed) e.apply();
        // 이름과 주소는 기록하지 않는다.
        Log.i(StockNavi.TAG, "stock places: rows " + rows + ", home " + (home != null) + ", work " + (work != null) + ", favorites " + favs.size());
        return changed;
    }

    private static boolean put(Context c, SharedPreferences.Editor e, String key, String v) {
        String old = prefs(c).getString(key, null);
        if (v == null ? old == null : v.equals(old)) return false;
        if (v == null) e.remove(key); else e.putString(key, v);
        return true;
    }

    /** 순정 내비가 말하는 {집 등록됨, 회사 등록됨}. 알 수 없으면 등록된 것으로 보고 보관한 값을 남긴다. */
    private static boolean[] registered(Context c) {
        Cursor q = null;
        try {
            q = c.getContentResolver().query(STATE, null, null, null, null);
            if (q != null && q.moveToFirst())
                return new boolean[] {q.getInt(q.getColumnIndexOrThrow("State_Home")) != 0, q.getInt(q.getColumnIndexOrThrow("State_Office")) != 0};
        } catch (Throwable t) {
            Log.w(StockNavi.TAG, "stock state: " + t);
        } finally {
            if (q != null) q.close();
        }
        return new boolean[] {true, true};
    }
}
