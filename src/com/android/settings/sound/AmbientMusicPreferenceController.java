/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.sound;

import android.content.Context;
import android.content.pm.PackageManager;

import com.android.settings.core.BasePreferenceController;

/** Shows Ambient Music entry when vendor prebuilt com.sourajitk.ambient_music is installed. */
public class AmbientMusicPreferenceController extends BasePreferenceController {

    static final String PACKAGE_AMBIENT_MUSIC = "com.sourajitk.ambient_music";

    public AmbientMusicPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        try {
            mContext.getPackageManager().getPackageInfo(PACKAGE_AMBIENT_MUSIC, 0);
            return AVAILABLE;
        } catch (PackageManager.NameNotFoundException e) {
            return UNSUPPORTED_ON_DEVICE;
        }
    }
}
