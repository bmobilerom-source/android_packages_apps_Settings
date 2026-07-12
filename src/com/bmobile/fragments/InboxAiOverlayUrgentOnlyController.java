/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

public class InboxAiOverlayUrgentOnlyController extends InboxAiSystemToggleController {
    public InboxAiOverlayUrgentOnlyController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSettings.KEY_OVERLAY_URGENT_ONLY, 1);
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
