package com.fadyelgawly.roamfix;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.Settings;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.util.Log;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Core logic: force data roaming (and optionally mobile data) on for every SIM. */
final class Roaming {
    static final String TAG = "RoamFix";
    static final String PREFS = "roamfix";
    static final String KEY_ENFORCE = "enforce";        // keep guard service running
    static final String KEY_MOBILE_DATA = "mobile_data"; // also force mobile data on
    static final String KEY_FIX_COUNT = "fix_count";
    static final String KEY_LAST_FIX = "last_fix";

    private Roaming() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean canWrite(Context c) {
        return c.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                == PackageManager.PERMISSION_GRANTED;
    }

    static boolean canReadPhone(Context c) {
        return c.checkSelfPermission("android.permission.READ_PHONE_STATE")
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Active subscription IDs (needs READ_PHONE_STATE; empty otherwise). */
    static Set<Integer> subIds(Context c) {
        Set<Integer> ids = new LinkedHashSet<Integer>();
        if (!canReadPhone(c)) return ids;
        try {
            List<SubscriptionInfo> list = SubscriptionManager.from(c).getActiveSubscriptionInfoList();
            if (list != null) for (SubscriptionInfo i : list) ids.add(i.getSubscriptionId());
        } catch (Throwable t) {
            Log.w(TAG, "subIds failed", t);
        }
        return ids;
    }

    /** Every Settings.Global key that starts with the given prefix (e.g. data_roaming, data_roaming3). */
    static Set<String> existingKeys(Context c, String prefix) {
        Set<String> keys = new LinkedHashSet<String>();
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(Settings.Global.CONTENT_URI,
                    new String[]{"name"}, "name LIKE ?", new String[]{prefix + "%"}, null);
            if (cur != null) while (cur.moveToNext()) {
                String n = cur.getString(0);
                if (n != null && n.matches(prefix + "\\d*")) keys.add(n);
            }
        } catch (Throwable t) {
            Log.w(TAG, "query failed", t);
        } finally {
            if (cur != null) cur.close();
        }
        return keys;
    }

    /** All keys we want forced to 1. */
    static Set<String> targetKeys(Context c) {
        Set<String> keys = new LinkedHashSet<String>();
        Set<Integer> subs = subIds(c);
        keys.add("data_roaming");
        keys.addAll(existingKeys(c, "data_roaming"));
        for (int id : subs) keys.add("data_roaming" + id);
        if (prefs(c).getBoolean(KEY_MOBILE_DATA, false)) {
            keys.add("mobile_data");
            keys.addAll(existingKeys(c, "mobile_data"));
            for (int id : subs) keys.add("mobile_data" + id);
        }
        return keys;
    }

    static int get(ContentResolver r, String key) {
        try { return Settings.Global.getInt(r, key, -1); } catch (Throwable t) { return -1; }
    }

    /** Sets any target key that isn't 1. Returns number of keys changed, or -1 if not permitted. */
    static synchronized int apply(Context c) {
        if (!canWrite(c)) return -1;
        ContentResolver r = c.getContentResolver();
        int changed = 0;
        for (String k : targetKeys(c)) {
            if (get(r, k) != 1) {
                try {
                    if (Settings.Global.putInt(r, k, 1)) {
                        changed++;
                        Log.i(TAG, "set " + k + "=1");
                    }
                } catch (Throwable t) {
                    Log.e(TAG, "put " + k + " failed", t);
                }
            }
        }
        if (changed > 0) {
            SharedPreferences p = prefs(c);
            p.edit().putInt(KEY_FIX_COUNT, p.getInt(KEY_FIX_COUNT, 0) + changed)
                    .putLong(KEY_LAST_FIX, System.currentTimeMillis()).apply();
        }
        return changed;
    }

    /** Human-readable status for the UI. */
    static String status(Context c) {
        ContentResolver r = c.getContentResolver();
        StringBuilder sb = new StringBuilder();
        sb.append("WRITE_SECURE_SETTINGS: ").append(canWrite(c) ? "granted" : "NOT granted").append('\n');
        sb.append("READ_PHONE_STATE: ").append(canReadPhone(c) ? "granted" : "not granted (optional)").append('\n');
        Set<Integer> subs = subIds(c);
        sb.append("Active SIM sub IDs: ").append(subs.isEmpty() ? "unknown" : subs.toString()).append('\n');
        try {
            sb.append("Default data sub: ").append(Settings.Global.getString(r, "multi_sim_data_call")).append('\n');
        } catch (Throwable ignored) {}
        sb.append('\n');
        for (String k : targetKeys(c)) sb.append(k).append(" = ").append(get(r, k)).append('\n');
        SharedPreferences p = prefs(c);
        sb.append("\nAuto-fixes so far: ").append(p.getInt(KEY_FIX_COUNT, 0));
        long last = p.getLong(KEY_LAST_FIX, 0);
        if (last > 0) sb.append("\nLast fix: ").append(new java.util.Date(last));
        return sb.toString();
    }
}
