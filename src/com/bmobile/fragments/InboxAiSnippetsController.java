/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;

/**
 * Language-hit snippets: off by default. Turning off also clears stored snippets
 * via a broadcast to Inbox AI (Settings cannot touch inbox_ai.db directly).
 */
public class InboxAiSnippetsController extends InboxAiSystemToggleController {

    public InboxAiSnippetsController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSettings.KEY_JOURNAL_SNIPPETS, 0);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        boolean ok = super.setChecked(isChecked);
        if (ok) {
            Intent intent = new Intent(InboxAiSettings.ACTION_SETTINGS_CHANGED);
            intent.setPackage(InboxAiSettings.PACKAGE_NAME);
            intent.putExtra("clear_snippets", !isChecked);
            mContext.sendBroadcast(intent);
        }
        return ok;
    }
}
