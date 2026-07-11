/*
 * Copyright (C) 2026 BMobile
 */

package com.bmobile.fragments;

import android.content.Context;
import android.content.pm.PackageManager;

import com.android.settings.core.BasePreferenceController;

public class GameZonePreferenceController extends BasePreferenceController {

    private static final String GAMEHUB_PACKAGE = "com.bmobile.gamehub";

    public GameZonePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        try {
            mContext.getPackageManager().getPackageInfo(GAMEHUB_PACKAGE, 0);
            return AVAILABLE;
        } catch (PackageManager.NameNotFoundException e) {
            return UNSUPPORTED_ON_DEVICE;
        }
    }
}
