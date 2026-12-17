/*
 * SPDX-FileCopyrightText: 2025 kenway214
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.fastcharge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class FastChargeTileService extends TileService {

    private FastChargeConfig mConfig;
    private boolean mInternalModeChange;

    private final BroadcastReceiver mServiceStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (mInternalModeChange) {
                mInternalModeChange = false;
                return;
            }
            updateUI();
        }
    };

    private void updateUI() {
        final Tile tile = getQsTile();
        if (tile == null) {
            return;
        }

        if (mConfig.isBypassSupported() && mConfig.isBypassEnabled(this)) {
            tile.setLabel(getString(R.string.charging_mode_bypass));
            tile.setSubtitle(getString(R.string.battery_bypass_title));
            tile.setState(Tile.STATE_ACTIVE);
            tile.updateTile();
            return;
        }

        tile.setSubtitle(getString(R.string.wired_charging_mode_title));
        String currentMode = mConfig.getCurrentMode(this);
        switch (currentMode) {
            case FastChargeConfig.MODE_SLOW:
                tile.setLabel(getString(R.string.charging_mode_slow));
                tile.setState(Tile.STATE_INACTIVE);
                break;
            case FastChargeConfig.MODE_FAST:
                tile.setLabel(getString(R.string.charging_mode_fast));
                tile.setState(Tile.STATE_ACTIVE);
                break;
            case FastChargeConfig.MODE_SUPER_FAST:
            default:
                tile.setLabel(getString(R.string.charging_mode_super_fast));
                tile.setState(Tile.STATE_ACTIVE);
                break;
        }

        tile.updateTile();
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        mConfig = FastChargeConfig.getInstance(this);

        updateUI();

        IntentFilter filter = new IntentFilter(FastChargeConfig.ACTION_FAST_CHARGE_SERVICE_CHANGED);
        registerReceiver(mServiceStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
    }

    @Override
    public void onStopListening() {
        super.onStopListening();
        unregisterReceiver(mServiceStateReceiver);
    }

    @Override
    public void onClick() {
        super.onClick();
        mInternalModeChange = true;

        boolean bypassSupported = mConfig.isBypassSupported();
        if (bypassSupported && mConfig.isBypassEnabled(this)) {
            mConfig.setBypassEnabled(this, false);
            mConfig.setChargingMode(this, FastChargeConfig.MODE_SLOW);
            updateUI();
            return;
        }

        String currentMode = mConfig.getCurrentMode(this);
        switch (currentMode) {
            case FastChargeConfig.MODE_SLOW:
                mConfig.setChargingMode(this, FastChargeConfig.MODE_FAST);
                break;
            case FastChargeConfig.MODE_FAST:
                mConfig.setChargingMode(this, FastChargeConfig.MODE_SUPER_FAST);
                break;
            case FastChargeConfig.MODE_SUPER_FAST:
            default:
                if (bypassSupported) {
                    mConfig.setBypassEnabled(this, true);
                } else {
                    mConfig.setChargingMode(this, FastChargeConfig.MODE_SLOW);
                }
                break;
        }

        updateUI();
    }
}