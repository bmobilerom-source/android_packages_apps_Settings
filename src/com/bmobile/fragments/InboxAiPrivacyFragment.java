/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

public class InboxAiPrivacyFragment extends DashboardFragment {
    @Override
    public int getMetricsCategory() { return MetricsEvent.CUSTOM_SETTINGS; }
    @Override
    protected String getLogTag() { return "InboxAiPrivacy"; }
    @Override
    protected int getPreferenceScreenResId() { return R.xml.inbox_ai_privacy_settings; }
    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        c.add(new InboxAiRetentionController(context, "inbox_ai_retention_days"));
        c.add(new InboxAiSavedFeedController(context, "inbox_ai_feed_saved_only"));
        c.add(new InboxAiExportSavedController(context, "inbox_ai_export_saved"));
        c.add(new InboxAiEraseModelsController(context, "inbox_ai_erase_delete_models"));
        c.add(new InboxAiEraseController(context, "inbox_ai_erase"));
        return c;
    }
}
