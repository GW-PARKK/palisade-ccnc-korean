package dev.ccnc.settings.sections;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.ccnc.settings.api.Ask;
import dev.ccnc.settings.api.Category;
import dev.ccnc.settings.api.Fn;
import dev.ccnc.settings.api.Host;
import dev.ccnc.settings.api.Page;
import dev.ccnc.settings.api.Section;
import dev.ccnc.settings.sections.VehicleSectionUsm.Node;

/**
 * Vehicle (stock classId com.android.vehiclesettings.VehicleSetting). Left list = the stock Vehicle Settings
 * menus this car has (stock order and feature checks, see VehicleSectionUsm), right = their items from the stock
 * app's item table, with values read / changed through the stock app's smart-control receiver (USM path).
 * Level items (4xxxx: a volume or brightness step) are not answered by that receiver: VehicleLevel calls what the
 * stock screens call, with the steps recorded from the stock app; a level it does not know is shown read only.
 * A stock group whose children this car doesn't report is left out.
 * Only the camera settings open a stock screen (they belong to the camera unit). These are driving / safety systems: every write is the stock
 * app's own (its smart-control receiver calls USMManager), and nothing is written unless a row is tapped.
 * Writes are NOT tested on the car.
 */
public final class VehicleSection extends Section {
    @Override public String classId() { return "com.android.vehiclesettings.VehicleSetting"; }
    @Override public int treeNode() { return 1013; }
    @Override public String icon() { return "set_ic_menu_vehicle"; }

    /** Stock left-menu order (uiUtils.checkFirstViewType): DA, DM, ECO, ASD, HUD, Cluster, Climate, Seat, Light, Door, DKey, Conv. */
    private static final int[] ORDER = {3315, 3316, 3318, 3326, 3314, 3321, 3317, 3323, 3319, 3320, 3324, 3322};

    /** ccNC Driver Assistance art (guide area) per stock DA group (item key in the stock table). */
    private static final Map<Integer, String> DA_ART = new HashMap<Integer, String>();
    static {
        DA_ART.put(14, "usm_da_001");                                 // Driving Convenience
        DA_ART.put(38, "set_bg_sound_driver_assistance_warning");    // Warning Volume
        DA_ART.put(40, "set_bg_sound_driver_assistance_warning");    // Warning Method
        DA_ART.put(53, "usm_da_005_02_sedan");                        // Driving Safety
    }

    @Override public void build(Category c) {
        final VehicleSectionUsm u = VehicleSectionUsm.get(c.context());
        boolean dkDone = false;
        List<Node> menus = u.menus();
        u.prefetch(menus);
        if (!u.anyAnswer() && !menus.isEmpty()) u.awaitFirstAnswers();
        for (int minor : ORDER) {
            for (final Node m : menus) {
                if (m.minor != minor || m.minor == 3324 && dkDone) continue;
                Boolean ok = u.menuSupported(minor);
                boolean any = !VehicleFix.items(u, m).isEmpty();
                // 값을 답한 항목이 있으면 보인다. 드라이브 모드와 환경차는 이 차에 없어도 값을 답할 수 있어 순정 검사를 따른다.
                boolean strict = minor == 3316 || minor == 3318;
                if (strict ? Boolean.FALSE.equals(ok) || ok == null && !any : !any && !Boolean.TRUE.equals(ok)) continue;
                if (m.minor == 3324) { if (!any) continue; dkDone = true; }
                c.tab(title(c, u, m), new Fn.Build() {
                    @Override public void build(Page p) { fill(u, p, m); }
                });
            }
        }
    }

    private static String title(Category c, VehicleSectionUsm u, Node m) {
        switch (m.minor) {
            case 3315: return c.word(20001, m.text);
            case 3316: return c.word(21001, m.text);
            case 3318: return c.word(22001, m.text);
            case 3323: return c.word(23001, m.text);
            case 3319: return c.word(24001, m.text);
            case 3320: return c.word(25001, m.text);
            case 3324: return c.word(26001, m.text);
            case 3322: return c.word(27001, m.text);
            case 3326: return c.word(28001, m.text);
            case 3317: return c.word(29001, m.text);
            default: return m.text;
        }
    }

