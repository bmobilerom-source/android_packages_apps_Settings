/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;

import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

/** Saved-only feed, export, optional model — advanced privacy tools. */
public class InboxAiPrivacyMoreFragment extends SystemAiDashboardFragment {
    @Override
    public int getMetricsCategory() { return MetricsEvent.CUSTOM_SETTINGS; }
    @Override
    protected String getLogTag() { return "InboxAiPrivacyMore"; }
    @Override
    protected int getPreferenceScreenResId() { return R.xml.inbox_ai_privacy_more_settings; }
    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        c.add(new InboxAiSavedFeedController(context, "inbox_ai_feed_saved_only"));
        c.add(new InboxAiExportSavedController(context, "inbox_ai_export_saved"));
        c.add(new InboxAiModelHubController(context, "inbox_ai_model_hub"));
        return c;
    }
}
