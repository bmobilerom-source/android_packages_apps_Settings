/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

/** System AI hub — Study Helper and Inbox AI entry points. */
public class SystemAiSettingsFragment extends DashboardFragment {

    private static final String TAG = "SystemAiSettings";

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
        return R.xml.system_ai_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new StudyHelperPreferenceController(context, "system_ai_study_helper"));
        controllers.add(new PhotoCheckPreferenceController(context, "system_ai_photo_check"));
        controllers.add(new InboxAiPreferenceController(context, "system_ai_inbox_ai"));
        return controllers;
    }
}