    /** One row per visible stock item under parent. */
    private static void fill(final VehicleSectionUsm u, Page p, Node parent) {
        u.attach(p.host());
        String art = parent.major == 3315 || parent.key == 14 || parent.key == 38 || parent.key == 40 || parent.key == 53 ? DA_ART.get(parent.key) : null;
        if (art != null) p.guide(art);
        for (final Node n : VehicleFix.items(u, parent)) {
            final int k = n.key;
            if (k >= 30000 && k < 40000) {
                int v = u.value(k);
                if (VehicleFix.readOnly(n)) { p.info(n.text, v == 1 ? "켜짐" : "꺼짐"); continue; }
                // 순정 화면과 같은 조건: 운전자 접근 시는 도어 잠금 해제 시가 켜져 있어야 고를 수 있다.
                int need = k == 30793 ? 30792 : k == 30796 ? 30795 : k == 30799 ? 30798 : 0;
                if (need > 0 && u.value(need) == 0) { p.info(n.text, "'도어 잠금 해제 시'를 켜면 선택할 수 있습니다"); continue; }
                // 순정 앱은 무드 조명 밝기를 켜기(가장 밝게)/끄기로만 받는다.
                boolean lamp = k == 30752 || k == 30808;
                // 차량이 밝기 단계를 알려 주면 순정 화면처럼 단계로 바꾼다. 켜짐 상태와 어긋나면 잘못 읽은 값이므로 쓰지 않는다.
                if (k == VehicleLevel.LAMP_ROW && u.level != null && levelNow(u, VehicleLevel.LAMP) && (u.value(VehicleLevel.LAMP) == 1) == (v == 0)) {
                    level(u, p, VehicleLevel.LAMP, n.text); continue;
                }
                if (k == 30967 && u.level != null && u.level.serviceMode() == 2) { p.info(n.text, v == 1 ? "켜짐" : "꺼짐"); continue; }
                p.toggle(lamp ? "실내 무드 조명 사용" : n.text, lamp ? "켜면 가장 밝은 단계로 설정됩니다" : null,
                        new Fn.Bool() { @Override public boolean get() { return u.value(k) == 1; } },
                        new Fn.SetBool() { @Override public void set(boolean on) { u.set(k, on ? 1 : 0); } });
            } else if (k >= 10000 && k < 20000) {
                u.value(k);
                if (VehicleFix.readOnly(n)) { p.info(n.text, VehicleFix.label(u, n)); continue; }
                p.drill(n.text, new Fn.Str() { @Override public String get() { u.value(k); return VehicleFix.label(u, n); } },
                        new Fn.Build() { @Override public void build(Page q) { radio(u, q, n); } });
            } else if (VehicleLevel.has(k) && u.level != null) {
                level(u, p, k, n.text);
            } else if (k >= 40000 && k < 50000) {
                // 순정 화면에서 범위를 확인하지 못한 단계는 값만 보여 준다.
                final int v = u.value(k);
                p.info(n.text, v < 0 ? null : String.valueOf(v));
            } else if (k == VehicleFix.CLUSTER_LIGHT) {
                p.drill(n.text, null, new Fn.Build() { @Override public void build(Page q) { DisplayCluster.build(q, q.context()); } });
            } else if (k < 10000) {
                p.drill(n.text, null, new Fn.Build() { @Override public void build(Page q) { fill(u, q, n); } });
            }
        }
        if (u.level == null) return;
        if (parent.key == VehicleLevel.STYLE && parent.major == 3315 && (levelNow(u, VehicleLevel.DISTANCE)
                || levelNow(u, VehicleLevel.ACCEL) || levelNow(u, VehicleLevel.REACTION)))
            p.button("초기화", new Fn.Act() {
                @Override public void run(Host h) {
                    Ask.confirm(h.activity(), "운전 스타일 초기화", "차간 거리, 가속 강도, 반응 속도를 차량 기본값으로 되돌립니다.", "초기화", new Runnable() {
                        @Override public void run() { u.level.reset(); }
                    });
                }
            });
        if (parent.key == VehicleLevel.SERVICE) service(u, p);
        // 카메라 설정은 차량의 카메라 장치를 직접 다뤄 순정 앱만 바꿀 수 있다: 순정의 그 화면만 연다.
        final android.content.Intent cam = parent.key == 10083 ? u.camera() : null;
        if (cam != null) p.button("카메라 설정 (순정 화면 열기)", new Fn.Act() {
            @Override public void run(Host h) { h.start(cam); }
        });
        if (parent.key == VehicleLevel.HUD) p.watch(new Fn.SetBool() {
            @Override public void set(boolean open) { u.level.adjust(open); }
        });
    }

    private static boolean levelNow(VehicleSectionUsm u, int key) { return VehicleLevel.level(key, u.value(key)); }

