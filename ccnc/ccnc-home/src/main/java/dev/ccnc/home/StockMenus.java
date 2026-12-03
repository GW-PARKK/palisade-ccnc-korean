package dev.ccnc.home;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Menus of the Korean stock home that aren't launchable apps. The stock launcher (Launcher_WP3, LX2PE firmware)
 * builds them into its own menu and opens each one by a broadcast, a service or an activity with extras; this is
 * the same list with the same conditions, so a card only appears on a car whose stock home has that menu.
 *
 *   Search/Route     broadcast ACTION_NAVI_MENU            Feature com.mobis.software.navigation
 *   In-Car Payment   broadcast ACTION_NAVI_GCARPAY_LIST    MobisBuildFeature.USE_SUPPORT_ICP or Feature telematics.icp
 *   Valet Mode       broadcast LAUNCH_APPLICATION, 183     Feature telematics.valetmode, variant code 23 = 1,
 *                                                          ro.product.variant.telematics isn't OFF
 *   Notifications    broadcast LAUNCH_APPLICATION, 221     stepofspec 20 or later
 *   Rear Talk        com.android.rear_care, Type 2 or 1    RearSeatFeatureManager.getIsSupportDriverTalk
 *   Rear Quiet Mode  com.android.rear_care main screen     RearSeatFeatureManager.isSupportRearQuietMode
 *   Rear Climate     broadcast REQUEST_REAR_CLIMATE        DATC getClimateType() 4 or 5
 *   Built-in Cam     DvrsReceiverService                   persist.sys.DVRS or persist.sys.DVRS.UPDATE is 1
 *   Car-to-Home      broadcast iot.launch                  Feature telematics.homeconnect
 *   Manual           com.android.settings manual screen    stepofspec 50 or later
 *
 * Only on Korean units (com.hkmc.BuildInfo.REGION 0): other regions' homes have other lists.
 */
final class StockMenus {
    private StockMenus() {}

    private static final String TAG = "ccncStockMenus";

    private static final String LAUNCH_APPLICATION = "com.hkmc.intent.action.LAUNCH_APPLICATION", MODE = "global.mode";
    private static final String REAR = "com.android.rear_care", DVRS = "com.daudio.app.dvrs";

    /** The rear seat app's launchable screen: the stock home's Rear Quiet Mode, see {@link #QUIET}. */
    static final String REAR_MAIN = REAR + "/.RearCareModeMainActivity";

    // Card keys. Where the menu has a screen of its own the key is that screen; the launcher never starts these.
    // QUIET isn't REAR_MAIN: that one is hidden by default and stays hidden in layouts saved by earlier versions.
    static final String SEARCH = "com.mnsoft.navi/.stock.SearchMenu";
    static final String PAY = "com.mnsoft.navi/.stock.InCarPayment";
    static final String VALET = "com.hkmc.telematics.apps.valetMode/.stock.ValetMode";
    static final String NOTICE = "com.hkmc.telematics.apps.Vrm.main/.stock.Notifications";
    static final String TALK = REAR + "/.rear_talk.RearTalkType2Activity";
    static final String QUIET = REAR + "/.stock.RearQuietMode";
    static final String REAR_CLIMATE = "com.hkmc.telematics.service.apps.climate/.activities.UIRareClimate";
    static final String CAM = DVRS + "/.ui.DvrsActivity";
    static final String HOME_IOT = "com.hkmc.telematics.apps.iot/.stock.CarToHome";
    static final String MANUAL = "com.android.settings/.customviews.ManualAndDrivingTip";

    private static final String[] ALL = {SEARCH, PAY, VALET, NOTICE, TALK, QUIET, REAR_CLIMATE, CAM, HOME_IOT, MANUAL};

    /** True for a launchable screen that one of the {@code menus} already opens. */
    static boolean covers(List<String> menus, String key) {
        return menus.contains(key) || (REAR_MAIN.equals(key) && menus.contains(QUIET));
    }

    /**
     * Apps that Korean firmware carries for every car, with the feature that says this one has the hardware: the
     * stock home shows them only then (a gasoline Palisade has the EV, hybrid and rear view apps, but none of these).
     */
    private static final String[][] FITTED = {
            {"com.hkmc.daudio.app.ev3", "com.hkmc.hardware.ev"}, {"dev.ccnc.ev", "com.hkmc.hardware.ev"},
            {"com.hkmc.daudio.app.phev2", "com.hkmc.hardware.phev"}, {"dev.ccnc.phev", "com.hkmc.hardware.phev"},
            {"com.hkmc.daudio.app.hev2", "com.hkmc.hardware.hev"},
            {"com.hkmc.av.app.driverwatch", "com.mobis.hardware.driverwatch"},
    };

