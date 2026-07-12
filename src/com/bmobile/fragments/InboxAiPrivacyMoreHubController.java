/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.R;

public class InboxAiPrivacyMoreHubController extends InboxAiSubHubController {
    public InboxAiPrivacyMoreHubController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiPrivacyMoreFragment.class,
                R.string.inbox_ai_privacy_more_title);
    }
}
