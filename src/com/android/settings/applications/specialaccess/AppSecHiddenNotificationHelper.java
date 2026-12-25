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

import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;

import com.android.settings.notification.NotificationBackend;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Stores App Sec “hide notifications” package list and applies blocking. */
public final class AppSecHiddenNotificationHelper {

    private static final String TAG = "AppSecHideNotif";

    public static final String SECURE_ENABLED = "appsec_hide_notif_enabled";
    public static final String SECURE_PACKAGES = "appsec_hide_notif_packages";

    /** Seeded once when the package list setting is still null. */
    private static final String[] DEFAULT_PACKAGES = {
            "com.aurora.store",
            "de.nulide.findmydevice",
    };

    /**
     * Never mute these — system / browser / assistant plumbing.
     * AppSecSettings calls {@link #isProtectedFromHide} / {@link #sanitizeAndRepair}.
     */
    private static final String[] NEVER_HIDE_PACKAGES = {
            "com.bmobile.inboxai",
            "com.google.android.gm",
            "com.google.android.gms",
            "app.revanced.android.gms",
            "com.android.systemui",
            "com.android.settings",
            "org.fossify.messages",
            "com.android.messaging",
            "at.bitfire.davdroid",
            "com.android.providers.downloads",
            "com.android.providers.downloads.ui",
            "com.duckduckgo.mobile.android",
            "com.acutis.firewall",
            "com.android.chrome",
            "org.mozilla.firefox",
            "org.lineageos.jelly",
    };

    private AppSecHiddenNotificationHelper() {
    }

    public static boolean isEnabled(@NonNull Context context) {
        return Settings.Secure.getInt(context.getContentResolver(), SECURE_ENABLED, 0) == 1;
    }

    public static void setEnabled(@NonNull Context context, boolean enabled) {
        Settings.Secure.putInt(context.getContentResolver(), SECURE_ENABLED, enabled ? 1 : 0);
        ensureSilencerAccess(context, enabled);
        applyAll(context);
        if (!enabled) {
            repairProtectedPackages(context);
        }
    }

    /**
     * Strip protected packages from the hide list and restore their notification state.
     * Safe to call from App Sec UI onResume.
     */
    public static void sanitizeAndRepair(@NonNull Context context) {
        ensureDefaults(context);
        final Set<String> set = new LinkedHashSet<>(getPackages(context));
        boolean changed = false;
        final List<String> removed = new ArrayList<>();
        for (String pkg : new ArrayList<>(set)) {
            if (isProtectedFromHide(context, pkg)) {
                set.remove(pkg);
                removed.add(pkg);
                changed = true;
            }
        }
        if (changed) {
            savePackages(context, set);
        }
        for (String pkg : removed) {
            setNotificationsAllowed(context, pkg, true);
        }
        repairProtectedPackages(context);
    }

