/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.bmobile.fragments;

import android.app.settings.SettingsEnums;
import android.content.Context;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable(forTarget = SearchIndexable.ALL & ~SearchIndexable.ARC)
public class PopUpViewSettings extends DashboardFragment {

    private static final String TAG = "PopUpViewSettings";

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.pop_up_view_settings;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SETTINGS_SYSTEM_CATEGORY;
    }

    @Override
    protected List<com.android.settingslib.core.AbstractPreferenceController> createPreferenceControllers(
            Context context) {
        final List<com.android.settingslib.core.AbstractPreferenceController> controllers =
                new ArrayList<>();
        controllers.add(new PopUpNotificationJumpPortraitController(context,
                "pop_up_notification_jump_portrait"));
        controllers.add(new PopUpNotificationJumpLandscapeController(context,
                "pop_up_notification_jump_landscape"));
        controllers.add(new PopUpNotificationBlacklistController(context,
                "pop_up_notification_blacklist"));
        controllers.add(new PopUpSingleTapActionController(context, "pop_up_single_tap_action"));
        controllers.add(new PopUpDoubleTapActionController(context, "pop_up_double_tap_action"));
        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.pop_up_view_settings);
}
