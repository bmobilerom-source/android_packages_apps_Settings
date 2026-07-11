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

import android.app.INotificationManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ParceledListSlice;
import android.os.ServiceManager;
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

    /** Seeded / merged into the hide list when missing. */
    private static final String[] DEFAULT_PACKAGES = {
            "com.aurora.store",
            "de.nulide.findmydevice",
            "org.unifiedpush.distributor.sunup",
            "com.etrisad.zenith",
    };

    /**
     * Never mute these — real system / browser / assistant plumbing.
     * Aurora, FMD, Sunup, and Zenith are intentionally hideable (user wants them silent).
     * Hiding only mutes channels + cancels posted notifications; it does not touch a package's
     * accessibility service or notification-listener binding.
     */
    private static final String[] NEVER_HIDE_PACKAGES = {
            "com.bmobile.inboxai",
            "com.google.android.gm",
            "com.google.android.gms",
            "app.revanced.android.gms",
            "com.android.systemui",
            "com.android.settings",
            // Default SMS — must keep notification banners.
            "org.fossify.messages",
            "com.android.messaging",
            // CalDAV/CardDAV sync status notifications.
            "at.bitfire.davdroid",
            // Browser / system download notifications must stay visible.
            "com.android.providers.downloads",
            "com.android.providers.downloads.ui",
            "com.duckduckgo.mobile.android",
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
            // Belt-and-suspenders: clear any prior sticky bans on protected plumbing apps.
            repairProtectedPackages(context);
        }
    }

    /**
     * Strip protected packages from the hide list and restore their notification state.
     * Safe to call from App Sec UI onResume.
     */
    public static void sanitizeAndRepair(@NonNull Context context) {
        ensureDefaults(context);
        final Set<String> set = new LinkedHashSet<>(getPackagesRaw(context));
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
            restorePackageNotifications(context, pkg);
        }
        // Always repair known plumbing packages even if they were never on the list
        // (e.g. toggled via adb or left sticky after a prior hide).
        repairProtectedPackages(context);
    }

    public static void repairProtectedPackages(@NonNull Context context) {
        for (String pkg : NEVER_HIDE_PACKAGES) {
            try {
                context.getPackageManager().getPackageInfo(pkg, 0);
                restorePackageNotifications(context, pkg);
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
        final List<String> out = new ArrayList<>();
        for (String pkg : getPackagesRaw(context)) {
            if (!isProtectedFromHide(context, pkg)) {
                out.add(pkg);
            }
        }
        return out;
    }

    @NonNull
    private static List<String> getPackagesRaw(@NonNull Context context) {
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
            Log.w(TAG, "Refusing to hide notifications for protected package: " + packageName);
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
            // Channel mute + silencer only — do not package-ban (sticky UID appops).
            setAllChannelsMuted(context, packageName, true);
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
        restorePackageNotifications(context, packageName);
        return true;
    }

    public static void applyAll(@NonNull Context context) {
        sanitizeAndRepair(context);
        final boolean hide = isEnabled(context);
        for (String pkg : getPackages(context)) {
            if (hide) {
                // Prefer channel mute + NLS cancel. Package-level bans set sticky
                // UID POST_NOTIFICATION ignore and can brick push/a11y apps if listed.
                setAllChannelsMuted(context, pkg, true);
            } else {
                restorePackageNotifications(context, pkg);
            }
        }
        if (hide) {
            ensureSilencerAccess(context, true);
        } else {
            ensureSilencerAccess(context, false);
        }
    }

    private static void restorePackageNotifications(@NonNull Context context,
            @NonNull String packageName) {
        setNotificationsAllowed(context, packageName, true);
        setAllChannelsMuted(context, packageName, false);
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
        final PackageManager pm = context.getPackageManager();
        final LinkedHashSet<String> set = new LinkedHashSet<>(getPackagesRaw(context));
        boolean changed = false;
        for (String pkg : DEFAULT_PACKAGES) {
            try {
                pm.getPackageInfo(pkg, 0);
                if (set.add(pkg)) {
                    changed = true;
                }
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        for (String pkg : AuroraStorePermissionsGrantController.PACKAGE_CANDIDATES) {
            try {
                pm.getPackageInfo(pkg, 0);
                if (set.add(pkg)) {
                    changed = true;
                }
            } catch (PackageManager.NameNotFoundException ignored) {
            }
        }
        final String raw = Settings.Secure.getString(context.getContentResolver(), SECURE_PACKAGES);
        if (raw == null || changed) {
            savePackages(context, set);
        }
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
            try {
                backend.setShowBadge(pkg, info.uid, allowed);
            } catch (Exception ignored) {
            }
            Log.d(TAG, "setNotificationsEnabledForPackage " + pkg + " allowed=" + allowed
                    + " result=" + ok + " banned="
                    + backend.getNotificationsBanned(pkg, info.uid));
        } catch (PackageManager.NameNotFoundException e) {
            Log.w(TAG, "Package not installed: " + pkg);
        } catch (Exception e) {
            Log.w(TAG, "Failed to set notifications for " + pkg, e);
        }
    }

    /**
     * Force every channel for {@code pkg} to {@link NotificationManager#IMPORTANCE_NONE} when
     * hiding, so silent/min posts cannot remain visible in the notification shade.
     * When unmuting, restore each channel’s original importance (not a blanket DEFAULT).
     */
    private static void setAllChannelsMuted(@NonNull Context context, @NonNull String pkg,
            boolean mute) {
        try {
            final ApplicationInfo info = context.getPackageManager().getApplicationInfo(pkg, 0);
            final INotificationManager inm = INotificationManager.Stub.asInterface(
                    ServiceManager.getService(Context.NOTIFICATION_SERVICE));
            if (inm == null) {
                return;
            }
            final ParceledListSlice<NotificationChannel> slice =
                    inm.getNotificationChannelsForPackage(pkg, info.uid, false /* includeDeleted */);
            if (slice == null || slice.getList() == null) {
                return;
            }
            int updated = 0;
            for (NotificationChannel channel : slice.getList()) {
                if (channel == null) {
                    continue;
                }
                try {
                    if (mute) {
                        channel.setImportance(NotificationManager.IMPORTANCE_NONE);
                    } else {
                        int restore = channel.getOriginalImportance();
                        if (restore < NotificationManager.IMPORTANCE_NONE
                                || restore > NotificationManager.IMPORTANCE_MAX) {
                            restore = NotificationManager.IMPORTANCE_DEFAULT;
                        }
                        if (restore == NotificationManager.IMPORTANCE_NONE) {
                            restore = NotificationManager.IMPORTANCE_DEFAULT;
                        }
                        channel.setImportance(restore);
                        try {
                            inm.unlockNotificationChannel(pkg, info.uid, channel.getId());
                        } catch (Exception ignored) {
                        }
                    }
                    inm.updateNotificationChannelForPackage(pkg, info.uid, channel);
                    updated++;
                } catch (Exception e) {
                    Log.w(TAG, "Could not update channel " + channel.getId() + " for " + pkg, e);
                }
            }
            Log.d(TAG, "Muted channels for " + pkg + " mute=" + mute + " count=" + updated);
        } catch (PackageManager.NameNotFoundException e) {
            Log.w(TAG, "Package not installed for channel mute: " + pkg);
        } catch (Exception e) {
            Log.w(TAG, "Failed to mute channels for " + pkg, e);
        }
    }
}
