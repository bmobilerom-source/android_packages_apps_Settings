/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.ListPreference;

import com.android.settings.R;

/** Limits Inbox AI model tiers to what fits the device RAM class. */
public final class InboxAiDeviceProfile {

    private InboxAiDeviceProfile() {}

    public static boolean isLowRamDevice(Context context) {
        return InboxAiBridge.isLowRamDevice(context);
    }

    public static boolean isModelModeSupported(Context context, int mode) {
        if (mode == InboxAiSettings.MODE_TINY
                || mode == InboxAiSettings.MODE_FLASH
                || mode == InboxAiSettings.MODE_QUICK
                || mode == InboxAiSettings.MODE_SMART
                || mode == InboxAiSettings.MODE_BETTER
                || mode == InboxAiSettings.MODE_LOGIC
                || mode == InboxAiSettings.MODE_FACTS
                || mode == InboxAiSettings.MODE_ULTIMATE
                || mode == InboxAiSettings.MODE_SUPER) {
            return true;
        }
        return !isLowRamDevice(context);
    }

    public static int sanitizeModelMode(Context context, int mode) {
        return isModelModeSupported(context, mode)
                ? mode : InboxAiSettings.DEFAULT_MODEL_MODE;
    }

    public static void applyModelModeEntries(Context context, ListPreference list) {
        if (isLowRamDevice(context)) {
            list.setEntries(R.array.inbox_ai_model_mode_entries_low_ram);
            list.setEntryValues(R.array.inbox_ai_model_mode_values_low_ram);
        } else {
            list.setEntries(R.array.inbox_ai_model_mode_entries);
            list.setEntryValues(R.array.inbox_ai_model_mode_values);
        }
    }
}