    static boolean notFitted(String pkg) {
        for (String[] f : FITTED) if (f[0].equals(pkg)) {
            try { return korean() && !feature(f[1]) && !(f[1].endsWith(".ev") && feature(f[1] + "2")); } catch (Throwable t) { return false; }
        }
        return false;
    }

    /** The menus this car has, in the stock order. */
    static List<String> available(Context c) {
        List<String> out = new ArrayList<String>();
        if (!korean()) return out;
        for (String k : ALL) if (has(c, k)) out.add(k);
        return out;
    }

    // ---- Conditions ----

    /** Answers from services that were up; one that isn't yet (right after boot) is asked again next time. */
    private static final Map<String, Boolean> known = new HashMap<String, Boolean>();

    private static synchronized boolean has(Context c, String key) {
        Boolean b = known.get(key);
        if (b == null) {
            try { b = ask(c, key); } catch (Throwable t) { Log.i(TAG, key + ": " + t); }
            if (b != null) known.put(key, b);
        }
        return Boolean.TRUE.equals(b);
    }

    private static Boolean ask(Context c, String key) throws Exception {
        if (key.equals(SEARCH)) return installed(c, "com.mnsoft.navi") && feature("com.mobis.software.navigation");
        if (key.equals(PAY)) return installed(c, "com.mnsoft.navi") && (icp() || feature("com.hkmc.software.telematics.icp"));
        if (key.equals(VALET)) return feature("com.hkmc.software.telematics.valetmode") && variant(23) == 1
                && !"OFF".equals(prop("ro.product.variant.telematics"));
        if (key.equals(NOTICE)) return installed(c, "com.hkmc.telematics.apps.Vrm.main") && step(20);
        if (key.equals(TALK)) {
            if (!installed(c, REAR)) return false;
            return rear(c) == null ? null : (Boolean) (talk(c, 2) || talk(c, 1));
        }
        if (key.equals(QUIET)) {
            if (!installed(c, REAR)) return false;
            Object r = rear(c);
            return r == null ? null : (Boolean) r.getClass().getMethod("isSupportRearQuietMode").invoke(r);
        }
        if (key.equals(REAR_CLIMATE)) {
            if (!installed(c, "com.hkmc.telematics.service.apps.climate")) return false;
            int t = climateType();
            return t <= 0 ? null : (Boolean) (t == 4 || t == 5);
        }
        if (key.equals(CAM)) return installed(c, DVRS) && ("1".equals(prop("persist.sys.DVRS")) || "1".equals(prop("persist.sys.DVRS.UPDATE")));
        if (key.equals(HOME_IOT)) return installed(c, "com.hkmc.telematics.apps.iot") && feature("com.hkmc.software.telematics.homeconnect");
        if (key.equals(MANUAL)) return step(50) && resolves(c, manual());
        return false;
    }

    private static boolean installed(Context c, String pkg) {
        try { c.getPackageManager().getPackageInfo(pkg, 0); return true; } catch (Exception e) { return false; }
    }

    private static boolean resolves(Context c, Intent i) { return c.getPackageManager().resolveActivity(i, 0) != null; }

    private static boolean korean() {
        try { return Class.forName("com.hkmc.BuildInfo").getField("REGION").getInt(null) == 0; }
        catch (Throwable t) { return false; }
    }

    private static boolean feature(String f) throws Exception {
        return Boolean.TRUE.equals(Class.forName("com.hkmc.Feature").getMethod("hasFeature", String.class).invoke(null, f));
    }

    private static boolean icp() {
        try { return Class.forName("com.mobis.config.MobisBuildFeature").getField("USE_SUPPORT_ICP").getBoolean(null); }
        catch (Throwable t) { return false; }
    }

    private static int variant(int n) throws Exception {
        return (Integer) Class.forName("com.hkmc.internal.device.VariantCoding").getMethod("getVariantCode", int.class).invoke(null, n);
    }

