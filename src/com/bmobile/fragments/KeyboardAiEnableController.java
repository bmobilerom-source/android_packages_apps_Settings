/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;

import com.android.settings.core.TogglePreferenceController;

/** System AI hub toggle for on-device Keyboard AI (LatinIME strip). */
public class KeyboardAiEnableController extends TogglePreferenceController {

    public static final String PACKAGE_KEYBOARD_AI = "com.bmobile.keyboardai";
    public static final String KEY_ENABLED = "bmobile_keyboard_ai_enabled";

    public KeyboardAiEnableController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return isInstalled(mContext) ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getInt(mContext.getContentResolver(), KEY_ENABLED, 1) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        try {
            return Settings.Secure.putInt(mContext.getContentResolver(), KEY_ENABLED,
                    isChecked ? 1 : 0);
        } catch (RuntimeException e) {
            android.util.Log.w("KeyboardAiEnable", "setChecked failed", e);
            return false;
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }

    static boolean isInstalled(Context context) {
        try {
            context.getPackageManager().getPackageInfo(PACKAGE_KEYBOARD_AI, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
