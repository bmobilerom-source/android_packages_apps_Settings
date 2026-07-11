/*
 * Copyright (C) 2026 BashaMobile
 */
package com.bmobile.fragments;

import android.content.Context;
import android.widget.Toast;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

public class DuressPinMainSwitchController extends TogglePreferenceController {

    private final AntiForensicSettings mHost;

    public DuressPinMainSwitchController(Context context, String preferenceKey,
            AntiForensicSettings host) {
        super(context, preferenceKey);
        mHost = host;
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return PrivacySecurityHelper.isDuressPinEnabled(mContext);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if (isChecked && !PrivacySecurityHelper.hasDuressPinConfigured(mContext)) {
            Toast.makeText(mContext, R.string.duress_pin_need_set, Toast.LENGTH_SHORT).show();
            return false;
        }
        final boolean target = isChecked;
        if (mHost != null
                && AutoRebootPinHelper.isMasterLockReady(mContext)
                && AutoRebootPinHelper.requiresChallenge(mContext, AntiForensicSettings.PAGE_ID)) {
            mHost.runWithMasterLock(() ->
                    PrivacySecurityHelper.setDuressPinEnabled(mContext, target));
            return false;
        }
        return PrivacySecurityHelper.setDuressPinEnabled(mContext, isChecked);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
