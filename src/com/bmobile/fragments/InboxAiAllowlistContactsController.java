/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

public class InboxAiAllowlistContactsController extends InboxAiSystemToggleController {
    public InboxAiAllowlistContactsController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSettings.KEY_ALLOWLIST_CONTACTS, 0);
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
