/*
 * Copyright (C) 2025 The LineageOS Project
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

package com.android.settings.display;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/**
 * Wallpaper source for Material You seed extraction. Persists UI state in Secure settings and
 * writes the AOSP overlay JSON contract via {@link MonetThemeApplier#applyColorSource}.
 */
public class MonetWallpaperSourceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String SECURE_KEY = "monet_wallpaper_source";

    public MonetWallpaperSourceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference instanceof ListPreference) {
            ListPreference listPreference = (ListPreference) preference;
            String currentSource = Settings.Secure.getString(
                    mContext.getContentResolver(), SECURE_KEY);
            if (currentSource == null || currentSource.isEmpty()) {
                currentSource = "system";
            }
            MonetThemeApplier.bindListPreference(listPreference, currentSource, "system");
            updateSummary(preference, listPreference.getValue());
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        String wallpaperSource = (String) newValue;
        boolean settingSaved = Settings.Secure.putString(mContext.getContentResolver(),
                SECURE_KEY, wallpaperSource);
        if (settingSaved) {
            MonetThemeApplier.applyColorSource(mContext, wallpaperSource);
            updateSummary(preference, wallpaperSource);
        }
        return settingSaved;
    }

    private void updateSummary(Preference preference, String source) {
        if ("lock".equals(source)) {
            preference.setSummary(mContext.getString(R.string.monet_wallpaper_source_lock_summary));
        } else if ("both".equals(source)) {
            preference.setSummary(mContext.getString(R.string.monet_wallpaper_source_both_summary));
        } else {
            preference.setSummary(mContext.getString(R.string.monet_wallpaper_source_home_summary));
        }
    }
}
