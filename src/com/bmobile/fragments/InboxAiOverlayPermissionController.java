/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/** Opens Inbox AI overlay permission screen (display over other apps). */
public class InboxAiOverlayPermissionController extends TogglePreferenceController {

    public InboxAiOverlayPermissionController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return InboxAiBridge.canDrawOverlays(mContext);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if (isChecked && !InboxAiBridge.canDrawOverlays(mContext)) {
            InboxAiBridge.openOverlayPermissionSettings(mContext);
            return false;
        }
        if (!isChecked && InboxAiBridge.canDrawOverlays(mContext)) {
            InboxAiBridge.openOverlayPermissionSettings(mContext);
            return true;
        }
        return isChecked();
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference == null) {
            return;
        }
        if (InboxAiBridge.canDrawOverlays(mContext)) {
            preference.setSummary(mContext.getString(
                    R.string.inbox_ai_overlay_permission_granted));
        } else {
            preference.setSummary(mContext.getString(
                    R.string.inbox_ai_overlay_permission_enable_hint));
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
