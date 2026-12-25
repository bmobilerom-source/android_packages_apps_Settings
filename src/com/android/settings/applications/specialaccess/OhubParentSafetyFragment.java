/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.applications.specialaccess;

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
public class OhubParentSafetyFragment extends DashboardFragment {

    private static final String TAG = "OhubParentSafety";

    @Override
    public void onResume() {
        super.onResume();
        if (!OhubHelper.isInstalled(getContext())) {
            updateMissingPackageState();
            return;
        }
        OhubPermissionGranter.reapplyIfEnabled(requireContext());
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
        final Preference note = screen.findPreference("appsec_ohub_note");
        if (note != null && OhubHelper.isIncludedInProductBuild()) {
            note.setSummary(R.string.appsec_ohub_missing_from_image);
        }
    }

    private void updateOpenCardState() {
        final Preference open = getPreferenceScreen().findPreference("appsec_ohub_open");
        if (open != null) {
            open.setEnabled(OhubHelper.canLaunch(requireContext()));
        }
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.ohub_parent_safety;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SETTINGS_APP_NOTIF_CATEGORY;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new OhubParentConsentController(context, "appsec_ohub_consent"));
        controllers.add(new OhubParentMasterController(context, "appsec_ohub_master"));
        controllers.add(new OhubOpenPreferenceController(context, "appsec_ohub_open"));
        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.ohub_parent_safety);
}
