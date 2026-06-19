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

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.Bundle;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.search.SearchIndexable;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable(forTarget = SearchIndexable.ALL & ~SearchIndexable.ARC)
public class AdvancedMonetSettings extends DashboardFragment {

    private static final String TAG = "AdvancedMonetSettings";

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DISPLAY;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.advanced_monet_settings;
    }

    @Override
    public int getHelpResource() {
        return 0;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        return buildPreferenceControllers(context, getSettingsLifecycle());
    }

    private static List<AbstractPreferenceController> buildPreferenceControllers(
            Context context, Lifecycle lifecycle) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();

        // Advanced Monet controllers (MonetCompat inspired)
        // DEFERRED: monet_chroma_multiplier SeekBar — see docs/ROM_AI/monet/vibrancy-seekbar-deferred.md
        // controllers.add(new MonetChromaMultiplierController(context, "monet_chroma_multiplier"));
        controllers.add(new MonetWallpaperSourceController(context, "monet_wallpaper_source"));
        controllers.add(new MonetBgSaturationController(context, "monet_bg_saturation"));
        controllers.add(new MonetBgLightnessController(context, "monet_bg_lightness"));
        // Hidden until ThemeOverlay manual seed pipeline is fixed — see monet_custom_seed_dev_note.
        // controllers.add(new MonetColorPickerController(context, "monet_custom_color_picker"));
        controllers.add(new MonetResetCustomController(context, "monet_reset_custom_color"));
        controllers.add(new MonetResetAdvancedDefaultsController(context, "monet_reset_advanced_defaults"));

        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.advanced_monet_settings) {

                @Override
                public List<AbstractPreferenceController> createPreferenceControllers(
                        Context context) {
                    return buildPreferenceControllers(context, null);
                }

                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    return true;
                }
            };
}
