/*
 * SPDX-FileCopyrightText: 2025 Neoteric OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.fuelgauge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.PowerShareManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.core.lifecycle.LifecycleObserver;
import com.android.settingslib.core.lifecycle.events.OnStart;
import com.android.settingslib.core.lifecycle.events.OnStop;

import com.android.settingslib.widget.MainSwitchPreference;

public class BatterySharePreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener, LifecycleObserver, OnStart, OnStop {

    private static final String BATTERY_SHARE_KEY = "battery_share";
    private static final String BATTERY_SHARE_SUMMARY = "battery_share_summary";

    private final PowerManager mPowerManager;
    private final PowerShareManager mPowerShareManager;
    private final Handler mHandler = new Handler(Looper.getMainLooper());

    private final BroadcastReceiver mPowerShareReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (PowerShareManager.ACTION_POWER_SHARE_CHANGED.equals(action)) {
                if (intent.hasExtra(PowerShareManager.EXTRA_POWER_SHARE_ENABLED)) {
                    final boolean enabled = intent.getBooleanExtra(
                            PowerShareManager.EXTRA_POWER_SHARE_ENABLED, false);
                    final int seq = ++mRequestSeq;
                    mHandler.post(() -> {
                        if (mIsStarted && seq == mRequestSeq && mPreference != null) {
                            applyState(mPreference, enabled);
                        }
                    });
                } else if (mPreference != null) {
                    refreshState(mPreference);
                }
            } else if (PowerManager.ACTION_POWER_SAVE_MODE_CHANGED.equals(action)) {
                if (mPreference != null) {
                    updateState(mPreference);
                }
            } else if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
                boolean pluggedIn = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
                if (pluggedIn != mIsPluggedIn) {
                    mIsPluggedIn = pluggedIn;
                    if (mPreference != null) {
                        updateState(mPreference);
                    }
                }
            }
        }
    };

    private Preference mPreference;
    private boolean mRegisteredReceiver;
    private boolean mIsStarted;
    private boolean mIsPluggedIn;
    private int mRequestSeq;

    public BatterySharePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
        mPowerManager = context.getSystemService(PowerManager.class);
        mPowerShareManager = (PowerShareManager) context.getSystemService(Context.POWER_SHARE_SERVICE);
    }

    @Override
    public int getAvailabilityStatus() {
        return mPowerShareManager != null ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
    }

    @Override
    public void onStart() {
        mIsStarted = true;
        if (!isAvailable()) {
            return;
        }
        if (!mRegisteredReceiver) {
            IntentFilter filter = new IntentFilter();
            filter.addAction(PowerShareManager.ACTION_POWER_SHARE_CHANGED);
            filter.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
            filter.addAction(Intent.ACTION_BATTERY_CHANGED);
            Intent stickyBattery = mContext.registerReceiver(
                    mPowerShareReceiver, filter, Context.RECEIVER_EXPORTED);
            if (stickyBattery != null) {
                mIsPluggedIn = stickyBattery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            }
            mRegisteredReceiver = true;
        }
        if (mPreference != null) {
            updateState(mPreference);
        }
    }

    @Override
    public void onStop() {
        mIsStarted = false;
        if (mRegisteredReceiver) {
            mContext.unregisterReceiver(mPowerShareReceiver);
            mRegisteredReceiver = false;
        }
    }

    private boolean isPluggedIn() {
        if (mRegisteredReceiver) {
            return mIsPluggedIn;
        }
        Intent batteryStatus = mContext.registerReceiver(
                null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        mIsPluggedIn = batteryStatus != null
                && batteryStatus.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        return mIsPluggedIn;
    }

    @Override
    public void updateState(Preference preference) {
        mPreference = preference;
        if (mPowerManager.isPowerSaveMode() || isPluggedIn()) {
            mRequestSeq++;
            applyState(preference, false);
        } else {
            refreshState(preference);
        }
    }

    private void refreshState(Preference preference) {
        mRequestSeq++;
        boolean isEnabled = mPowerShareManager.isEnabled();
        applyState(preference, isEnabled);
    }

    private void applyState(Preference preference, boolean isEnabled) {
        boolean isPowerSaveMode = mPowerManager.isPowerSaveMode();
        boolean pluggedIn = isPluggedIn();
        boolean isUnavailable = isPowerSaveMode || pluggedIn;
        if (isUnavailable) {
            isEnabled = false;
        }
        if (preference.getKey().equals(BATTERY_SHARE_KEY)) {
            ((MainSwitchPreference) preference).setChecked(isEnabled);
        } else if (preference.getKey().equals(BATTERY_SHARE_SUMMARY)) {
            if (isPowerSaveMode) {
                preference.setSummary(mContext.getString(R.string.dark_ui_mode_disabled_summary_dark_theme_on));
            } else {
                String state = isEnabled
                        ? mContext.getString(R.string.battery_share_state_on)
                        : mContext.getString(R.string.battery_share_state_off);
                preference.setSummary(state);
            }
        }
        preference.setEnabled(!isUnavailable);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        boolean enabled = (Boolean) newValue;
        if (preference.getKey().equals(BATTERY_SHARE_KEY)) {
            if (enabled && (mPowerManager.isPowerSaveMode() || isPluggedIn())) {
                return false;
            }
            boolean actualState = mPowerShareManager.setEnabled(enabled);
            applyState(mPreference, actualState);
            return true;
        } else if (preference.getKey().equals(BATTERY_SHARE_SUMMARY)) {
            String state = enabled
                    ? mContext.getString(R.string.battery_share_state_on)
                    : mContext.getString(R.string.battery_share_state_off);
            preference.setSummary(state);
            return true;
        }
        return false;
    }
}
