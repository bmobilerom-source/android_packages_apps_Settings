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

import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Cancels notifications from App Sec “hide” packages — including silent / low-importance
 * posts that still appear in the shade when package-level bans are SYSTEM_FIXED.
 *
 * <p>Every notification from a listed package is cancelled (including that app’s own download
 * progress). Browser / system DownloadProvider posts are not on this list and must stay visible.
 */
public class AppSecNotificationSilencerService extends NotificationListenerService {

    private static final String TAG = "AppSecNotifSilencer";
    private static final long[] RESWEEP_DELAYS_MS = { 100L, 400L, 1200L };

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mResweep = this::silenceActive;

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        silenceActive();
        scheduleResweeps();
    }

    @Override
    public void onListenerDisconnected() {
        mHandler.removeCallbacks(mResweep);
        super.onListenerDisconnected();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        silenceIfNeeded(sbn);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn,
            RankingMap rankingMap) {
        silenceIfNeeded(sbn);
    }

    private void silenceIfNeeded(StatusBarNotification sbn) {
        if (sbn == null || !shouldSilencePackage(sbn.getPackageName())) {
            return;
        }
        cancelForPackage(sbn.getPackageName(), sbn);
        scheduleResweeps();
    }

    private void silenceActive() {
        if (!AppSecHiddenNotificationHelper.isEnabled(this)) {
            return;
        }
        final Set<String> pkgs = new LinkedHashSet<>(
                AppSecHiddenNotificationHelper.getPackages(this));
        if (pkgs.isEmpty()) {
            return;
        }
        try {
            final StatusBarNotification[] active = getActiveNotifications();
            if (active == null || active.length == 0) {
                return;
            }
            final List<String> keys = new ArrayList<>();
            for (StatusBarNotification sbn : active) {
                if (sbn == null || sbn.getPackageName() == null) {
                    continue;
                }
                if (pkgs.contains(sbn.getPackageName())) {
                    keys.add(sbn.getKey());
                }
            }
            if (!keys.isEmpty()) {
                cancelNotifications(keys.toArray(new String[0]));
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to silence active notifications", e);
        }
    }

    private void cancelForPackage(String pkg, StatusBarNotification posted) {
        final List<String> keys = new ArrayList<>();
        if (posted != null && posted.getKey() != null) {
            keys.add(posted.getKey());
        }
        try {
            final StatusBarNotification[] active = getActiveNotifications();
            if (active != null) {
                for (StatusBarNotification sbn : active) {
                    if (sbn == null || sbn.getKey() == null) {
                        continue;
                    }
                    if (pkg.equals(sbn.getPackageName()) && !keys.contains(sbn.getKey())) {
                        keys.add(sbn.getKey());
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to list active for " + pkg, e);
        }
        if (keys.isEmpty()) {
            return;
        }
        try {
            cancelNotifications(keys.toArray(new String[0]));
        } catch (Exception e) {
            Log.w(TAG, "Failed to cancel keys for " + pkg, e);
            for (String key : keys) {
                try {
                    cancelNotification(key);
                } catch (Exception inner) {
                    Log.w(TAG, "Failed to cancel " + key, inner);
                }
            }
        }
        // Extra pass for stubborn silent / FGS posts that reappear briefly.
        for (String key : keys) {
            try {
                snoozeNotification(key, Long.MAX_VALUE / 4);
            } catch (Exception ignored) {
                // Older builds / restricted keys may reject snooze.
            }
        }
    }

    private boolean shouldSilencePackage(String pkg) {
        if (pkg == null || !AppSecHiddenNotificationHelper.isEnabled(this)) {
            return false;
        }
        return AppSecHiddenNotificationHelper.getPackages(this).contains(pkg);
    }

    private void scheduleResweeps() {
        mHandler.removeCallbacks(mResweep);
        for (long delay : RESWEEP_DELAYS_MS) {
            mHandler.postDelayed(mResweep, delay);
        }
    }
}
