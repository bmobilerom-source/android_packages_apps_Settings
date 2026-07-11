/*
 * Copyright (C) 2026 LineageOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.bmobile.fragments;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Process;
import android.os.UserHandle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.preference.Preference;
import androidx.preference.SwitchPreference;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/**
 * Grants or revokes {@link Manifest.permission#WRITE_SECURE_SETTINGS} for Find My Device
 * (FMD), equivalent to {@code adb shell pm grant de.nulide.findmydevice
 * android.permission.WRITE_SECURE_SETTINGS}.
 *
 * <p>Package and permission are hardcoded — never user-configurable.
 */
public class FmdSecureSettingsGrantController extends TogglePreferenceController {

    private static final String TAG = "FmdSecureSettingsGrant";

    public static final String PACKAGE_NAME = "de.nulide.findmydevice";
    public static final String PERMISSION_NAME = Manifest.permission.WRITE_SECURE_SETTINGS;

    public FmdSecureSettingsGrantController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return isPackageInstalled(mContext) ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (!(preference instanceof SwitchPreference)) {
            return;
        }
        final SwitchPreference switchPreference = (SwitchPreference) preference;
        if (!isPackageInstalled(mContext)) {
            switchPreference.setEnabled(false);
            switchPreference.setChecked(false);
            switchPreference.setSummary(R.string.fmd_secure_settings_not_installed);
            return;
        }
        if (!isPermissionRequested(mContext)) {
            switchPreference.setEnabled(false);
            switchPreference.setChecked(isPermissionGranted(mContext));
            switchPreference.setSummary(R.string.fmd_secure_settings_not_requested);
            return;
        }
        switchPreference.setEnabled(true);
        switchPreference.setSummary(R.string.fmd_secure_settings_grant_summary);
        switchPreference.setChecked(isPermissionGranted(mContext));
    }

    @Override
    public boolean isChecked() {
        return isPermissionGranted(mContext);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if (!isPackageInstalled(mContext)) {
            Toast.makeText(mContext, R.string.fmd_secure_settings_not_installed,
                    Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!isPermissionRequested(mContext)) {
            Toast.makeText(mContext, R.string.fmd_secure_settings_not_requested,
                    Toast.LENGTH_SHORT).show();
            return false;
        }
        final PackageManager packageManager = mContext.getPackageManager();
        final UserHandle user = Process.myUserHandle();
        try {
            if (isChecked) {
                packageManager.grantRuntimePermission(PACKAGE_NAME, PERMISSION_NAME, user);
            } else {
                packageManager.revokeRuntimePermission(PACKAGE_NAME, PERMISSION_NAME, user);
            }
            return isPermissionGranted(mContext) == isChecked;
        } catch (SecurityException | IllegalArgumentException e) {
            Log.e(TAG, "Failed to " + (isChecked ? "grant" : "revoke")
                    + " " + PERMISSION_NAME + " for " + PACKAGE_NAME, e);
            Toast.makeText(mContext, R.string.fmd_secure_settings_grant_failed,
                    Toast.LENGTH_LONG).show();
            return false;
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_apps;
    }

    public static boolean isPackageInstalled(@NonNull Context context) {
        try {
            context.getPackageManager().getPackageInfo(PACKAGE_NAME, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static boolean isPermissionRequested(@NonNull Context context) {
        try {
            final PackageInfo packageInfo = context.getPackageManager().getPackageInfo(
                    PACKAGE_NAME, PackageManager.GET_PERMISSIONS);
            if (packageInfo.requestedPermissions == null) {
                return false;
            }
            for (String permission : packageInfo.requestedPermissions) {
                if (PERMISSION_NAME.equals(permission)) {
                    return true;
                }
            }
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
        return false;
    }

    public static boolean isPermissionGranted(@NonNull Context context) {
        return context.getPackageManager().checkPermission(PERMISSION_NAME, PACKAGE_NAME)
                == PackageManager.PERMISSION_GRANTED;
    }
}
