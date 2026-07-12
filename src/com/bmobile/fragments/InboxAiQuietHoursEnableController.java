/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

public class InboxAiQuietHoursEnableController extends InboxAiSystemToggleController {
    public InboxAiQuietHoursEnableController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSettings.KEY_QUIET_HOURS_ENABLED, 0);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        boolean ok = super.setChecked(isChecked);
        if (ok) {
            InboxAiSettingsNotify.ping(mContext);
        }
        return ok;
    }
}
