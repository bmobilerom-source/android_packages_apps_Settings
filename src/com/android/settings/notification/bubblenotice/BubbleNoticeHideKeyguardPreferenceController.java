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
import android.os.UserHandle;
import android.provider.Settings;

import com.android.settings.core.TogglePreferenceController;

import lineageos.providers.LineageSettings;

public class BubbleNoticeHideKeyguardPreferenceController extends TogglePreferenceController {

    public BubbleNoticeHideKeyguardPreferenceController(Context context, String key) {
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
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_HIDE_ON_KEYGUARD,
                1,
                UserHandle.USER_CURRENT) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        int value = isChecked ? 1 : 0;
        LineageSettings.System.putIntForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_HIDE_ON_KEYGUARD,
                value,
                UserHandle.USER_CURRENT);
        Settings.System.putIntForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_HIDE_ON_KEYGUARD,
                value,
                UserHandle.USER_CURRENT);
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
