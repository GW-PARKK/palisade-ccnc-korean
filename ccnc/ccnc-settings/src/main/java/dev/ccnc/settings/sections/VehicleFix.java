package dev.ccnc.settings.sections;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import dev.ccnc.settings.sections.VehicleSectionUsm.Node;

/**
 * 더 뉴 팰리세이드(LX2PE, 펌웨어 260902)의 순정 차량 설정 표를 실제 순정 화면과 같게 맞추는 교정.
 * 근거: 순정 표의 화면 경로(ko_KR_desc), 순정 앱의 값 읽기/쓰기 코드, 실차 메뉴 동영상.
 */
final class VehicleFix {
    private VehicleFix() { }

    /** 순정 표의 상위 번호가 자기 자신이거나 시트(650)로만 적힌 항목: {항목, 화면에서의 실제 상위 묶음}. */
    private static final int[][] PARENT = {
            {706, 705}, {10710, 709}, {30714, 709}, {30715, 709},
            {791, 750}, {30792, 791}, {30793, 791},
            {794, 750}, {30795, 794}, {30796, 794},
            {797, 750}, {30798, 797}, {30799, 797}};

    /** 같은 번호에 트렁크/테일게이트 이름이 함께 있는 항목: 뒤에 나오는 테일게이트 이름을 쓴다. */
    private static final int[] LAST_NAME = {10873, 10876};

    /** 순정 앱이 사양과 상관없이 값을 답하지만 이 차의 순정 화면에는 없는 항목. */
    private static final int[] NOT_ON_CAR = {10405, 10446, 30049};

    /** 순정 앱이 같은 값으로 처리하는 선택지 쌍: {이 차에서 쓰는 이름, 다른 사양의 이름}. */
    private static final int[][] ALIAS = {{20853, 20854}, {20857, 20858}, {20879, 20882}};

    /** 한 항목에 사양별 선택지 세트가 섞여 있는 경우: 현재 값이 들어 있는 세트만 보인다. */
    private static final int[][] SETS = {
            {10502, 20504, 20507}, {10502, 20547, 20550}, {10502, 20551, 20553},
            {10753, 20762, 20771}, {10753, 20754, 20760}, {10753, 20773, 20778},
            {10803, 20804, 20807}};

    /** 클러스터의 화면 밝기: 순정은 디스플레이 설정의 클러스터/스위치 조명 화면을 연다. */
    static final int CLUSTER_LIGHT = 501;

    /** 값만 보여 줄 항목: 신체 정보(바꾸면 시트가 움직일 수 있음), 순정 앱에 쓰기 처리가 없는 항목. */
    private static final int[] READ_ONLY = {10676, 10689, 10693, 30610, 30611};

    private static boolean in(int[] a, int k) { for (int x : a) if (x == k) return true; return false; }

    /** 순정 표를 읽은 직후, 트리를 만들기 전에 부른다. */
    static void rows(List<Node> all, int rootMajor) {
        Map<Integer, Integer> parent = new HashMap<Integer, Integer>();
        for (int[] p : PARENT) parent.put(p[0], p[1]);
        Map<Integer, String> last = new HashMap<Integer, String>();
        String asd = null;
        for (Iterator<Node> it = all.iterator(); it.hasNext();) {
            Node n = it.next();
            if (in(NOT_ON_CAR, n.key)) { it.remove(); continue; }
            // 10400은 왼쪽 메뉴이면서 같은 번호의 항목이기도 해서, 항목 쪽을 두면 하위 항목이 메뉴에서 떨어져 나간다.
            if (n.key == 10400 && n.major != rootMajor) { asd = n.text; it.remove(); continue; }
            if (parent.containsKey(n.key)) n.parent = parent.get(n.key);
            if (in(LAST_NAME, n.key)) last.put(n.key, n.text);
        }
        // 순정 화면 순서는 차간 거리, 가속 강도, 반응 속도이고 순정 표는 뒤의 둘이 바뀌어 있다.
        Node accel = null, reaction = null;
        for (Node n : all) {
            if (n.key == VehicleLevel.ACCEL && accel == null) accel = n;
            if (n.key == VehicleLevel.REACTION && reaction == null) reaction = n;
        }
        if (accel != null && reaction != null && accel.id > reaction.id) { long i = accel.id; accel.id = reaction.id; reaction.id = i; }
        for (Node n : all) {
            if (last.containsKey(n.key)) n.text = last.get(n.key);
            if (n.key == 10400 && asd != null) n.text = asd;
            if (n.key == VehicleLevel.HUD_TILT && "회전".equals(n.text)) n.text = "기울기"; // 순정 화면의 글자
        }
    }

    /** 트리를 만든 뒤: 순정 화면은 '열선/통풍 편의'(705)를 시트와 공조 양쪽에 보여 준다. */
    static void tree(List<Node> menus) {
        Node climate = null, heat = null;
        for (Node m : menus) {
            if (m.key == 600) climate = m;
            if (m.key == 650) for (Node k : m.kids) if (k.key == 705) heat = k;
        }
        if (climate != null && heat != null && !climate.kids.contains(heat)) climate.kids.add(heat);
    }

    static boolean readOnly(Node n) { return in(READ_ONLY, n.key); }

    /** 1xxxx 항목에서 이 차에 맞는 선택지. 값을 모르면 비어 있다. */
    static List<Node> options(VehicleSectionUsm u, Node n) {
        List<Node> out = new ArrayList<Node>();
        int v = u.known(n.key);
        if (v < 0) return out;
        int lo = 0, hi = 0;
        for (int[] s : SETS)
            if (s[0] == n.key && (lo == 0 || v >= s[1] && v <= s[2])) { lo = s[1]; hi = s[2]; }
        for (Node o : n.kids) {
            if (o.key < 20000 || o.key >= 30000 || lo > 0 && (o.key < lo || o.key > hi)) continue;
            boolean skip = false;
            for (int[] a : ALIAS) if (o.key == (v == a[1] ? a[0] : a[1])) skip = true;
            if (!skip) out.add(o);
        }
        return out;
    }

    /** 화면에 그릴 하위 항목(선택지 제외). */
    static List<Node> items(VehicleSectionUsm u, Node n) {
        List<Node> l = new ArrayList<Node>();
        for (Node k : n.kids) if (shown(u, k)) l.add(k);
        return l;
    }

    private static boolean shown(VehicleSectionUsm u, Node k) {
        if (k.key >= 20000 && k.key < 30000) return false;
        // 무선 충전: 후석 충전기가 있으면 전석/후석 묶음(956), 없으면 단일 항목(30968)
        if (k.key == 956 && u.known(30958) < 0 || k.key == 30968 && u.known(30958) >= 0) return false;
        // HUD가 없는 차도 영상 조정 값은 0(1단계)으로 읽힌다.
        if (k.key == VehicleLevel.HUD && u.known(30451) < 0 && u.known(10452) < 0) return false;
        if (k.key == CLUSTER_LIGHT) return DisplayCluster.ok(u.app);
        if (k.key >= 30000) return u.leafOk(k);
        return k.key >= 10000 && !options(u, k).isEmpty() || !items(u, k).isEmpty();
    }

    /** 1xxxx 항목의 현재 선택 이름. 무드 조명의 사용자 색상은 선택지가 아닌 번호로 온다. */
    static String label(VehicleSectionUsm u, Node n) {
        int v = u.known(n.key);
        for (Node o : n.kids) if (o.key == v) return o.text;
        return n.key == 10753 && (v == 761 || v == 772 || v == 779) ? "사용자 색상" : null;
    }
}
