/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class AppLockSetPasswordPreferenceController extends BasePreferenceController {

    public static final int REQUEST_SET_PASSWORD = 2100;

    public AppLockSetPasswordPreferenceController(Context context, String preferenceKey) {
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
            preference.setEnabled(true);
            preference.setSummary(R.string.app_lock_service_unavailable);
            return;
        }
        if (helper.isPasswordSet()) {
            preference.setEnabled(false);
            preference.setSummary(R.string.app_lock_password_set);
        } else {
            preference.setEnabled(true);
            preference.setSummary(null);
        }
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return false;
        }
        AppLockHelper helper = AppLockHelper.get(mContext);
        if (helper == null) {
            Toast.makeText(mContext, R.string.app_lock_service_unavailable, Toast.LENGTH_LONG)
                    .show();
            return true;
        }
        if (helper.isPasswordSet()) {
            return false;
        }
        if (!(mContext instanceof Activity)) {
            return false;
        }
        Intent intent = new Intent(mContext, AppLockSetPasswordActivity.class);
        intent.putExtra(AppLockSetPasswordActivity.EXTRA_CHANGE_MODE, false);
        ((Activity) mContext).startActivityForResult(intent, REQUEST_SET_PASSWORD);
        return true;
    }
}
