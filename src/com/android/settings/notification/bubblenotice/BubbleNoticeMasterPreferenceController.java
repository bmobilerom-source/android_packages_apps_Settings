/*
 * Copyright (C) 2026 The LineageOS Project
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

package com.android.settings.notification.bubblenotice;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;

import com.android.settings.core.TogglePreferenceController;

import java.util.LinkedHashSet;
import java.util.Set;

import lineageos.providers.LineageSettings;

/** Master switch for Bubble Notice; disables Dynamic Island when turned on. */
public class BubbleNoticeMasterPreferenceController extends TogglePreferenceController {

    private static final String[] PREFERRED_PACKAGES = new String[] {
            "com.android.messaging",
            "com.bmobile.safealert",
    };

    public BubbleNoticeMasterPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return LineageSettings.System.getIntForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE,
                0,
                UserHandle.USER_CURRENT) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        LineageSettings.System.putIntForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE,
                isChecked ? 1 : 0,
                UserHandle.USER_CURRENT);
        Settings.System.putIntForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE,
                isChecked ? 1 : 0,
                UserHandle.USER_CURRENT);
        if (isChecked) {
            LineageSettings.System.putIntForUser(
                    mContext.getContentResolver(),
                    LineageSettings.System.STATUS_BAR_DYNAMIC_ISLAND,
                    0,
                    UserHandle.USER_CURRENT);
            Settings.System.putIntForUser(
                    mContext.getContentResolver(),
                    LineageSettings.System.STATUS_BAR_DYNAMIC_ISLAND,
                    0,
                    UserHandle.USER_CURRENT);
            LineageSettings.System.putIntForUser(
                    mContext.getContentResolver(),
                    LineageSettings.System.STATUS_BAR_DYNAMIC_ISLAND_AUTO_CUTOUT,
                    0,
                    UserHandle.USER_CURRENT);
            Settings.System.putIntForUser(
                    mContext.getContentResolver(),
                    LineageSettings.System.STATUS_BAR_DYNAMIC_ISLAND_AUTO_CUTOUT,
                    0,
                    UserHandle.USER_CURRENT);
            seedPreferredAppsIfEmpty();
        }
        return true;
    }

    /**
     * First enable seeds Messages + SafeAlert when installed.
     * Vendor defaults often write an empty string — treat that like unset.
     */
    private void seedPreferredAppsIfEmpty() {
        String raw = LineageSettings.System.getStringForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_ENABLED_APPS,
                UserHandle.USER_CURRENT);
        if (raw == null) {
            raw = Settings.System.getStringForUser(
                    mContext.getContentResolver(),
                    LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_ENABLED_APPS,
                    UserHandle.USER_CURRENT);
        }
        if (raw != null && !raw.trim().isEmpty()) {
            return;
        }
        PackageManager pm = mContext.getPackageManager();
        Set<String> seeded = new LinkedHashSet<>();
        for (String pkg : PREFERRED_PACKAGES) {
            try {
                pm.getApplicationInfo(pkg, 0);
                seeded.add(pkg);
            } catch (PackageManager.NameNotFoundException ignored) {
                // Only pre-enable installed apps.
            }
        }
        String value = TextUtils.join(",", seeded);
        LineageSettings.System.putStringForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_ENABLED_APPS,
                value,
                UserHandle.USER_CURRENT);
        Settings.System.putStringForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_ENABLED_APPS,
                value,
                UserHandle.USER_CURRENT);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
