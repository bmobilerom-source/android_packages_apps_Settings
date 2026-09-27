/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import com.bmobile.customization.AbstractIntListPreferenceController;

public class PopUpDoubleTapActionController extends AbstractIntListPreferenceController {

    public PopUpDoubleTapActionController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    protected int getDefaultValue() {
        return 2;
    }

    @Override
    protected String getSettingKey() {
        return Settings.System.POP_UP_DOUBLE_TAP_ACTION;
    }

    @Override
    protected boolean isSecure() {
        return false;
    }
}
