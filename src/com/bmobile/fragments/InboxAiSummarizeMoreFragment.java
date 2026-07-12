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

/** Screen-off / DND gates — advanced summarize timing. */
public class InboxAiSummarizeMoreFragment extends SystemAiDashboardFragment {
    @Override
    public int getMetricsCategory() { return MetricsEvent.CUSTOM_SETTINGS; }
    @Override
    protected String getLogTag() { return "InboxAiSummarizeMore"; }
    @Override
    protected int getPreferenceScreenResId() { return R.xml.inbox_ai_summarize_more_settings; }
    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        c.add(new InboxAiGateScreenOffController(context, "inbox_ai_gate_screen_off"));
        c.add(new InboxAiGateDndController(context, "inbox_ai_gate_dnd"));
        return c;
    }
}