    /** 단계 항목. 막대는 목록을 밀다가 값이 바뀔 수 있어, 눌렀다 떼야 바뀌는 버튼을 쓴다. */
    private static void level(final VehicleSectionUsm u, Page p, final int k, String title) {
        if (k == VehicleLevel.OFFSET) title += " (km/h)";
        final int v = u.value(k);
        if (v == VehicleLevel.LOCKED) { p.info(title, "지금은 변경할 수 없습니다"); return; }
        if (!VehicleLevel.level(k, v)) { p.info(title, null); return; }
        final int[] steps = u.level.steps(k);
        String[] text = new String[steps.length];
        for (int i = 0; i < steps.length; i++) text[i] = VehicleLevel.text(k, steps[i]);
        Fn.Int get = new Fn.Int() {
            @Override public int get() { int x = u.value(k); for (int i = 0; i < steps.length; i++) if (steps[i] == x) return i; return -1; }
        };
        Fn.SetInt set = new Fn.SetInt() { @Override public void set(int i) { u.set(k, steps[i]); } };
        if (steps.length > 5) p.stepper(title, text, get, set); else p.segmented(title, text, get, set);
        if (k == VehicleLevel.OFFSET) p.note("표시된 제한속도에 오프셋을 반영한 속도를 기준으로 경고하고 주행속도를 조절합니다.");
    }

    /** 서비스 시기 알림의 남은 거리·기간과 설정(순정 화면의 조건과 범위). */
    private static void service(final VehicleSectionUsm u, Page p) {
        final VehicleLevel s = u.level;
        int mode = s.serviceMode();
        if (mode == 0) return;
        boolean on = s.serviceOn(), edit = mode == 1 && on;
        p.info("남은 거리", on ? s.distanceLeft() : "-");
        p.info("남은 기간", on ? s.daysLeft() : "-");
        if (!edit) return;
        final String range = "200 ~ " + s.distanceMax() * 100 + " " + s.unit() + ", 100 단위";
        p.value("알림 거리 설정", new Fn.Str() { @Override public String get() { return range; } }, new Fn.Act() {
            @Override public void run(final Host h) {
                Ask.number(h.activity(), "알림 거리 (" + range + ")", 5, new Ask.Text() {
                    @Override public void onText(String t) {
                        int v = number(t);
                        if (v < 200 || v > s.distanceMax() * 100 || v % 100 != 0) wrong(h, range); else s.serviceDistance(v / 100);
                    }
                });
            }
        });
        p.value("알림 기간 설정", new Fn.Str() { @Override public String get() { return "0 ~ 99개월"; } }, new Fn.Act() {
            @Override public void run(final Host h) {
                Ask.number(h.activity(), "알림 기간 (0 ~ 99개월)", 2, new Ask.Text() {
                    @Override public void onText(String t) { int v = number(t); if (v < 0 || v > 99) wrong(h, "0 ~ 99개월"); else s.serviceMonths(v); }
                });
            }
        });
        p.button("초기화", new Fn.Act() {
            @Override public void run(Host h) {
                Ask.confirm(h.activity(), "서비스 시기 알림 초기화", "서비스 점검을 받도록 알려주는 거리와 기간을 초기화하시겠습니까?", "초기화", new Runnable() {
                    @Override public void run() { s.serviceReset(); }
                });
            }
        });
    }

    private static int number(String t) { try { return Integer.parseInt(t); } catch (NumberFormatException e) { return -1; } }

    private static void wrong(Host h, String range) {
        android.widget.Toast.makeText(h.activity(), range + " 범위로 입력해 주세요", android.widget.Toast.LENGTH_SHORT).show();
    }

    /** 선택지 화면: 이 차에 맞는 선택지와, 순정 화면처럼 그 아래에 함께 있는 하위 항목. */
    private static void radio(final VehicleSectionUsm u, Page p, Node n) {
        final int k = n.key;
        final List<Node> opts = VehicleFix.options(u, n);
        if (!opts.isEmpty()) {
            String[] labels = new String[opts.size()];
            for (int i = 0; i < labels.length; i++) labels[i] = opts.get(i).text;
            p.radios(labels,
                    new Fn.Int() { @Override public int get() {
                        int v = u.value(k);
                        for (int i = 0; i < opts.size(); i++) if (opts.get(i).key == v) return i;
                        return -1;
                    } },
                    new Fn.SetInt() { @Override public void set(int i) { if (i >= 0 && i < opts.size()) u.set(k, opts.get(i).key); } });
        }
        fill(u, p, n);
    }
}
