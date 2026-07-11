/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.content.Context;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.core.TogglePreferenceController;
import com.android.settings.R;

public class AppLockEnableController extends TogglePreferenceController {

    private PreferenceScreen mScreen;

    public AppLockEnableController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        AppLockHelper helper = AppLockHelper.get(mContext);
        return helper != null && helper.isEnabled();
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        AppLockHelper helper = AppLockHelper.get(mContext);
        if (helper == null) {
            Toast.makeText(mContext, R.string.app_lock_service_unavailable, Toast.LENGTH_LONG)
                    .show();
            return false;
        }
        if (isChecked && !helper.isPasswordSet()) {
            Toast.makeText(mContext, R.string.app_lock_set_password_title, Toast.LENGTH_SHORT)
                    .show();
            return false;
        }
        if (!isChecked) {
            helper.setEnabled(false);
            refreshDependents();
            return true;
        }
        helper.setEnabled(true);
        helper.ensureMandatoryPagesLocked();
        refreshDependents();
        return true;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        AppLockHelper helper = AppLockHelper.get(mContext);
        if (helper == null) {
            preference.setEnabled(false);
            preference.setSummary(R.string.app_lock_service_unavailable);
            return;
        }
        preference.setEnabled(helper.isPasswordSet());
        preference.setSummary(R.string.app_lock_enable_summary);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mScreen = screen;
    }

    private void refreshDependents() {
        if (mScreen == null) {
            return;
        }
        Preference status = mScreen.findPreference("app_lock_set_password");
        if (status != null) {
            new AppLockSetPasswordPreferenceController(mContext, status.getKey()).updateState(status);
        }
        Preference change = mScreen.findPreference("app_lock_change_password");
        if (change != null) {
            new AppLockChangePasswordPreferenceController(mContext, change.getKey()).updateState(change);
        }
        Preference pagesCategory = mScreen.findPreference("app_lock_optional_pages_category");
        if (pagesCategory != null) {
            new AppLockLockedPagesController(mContext).updateState(pagesCategory);
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
