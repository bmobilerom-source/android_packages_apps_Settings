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

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

/**
 * Cancels notifications from App Sec “hide” packages.
 * Needed for system/product apps (e.g. Aurora Store) whose POST_NOTIFICATIONS is SYSTEM_FIXED
 * and cannot be revoked via NotificationManager.setNotificationsEnabledForPackage.
 */
public class AppSecNotificationSilencerService extends NotificationListenerService {

    private static final String TAG = "AppSecNotifSilencer";

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        silenceActive();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) {
            return;
        }
        if (!AppSecHiddenNotificationHelper.isEnabled(this)) {
            return;
        }
        final String pkg = sbn.getPackageName();
        if (pkg == null) {
            return;
        }
        if (!AppSecHiddenNotificationHelper.getPackages(this).contains(pkg)) {
            return;
        }
        try {
            cancelNotification(sbn.getKey());
        } catch (Exception e) {
            Log.w(TAG, "Failed to cancel " + sbn.getKey(), e);
        }
    }

    private void silenceActive() {
        if (!AppSecHiddenNotificationHelper.isEnabled(this)) {
            return;
        }
        try {
            final StatusBarNotification[] active = getActiveNotifications();
            if (active == null) {
                return;
            }
            for (StatusBarNotification sbn : active) {
                if (sbn == null || sbn.getPackageName() == null) {
                    continue;
                }
                if (AppSecHiddenNotificationHelper.getPackages(this)
                        .contains(sbn.getPackageName())) {
                    cancelNotification(sbn.getKey());
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to silence active notifications", e);
        }
    }
}
