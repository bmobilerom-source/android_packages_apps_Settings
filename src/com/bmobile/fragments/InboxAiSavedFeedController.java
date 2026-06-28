/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

public class InboxAiSavedFeedController extends InboxAiSystemToggleController {

    public InboxAiSavedFeedController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSettings.KEY_FEED_SAVED_ONLY, 0);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }
}
