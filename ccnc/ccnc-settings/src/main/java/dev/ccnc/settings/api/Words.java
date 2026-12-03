package dev.ccnc.settings.api;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

/** ccNC's own menu wording (en_US titles from ccNC's menuTree.db, assets/tree.tsv) by node id. */
public final class Words {
    private Words() {}
    private static Map<Integer, String> map;

    /** 한글판: 순정 설정 앱을 읽지 못할 때 쓰는 첫 화면 이름. LX2PE 순정 설정의 이름과 같다. */
    private static final Object[][] CATEGORIES = {
            {1002, "사운드"}, {1003, "디스플레이"}, {1004, "일반"}, {1005, "화면구성"}, {1006, "버튼"}, {1007, "사용자 프로필"},
            {1008, "기기 연결"}, {1009, "데이터/네트워크"}, {1010, "음성인식"}, {1011, "내비게이션"}, {1013, "차량"}, {1017, "블루링크"},
    };

    public static String category(int id, String title) {
        for (Object[] c : CATEGORIES) if ((Integer) c[0] == id) return (String) c[1];
        return title;
    }

    public static synchronized String get(Context c, int id, String fallback) {
        // 한글판: 순정 앱 문구나 번역된 글자가 이미 한글이면 영어 메뉴 표(tree.tsv) 대신 그대로 쓴다.
        if (fallback != null)
            for (int i = 0; i < fallback.length(); i++) if (fallback.charAt(i) >= 0xAC00 && fallback.charAt(i) <= 0xD7A3) return fallback;
        if (map == null) {
            map = new HashMap<Integer, String>();
            try {
                BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("tree.tsv"), "UTF-8"));
                String l;
                while ((l = r.readLine()) != null) {
                    String[] p = l.split("\t", -1);
                    if (p.length >= 3) try { map.put(Integer.parseInt(p[0]), p[2]); } catch (NumberFormatException ignored) { }
                }
                r.close();
            } catch (Throwable ignored) { }
        }
        String s = map.get(id);
        return s != null ? s : fallback;
    }
}
