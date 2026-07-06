/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.R;

public class InboxAiOutputHubController extends InboxAiSubHubController {
    public InboxAiOutputHubController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiOutputFragment.class, R.string.inbox_ai_output_title);
    }
}
