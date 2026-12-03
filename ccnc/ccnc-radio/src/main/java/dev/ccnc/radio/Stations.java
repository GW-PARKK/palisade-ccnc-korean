package dev.ccnc.radio;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * 한글판: 한국형 순정 라디오(com.hkmc.av.app.radioge)가 가진 방송국 목록. 순정 앱이 차의 위치에 맞춰 골라 둔,
 * 지금 들을 수 있는 방송의 주파수와 이름이다. 읽기만 한다. 순정 앱이 없거나 위치를 아직 모르면 빈 목록이다.
 */
final class Stations {
    private Stations() {}

    private static final String AUTHORITY = "content://com.hkmc.av.app.radioge/";

    static List<Radio.Preset> load(Context c) {
        List<Radio.Preset> out = new ArrayList<Radio.Preset>();
        read(c, "fm_audible_stations", Radio.KIND_FM, out);
        read(c, "am_audible_stations", Radio.KIND_AM, out);
        Log.i(HkmcBackend.TAG, "stations " + out.size());
        return out;
    }

    private static void read(Context c, String table, int kind, List<Radio.Preset> out) {
        Cursor q = null;
        try {
            q = c.getContentResolver().query(Uri.parse(AUTHORITY + table), null, null, null, null);
            if (q == null) return;
            // 열 순서: region_priority, frequency, 한글 이름 [지역], 영문 이름 [지역], region2_cd. 이름 열 둘은 이름이 같아 번호로 읽는다.
            int f = q.getColumnIndex("frequency");
            if (f < 0 || q.getColumnCount() <= f + 1) return;
            while (q.moveToNext()) {
                int u = units(kind, q.getString(f));
                String n = q.getString(f + 1);
                if (u <= 0 || n == null || n.trim().isEmpty()) continue;
                Radio.Preset p = new Radio.Preset();
                p.kind = kind; p.value = u; p.name = n.trim(); p.stock = true;
                out.add(p);
            }
        } catch (Throwable t) {
            Log.i(HkmcBackend.TAG, "no station list " + table + ": " + t);
        } finally {
            if (q != null) try { q.close(); } catch (Throwable ignored) { }
        }
    }

    /** "97.7", "977", "9770", "97700" 어느 꼴이든 다이얼 단위(FM 0.01MHz, AM kHz)로. 모르면 0. */
    static int units(int kind, String s) {
        float v;
        try { v = Float.parseFloat(s.trim()); } catch (Throwable t) { return 0; }
        if (v <= 0) return 0;
        if (kind == Radio.KIND_AM) return Favorites.amKhz(Math.round(v));
        return Favorites.fmUnits(v < 200 ? Math.round(v * 100) : Math.round(v));
    }
}
