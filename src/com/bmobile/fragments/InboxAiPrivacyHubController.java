/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.R;

public class InboxAiPrivacyHubController extends InboxAiSubHubController {
    public InboxAiPrivacyHubController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiPrivacyFragment.class,
                R.string.inbox_ai_privacy_hub_title);
    }
}
