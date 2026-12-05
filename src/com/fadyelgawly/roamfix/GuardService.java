package com.fadyelgawly.roamfix;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.telephony.SubscriptionManager;
import android.util.Log;

/**
 * Foreground service that re-applies the roaming settings whenever anything
 * resets them (OTA, BYD system apps, SIM swap) plus a periodic safety check.
 */
public class GuardService extends Service {
    private static final long PERIOD_MS = 60_000L;
    private final Handler h = new Handler(Looper.getMainLooper());
    private ContentObserver observer;
    private SubscriptionManager.OnSubscriptionsChangedListener subListener;

    private final Runnable applyNow = new Runnable() {
        @Override public void run() { Roaming.apply(GuardService.this); }
    };
    private final Runnable periodic = new Runnable() {
        @Override public void run() {
            Roaming.apply(GuardService.this);
            h.postDelayed(this, PERIOD_MS);
        }
    };

    static void start(Context c) {
        c.startService(new Intent(c, GuardService.class));
    }

    static void stop(Context c) {
        c.stopService(new Intent(c, GuardService.class));
    }

    @Override public void onCreate() {
        super.onCreate();
        goForeground();

        observer = new ContentObserver(h) {
            @Override public void onChange(boolean selfChange, Uri uri) {
                String last = uri == null ? null : uri.getLastPathSegment();
                if (last == null || last.startsWith("data_roaming") || last.startsWith("mobile_data")) {
                    h.removeCallbacks(applyNow);
                    h.postDelayed(applyNow, 1500); // debounce
                }
            }
        };
        getContentResolver().registerContentObserver(Settings.Global.CONTENT_URI, true, observer);

        if (Roaming.canReadPhone(this)) {
            try {
                subListener = new SubscriptionManager.OnSubscriptionsChangedListener() {
                    @Override public void onSubscriptionsChanged() {
                        h.removeCallbacks(applyNow);
                        h.postDelayed(applyNow, 3000);
                    }
                };
                SubscriptionManager.from(this).addOnSubscriptionsChangedListener(subListener);
            } catch (Throwable t) {
                Log.w(Roaming.TAG, "sub listener failed", t);
            }
        }

        // Boot: SIMs may not be ready yet, so retry a few times early on.
        h.post(applyNow);
        h.postDelayed(applyNow, 15_000);
        h.postDelayed(applyNow, 45_000);
        h.postDelayed(periodic, PERIOD_MS);
    }

    private void goForeground() {
        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this)
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setContentTitle("RoamFix active")
                .setContentText("Keeping data roaming enabled")
                .setOngoing(true)
                .setContentIntent(pi)
                .build();
        try { startForeground(1, n); } catch (Throwable t) { Log.w(Roaming.TAG, "fg failed", t); }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        h.post(applyNow);
        return START_STICKY;
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        if (observer != null) getContentResolver().unregisterContentObserver(observer);
        if (subListener != null) {
            try { SubscriptionManager.from(this).removeOnSubscriptionsChangedListener(subListener); }
            catch (Throwable ignored) {}
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
