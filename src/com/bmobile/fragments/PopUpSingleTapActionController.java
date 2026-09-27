/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import com.bmobile.customization.AbstractIntListPreferenceController;

public class PopUpSingleTapActionController extends AbstractIntListPreferenceController {

    public PopUpSingleTapActionController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    protected int getDefaultValue() {
        return 1;
    }

    @Override
    protected String getSettingKey() {
        return Settings.System.POP_UP_SINGLE_TAP_ACTION;
    }

    @Override
    protected boolean isSecure() {
        return false;
    }
}
