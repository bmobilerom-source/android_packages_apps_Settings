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

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.widget.SeekBarPreference;

/**
 * Neutral-palette saturation for backgrounds (dark mode). Writes portable overlay JSON via
 * {@link MonetThemeApplier#applyNeutralChromaFactor}.
 */
public class MonetBgSaturationController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String SECURE_KEY = "monet_bg_saturation";

    public MonetBgSaturationController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        final Preference preference = screen.findPreference(getPreferenceKey());
        if (preference instanceof SeekBarPreference) {
            final SeekBarPreference seekBar = (SeekBarPreference) preference;
            seekBar.setLayoutResource(R.layout.adaptive_preference_card_seekbar);
            seekBar.setContinuousUpdates(true);
            seekBar.setMin(50);
            seekBar.setMax(200);
        }
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference instanceof SeekBarPreference) {
            SeekBarPreference seekBar = (SeekBarPreference) preference;
            int stored = Settings.Secure.getInt(mContext.getContentResolver(), SECURE_KEY, 100);
            seekBar.setProgress(stored);
            preference.setSummary(mContext.getString(R.string.monet_bg_saturation_summary,
                    stored));
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        int progress = (Integer) newValue;
        boolean saved = Settings.Secure.putInt(mContext.getContentResolver(), SECURE_KEY, progress);
        if (saved) {
            MonetThemeApplier.applyNeutralChromaFactor(mContext, progress / 100.0f);
            preference.setSummary(mContext.getString(R.string.monet_bg_saturation_summary,
                    progress));
        }
        return saved;
    }
}
