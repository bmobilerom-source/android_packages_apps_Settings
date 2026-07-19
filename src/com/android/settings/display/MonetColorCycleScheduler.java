/*
 * Copyright (C) 2025 The LineageOS Project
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

package com.android.settings.display;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/** Schedules repeating Monet color cycle alarms. */
public final class MonetColorCycleScheduler {

    static final String KEY_COLOR_CYCLING = "monet_color_cycling";
    static final String KEY_CYCLE_INDEX = "monet_color_cycle_index";

    private static final int CYCLE_INTERVAL_MS = 3 * 60_000;
    /** Distinct from other Monet alarms (e.g. time-based uses request code 0). */
    private static final int ALARM_REQUEST_CODE = 0x4D4F4E45;

    private MonetColorCycleScheduler() {
    }

    static boolean isCyclingEnabled(Context context) {
        return Settings.Secure.getInt(context.getContentResolver(), KEY_COLOR_CYCLING, 0) == 1;
    }

    /** User enabled cycling: apply the first swatch and arm the repeating alarm. */
    public static void enable(Context context) {
        if (!isCyclingEnabled(context)) {
            return;
        }
        Settings.Secure.putInt(context.getContentResolver(), KEY_CYCLE_INDEX, 0);
        MonetColorCycleReceiver.applyNextCycle(context);
        scheduleNext(context);
    }

    /** User disabled cycling: cancel alarms and do not change the current theme. */
    public static void stop(Context context) {
        cancelAlarm(context);
    }

    /** After boot, reschedule only when cycling remains enabled (no immediate color jump). */
    public static void rescheduleIfEnabled(Context context) {
        if (!isCyclingEnabled(context)) {
            cancelAlarm(context);
            return;
        }
        scheduleNext(context);
    }

    static void scheduleNext(Context context) {
        if (!isCyclingEnabled(context)) {
            cancelAlarm(context);
            return;
        }

        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (alarmManager == null) {
            return;
        }

        alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + CYCLE_INTERVAL_MS,
                getPendingIntent(context));
    }

    private static void cancelAlarm(Context context) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (alarmManager == null) {
            return;
        }
        alarmManager.cancel(getPendingIntent(context));
    }

    private static PendingIntent getPendingIntent(Context context) {
        return PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                new Intent(MonetColorCycleReceiver.ACTION_COLOR_CYCLE)
                        .setPackage(context.getPackageName()),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
