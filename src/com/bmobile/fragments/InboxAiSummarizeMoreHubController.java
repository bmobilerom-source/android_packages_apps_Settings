/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.R;

public class InboxAiSummarizeMoreHubController extends InboxAiSubHubController {
    public InboxAiSummarizeMoreHubController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSummarizeMoreFragment.class,
                R.string.inbox_ai_summarize_more_title);
    }
}
