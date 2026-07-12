/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.R;

public class InboxAiOutputMoreHubController extends InboxAiSubHubController {
    public InboxAiOutputMoreHubController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiOutputMoreFragment.class,
                R.string.inbox_ai_output_more_title);
    }
}
