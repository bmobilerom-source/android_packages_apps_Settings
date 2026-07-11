/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.preference.PreferenceManager.OnActivityResultListener;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Launches the installed-app picker for private page lock. */
public class AppLockAddAppPreferenceController extends BasePreferenceController
        implements OnActivityResultListener {

    public static final int REQUEST_PICK_APP = 2101;
    private static final String PREFERENCE_KEY = "app_lock_add_installed_app";

    @Nullable
    private final AppLockSettings mFragment;

    public AppLockAddAppPreferenceController(Context context, @Nullable AppLockSettings fragment) {
        super(context, PREFERENCE_KEY);
        mFragment = fragment;
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        AppLockHelper helper = AppLockHelper.get(mContext);
        if (helper == null) {
            preference.setEnabled(false);
            preference.setSummary(R.string.app_lock_service_unavailable);
            return;
        }
        if (!helper.isPasswordSet()) {
            preference.setEnabled(false);
            preference.setSummary(R.string.app_lock_set_password_title);
            return;
        }
        preference.setEnabled(true);
        preference.setSummary(R.string.app_lock_add_installed_app_summary);
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!PREFERENCE_KEY.equals(preference.getKey())) {
            return false;
        }
        AppLockHelper helper = AppLockHelper.get(mContext);
        if (helper == null) {
            Toast.makeText(mContext, R.string.app_lock_service_unavailable, Toast.LENGTH_LONG)
                    .show();
            return true;
        }
        if (!helper.isPasswordSet()) {
            Toast.makeText(mContext, R.string.app_lock_set_password_title, Toast.LENGTH_SHORT)
                    .show();
            return true;
        }
        Intent intent = new Intent(mContext, AppLockPickAppActivity.class);
        if (mFragment != null) {
            mFragment.startActivityForResult(intent, REQUEST_PICK_APP);
        } else if (mContext instanceof Activity) {
            ((Activity) mContext).startActivityForResult(intent, REQUEST_PICK_APP);
        } else {
            return false;
        }
        return true;
    }

    @Override
    public boolean onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_PICK_APP || resultCode != Activity.RESULT_OK) {
            return false;
        }
        if (!handlePickResult(mContext, data)) {
            return false;
        }
        if (mFragment != null) {
            mFragment.refreshRegisteredAppsUi();
        }
        return true;
    }

    /** Called from {@link AppLockSettings#onActivityResult}. */
    public static boolean handlePickResult(Context context, Intent data) {
        if (context == null || data == null) {
            return false;
        }
        String pageId = data.getStringExtra(AppLockPickAppActivity.EXTRA_PAGE_ID);
        String packageName = data.getStringExtra(AppLockPickAppActivity.EXTRA_PACKAGE_NAME);
        String label = data.getStringExtra(AppLockPickAppActivity.EXTRA_APP_LABEL);
        if (pageId == null || packageName == null) {
            return false;
        }
        AppLockHelper helper = AppLockHelper.get(context);
        if (helper == null) {
            Toast.makeText(context, R.string.app_lock_service_unavailable, Toast.LENGTH_LONG)
                    .show();
            return false;
        }
        if (helper.hasCustomAppEntry(pageId)) {
            if (!helper.isPageProtected(pageId)) {
                helper.addLockedPage(pageId);
            }
            Toast.makeText(context, R.string.app_lock_app_already_protected, Toast.LENGTH_SHORT)
                    .show();
            return true;
        }
        if (helper.isPageProtected(pageId)) {
            Toast.makeText(context, R.string.app_lock_app_already_protected, Toast.LENGTH_SHORT)
                    .show();
            return false;
        }
        if (label == null) {
            label = packageName;
        }
        helper.registerCustomApp(pageId, packageName, label);
        Toast.makeText(context, R.string.app_lock_app_added, Toast.LENGTH_SHORT).show();
        return true;
    }
}
