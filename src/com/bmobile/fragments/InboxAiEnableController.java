/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.core.TogglePreferenceController;

/**
 * Merged On/Off + Allow access: switch powers Inbox AI; tapping the row opens permissions.
 */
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
        if (isChecked && InboxAiPermissionHelper.countGranted(mContext) < 3) {
            openAccessSetup();
            return false;
        }
        return Settings.System.putInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_ENABLED, isChecked ? 1 : 0);
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        openAccessSetup();
        return true;
    }

    private void openAccessSetup() {
        new SubSettingLauncher(mContext)
                .setDestination(InboxAiSetupFragment.class.getName())
                .setTitleRes(R.string.inbox_ai_setup_title_customer)
                .setSourceMetricsCategory(MetricsEvent.CUSTOM_SETTINGS)
                .launch();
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
        int granted = InboxAiPermissionHelper.countGranted(mContext);
        if (!isChecked()) {
            if (granted < 3) {
                preference.setSummary(mContext.getString(
                        R.string.inbox_ai_enable_summary_merged_need_access, granted));
            } else {
                preference.setSummary(R.string.inbox_ai_enable_summary_ready_to_turn_on);
            }
            return;
        }
        if (granted < 3) {
            preference.setSummary(mContext.getString(
                    R.string.inbox_ai_enable_summary_merged_need_access, granted));
            return;
        }
        InboxAiBridge.InboxStatus status = InboxAiBridge.readStatus(mContext);
        String label = status.modelReady
                ? InboxAiModeLabels.label(status.modelMode) : "on-device";
        preference.setSummary(mContext.getString(R.string.inbox_ai_enable_summary_on,
                status.countToday, label));
    }

    private void refreshDependents() {
        if (mScreen == null) {
            return;
        }
        final boolean enabled = isChecked();
        Preference feed = mScreen.findPreference("inbox_ai_feed");
        if (feed != null) {
            feed.setEnabled(enabled);
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
