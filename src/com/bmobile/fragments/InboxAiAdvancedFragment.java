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

/** Hub for model, summarize, and privacy sub-pages. */
public class InboxAiAdvancedFragment extends DashboardFragment {
    @Override
    public int getMetricsCategory() { return MetricsEvent.CUSTOM_SETTINGS; }
    @Override
    protected String getLogTag() { return "InboxAiAdvanced"; }
    @Override
    protected int getPreferenceScreenResId() { return R.xml.inbox_ai_advanced_settings; }
    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        c.add(new InboxAiModelHubController(context, "inbox_ai_model_hub"));
        c.add(new InboxAiSummarizeHubController(context, "inbox_ai_summarize_hub"));
        c.add(new InboxAiPrivacyHubController(context, "inbox_ai_privacy_hub"));
        return c;
    }
}
