/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

public class InboxAiGateScreenOffController extends InboxAiSystemToggleController {
    public InboxAiGateScreenOffController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSettings.KEY_GATE_SCREEN_OFF, 0);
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
