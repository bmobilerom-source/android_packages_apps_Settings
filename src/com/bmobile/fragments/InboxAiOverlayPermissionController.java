/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Opens Inbox AI overlay permission (display over other apps). */
public class InboxAiOverlayPermissionController extends BasePreferenceController {

    public InboxAiOverlayPermissionController(Context context, String preferenceKey) {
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
        preference.setEnabled(true);
        if (InboxAiBridge.canDrawOverlays(mContext)) {
            preference.setSummary(mContext.getString(R.string.inbox_ai_overlay_permission_granted));
        } else {
            preference.setSummary(mContext.getString(R.string.inbox_ai_overlay_permission_enable_hint));
        }
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        InboxAiPermissionHelper.openOverlayPermission(mContext);
        return true;
    }
}
