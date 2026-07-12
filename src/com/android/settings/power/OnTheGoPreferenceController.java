/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.power;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.util.Log;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.core.BasePreferenceController;

/**
 * Controller for On-The-Go mode master toggle.
 *
 * State is tracked via {@link Settings.System#ON_THE_GO_ENABLED}.
 * Starts SystemUI's OnTheGoService as a foreground service so the
 * {@code :onthego} process is not killed (dead notification / no controls).
 */
public class OnTheGoPreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String TAG = "OnTheGoPreferenceController";
    private static final String KEY_ON_THE_GO = "global_actions_onthego";

    private static final ComponentName ONTHEGO_SERVICE = new ComponentName(
            "com.android.systemui",
            "com.android.systemui.epic.onthego.OnTheGoService");

    public OnTheGoPreferenceController(Context context) {
        super(context, KEY_ON_THE_GO);
    }

    public OnTheGoPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference preference = screen.findPreference(getPreferenceKey());
        if (preference != null) {
            preference.setOnPreferenceChangeListener(this);
        }
    }

    @Override
    public void updateState(Preference preference) {
        if (!(preference instanceof SwitchPreferenceCompat)) {
            return;
        }
        final boolean enabled = isOnTheGoEnabled();
        ((SwitchPreferenceCompat) preference).setChecked(enabled);
        Log.d(TAG, "updateState enabled=" + enabled);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final boolean enabled = (Boolean) newValue;
        setOnTheGoEnabled(enabled);
        controlOnTheGoService(enabled);
        return true;
    }

    private boolean isOnTheGoEnabled() {
        return Settings.System.getInt(mContext.getContentResolver(),
                Settings.System.ON_THE_GO_ENABLED, 0) == 1;
    }

    private void setOnTheGoEnabled(boolean enabled) {
        Settings.System.putInt(mContext.getContentResolver(),
                Settings.System.ON_THE_GO_ENABLED, enabled ? 1 : 0);
    }

    private void controlOnTheGoService(boolean enabled) {
        Log.i(TAG, "controlOnTheGoService enabled=" + enabled);
        Intent serviceIntent = new Intent();
        serviceIntent.setComponent(ONTHEGO_SERVICE);
        serviceIntent.setAction(enabled ? "start" : "stop");
        try {
            ComponentName result = mContext.startForegroundService(serviceIntent);
            Log.i(TAG, "startForegroundService result=" + result);
        } catch (Exception e) {
            Log.e(TAG, "startForegroundService failed, trying startService", e);
            try {
                mContext.startService(serviceIntent);
            } catch (Exception e2) {
                Log.e(TAG, "startService failed", e2);
            }
        }
    }
}
