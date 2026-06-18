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

import android.app.AlertDialog;
import android.content.Context;
import android.provider.Settings;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/**
 * Resets Advanced Material You tuning (background sliders, wallpaper source, chroma cache)
 * to defaults without clearing the active color seed.
 */
public class MonetResetAdvancedDefaultsController extends BasePreferenceController {

    private static final String KEY_WALLPAPER_SOURCE = "monet_wallpaper_source";
    private static final String KEY_CHROMA_MULTIPLIER = "monet_chroma_multiplier";
    private static final String KEY_BG_SATURATION = "monet_bg_saturation";
    private static final String KEY_BG_LIGHTNESS = "monet_bg_lightness";

    public MonetResetAdvancedDefaultsController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        new AlertDialog.Builder(mContext)
                .setTitle(R.string.monet_reset_advanced_defaults_title)
                .setMessage(R.string.monet_reset_advanced_defaults_dialog_message)
                .setPositiveButton(R.string.monet_reset_advanced_defaults_confirm,
                        (dialog, which) -> resetToDefaults())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
        return true;
    }

    private void resetToDefaults() {
        Settings.Secure.putInt(mContext.getContentResolver(), KEY_CHROMA_MULTIPLIER, 100);
        Settings.Secure.putInt(mContext.getContentResolver(), KEY_BG_SATURATION, 100);
        Settings.Secure.putInt(mContext.getContentResolver(), KEY_BG_LIGHTNESS, 100);
        Settings.Secure.putString(mContext.getContentResolver(), KEY_WALLPAPER_SOURCE, "system");

        MonetThemeApplier.applyColorSource(mContext, "system");
        MonetThemeApplier.applyChromaFactor(mContext, 1.0f);
        MonetThemeApplier.applyNeutralChromaFactor(mContext, 1.0f);
        MonetThemeApplier.applyNeutralLuminanceFactor(mContext, 1.0f);

        Toast.makeText(mContext, R.string.monet_reset_advanced_defaults_done,
                Toast.LENGTH_SHORT).show();
    }
}
