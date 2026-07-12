/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Opens installed-app checklist for Inbox AI allowlist. */
public class InboxAiAllowedAppsPickerController extends BasePreferenceController {

    public InboxAiAllowedAppsPickerController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference == null) {
            return;
        }
        String raw = Settings.System.getString(mContext.getContentResolver(),
                InboxAiSettings.KEY_PACKAGE_ALLOWLIST);
        int count = InboxAiPackageAllowlistController.countPackages(
                TextUtils.isEmpty(raw) ? InboxAiPackageAllowlistController.defaultListCsv()
                        : raw);
        if (TextUtils.isEmpty(raw)) {
            preference.setSummary(mContext.getString(R.string.inbox_ai_allowlist_default_summary));
        } else {
            preference.setSummary(mContext.getString(R.string.inbox_ai_allowlist_custom_summary,
                    count));
        }
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        Intent intent = new Intent(mContext, InboxAiAllowedAppsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        mContext.startActivity(intent);
        return true;
    }
}
