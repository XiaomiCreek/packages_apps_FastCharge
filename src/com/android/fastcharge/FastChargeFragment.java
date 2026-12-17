/*
 * SPDX-FileCopyrightText: 2025 kenway214
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settingslib.widget.SettingsBasePreferenceFragment;

public class FastChargeFragment extends SettingsBasePreferenceFragment implements
        Preference.OnPreferenceChangeListener {

    private ListPreference mChargingModePreference;
    private SwitchPreferenceCompat mBypassPreference;
    private FastChargeConfig mConfig;
    private boolean mInternalModeChange = false;

    private final BroadcastReceiver mServiceStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (FastChargeConfig.ACTION_FAST_CHARGE_SERVICE_CHANGED.equals(intent.getAction())) {
                if (mInternalModeChange) {
                    mInternalModeChange = false;
                    return;
                }
                refreshPreferences();
            }
        }
    };

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.fastcharge_settings, rootKey);
        mConfig = FastChargeConfig.getInstance(getContext());
        mChargingModePreference = findPreference(FastChargeConfig.FASTCHARGE_KEY);
        mBypassPreference = findPreference(FastChargeConfig.BYPASS_KEY);

        if (mChargingModePreference != null) {
            mChargingModePreference.setOnPreferenceChangeListener(this);
        }
        if (mBypassPreference != null) {
            mBypassPreference.setOnPreferenceChangeListener(this);
        }

        refreshPreferences();

        IntentFilter filter = new IntentFilter(FastChargeConfig.ACTION_FAST_CHARGE_SERVICE_CHANGED);
        getContext().registerReceiver(mServiceStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshPreferences();
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        Context context = getContext();
        if (context == null) {
            return false;
        }
        String key = preference.getKey();
        if (FastChargeConfig.FASTCHARGE_KEY.equals(key)) {
            mInternalModeChange = true;
            mConfig.setChargingMode(context, (String) newValue);
            refreshPreferences();
            return true;
        } else if (FastChargeConfig.BYPASS_KEY.equals(key)) {
            mInternalModeChange = true;
            mConfig.setBypassEnabled(context, (Boolean) newValue);
            refreshPreferences();
            return true;
        }
        return false;
    }

    private void refreshPreferences() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        boolean bypassSupported = mConfig.isBypassSupported();
        boolean bypassEnabled = bypassSupported && mConfig.isBypassEnabled(context);

        if (mBypassPreference != null) {
            mBypassPreference.setEnabled(bypassSupported);
            mBypassPreference.setChecked(bypassEnabled);
            mBypassPreference.setSummary(bypassSupported
                    ? R.string.battery_bypass_summary
                    : R.string.battery_bypass_not_supported);
        }

        if (mChargingModePreference != null) {
            boolean fcSupported = mConfig.isFastChargeSupported();
            String currentMode = mConfig.getCurrentMode(context);
            mChargingModePreference.setValue(currentMode);
            mChargingModePreference.setEnabled(fcSupported && !bypassEnabled);
            if (!fcSupported) {
                mChargingModePreference.setSummary(R.string.wired_charging_mode_not_supported);
            } else if (bypassEnabled) {
                mChargingModePreference.setSummary(R.string.wired_charging_mode_bypass_active);
            } else {
                updateSummary(currentMode);
            }
        }
    }

    private void updateSummary(String mode) {
        if (mChargingModePreference == null) return;

        int summaryRes;
        switch (mode) {
            case FastChargeConfig.MODE_SLOW:
                summaryRes = R.string.charging_mode_slow;
                break;
            case FastChargeConfig.MODE_FAST:
                summaryRes = R.string.charging_mode_fast;
                break;
            case FastChargeConfig.MODE_SUPER_FAST:
            default:
                summaryRes = R.string.charging_mode_super_fast;
                break;
        }
        mChargingModePreference.setSummary(summaryRes);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Context context = getContext();
        if (context != null) {
            context.unregisterReceiver(mServiceStateReceiver);
        }
    }
}