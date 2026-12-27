package com.hadi.usagetracker;

import android.app.AppOpsManager;
import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.os.Process;
import android.os.RemoteException;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** All NetworkStatsManager queries + JSON export. No fake numbers: failures stay visible. */
public final class UsageData {

    public static final class Totals {
        public long wifiRx, wifiTx, mobileRx, mobileTx;
        public String error; // null when both queries succeeded

        public long wifiTotal() { return wifiRx + wifiTx; }
        public long mobileTotal() { return mobileRx + mobileTx; }
        public long grandTotal() { return wifiTotal() + mobileTotal(); }
    }

    public static final class AppUsage {
        public String name;
        public long rx, tx;
        public long total() { return rx + tx; }
    }

    private UsageData() {}

    public static boolean hasUsageAccess(Context ctx) {
        AppOpsManager ops = (AppOpsManager) ctx.getSystemService(Context.APP_OPS_SERVICE);
        if (ops == null) return false;
        int mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(), ctx.getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private static long startOfDay(long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private static long startOfMonth(long now, int monthOffset) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.add(Calendar.MONTH, monthOffset);
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** [start, end] for a named period. */
    public static long[] period(String name, long now) {
        switch (name) {
            case "today":
                return new long[]{startOfDay(now), now};
            case "this_month":
                return new long[]{startOfMonth(now, 0), now};
            case "previous_month":
                return new long[]{startOfMonth(now, -1), startOfMonth(now, 0)};
            case "last_7_days":
                return new long[]{startOfDay(now) - 6L * 24 * 60 * 60 * 1000, now};
            default:
                return new long[]{startOfDay(now), now};
        }
    }

    public static Totals queryTotals(Context ctx, long start, long end) {
        Totals t = new Totals();
        NetworkStatsManager nsm =
                (NetworkStatsManager) ctx.getSystemService(Context.NETWORK_STATS_SERVICE);
        if (nsm == null) {
            t.error = "NetworkStatsManager unavailable";
            return t;
        }
        StringBuilder err = new StringBuilder();
        try {
            NetworkStats.Bucket wifi = nsm.querySummaryForDevice(
                    ConnectivityManager.TYPE_WIFI, null, start, end);
            t.wifiRx = wifi.getRxBytes();
            t.wifiTx = wifi.getTxBytes();
        } catch (RemoteException | SecurityException e) {
            err.append("WiFi query failed: ").append(e.getMessage()).append(" ");
        }
        try {
            NetworkStats.Bucket mobile = nsm.querySummaryForDevice(
                    ConnectivityManager.TYPE_MOBILE, null, start, end);
            t.mobileRx = mobile.getRxBytes();
            t.mobileTx = mobile.getTxBytes();
        } catch (RemoteException | SecurityException e) {
            err.append("Mobile query failed: ").append(e.getMessage());
        }
        if (err.length() > 0) t.error = err.toString().trim();
        return t;
    }

    public static List<AppUsage> topApps(Context ctx, long start, long end, int limit) {
        Map<Integer, AppUsage> byUid = new HashMap<>();
        NetworkStatsManager nsm =
                (NetworkStatsManager) ctx.getSystemService(Context.NETWORK_STATS_SERVICE);
        if (nsm == null) return new ArrayList<>();
        int[] types = {ConnectivityManager.TYPE_WIFI, ConnectivityManager.TYPE_MOBILE};
        for (int type : types) {
            NetworkStats stats = null;
            try {
                stats = nsm.querySummary(type, null, start, end);
                NetworkStats.Bucket bucket = new NetworkStats.Bucket();
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(bucket);
                    int uid = bucket.getUid();
                    AppUsage a = byUid.get(uid);
                    if (a == null) {
                        a = new AppUsage();
                        a.name = labelForUid(ctx, uid);
                        byUid.put(uid, a);
                    }
                    a.rx += bucket.getRxBytes();
                    a.tx += bucket.getTxBytes();
                }
            } catch (RemoteException | SecurityException e) {
                // Leave this network type out; totals screen shows the device-level error.
            } finally {
                if (stats != null) stats.close();
            }
        }
        List<AppUsage> list = new ArrayList<>(byUid.values());
        Collections.sort(list, (a, b) -> Long.compare(b.total(), a.total()));
        if (list.size() > limit) list = list.subList(0, limit);
        return list;
    }

    private static String labelForUid(Context ctx, int uid) {
        if (uid == NetworkStats.Bucket.UID_REMOVED) return "Removed apps";
        if (uid == NetworkStats.Bucket.UID_TETHERING) return "Tethering / hotspot";
        PackageManager pm = ctx.getPackageManager();
        String[] pkgs = pm.getPackagesForUid(uid);
        if (pkgs == null || pkgs.length == 0) return "UID " + uid;
        try {
            ApplicationInfo info = pm.getApplicationInfo(pkgs[0], 0);
            CharSequence label = pm.getApplicationLabel(info);
            if (label != null && label.length() > 0) return label.toString();
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        return pkgs[0];
    }

    private static JSONObject totalsJson(Totals t) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("wifi_rx_bytes", t.wifiRx);
        o.put("wifi_tx_bytes", t.wifiTx);
        o.put("mobile_rx_bytes", t.mobileRx);
        o.put("mobile_tx_bytes", t.mobileTx);
        if (t.error != null) o.put("error", t.error);
        return o;
    }

    /** Writes usage-tracker.json into getExternalFilesDir(null). Returns the file or null. */
    public static File exportJson(Context ctx) {
        long now = System.currentTimeMillis();
        try {
            JSONObject root = new JSONObject();
            root.put("generated_at", new SimpleDateFormat(
                    "yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(new Date(now)));
            root.put("usage_access", hasUsageAccess(ctx));
            String[] names = {"today", "this_month", "previous_month", "last_7_days"};
            for (String name : names) {
                long[] p = period(name, now);
                root.put(name, totalsJson(queryTotals(ctx, p[0], p[1])));
            }
            long[] month = period("this_month", now);
            JSONArray apps = new JSONArray();
            for (AppUsage a : topApps(ctx, month[0], month[1], 15)) {
                JSONObject o = new JSONObject();
                o.put("name", a.name);
                o.put("rx_bytes", a.rx);
                o.put("tx_bytes", a.tx);
                o.put("total_bytes", a.total());
                apps.put(o);
            }
            root.put("top_apps_this_month", apps);

            File dir = ctx.getExternalFilesDir(null);
            if (dir == null) dir = ctx.getFilesDir();
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, "usage-tracker.json");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                fos.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
            }
            return out;
        } catch (JSONException | IOException e) {
            return null;
        }
    }

    public static String fmt(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }
}
