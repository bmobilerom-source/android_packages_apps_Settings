/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

/**
 * AOD preview is hidden from parent UI (Pixel 3 XL / declutter).
 * Forces the flag off so SystemUI does not show Inbox AOD lines.
 */
public class InboxAiOutAodController extends InboxAiSystemToggleController {

    public InboxAiOutAodController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSettings.KEY_OUT_AOD, 0);
        // Keep runtime off even if an older build left the flag set.
        Settings.System.putInt(context.getContentResolver(), InboxAiSettings.KEY_OUT_AOD, 0);
    }

    @Override
    public int getAvailabilityStatus() {
        return UNSUPPORTED_ON_DEVICE;
    }
}