    private static String prop(String k) {
        try { return (String) Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, k); }
        catch (Throwable t) { return ""; }
    }

    private static boolean step(int n) {
        try { return Integer.parseInt(prop("ro.product.opt.stepofspec").trim()) >= n; } catch (Throwable t) { return false; }
    }

    private static Object rear(Context c) { return c.getApplicationContext().getSystemService("rearseat_feature"); }

    private static boolean talk(Context c, int type) throws Exception {
        Object r = rear(c);
        if (r == null) return false;
        int t = r.getClass().getField("TALK_TYPE" + type).getInt(null);
        return Boolean.TRUE.equals(r.getClass().getMethod("getIsSupportDriverTalk", int.class).invoke(r, t));
    }

    private static int climateType() throws Exception {
        IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "com.hkmc.micom.datc");
        if (b == null) return -1;
        Object s = Class.forName("com.hkmc.datc.IDATCService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
        return (Integer) Class.forName("com.hkmc.datc.IDATCService").getMethod("getClimateType").invoke(s);
    }

    // ---- Opening ----

    /** Why the menu can't be opened now (a toast), or null. The stock home refuses the same two on a call or recording. */
    static String refusal(Context c, String key) {
        if (!key.equals(TALK) && !key.equals(CAM)) return null;
        if (onCall(c)) return "Not available during a call";
        if (recording(c)) return "Not available while recording";
        return null;
    }

    /** Opens the menu the way the stock home does. Throws when the unit refuses. */
    static void open(Context c, String key) throws Exception {
        if (key.equals(SEARCH)) send(c, new Intent("com.hkmc.intent.action.ACTION_NAVI_MENU"));
        else if (key.equals(PAY)) send(c, new Intent("com.hkmc.intent.action.ACTION_NAVI_GCARPAY_LIST"));
        else if (key.equals(VALET)) send(c, new Intent(LAUNCH_APPLICATION).putExtra(MODE, 183));
        else if (key.equals(NOTICE)) send(c, new Intent(LAUNCH_APPLICATION).putExtra(MODE, 221));
        else if (key.equals(REAR_CLIMATE)) send(c, new Intent("com.hkmc.telematics.service.apps.climate.REQUEST_REAR_CLIMATE"));
        else if (key.equals(HOME_IOT)) send(c, new Intent("com.hkmc.telematics.iot.launch"));
        else if (key.equals(TALK)) rearCare(c, REAR + ".rear_talk.RearTalkType" + (talk(c, 2) ? 2 : 1) + "Activity");
        else if (key.equals(QUIET)) rearCare(c, REAR + ".RearCareModeMainActivity");
        else if (key.equals(MANUAL)) c.startActivity(manual());
        else if (key.equals(CAM)) {
            boolean on = "1".equals(prop("persist.sys.DVRSEnable"));
            ComponentName started = c.startService(new Intent(on ? DVRS + ".startDVRS" : DVRS + ".startService")
                    .setClassName(DVRS, DVRS + ".services.DvrsReceiverService"));
            if (started == null) throw new IllegalStateException("no DVRS service");
            // The stock home says the same while the recorder is still starting.
            if (!on) Toast.makeText(c, "Preparing Built-in Cam. Please try again later.", Toast.LENGTH_SHORT).show();
        }
    }

    private static void send(Context c, Intent i) { c.sendBroadcast(i); }

    private static void rearCare(Context c, String cls) {
        c.startActivity(new Intent().setClassName(REAR, cls)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra("restart_rearcaremode", true).putExtra("launch_by_menu_key", true));
    }

    private static Intent manual() {
        return new Intent().setClassName("com.android.settings", "com.android.settings.customviews.ManualAndDrivingTip")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("FROM", 33);
    }

    private static boolean onCall(Context c) {
        try {
            int m = ((AudioManager) c.getSystemService(Context.AUDIO_SERVICE)).getMode();
            if (m == AudioManager.MODE_RINGTONE || m == AudioManager.MODE_IN_CALL || m == AudioManager.MODE_IN_COMMUNICATION) return true;
        } catch (Throwable ignored) { }
        try {
            IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "phone");
            Object t = Class.forName("com.android.internal.telephony.ITelephony$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
            return t != null && Build.VERSION.SDK_INT < 21
                    && Boolean.FALSE.equals(Class.forName("com.android.internal.telephony.ITelephony").getMethod("isIdle").invoke(t));
        } catch (Throwable t) { return false; }
    }

    /** VoiceMemoManager.getVoiceMemoAppStatus(): 3 while recording. */
    private static boolean recording(Context c) {
        try {
            Object m = c.getApplicationContext().getSystemService("voicememo");
            return m != null && (Integer) m.getClass().getMethod("getVoiceMemoAppStatus").invoke(m) == 3;
        } catch (Throwable t) { return false; }
    }
}
