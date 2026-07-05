/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;
import com.android.settings.R;

public class AppLockPasswordStatusController extends BasePreferenceController {

    public AppLockPasswordStatusController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        AppLockHelper helper = AppLockHelper.get(mContext);
        if (helper == null) {
            preference.setSummary(R.string.app_lock_service_unavailable);
            return;
        }
        preference.setSummary(mContext.getString(helper.isPasswordSet()
                ? R.string.app_lock_password_set
                : R.string.app_lock_password_not_set));
    }
}
