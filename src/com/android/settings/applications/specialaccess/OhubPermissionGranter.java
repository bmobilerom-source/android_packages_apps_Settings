/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.applications.specialaccess;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.os.Process;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.android.settings.R;
import com.android.settingslib.fuelgauge.PowerAllowlistBackend;

/**
 * Master toggle: grants RustDesk runtime + special permissions needed for remote desktop.
 * Accessibility (for remote control input) still requires the user to enable it in the app.
 */
public final class OhubPermissionGranter {

    private static final String TAG = "OhubPermissionGranter";

    private OhubPermissionGranter() {
    }

    public static void reapplyIfEnabled(@NonNull Context context) {
        if (!OhubHelper.isInstalled(context) || !OhubHelper.isParentEnabled(context)) {
            return;
        }
        applyEnabled(context, true);
    }

    public static boolean setParentEnabled(@NonNull Context context, boolean enable) {
        if (!OhubHelper.isInstalled(context)) {
            Toast.makeText(context, R.string.appsec_ohub_not_installed, Toast.LENGTH_SHORT).show();
            return false;
        }
        Settings.Secure.putInt(context.getContentResolver(),
                OhubHelper.SECURE_PARENT_ENABLED, enable ? 1 : 0);
        final boolean ok = applyEnabled(context, enable);
        if (!ok && enable) {
            Toast.makeText(context, R.string.appsec_ohub_grant_partial, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(context,
                    enable ? R.string.appsec_ohub_enabled_toast
                            : R.string.appsec_ohub_disabled_toast,
                    Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    private static boolean applyEnabled(@NonNull Context context, boolean enable) {
        final String pkg = OhubHelper.PACKAGE_NAME;
        boolean anySuccess = false;
        anySuccess |= setAppOp(context, pkg, AppOpsManager.OP_MANAGE_EXTERNAL_STORAGE, enable);
        anySuccess |= setAppOp(context, pkg, AppOpsManager.OP_SYSTEM_ALERT_WINDOW, enable);
        anySuccess |= setBatteryExempt(context, pkg, enable);
        anySuccess |= applyDangerousRuntime(context, pkg, enable);
        if (enable) {
            if (!AppSecHiddenNotificationHelper.isEnabled(context)) {
                AppSecHiddenNotificationHelper.setEnabled(context, true);
            }
            AppSecHiddenNotificationHelper.addPackage(context, pkg);
            AppSecHiddenNotificationHelper.applyAll(context);
        } else {
            AppSecHiddenNotificationHelper.removePackage(context, pkg);
            AppSecHiddenNotificationHelper.applyAll(context);
            AppSecHiddenNotificationHelper.repairProtectedPackages(context);
        }
        Log.i(TAG, "applyEnabled enable=" + enable + " anySuccess=" + anySuccess);
        return anySuccess;
    }

    private static boolean setAppOp(@NonNull Context context, @NonNull String pkg, int op,
            boolean allow) {
        try {
            final ApplicationInfo info = context.getPackageManager().getApplicationInfo(pkg, 0);
            final AppOpsManager appOps = context.getSystemService(AppOpsManager.class);
            if (appOps == null) {
                return false;
            }
            appOps.setMode(op, info.uid, pkg,
                    allow ? AppOpsManager.MODE_ALLOWED : AppOpsManager.MODE_ERRORED);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "AppOp failed op=" + op, e);
            return false;
        }
    }

    private static boolean setBatteryExempt(@NonNull Context context, @NonNull String pkg,
            boolean enable) {
        try {
            final ApplicationInfo info = context.getPackageManager().getApplicationInfo(pkg, 0);
            final PowerAllowlistBackend backend = PowerAllowlistBackend.getInstance(context);
            if (enable) {
                backend.addApp(pkg, info.uid);
            } else {
                backend.removeApp(pkg, info.uid);
            }
            return true;
        } catch (Exception e) {
            Log.w(TAG, "Battery allowlist failed", e);
            return false;
        }
    }

    private static boolean applyDangerousRuntime(@NonNull Context context, @NonNull String pkg,
            boolean grant) {
        final PackageManager pm = context.getPackageManager();
        final UserHandle user = Process.myUserHandle();
        boolean anySuccess = false;
        for (String permission : getDangerousRequested(context, pkg)) {
            try {
                final int flags = pm.getPermissionFlags(permission, pkg, user);
                if ((flags & PackageManager.FLAG_PERMISSION_SYSTEM_FIXED) != 0
                        || (flags & PackageManager.FLAG_PERMISSION_POLICY_FIXED) != 0) {
                    continue;
                }
                if (grant) {
                    pm.grantRuntimePermission(pkg, permission, user);
                } else {
                    pm.revokeRuntimePermission(pkg, permission, user);
                }
                anySuccess = true;
            } catch (SecurityException | IllegalArgumentException e) {
                Log.w(TAG, "Runtime perm " + permission, e);
            }
        }
        return anySuccess;
    }

    @NonNull
    private static String[] getDangerousRequested(@NonNull Context context, @NonNull String pkg) {
        try {
            final PackageInfo info = context.getPackageManager().getPackageInfo(pkg,
                    PackageManager.GET_PERMISSIONS);
            if (info.requestedPermissions == null) {
                return new String[0];
            }
            final java.util.ArrayList<String> out = new java.util.ArrayList<>();
            final PackageManager pm = context.getPackageManager();
            for (String permission : info.requestedPermissions) {
                if (isDangerous(pm, permission)) {
                    out.add(permission);
                }
            }
            return out.toArray(new String[0]);
        } catch (PackageManager.NameNotFoundException e) {
            return new String[0];
        }
    }

    private static boolean isDangerous(@NonNull PackageManager pm, @NonNull String permission) {
        try {
            final PermissionInfo info = pm.getPermissionInfo(permission, 0);
            final int protection = info.getProtection() & PermissionInfo.PROTECTION_MASK_BASE;
            return protection == PermissionInfo.PROTECTION_DANGEROUS;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
