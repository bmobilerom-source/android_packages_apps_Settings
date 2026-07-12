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

public class InboxAiOutputFragment extends SystemAiDashboardFragment {
    @Override
    public int getMetricsCategory() { return MetricsEvent.CUSTOM_SETTINGS; }
    @Override
    protected String getLogTag() { return "InboxAiOutput"; }
    @Override
    protected int getPreferenceScreenResId() { return R.xml.inbox_ai_output_settings; }
    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        c.add(new InboxAiOutOverlayController(context, "inbox_ai_out_overlay"));
        c.add(new InboxAiOverlayUrgentOnlyController(context, "inbox_ai_overlay_urgent_only"));
        c.add(new InboxAiOutNotifController(context, "inbox_ai_out_notif"));
        c.add(new InboxAiQuietHoursEnableController(context, "inbox_ai_quiet_hours_enabled"));
        c.add(new InboxAiQuietHoursStartController(context, "inbox_ai_quiet_start"));
        c.add(new InboxAiQuietHoursEndController(context, "inbox_ai_quiet_end"));
        c.add(new InboxAiDigestEnableController(context, "inbox_ai_digest_enabled"));
        return c;
    }
}
