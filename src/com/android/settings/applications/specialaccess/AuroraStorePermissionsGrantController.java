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
import androidx.preference.Preference;
import androidx.preference.SwitchPreference;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;
import com.android.settingslib.fuelgauge.PowerAllowlistBackend;

/**
 * Enables Aurora Store for real use: install packages, all-files storage, battery exemption,
 * plus any grantable dangerous runtime permissions.
 *
 * <p>Note: product/system Aurora builds often ship with POST_NOTIFICATIONS as SYSTEM_FIXED;
 * those cannot be revoked and are skipped.
 */
public class AuroraStorePermissionsGrantController extends TogglePreferenceController {

    private static final String TAG = "AuroraStorePermGrant";
    public static final String SECURE_ENABLED = "appsec_aurora_grant_enabled";

    public static final String[] PACKAGE_CANDIDATES = {
            "com.aurora.store",
            "com.aurora.store.nightly",
    };

    public AuroraStorePermissionsGrantController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return resolvePackage(mContext) != null ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (!(preference instanceof SwitchPreference)) {
            return;
        }
        final SwitchPreference switchPreference = (SwitchPreference) preference;
        final String pkg = resolvePackage(mContext);
        if (pkg == null) {
            switchPreference.setEnabled(false);
            switchPreference.setChecked(false);
            switchPreference.setSummary(R.string.appsec_aurora_grant_not_installed);
            return;
        }
        switchPreference.setEnabled(true);
        switchPreference.setSummary(R.string.appsec_aurora_grant_summary);
        switchPreference.setChecked(isChecked());
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getInt(mContext.getContentResolver(), SECURE_ENABLED, 0) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        final String pkg = resolvePackage(mContext);
        if (pkg == null) {
            Toast.makeText(mContext, R.string.appsec_aurora_grant_not_installed,
                    Toast.LENGTH_SHORT).show();
            return false;
        }
        final boolean ok = applyAll(mContext, pkg, isChecked);
        Settings.Secure.putInt(mContext.getContentResolver(), SECURE_ENABLED, isChecked ? 1 : 0);
        if (!ok) {
            Toast.makeText(mContext, R.string.appsec_aurora_grant_failed,
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(mContext,
                    isChecked ? R.string.appsec_aurora_grant_applied
                            : R.string.appsec_aurora_grant_revoked,
                    Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_apps;
    }

    /** Re-apply grants when App Sec opens and the toggle is on. */
    public static void reapplyIfEnabled(@NonNull Context context) {
        if (Settings.Secure.getInt(context.getContentResolver(), SECURE_ENABLED, 0) != 1) {
            return;
        }
        final String pkg = resolvePackage(context);
        if (pkg == null) {
            return;
        }
        applyAll(context, pkg, true);
    }

    static String resolvePackage(@NonNull Context context) {
        final PackageManager pm = context.getPackageManager();
        for (String candidate : PACKAGE_CANDIDATES) {
            try {
                pm.getPackageInfo(candidate, 0);
                return candidate;
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        return null;
    }

    static boolean applyAll(@NonNull Context context, @NonNull String pkg, boolean enable) {
        boolean anySuccess = false;
        anySuccess |= setAppOp(context, pkg, AppOpsManager.OP_REQUEST_INSTALL_PACKAGES, enable);
        anySuccess |= setAppOp(context, pkg, AppOpsManager.OP_MANAGE_EXTERNAL_STORAGE, enable);
        anySuccess |= setBatteryExempt(context, pkg, enable);
        anySuccess |= applyDangerousRuntime(context, pkg, enable);
        Log.i(TAG, "applyAll pkg=" + pkg + " enable=" + enable + " anySuccess=" + anySuccess);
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
            Log.d(TAG, "AppOp " + op + " for " + pkg + " -> "
                    + (allow ? "ALLOWED" : "ERRORED"));
            return true;
        } catch (Exception e) {
            Log.w(TAG, "Failed AppOp " + op + " for " + pkg, e);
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
            Log.d(TAG, "Battery allowlist " + pkg + " -> " + enable);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "Failed battery allowlist for " + pkg, e);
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
                    Log.d(TAG, "Skip fixed permission " + permission);
                    continue;
                }
                if (grant) {
                    pm.grantRuntimePermission(pkg, permission, user);
                } else {
                    pm.revokeRuntimePermission(pkg, permission, user);
                }
                anySuccess = true;
                Log.d(TAG, (grant ? "Granted " : "Revoked ") + permission);
            } catch (SecurityException | IllegalArgumentException e) {
                Log.w(TAG, "Failed to " + (grant ? "grant" : "revoke")
                        + " " + permission + " for " + pkg, e);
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
