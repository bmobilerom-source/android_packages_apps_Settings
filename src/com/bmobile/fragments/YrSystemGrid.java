/*
 * Copyright (C) 2025 BashaMobile
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.bmobile.fragments;

import com.android.internal.logging.nano.MetricsProto;

import android.os.Bundle;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.Preference.OnPreferenceChangeListener;
import android.view.View;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

public class YrSystemGrid extends SettingsPreferenceFragment implements
        OnPreferenceChangeListener {

    private static final String GRID_PREF_KEY = "yr_system_grid";

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.yr_system_grid_settings);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupSystemGrid();
    }

    @Override
    public void onResume() {
        super.onResume();
        setupSystemGrid();
    }

    @Override
    protected boolean shouldApplyAdaptivePreferenceCards() {
        return false;
    }

    private void setupSystemGrid() {
        PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) {
            return;
        }

        androidx.preference.Preference layoutPref = screen.findPreference(GRID_PREF_KEY);
        if (!(layoutPref instanceof com.android.settingslib.widget.LayoutPreference)) {
            return;
        }

        com.android.settingslib.widget.LayoutPreference lp =
                (com.android.settingslib.widget.LayoutPreference) layoutPref;
        androidx.recyclerview.widget.RecyclerView rv =
                lp.findViewById(R.id.system_grid_recycler);
        if (rv == null) {
            return;
        }

        java.util.List<SystemGridAdapter.CardItem> items = new java.util.ArrayList<>();
        items.add(new SystemGridAdapter.CardItem(
                0,
                R.string.system_navigation_title,
                R.string.system_grid_navigation_summary,
                "com.android.settings.gestures.SystemNavigationGestureSettings"));
        items.add(new SystemGridAdapter.CardItem(
                0,
                R.string.languages_settings,
                R.string.system_grid_languages_summary,
                "com.android.settings.language.LanguageSettings"));
        items.add(new SystemGridAdapter.CardItem(
                0,
                R.string.date_and_time,
                R.string.system_grid_date_time_summary,
                "com.android.settings.datetime.DateTimeSettings"));
        items.add(new SystemGridAdapter.CardItem(
                R.drawable.ic_settings_backup,
                R.string.backup_transport_title,
                R.string.system_grid_backup_transport_summary,
                "com.android.settings.backup.UserBackupSettingsActivity"));
        items.add(new SystemGridAdapter.CardItem(
                R.drawable.ic_emergency_gesture_24dp,
                R.string.emergency_settings_preference_title,
                R.string.system_grid_emergency_summary,
                "com.android.settings.emergency.EmergencyDashboardFragment"));
        items.add(new SystemGridAdapter.CardItem(
                0,
                R.string.about_us_info,
                R.string.system_grid_website_summary,
                "url:" + getString(R.string.branding_website_url)));

        bindGrid(rv, items);
    }

    private void bindGrid(androidx.recyclerview.widget.RecyclerView rv,
            java.util.List<SystemGridAdapter.CardItem> items) {
        final SystemGridAdapter adapter =
                new SystemGridAdapter(getContext(), items, getMetricsCategory());
        androidx.recyclerview.widget.GridLayoutManager layoutManager =
                new androidx.recyclerview.widget.GridLayoutManager(getContext(), 2);
        layoutManager.setSpanSizeLookup(new androidx.recyclerview.widget.GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return 1;
            }
        });
        rv.setLayoutManager(layoutManager);
        if (rv.getAdapter() == null) {
            rv.setAdapter(adapter);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        return false;
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.CUSTOM_SETTINGS;
    }
}
