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

/** Quiet hours and digests — advanced appearance options. */
public class InboxAiOutputMoreFragment extends SystemAiDashboardFragment {
    @Override
    public int getMetricsCategory() { return MetricsEvent.CUSTOM_SETTINGS; }
    @Override
    protected String getLogTag() { return "InboxAiOutputMore"; }
    @Override
    protected int getPreferenceScreenResId() { return R.xml.inbox_ai_output_more_settings; }

    @Override
    public void onResume() {
        super.onResume();
        // Declutter: AOD preview removed from UI — keep flag off.
        android.provider.Settings.System.putInt(requireContext().getContentResolver(),
                InboxAiSettings.KEY_OUT_AOD, 0);
        updatePreferenceStates();
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        c.add(new InboxAiOverlayUrgentOnlyController(context, "inbox_ai_overlay_urgent_only"));
        c.add(new InboxAiQuietHoursEnableController(context, "inbox_ai_quiet_hours_enabled"));
        c.add(new InboxAiQuietHoursStartController(context, "inbox_ai_quiet_start"));
        c.add(new InboxAiQuietHoursEndController(context, "inbox_ai_quiet_end"));
        c.add(new InboxAiDigestEnableController(context, "inbox_ai_digest_enabled"));
        c.add(new InboxAiDigestMorningController(context, "inbox_ai_digest_morning"));
        c.add(new InboxAiDigestEveningController(context, "inbox_ai_digest_evening"));
        return c;
    }
}
