/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

public class InboxAiOutNotifController extends InboxAiSystemToggleController {

    public InboxAiOutNotifController(Context context, String preferenceKey) {
        // Default off — keep notification shade clear unless parent opts in.
        super(context, preferenceKey, InboxAiSettings.KEY_OUT_NOTIF, 0);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        boolean ok = super.setChecked(isChecked);
        if (ok) {
            InboxAiBridge.notifySettingsChanged(mContext);
        }
        return ok;
    }
}
