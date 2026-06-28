/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

public class InboxAiEnableController extends TogglePreferenceController {

    private PreferenceScreen mScreen;

    public InboxAiEnableController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_ENABLED, 0) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.System.putInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_ENABLED, isChecked ? 1 : 0);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mScreen = screen;
        refreshDependents();
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        refreshDependents();
        if (preference == null) {
            return;
        }
        if (!isChecked()) {
            preference.setSummary(mContext.getString(R.string.inbox_ai_enable_summary));
            return;
        }
        InboxAiBridge.InboxStatus status = InboxAiBridge.readStatus(mContext);
        String label = status.modelReady
                ? InboxAiModeLabels.label(status.modelMode) : "heuristic";
        preference.setSummary(mContext.getString(R.string.inbox_ai_enable_summary_on,
                status.countToday, label));
    }

    private void refreshDependents() {
        if (mScreen == null) {
            return;
        }
        final boolean enabled = isChecked();
        for (String key : new String[] {
                "inbox_ai_setup", "inbox_ai_output", "inbox_ai_feed", "inbox_ai_advanced"}) {
            Preference pref = mScreen.findPreference(key);
            if (pref != null) {
                pref.setEnabled(enabled);
            }
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
