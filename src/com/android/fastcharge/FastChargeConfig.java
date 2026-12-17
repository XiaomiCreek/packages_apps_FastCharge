/*
 * SPDX-FileCopyrightText: 2025 kenway214
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.UserHandle;
import android.util.Log;
import androidx.preference.PreferenceManager;
import com.android.fastcharge.utils.FileUtils;

public class FastChargeConfig {

    private static final String TAG = "FastCharge";
    private static FastChargeConfig instance = null;

    public static FastChargeConfig getInstance(Context context) {
        if (instance == null) {
            instance = new FastChargeConfig(context.getApplicationContext());
        }
        return instance;
    }

    public static final String FASTCHARGE_KEY = "wired_charging_mode";
    public static final String BYPASS_KEY = "battery_bypass";

    public static final String FASTCHARGE_PATH = "/sys/class/power_supply/battery/charge_control_limit";
    private static final String BYPASS_PATH_PRIMARY = "/sys/class/power_supply/battery/smart_chg";
    private static final String BYPASS_PATH_FALLBACK = "/sys/class/qcom-battery/smart_chg";

    public static final String MODE_SLOW = "12";
    public static final String MODE_FAST = "9";
    public static final String MODE_SUPER_FAST = "0";

    // smart_chg hex encoding in main_chg.ko:
    // store: bit 0 = en_ret, bits 1..15 = func_type bitmask (bit 1 -> func_type 1), bits 16..31 = smart_soc
    // 0x3 enables func_type 1 (CHG_NAVIGATION_VOTER) at smart_soc=0 -> TOTAL_FCC=0 while USB power-path stays on
    // 0x2 disables func_type 1 and unvotes CHG_NAVIGATION_VOTER
    // show: outputs active func_type bitmask in decimal (bit 1 = 0x2 when bypass is active, bit 0 is always 0)
    public static final String BYPASS_ENABLE_VALUE = "3";
    public static final String BYPASS_DISABLE_VALUE = "2";
    private static final int BYPASS_STATUS_BIT = 1 << 1;

    public static final String ACTION_FAST_CHARGE_SERVICE_CHANGED = "com.android.fastcharge.FAST_CHARGE_SERVICE_CHANGED";
    public static final String EXTRA_FAST_CHARGE_MODE = "fastchargingmode";
    public static final String EXTRA_BYPASS_ENABLED = "bypassenabled";

    private FastChargeConfig(Context context) {
    }

    public String getFastChargePath() {
        return FASTCHARGE_PATH;
    }

    public String getBypassPath() {
        if (FileUtils.fileExists(BYPASS_PATH_PRIMARY)) {
            return BYPASS_PATH_PRIMARY;
        }
        if (FileUtils.fileExists(BYPASS_PATH_FALLBACK)) {
            return BYPASS_PATH_FALLBACK;
        }
        return null;
    }

    public boolean isFastChargeSupported() {
        return FileUtils.fileExists(FASTCHARGE_PATH);
    }

    public boolean isBypassSupported() {
        return getBypassPath() != null;
    }

    public String getCurrentMode(Context context) {
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(context);
        String savedMode = sharedPrefs.getString(FASTCHARGE_KEY, MODE_SUPER_FAST);
        if (MODE_SLOW.equals(savedMode) || MODE_FAST.equals(savedMode) || MODE_SUPER_FAST.equals(savedMode)) {
            return savedMode;
        }
        return MODE_SUPER_FAST;
    }

    public boolean isBypassEnabled(Context context) {
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPrefs.getBoolean(BYPASS_KEY, false);
    }

    public boolean isBypassNodeActive() {
        String path = getBypassPath();
        if (path == null) {
            return false;
        }
        String raw = FileUtils.readOneLine(path);
        if (raw == null) {
            return false;
        }
        try {
            int status = Integer.parseInt(raw.trim());
            return (status & BYPASS_STATUS_BIT) != 0;
        } catch (NumberFormatException e) {
            Log.w(TAG, "Unexpected smart_chg value: " + raw, e);
            return false;
        }
    }

    public void setChargingMode(Context context, String mode) {
        if (!MODE_SLOW.equals(mode) && !MODE_FAST.equals(mode) && !MODE_SUPER_FAST.equals(mode)) {
            mode = MODE_SUPER_FAST;
        }
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putString(FASTCHARGE_KEY, mode)
                .commit();
        ensureServiceRunning(context);
        applyState(context, "mode_change");
        notifyStateChanged(context);
    }

    public void setBypassEnabled(Context context, boolean enabled) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putBoolean(BYPASS_KEY, enabled)
                .commit();
        ensureServiceRunning(context);
        applyState(context, "bypass_change");
        notifyStateChanged(context);
    }

    public void applyState(Context context, String reason) {
        boolean bypassEnabled = isBypassEnabled(context);
        String bypassPath = getBypassPath();
        if (bypassPath != null) {
            boolean nodeActive = isBypassNodeActive();
            boolean explicitBypassChange = "bypass_change".equals(reason);
            if (bypassEnabled && (!nodeActive || explicitBypassChange)) {
                if (!FileUtils.writeLine(bypassPath, BYPASS_ENABLE_VALUE)) {
                    Log.e(TAG, "Failed to enable battery bypass [" + reason + "]");
                } else {
                    Log.d(TAG, "Enabled battery bypass [" + reason + "]");
                }
            } else if (!bypassEnabled && (nodeActive || explicitBypassChange)) {
                if (!FileUtils.writeLine(bypassPath, BYPASS_DISABLE_VALUE)) {
                    Log.e(TAG, "Failed to disable battery bypass [" + reason + "]");
                } else {
                    Log.d(TAG, "Disabled battery bypass [" + reason + "]");
                }
            }
        }

        if (bypassEnabled) {
            return;
        }

        if (isFastChargeSupported()) {
            String desiredMode = getCurrentMode(context);
            String current = FileUtils.readOneLine(FASTCHARGE_PATH);
            if (current == null || !desiredMode.equals(current.trim())) {
                if (!FileUtils.writeLine(FASTCHARGE_PATH, desiredMode)) {
                    Log.e(TAG, "Failed to write charging mode [" + reason + "]: " + desiredMode);
                } else {
                    Log.d(TAG, "Applied charging mode [" + reason + "]: " + desiredMode);
                }
            }
        }
    }

    public void ensureServiceRunning(Context context) {
        try {
            context.startService(new Intent(context, FastChargeService.class));
        } catch (Exception e) {
            Log.w(TAG, "Failed to start FastChargeService", e);
        }
    }

    public void notifyStateChanged(Context context) {
        Intent intent = new Intent(ACTION_FAST_CHARGE_SERVICE_CHANGED);
        intent.setPackage(context.getPackageName());
        intent.putExtra(EXTRA_FAST_CHARGE_MODE, getCurrentMode(context));
        intent.putExtra(EXTRA_BYPASS_ENABLED, isBypassEnabled(context));
        intent.setFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY);
        context.sendBroadcastAsUser(intent, UserHandle.CURRENT);
    }
}
