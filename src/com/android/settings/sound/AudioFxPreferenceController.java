/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.sound;

import android.content.Context;

import com.android.settings.core.BasePreferenceController;

/** Hidden on bmobile Media page: global EQ rarely affects streaming apps (Muzza/ExoPlayer). */
public class AudioFxPreferenceController extends BasePreferenceController {

    static final String PACKAGE_AUDIOFX = "org.lineageos.audiofx";

    public AudioFxPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return UNSUPPORTED_ON_DEVICE;
    }
}
