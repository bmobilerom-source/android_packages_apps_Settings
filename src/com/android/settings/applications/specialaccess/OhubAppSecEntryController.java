/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.applications.specialaccess;

import android.content.Context;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** App Sec → RustDesk; visible when the app is installed or the ROM includes OHUB modules. */
public class OhubAppSecEntryController extends BasePreferenceController {

    public OhubAppSecEntryController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return OhubHelper.shouldShowAppSecEntry(mContext) ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference == null) {
            return;
        }
        if (OhubHelper.isInstalled(mContext)) {
            preference.setSummary(R.string.appsec_ohub_entry_summary);
            return;
        }
        if (OhubHelper.isIncludedInProductBuild()) {
            preference.setSummary(R.string.appsec_ohub_missing_from_image);
            return;
        }
        preference.setSummary(R.string.appsec_ohub_entry_summary);
    }
}
