/*
 * Copyright (C) 2021 The Android Open Source Project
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

package com.android.settings.emergency;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.os.Bundle;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.notification.EmergencyBroadcastPreferenceController;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settings.widget.AdaptivePreferenceCardHelper;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.search.SearchIndexable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


/**
 * {@link DashboardFragment} that hosts emergency/safety related settings.
 */
@SearchIndexable
public class EmergencyDashboardFragment extends DashboardFragment {

    private static final String TAG = "EmergencyDashboard";
    private static final String WEA_PREF_KEY = "app_and_notif_cell_broadcast_settings";
    private static final String APPS_CATEGORY_KEY = "emergency_apps_category";

    private static final Set<String> STATIC_ROOT_KEYS = new HashSet<>(Arrays.asList(
        "emergency_illustration",
        "emergency_sos_category",
            "emergency_health_category",
            APPS_CATEGORY_KEY,
            "emergency_alerts_category",
            "safety_and_emergency_screen"
    ));

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.emergency_settings;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.EMERGENCY_SETTINGS;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        return buildPreferenceControllers(context);
    }

    @Override
    public void onCategoriesChanged(Set<String> categories) {
        super.onCategoriesChanged(categories);
        applyAdaptivePreferenceCards();
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        super.onCreatePreferences(savedInstanceState, rootKey);
        applyAdaptivePreferenceCards();
    }

    @Override
    public void onResume() {
        super.onResume();
        applyAdaptivePreferenceCards();
    }

    @Override
    protected void applyAdaptivePreferenceCards() {
        organizeInjectedTiles();
        final PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) {
            return;
        }
        boolean changed = AdaptivePreferenceCardHelper.applyAllAndNotify(screen);
        changed |= AdaptivePreferenceCardHelper.applyGroupedLayoutsToCategory(
                findPreference("emergency_sos_category"));
        changed |= AdaptivePreferenceCardHelper.applyGroupedLayoutsToCategory(
                findPreference("emergency_health_category"));
        final PreferenceCategory appsCategory = findPreference(APPS_CATEGORY_KEY);
        changed |= AdaptivePreferenceCardHelper.applyGroupedLayoutsToCategory(appsCategory);
        if (appsCategory != null && appsCategory.getPreferenceCount() > 0) {
            appsCategory.setVisible(true);
        }
        if (changed) {
            refreshPreferenceList();
        }
    }

    /** Group IA_SETTINGS dashboard tiles under Apps &amp; services. */
    private void organizeInjectedTiles() {
        final PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) {
            return;
        }
        final PreferenceCategory appsCategory = screen.findPreference(APPS_CATEGORY_KEY);
        if (appsCategory == null) {
            return;
        }

        final List<Preference> injected = new ArrayList<>();
        for (int i = 0; i < screen.getPreferenceCount(); i++) {
            final Preference preference = screen.getPreference(i);
            if (preference == appsCategory
                    || preference instanceof PreferenceCategory
                    || STATIC_ROOT_KEYS.contains(preference.getKey())) {
                continue;
            }
            injected.add(preference);
        }

        for (Preference preference : injected) {
            screen.removePreference(preference);
            if (preference.getOrder() == Preference.DEFAULT_ORDER) {
                preference.setOrder(appsCategory.getPreferenceCount() + 100);
            }
            appsCategory.addPreference(preference);
        }
    }

    private static List<AbstractPreferenceController> buildPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new EmergencyBroadcastPreferenceController(context, WEA_PREF_KEY));
        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.emergency_settings) {
                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    return context.getResources().getBoolean(R.bool.config_show_emergency_settings);
                }
            };
}
