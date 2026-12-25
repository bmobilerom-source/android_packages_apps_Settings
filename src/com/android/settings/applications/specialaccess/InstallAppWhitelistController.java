/*
 * Copyright (C) 2024 The Android Open Source Project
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
package com.android.settings.applications.specialaccess;

import android.Manifest;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.TwoStatePreference;

import com.android.settings.core.TogglePreferenceController;
import com.android.settings.R;

import java.util.List;

/**
 * Controller for toggling the install app whitelist restriction.
 * When enabled: Downloads are allowed, but only whitelisted apps (Aurora Store, Google Play) can install apps.
 * When disabled: All apps can download and install apps (default behavior).
 */
public class InstallAppWhitelistController extends TogglePreferenceController {

    private static final String SETTINGS_KEY = "install_app_whitelist_enabled";

    public InstallAppWhitelistController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        initializeIfNeeded(mContext);
    }

    @Override
    public int getAvailabilityStatus() {
        // Always available - can be shown in anatolia.xml or special_access.xml
        // The visibility is controlled by settings:isPreferenceVisible in XML
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getInt(mContext.getContentResolver(), SETTINGS_KEY, 0) != 0;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        boolean result = Settings.Secure.putInt(mContext.getContentResolver(), SETTINGS_KEY,
                isChecked ? 1 : 0);
        if (result) {
            if (isChecked) {
                enforceWhitelist();
                Log.d("InstallAppWhitelist",
                        "Whitelist enabled — only approved stores may request installs");
            } else {
                restoreUnknownSourcesAppOps();
                grantAllowedPackages();
                Log.d("InstallAppWhitelist",
                        "Whitelist disabled — AppOps restored, Aurora Store kept allowed");
            }
        }
        return result;
    }

    /**
     * Note: We don't use global user restrictions anymore.
     * Downloads are allowed, but installations are blocked at PackageInstaller level
     * for non-whitelisted apps. This allows APK downloads while preventing installs.
     */

    /**
     * Enforce the whitelist by revoking permissions for all non-whitelisted apps
     * and ensuring whitelisted apps have permission.
     * This is called when the whitelist toggle is enabled.
     */
    private void enforceWhitelist() {
        enforceWhitelistInternal();
    }
    
    /**
     * Internal method to enforce the whitelist.
     * With strict global restriction enabled, this ensures whitelisted apps can still install.
     * Made package-private to allow calling from initializeIfNeeded.
     */
    void enforceWhitelistInternal() {
        try {
            final AppOpsManager appOpsManager = mContext.getSystemService(AppOpsManager.class);
            final PackageManager packageManager = mContext.getPackageManager();
            final Resources res = mContext.getResources();
            final String[] allowedPackages = res.getStringArray(
                    R.array.config_allowed_install_app_packages);

            if (allowedPackages == null || allowedPackages.length == 0) {
                Log.w("InstallAppWhitelist", "No allowed packages configured");
                return;
            }

            Log.d("InstallAppWhitelist", "Enforcing whitelist for " + allowedPackages.length + " allowed packages");

            // Ensure whitelisted apps have installation permissions
            for (String allowedPackage : allowedPackages) {
                try {
                    ApplicationInfo appInfo = packageManager.getApplicationInfo(allowedPackage,
                            PackageManager.MATCH_ALL);
                    if (appInfo != null) {
                        // Grant installation permission to whitelisted apps
                        appOpsManager.setMode(
                                AppOpsManager.OP_REQUEST_INSTALL_PACKAGES,
                                appInfo.uid,
                                allowedPackage,
                                AppOpsManager.MODE_ALLOWED);
                        Log.d("InstallAppWhitelist", "Granted install permission for whitelisted app: " + allowedPackage);
                    }
                } catch (PackageManager.NameNotFoundException e) {
                    // Package not installed, skip
                    Log.d("InstallAppWhitelist", "Whitelisted package not installed: " + allowedPackage);
                }
            }

            final List<ApplicationInfo> apps = packageManager.getInstalledApplications(
                    PackageManager.MATCH_ALL);

            int revokedCount = 0;
            for (ApplicationInfo appInfo : apps) {
                final String packageName = appInfo.packageName;
                if (isNameAllowed(packageName, allowedPackages)
                        || !requestsInstallPackages(packageManager, packageName)) {
                    continue;
                }
                final int mode = appOpsManager.checkOpNoThrow(
                        AppOpsManager.OP_REQUEST_INSTALL_PACKAGES,
                        appInfo.uid,
                        packageName);
                if (mode == AppOpsManager.MODE_ALLOWED) {
                    appOpsManager.setMode(
                            AppOpsManager.OP_REQUEST_INSTALL_PACKAGES,
                            appInfo.uid,
                            packageName,
                            AppOpsManager.MODE_ERRORED);
                    revokedCount++;
                }
            }

            Log.d("InstallAppWhitelist", "Whitelist enforced - revoked permissions for " + revokedCount + " non-whitelisted apps");

        } catch (Exception e) {
            Log.e("InstallAppWhitelist", "Error enforcing whitelist", e);
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_apps;
    }

    /**
     * Check if the whitelist restriction is enabled.
     * This is a static method that can be called from other classes.
     * Defaults to enabled (1) for security.
     */
    public static boolean isWhitelistEnabled(Context context) {
        if (context == null) {
            return false;
        }
        return Settings.Secure.getInt(context.getContentResolver(), SETTINGS_KEY, 0) != 0;
    }

    /**
     * Returns whether {@code packageName} is in {@link R.array#config_allowed_install_app_packages}.
     *
     * <p>When the whitelist restriction is enabled, only these packages should be able to request
     * install (unknown sources) permission.</p>
     */
    public static boolean isPackageWhitelisted(Context context, String packageName) {
        if (context == null || TextUtils.isEmpty(packageName)) {
            return false;
        }
        final String[] allowedPackages = context.getResources().getStringArray(
                R.array.config_allowed_install_app_packages);
        if (allowedPackages == null || allowedPackages.length == 0) {
            return false;
        }
        for (String allowedPackage : allowedPackages) {
            if (TextUtils.equals(packageName, allowedPackage)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Initialize the whitelist setting if missing (default off) and keep approved stores allowed.
     */
    public static void initializeIfNeeded(Context context) {
        if (context == null) {
            return;
        }
        // Check if setting exists by trying to get it with a sentinel value
        // If the key doesn't exist, getInt returns the default (-1)
        final int currentValue = Settings.Secure.getInt(context.getContentResolver(),
                SETTINGS_KEY, -1);
        if (currentValue == -1) {
            Settings.Secure.putInt(context.getContentResolver(), SETTINGS_KEY, 0);
        }
        final InstallAppWhitelistController controller =
                new InstallAppWhitelistController(context, "install_app_whitelist_toggle");
        controller.grantAllowedPackages();
        if (isWhitelistEnabled(context)) {
            controller.enforceWhitelistInternal();
        }
    }

    private void restoreUnknownSourcesAppOps() {
        try {
            final AppOpsManager appOpsManager = mContext.getSystemService(AppOpsManager.class);
            final PackageManager packageManager = mContext.getPackageManager();
            final String[] allowedPackages = mContext.getResources().getStringArray(
                    R.array.config_allowed_install_app_packages);
            final List<ApplicationInfo> apps = packageManager.getInstalledApplications(
                    PackageManager.MATCH_ALL);
            for (ApplicationInfo appInfo : apps) {
                if (isNameAllowed(appInfo.packageName, allowedPackages)
                        || !requestsInstallPackages(packageManager, appInfo.packageName)) {
                    continue;
                }
                final int mode = appOpsManager.checkOpNoThrow(
                        AppOpsManager.OP_REQUEST_INSTALL_PACKAGES, appInfo.uid, appInfo.packageName);
                if (mode == AppOpsManager.MODE_ERRORED) {
                    appOpsManager.setMode(AppOpsManager.OP_REQUEST_INSTALL_PACKAGES,
                            appInfo.uid, appInfo.packageName, AppOpsManager.MODE_DEFAULT);
                }
            }
        } catch (Exception e) {
            Log.e("InstallAppWhitelist", "Error restoring unknown-sources AppOps", e);
        }
    }

    void grantAllowedPackages() {
        try {
            final AppOpsManager appOpsManager = mContext.getSystemService(AppOpsManager.class);
            final PackageManager packageManager = mContext.getPackageManager();
            final String[] allowedPackages = mContext.getResources().getStringArray(
                    R.array.config_allowed_install_app_packages);
            if (allowedPackages == null) {
                return;
            }
            for (String allowedPackage : allowedPackages) {
                try {
                    ApplicationInfo appInfo = packageManager.getApplicationInfo(allowedPackage,
                            PackageManager.MATCH_ALL);
                    appOpsManager.setMode(AppOpsManager.OP_REQUEST_INSTALL_PACKAGES,
                            appInfo.uid, allowedPackage, AppOpsManager.MODE_ALLOWED);
                } catch (PackageManager.NameNotFoundException ignored) {
                }
            }
        } catch (Exception e) {
            Log.e("InstallAppWhitelist", "Error granting allowed installers", e);
        }
    }

    private static boolean isNameAllowed(String packageName, String[] allowedPackages) {
        if (allowedPackages == null) {
            return false;
        }
        for (String allowedPackage : allowedPackages) {
            if (TextUtils.equals(packageName, allowedPackage)) {
                return true;
            }
        }
        return false;
    }

    private static boolean requestsInstallPackages(PackageManager packageManager,
            String packageName) {
        try {
            final PackageInfo info = packageManager.getPackageInfo(packageName,
                    PackageManager.GET_PERMISSIONS);
            if (info.requestedPermissions == null) {
                return false;
            }
            for (String permission : info.requestedPermissions) {
                if (Manifest.permission.REQUEST_INSTALL_PACKAGES.equals(permission)) {
                    return true;
                }
            }
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        return false;
    }
}

