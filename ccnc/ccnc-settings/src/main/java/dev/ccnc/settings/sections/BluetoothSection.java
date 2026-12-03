package dev.ccnc.settings.sections;

import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;

import dev.ccnc.settings.api.Ask;
import dev.ccnc.settings.api.Car;
import dev.ccnc.settings.api.Category;
import dev.ccnc.settings.api.Fn;
import dev.ccnc.settings.api.Host;
import dev.ccnc.settings.api.Page;
import dev.ccnc.settings.api.Scontrol;
import dev.ccnc.settings.api.Section;

/**
 * Bluetooth (stock classId com.android.settings.bt, shown by the stock hub when Utils.usedBluetoothSetting()).
 *   Bluetooth Connections          paired devices: connect / disconnect / delete / add new ({@link BluetoothSectionDevices})
 *   Message Notification           the stock BtSettings smart-control key 30004 (type 2: SearchReceiver -> iO.a(bool, ctx),
 *                                  the stock write into its contacts_bt profile table); shown only when the stock app answers
 *   Bluetooth System Information   Vehicle Name = BluetoothAdapter.getName() / setName() (stock gG; BLUETOOTH_ADMIN)
 * 한글판: LX2PE의 순정 앱(SearchReceiver)은 다음 키에도 답하므로 화면에 넣는다. 순정 앱은 값을 늘 답하므로(연결이 없어도 0)
 * 순정 화면과 같은 조건을 여기서 확인한다.
 *   Message Filter   30006  한국형, 핸즈프리 연결 중. 번호·문구 편집은 순정 화면(MessageSettings)을 연다.
 *   Privacy Mode     30019  1 켬, 0 끔. 순정 화면(BluetoothPrivacyMode)은 핸즈프리 연결이 끊기면 닫히므로 연결 중에만 바꾼다.
 *   Bluetooth Audio Switching  30032  1 휴대폰에서 전환 허용, 0 허용 안 함. 블루투스 오디오 연결 중.
 * 자동 회신 메시지, 블루투스 초기화는 순정 기기 연결 화면을 연다.
 */
public final class BluetoothSection extends Section {
    @Override public String classId() { return "com.android.settings.bt"; }
    @Override public int treeNode() { return -1; }
    @Override public String icon() { return "set_ic_menu_bt"; }

    static final String PKG = "com.android.btsettings";
    static final int K_MESSAGE_NOTI = 30004, K_FILTER = 30006, K_PRIVACY = 30019, K_SWITCH = 30032;

    @Override public void build(Category c) {
        c.tab("Bluetooth Connections", new Fn.Build() {
            @Override public void build(Page p) { BluetoothSectionDevices.addRows(p); }
        });
        extras(c);
    }

