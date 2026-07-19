/*
 * Copyright (C) 2026 LineageOS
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

package com.android.settings.applications.specialaccess;

import android.content.Context;

import androidx.preference.Preference;
import androidx.preference.SwitchPreference;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/** Master switch for App Sec “hide notifications for selected apps”. */
public class AppSecHideNotificationsToggleController extends TogglePreferenceController {

    public AppSecHideNotificationsToggleController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference instanceof SwitchPreference) {
            preference.setSummary(R.string.appsec_hide_notif_summary);
        }
    }

    @Override
    public boolean isChecked() {
        return AppSecHiddenNotificationHelper.isEnabled(mContext);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        AppSecHiddenNotificationHelper.setEnabled(mContext, isChecked);
        return AppSecHiddenNotificationHelper.isEnabled(mContext) == isChecked;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_apps;
    }
}
