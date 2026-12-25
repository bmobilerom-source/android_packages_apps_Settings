/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.privacy;

import android.app.settings.SettingsEnums;
import android.content.Context;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.search.SearchIndexable;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable(forTarget = SearchIndexable.ALL & ~SearchIndexable.ARC)
public class ScreenTimeSettingsFragment extends DashboardFragment {

    private static final String TAG = "ScreenTimeSettings";

    @Override
    public void onResume() {
        super.onResume();
        if (!ScreenTimeHelper.isInstalled(getContext())) {
            updateMissingPackageState();
            return;
        }
        updateOpenCardState();
    }

    private void updateMissingPackageState() {
        final PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) {
            return;
        }
        for (int i = 0; i < screen.getPreferenceCount(); i++) {
            final Preference p = screen.getPreference(i);
            if (p != null) {
                p.setEnabled(false);
            }
        }
        final Preference about = screen.findPreference("screentime_about");
        if (about != null) {
            about.setSummary(R.string.screentime_not_installed);
            about.setEnabled(true);
        }
    }

    private void updateOpenCardState() {
        final Preference open = getPreferenceScreen().findPreference("screentime_open");
        if (open != null) {
            open.setEnabled(ScreenTimeHelper.isInstalled(requireContext()));
        }
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.screentime_settings;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PRIVACY_CONTROLS;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new ScreenTimeOpenPreferenceController(context, "screentime_open"));
        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.screentime_settings) {
                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    return ScreenTimeHelper.isInstalled(context);
                }
            };
}
