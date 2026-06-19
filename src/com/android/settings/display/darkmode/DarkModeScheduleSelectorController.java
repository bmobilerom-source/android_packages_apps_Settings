/*
 * Copyright (C) 2019 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the
 * License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the specific language governing
 * permissions and limitations under the License.
 */

package com.android.settings.display.darkmode;

import android.app.UiModeManager;
import android.content.Context;
import android.content.res.Configuration;
import android.location.LocationManager;
import android.os.PowerManager;
import android.text.TextUtils;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.display.TwilightLocationDialog;

/**
 * Controller for the dark ui schedule selector.
 */
public class DarkModeScheduleSelectorController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String VALUE_NEVER = "never";
    private static final String VALUE_CUSTOM = "custom";
    private static final String VALUE_AUTO = "auto";
    private static final String VALUE_BEDTIME = "bedtime";

    private final UiModeManager mUiModeManager;
    private final PowerManager mPowerManager;
    private final LocationManager mLocationManager;
    private final BedtimeSettings mBedtimeSettings;

    private ListPreference mPreference;
    private DarkModeSettingsFragment mFragment;

    public DarkModeScheduleSelectorController(Context context, String key) {
        this(context, key, null);
    }

    public DarkModeScheduleSelectorController(Context context, String key,
            DarkModeSettingsFragment fragment) {
        super(context, key);
        mFragment = fragment;
        mUiModeManager = context.getSystemService(UiModeManager.class);
        mPowerManager = context.getSystemService(PowerManager.class);
        mLocationManager = context.getSystemService(LocationManager.class);
        mBedtimeSettings = new BedtimeSettings(context);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        mPreference = screen.findPreference(getPreferenceKey());
        if (mPreference != null) {
            mPreference.setLayoutResource(R.layout.adaptive_preference_card);
            bindEntries();
        }
        super.displayPreference(screen);
    }

    private void bindEntries() {
        final boolean hasBedtime = mBedtimeSettings.getBedtimeSettingsIntent() != null;
        if (hasBedtime) {
            mPreference.setEntries(new CharSequence[]{
                    mContext.getString(R.string.dark_ui_auto_mode_never),
                    mContext.getString(R.string.dark_ui_auto_mode_custom),
                    mContext.getString(R.string.dark_ui_auto_mode_auto),
                    mContext.getString(R.string.dark_ui_auto_mode_custom_bedtime),
            });
            mPreference.setEntryValues(new CharSequence[]{
                    VALUE_NEVER, VALUE_CUSTOM, VALUE_AUTO, VALUE_BEDTIME,
            });
        } else {
            mPreference.setEntries(new CharSequence[]{
                    mContext.getString(R.string.dark_ui_auto_mode_never),
                    mContext.getString(R.string.dark_ui_auto_mode_custom),
                    mContext.getString(R.string.dark_ui_auto_mode_auto),
            });
            mPreference.setEntryValues(new CharSequence[]{
                    VALUE_NEVER, VALUE_CUSTOM, VALUE_AUTO,
            });
        }
    }

    @Override
    public int getAvailabilityStatus() {
        return BasePreferenceController.AVAILABLE;
    }

    @Override
    public final void updateState(Preference preference) {
        if (mPreference == null) {
            return;
        }
        mPreference.setEnabled(!mPowerManager.isPowerSaveMode());
        mPreference.setValue(getCurrentValue());
    }

    private String getCurrentValue() {
        switch (mUiModeManager.getNightMode()) {
            case UiModeManager.MODE_NIGHT_AUTO:
                return VALUE_AUTO;
            case UiModeManager.MODE_NIGHT_CUSTOM:
                if (mBedtimeSettings.getBedtimeSettingsIntent() != null
                        && mUiModeManager.getNightModeCustomType()
                                == UiModeManager.MODE_NIGHT_CUSTOM_TYPE_BEDTIME) {
                    return VALUE_BEDTIME;
                }
                return VALUE_CUSTOM;
            default:
                return VALUE_NEVER;
        }
    }

    @Override
    public final boolean onPreferenceChange(Preference preference, Object newValue) {
        final String value = (String) newValue;
        if (TextUtils.equals(value, getCurrentValue())) {
            return false;
        }
        switch (value) {
            case VALUE_NEVER:
                final boolean active = (mContext.getResources().getConfiguration().uiMode
                        & Configuration.UI_MODE_NIGHT_YES) != 0;
                final int mode = active ? UiModeManager.MODE_NIGHT_YES
                        : UiModeManager.MODE_NIGHT_NO;
                mUiModeManager.setNightMode(mode);
                break;
            case VALUE_AUTO:
                if (!mLocationManager.isLocationEnabled()) {
                    TwilightLocationDialog.show(mContext);
                    return false;
                }
                mUiModeManager.setNightMode(UiModeManager.MODE_NIGHT_AUTO);
                break;
            case VALUE_CUSTOM:
                mUiModeManager.setNightModeCustomType(
                        UiModeManager.MODE_NIGHT_CUSTOM_TYPE_SCHEDULE);
                mUiModeManager.setNightMode(UiModeManager.MODE_NIGHT_CUSTOM);
                break;
            case VALUE_BEDTIME:
                mUiModeManager.setNightModeCustomType(
                        UiModeManager.MODE_NIGHT_CUSTOM_TYPE_BEDTIME);
                mUiModeManager.setNightMode(UiModeManager.MODE_NIGHT_CUSTOM);
                break;
            default:
                return false;
        }
        if (mFragment != null) {
            mFragment.refresh();
        }
        return true;
    }
}
