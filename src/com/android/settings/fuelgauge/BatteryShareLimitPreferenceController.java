/*
 * SPDX-FileCopyrightText: 2026 Neoteric OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.fuelgauge;

import android.content.Context;
import android.hardware.PowerShareManager;
import android.os.PowerManager;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.SliderPreferenceController;
import com.android.settingslib.widget.SliderPreference;

public class BatteryShareLimitPreferenceController extends SliderPreferenceController {

    private final PowerManager mPowerManager;
    private final PowerShareManager mPowerShareManager;
    private final int mDefThresholdValue;

    private SliderPreference mPreference;

    public BatteryShareLimitPreferenceController(Context context, String key) {
        super(context, key);
        mPowerManager = context.getSystemService(PowerManager.class);
        mPowerShareManager = (PowerShareManager) context.getSystemService(Context.POWER_SHARE_SERVICE);
        mDefThresholdValue = mContext.getResources().getInteger(
                com.android.internal.R.integer.config_defPowerShareThreshold);
    }

    @Override
    public int getAvailabilityStatus() {
        return mPowerShareManager != null ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
        if (mPreference != null) {
            mPreference.setUpdatesContinuously(true);
            mPreference.setMax(getMax());
            mPreference.setMin(getMin());
            mPreference.setSliderIncrement(1);
            mPreference.setHapticFeedbackMode(SliderPreference.HAPTIC_FEEDBACK_MODE_ON_ENDS);
            mPreference.setValue(getSliderPosition());
            mPreference.setSummary(String.format("%d%%", getSliderPosition()));
            mPreference.setSliderStateDescription(String.format("%d%%", getSliderPosition()));
        }
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        boolean isPowerSaveMode = mPowerManager != null && mPowerManager.isPowerSaveMode();
        preference.setEnabled(!isPowerSaveMode);
        preference.setSummary(String.format("%d%%", getSliderPosition()));
        if (preference instanceof SliderPreference) {
            ((SliderPreference) preference).setSliderStateDescription(
                    String.format("%d%%", getSliderPosition()));
        }
    }

    @Override
    public int getSliderPosition() {
        int value = Settings.System.getIntForUser(mContext.getContentResolver(),
                Settings.System.POWER_SHARE_THRESHOLD, mDefThresholdValue,
                UserHandle.USER_CURRENT);
        if (value < getMin()) {
            value = getMin();
        } else if (value > getMax()) {
            value = getMax();
        }
        return value;
    }

    @Override
    public boolean setSliderPosition(int position) {
        if (position < getMin() || position > getMax()) {
            return false;
        }
        Settings.System.putIntForUser(mContext.getContentResolver(),
                Settings.System.POWER_SHARE_THRESHOLD, position, UserHandle.USER_CURRENT);
        if (mPreference != null) {
            mPreference.setSummary(String.format("%d%%", position));
            mPreference.setSliderStateDescription(String.format("%d%%", position));
        }
        return true;
    }

    @Override
    public int getMax() {
        return mContext.getResources().getInteger(R.integer.config_maxPowerShareThreshold);
    }

    @Override
    public int getMin() {
        return mContext.getResources().getInteger(R.integer.config_minPowerShareThreshold);
    }
}
