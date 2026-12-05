package com.fadyelgawly.roamfix;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Re-applies on boot / app update. Also triggerable over ADB:
 *   adb shell am broadcast -a com.fadyelgawly.roamfix.APPLY -n com.fadyelgawly.roamfix/.BootReceiver
 */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        Roaming.apply(c);
        if (Roaming.prefs(c).getBoolean(Roaming.KEY_ENFORCE, true)) {
            try { GuardService.start(c); } catch (Throwable ignored) {}
        }
    }
}
