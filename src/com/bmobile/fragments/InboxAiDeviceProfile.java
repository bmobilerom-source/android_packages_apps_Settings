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

    /** Heavy tiers hidden on 4 GB for now — same set as Study Helper. */
    public static boolean isHeavyModeHiddenOnLowRam(int mode) {
        return mode == InboxAiSettings.MODE_LOGIC
                || mode == InboxAiSettings.MODE_BETTER
                || mode == InboxAiSettings.MODE_FACTS
                || mode == InboxAiSettings.MODE_SCHOLAR
                || mode == InboxAiSettings.MODE_HISTORIAN;
    }

    public static boolean isModelModeSupported(Context context, int mode) {
        if (mode == InboxAiSettings.MODE_NONE) {
            return true;
        }
        if (isLowRamDevice(context) && isHeavyModeHiddenOnLowRam(mode)) {
            return false;
        }
        return mode == InboxAiSettings.MODE_TINY
                || mode == InboxAiSettings.MODE_FLASH
                || mode == InboxAiSettings.MODE_QUICK
                || mode == InboxAiSettings.MODE_SMART
                || mode == InboxAiSettings.MODE_BETTER
                || mode == InboxAiSettings.MODE_LOGIC
                || mode == InboxAiSettings.MODE_FACTS
                || mode == InboxAiSettings.MODE_ULTIMATE
                || mode == InboxAiSettings.MODE_SUPER
                || mode == InboxAiSettings.MODE_SCHOLAR
                || mode == InboxAiSettings.MODE_HISTORIAN;
    }

    public static int sanitizeModelMode(Context context, int mode) {
        if (mode == InboxAiSettings.MODE_NONE) {
            return InboxAiSettings.MODE_NONE;
        }
        return isModelModeSupported(context, mode)
                ? mode : InboxAiSettings.DEFAULT_MODEL_MODE;
    }

    public static void applyModelModeEntries(Context context, ListPreference list) {
        if (isLowRamDevice(context)) {
            list.setEntries(R.array.inbox_ai_model_mode_entries_low_ram);
            list.setEntryValues(R.array.inbox_ai_model_mode_values_low_ram);
            return;
        }
        list.setEntries(R.array.inbox_ai_model_mode_entries);
        list.setEntryValues(R.array.inbox_ai_model_mode_values);
    }
}
