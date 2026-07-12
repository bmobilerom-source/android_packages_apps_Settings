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

public class InboxAiSummarizeFragment extends SystemAiDashboardFragment {

    private InboxAiAllowedAppsPickerController mAllowedAppsController;

    @Override
    public int getMetricsCategory() { return MetricsEvent.CUSTOM_SETTINGS; }

    @Override
    protected String getLogTag() { return "InboxAiSummarize"; }

    @Override
    protected int getPreferenceScreenResId() { return R.xml.inbox_ai_summarize_settings; }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        mAllowedAppsController = new InboxAiAllowedAppsPickerController(context,
                "inbox_ai_allowlist_packages");
        c.add(mAllowedAppsController);
        c.add(new InboxAiAllowlistContactsController(context, "inbox_ai_allowlist_contacts"));
        return c;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mAllowedAppsController != null && getPreferenceScreen() != null) {
            mAllowedAppsController.updateState(
                    getPreferenceScreen().findPreference("inbox_ai_allowlist_packages"));
        }
    }
}
