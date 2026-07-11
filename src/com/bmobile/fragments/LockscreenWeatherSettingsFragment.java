/*
 * Copyright (C) 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.bmobile.fragments;

import android.content.Context;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.search.SearchIndexable;
import com.bmobile.customization.ConfigureWeatherServicePreferenceController;
import com.bmobile.customization.LockscreenWeatherEnabledController;
import com.bmobile.customization.LockscreenWeatherHumidityController;
import com.bmobile.customization.LockscreenWeatherLocationController;
import com.bmobile.customization.LockscreenWeatherTextController;
import com.bmobile.customization.LockscreenWeatherWindController;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable
public class LockscreenWeatherSettingsFragment extends DashboardFragment {

    private static final String TAG = "LockscreenWeatherSettingsFragment";

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.CUSTOM_SETTINGS;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.lockscreen_weather_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new LockscreenWeatherEnabledController(context, "lockscreen_weather_enabled"));
        controllers.add(new LockscreenWeatherLocationController(context, "lockscreen_weather_location"));
        controllers.add(new LockscreenWeatherTextController(context, "lockscreen_weather_text"));
        controllers.add(new LockscreenWeatherWindController(context, "lockscreen_weather_wind_info"));
        controllers.add(
                new LockscreenWeatherHumidityController(context, "lockscreen_weather_humidity_info"));
        controllers.add(new ConfigureWeatherServicePreferenceController(
                context, "configure_weather_service"));
        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.lockscreen_weather_settings);
}