    /** The tabs after the device list (also used by Device Connections, which holds them in ccNC's own tree). */
    static void extras(Category c) {
        final Context x = c.context();
        final Scontrol sc = Scontrol.of(x, PKG, 2);
        sc.prefetch(K_MESSAGE_NOTI, K_FILTER, K_PRIVACY, K_SWITCH);
        if (!sc.anyAnswer()) sc.await(800);
        if (sc.has(K_MESSAGE_NOTI) || sc.has(K_FILTER)) c.tab(c.word(7004, "Message Notification"), new Fn.Build() {
            @Override public void build(Page p) {
                sc.attach(p.host());
                sc.check(p, K_MESSAGE_NOTI, p.word(7005, "Message Notification"));
                if (!sc.has(K_FILTER) || Car.propInt("ro.product.opt.stepofspec", 0) < 45) return;
                if (!BluetoothSectionDevices.handsFree(x)) { p.note("Connect a hands-free phone to set the message filter."); return; }
                sc.check(p, K_FILTER, Car.str(x, PKG, "spam_filter", "Message Filter"));
                p.activity(Car.str(x, PKG, "messages_filter_settings", "Message Filter Settings"),
                        new Intent("android.bluetooth.messagesettings.action.LAUNCH").setPackage(PKG));
            }
        });
        if (sc.has(K_PRIVACY)) c.tab(Car.str(x, PKG, "bt_privacy_mode_title", "Privacy Mode"), new Fn.Build() {
            @Override public void build(Page p) {
                sc.attach(p.host());
                boolean phone = BluetoothSectionDevices.handsFree(x);
                p.toggle(Car.str(x, PKG, "bt_privacy_mode", "Privacy Mode"), phone ? null : "Available while a hands-free phone is connected.",
                        new Fn.Bool() { @Override public boolean get() { return sc.value(K_PRIVACY) == 1; } },
                        new Fn.SetBool() { @Override public void set(boolean on) { if (BluetoothSectionDevices.handsFree(x)) sc.set(K_PRIVACY, on ? 1 : 0); } })
                        .enabled(phone);
                p.note(Car.str(x, PKG, "bt_privacy_no_passenger_boarding_info", "The phone book and other private information are not shown on the screen."));
            }
        });
        if (sc.has(K_SWITCH) && Car.step(60)) c.tab(Car.str(x, PKG, "switching_bta_mode", "Bluetooth Audio Switching"), new Fn.Build() {
            @Override public void build(Page p) {
                sc.attach(p.host());
                p.radios(new String[] {Car.str(x, PKG, "switchable_bta_mode_text", "Allow from Phone"), Car.str(x, PKG, "unswitchable_bta_mode_text", "Do Not Allow from Phone")},
                        new String[] {Car.str(x, PKG, "switchable_bta_mode_sub_text", "Playing media on the phone starts Bluetooth audio in the car."),
                                Car.str(x, PKG, "unswitchable_bta_mode_sub_text", "Bluetooth audio is started only from the car.")},
                        new Fn.Int() { @Override public int get() { return sc.value(K_SWITCH) == 1 ? 0 : 1; } },
                        new Fn.SetInt() { @Override public void set(int i) { sc.set(K_SWITCH, i == 0 ? 1 : 0); } });
            }
        });
        c.tab(c.word(7047, "Bluetooth System Information"), new Fn.Build() {
            @Override public void build(Page p) {
                if (dev.ccnc.settings.api.Demo.on()) { // emulator demo: the name lives in memory
                    p.value(p.word(7048, "Vehicle Name"), new Fn.Str() {
                        @Override public String get() { return dev.ccnc.settings.api.Demo.getStr("bt.name", "Demo Vehicle"); }
                    }, new Fn.Act() {
                        @Override public void run(final Host h) {
                            Ask.text(h.activity(), "Vehicle Name", dev.ccnc.settings.api.Demo.getStr("bt.name", "Demo Vehicle"), false, 32, new Ask.Text() {
                                @Override public void onText(String v) { if (v.length() > 0) { dev.ccnc.settings.api.Demo.put("bt.name", v); h.refresh(); } }
                            });
                        }
                    });
                    p.info("Bluetooth Address", "00:00:00:00:00:00");
                    return;
                }
                final BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                if (a == null) { p.note("Not available on this unit."); return; }
                p.value(p.word(7048, "Vehicle Name"), new Fn.Str() {
                    @Override public String get() { try { return a.getName(); } catch (Throwable t) { return null; } }
                }, new Fn.Act() {
                    @Override public void run(final Host h) {
                        String cur = null;
                        try { cur = a.getName(); } catch (Throwable ignored) { }
                        Ask.text(h.activity(), "Vehicle Name", cur, false, 32, new Ask.Text() {
                            @Override public void onText(String v) {
                                if (v.length() == 0) return;
                                try { a.setName(v); } catch (Throwable ignored) { }
                                new android.os.Handler().postDelayed(new Runnable() { @Override public void run() { h.refresh(); } }, 500);
                            }
                        });
                    }
                });
                String addr = null;
                try { addr = a.getAddress(); } catch (Throwable ignored) { }
                if (addr != null) p.info("Bluetooth Address", addr);
                p.note("Auto reply messages and the Bluetooth reset are on the stock screen.");
                p.activity("Open Stock Screen", new Intent().setClassName("com.daudio.app.phoneprojection",
                        "com.daudio.app.phoneprojection.settings.ui.DeviceConnectionSettings"));
            }
        });
    }
}
