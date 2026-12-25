/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.applications.specialaccess;

import android.content.Context;
import android.provider.Settings;

import com.android.settings.core.TogglePreferenceController;

public class OhubParentConsentController extends TogglePreferenceController {

    public OhubParentConsentController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return OhubHelper.isInstalled(mContext) ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return OhubHelper.isConsentAcknowledged(mContext);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        Settings.Secure.putInt(mContext.getContentResolver(),
                OhubHelper.SECURE_CONSENT_ACK, isChecked ? 1 : 0);
        if (isChecked && OhubHelper.isParentEnabled(mContext)) {
            OhubPermissionGranter.reapplyIfEnabled(mContext);
        }
        if (!isChecked && OhubHelper.isParentEnabled(mContext)) {
            OhubPermissionGranter.setParentEnabled(mContext, false);
        }
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
