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

public class InboxAiSummarizeFragment extends DashboardFragment {
    @Override
    public int getMetricsCategory() { return MetricsEvent.CUSTOM_SETTINGS; }
    @Override
    protected String getLogTag() { return "InboxAiSummarize"; }
    @Override
    protected int getPreferenceScreenResId() { return R.xml.inbox_ai_summarize_settings; }
    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        c.add(new InboxAiIngestCallsController(context, "inbox_ai_ingest_calls"));
        c.add(new InboxAiIngestIncomingController(context, "inbox_ai_ingest_incoming"));
        c.add(new InboxAiAllowlistEnableController(context, "inbox_ai_allowlist_enable"));
        c.add(new InboxAiPackageAllowlistController(context, "inbox_ai_package_allowlist"));
        c.add(new InboxAiAllowlistContactsController(context, "inbox_ai_allowlist_contacts"));
        c.add(new InboxAiGateScreenOffController(context, "inbox_ai_gate_screen_off"));
        c.add(new InboxAiGateDndController(context, "inbox_ai_gate_dnd"));
        return c;
    }
}
