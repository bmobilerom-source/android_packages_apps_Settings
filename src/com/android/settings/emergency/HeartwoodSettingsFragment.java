/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.emergency;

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
public class HeartwoodSettingsFragment extends DashboardFragment {

    private static final String TAG = "HeartwoodSettings";

    @Override
    public void onResume() {
        super.onResume();
        if (!HeartwoodHelper.isInstalled(getContext())) {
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
        final Preference about = screen.findPreference("heartwood_about");
        if (about != null) {
            about.setSummary(R.string.heartwood_not_installed);
            about.setEnabled(true);
        }
    }

    private void updateOpenCardState() {
        final Preference open = getPreferenceScreen().findPreference("heartwood_open");
        if (open != null) {
            open.setEnabled(HeartwoodHelper.isInstalled(requireContext()));
        }
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.heartwood_settings;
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
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new HeartwoodOpenPreferenceController(context, "heartwood_open"));
        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.heartwood_settings) {
                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    return HeartwoodHelper.isInstalled(context);
                }
            };
}