    public static void repairProtectedPackages(@NonNull Context context) {
        for (String pkg : NEVER_HIDE_PACKAGES) {
            try {
                context.getPackageManager().getPackageInfo(pkg, 0);
                setNotificationsAllowed(context, pkg, true);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
    }

    /** True if this package must never be on the App Sec hide list. */
    public static boolean isProtectedFromHide(@NonNull Context context, @NonNull String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return true;
        }
        if (packageName.equals(context.getPackageName())) {
            return true;
        }
        for (String blocked : NEVER_HIDE_PACKAGES) {
            if (blocked.equals(packageName)) {
                return true;
            }
        }
        return false;
    }

    @NonNull
    public static List<String> getPackages(@NonNull Context context) {
        ensureDefaults(context);
        final String raw = Settings.Secure.getString(context.getContentResolver(), SECURE_PACKAGES);
        if (TextUtils.isEmpty(raw)) {
            return Collections.emptyList();
        }
        final LinkedHashSet<String> set = new LinkedHashSet<>();
        for (String part : raw.split(",")) {
            final String pkg = part.trim();
            if (!TextUtils.isEmpty(pkg)) {
                set.add(pkg);
            }
        }
        return new ArrayList<>(set);
    }

    public static boolean addPackage(@NonNull Context context, @NonNull String packageName) {
        if (TextUtils.isEmpty(packageName) || isProtectedFromHide(context, packageName)) {
            return false;
        }
        ensureDefaults(context);
        final Set<String> set = new LinkedHashSet<>(getPackages(context));
        if (!set.add(packageName)) {
            return false;
        }
        savePackages(context, set);
        if (isEnabled(context)) {
            ensureSilencerAccess(context, true);
            setNotificationsAllowed(context, packageName, false);
        }
        return true;
    }

    public static boolean removePackage(@NonNull Context context, @NonNull String packageName) {
        ensureDefaults(context);
        final Set<String> set = new LinkedHashSet<>(getPackages(context));
        if (!set.remove(packageName)) {
            return false;
        }
        savePackages(context, set);
        // Always restore package-level ban when removed from the list.
        setNotificationsAllowed(context, packageName, true);
        return true;
    }

    public static void applyAll(@NonNull Context context) {
        final boolean hide = isEnabled(context);
        for (String pkg : getPackages(context)) {
            setNotificationsAllowed(context, pkg, !hide);
        }
        if (hide) {
            ensureSilencerAccess(context, true);
        }
    }

    /** Grant/revoke listener access used to cancel SYSTEM_FIXED notification apps. */
    public static void ensureSilencerAccess(@NonNull Context context, boolean enabled) {
        try {
            final NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm == null) {
                return;
            }
            final ComponentName cn = silencerComponent(context);
            nm.setNotificationListenerAccessGranted(cn, enabled);
            if (enabled) {
                NotificationListenerService.requestRebind(cn);
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to update silencer listener access", e);
        }
    }

    @NonNull
    public static ComponentName silencerComponent(@NonNull Context context) {
        return new ComponentName(context, AppSecNotificationSilencerService.class);
    }

    private static void ensureDefaults(@NonNull Context context) {
        final String raw = Settings.Secure.getString(context.getContentResolver(), SECURE_PACKAGES);
        if (raw != null) {
            return;
        }
        final LinkedHashSet<String> seeded = new LinkedHashSet<>();
        final PackageManager pm = context.getPackageManager();
        for (String pkg : DEFAULT_PACKAGES) {
            try {
                pm.getPackageInfo(pkg, 0);
                seeded.add(pkg);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        for (String pkg : AuroraStorePermissionsGrantController.PACKAGE_CANDIDATES) {
            try {
                pm.getPackageInfo(pkg, 0);
                seeded.add(pkg);
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        savePackages(context, seeded);
    }

    private static void savePackages(@NonNull Context context, @NonNull Set<String> packages) {
        Settings.Secure.putString(context.getContentResolver(), SECURE_PACKAGES,
                TextUtils.join(",", packages));
    }

    private static void setNotificationsAllowed(@NonNull Context context, @NonNull String pkg,
            boolean allowed) {
        try {
            final ApplicationInfo info = context.getPackageManager().getApplicationInfo(pkg, 0);
            final NotificationBackend backend = new NotificationBackend();
            // May no-op for SYSTEM_FIXED POST_NOTIFICATIONS (e.g. product Aurora Store).
            final boolean ok = backend.setNotificationsEnabledForPackage(pkg, info.uid, allowed);
            Log.d(TAG, "setNotificationsEnabledForPackage " + pkg + " allowed=" + allowed
                    + " result=" + ok + " banned="
                    + backend.getNotificationsBanned(pkg, info.uid));
        } catch (PackageManager.NameNotFoundException e) {
            Log.w(TAG, "Package not installed: " + pkg);
        } catch (Exception e) {
            Log.w(TAG, "Failed to set notifications for " + pkg, e);
        }
    }
}
