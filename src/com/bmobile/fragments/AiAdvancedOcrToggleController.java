/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.R;

public class AiAdvancedOcrToggleController extends AiAdvancedFlagToggleController {
    public AiAdvancedOcrToggleController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    String settingsKey() {
        return StudyHelperSettings.KEY_HOMEWORK_OCR;
    }

    @Override
    int defaultValue() {
        return 0;
    }

    @Override
    String assetKind() {
        return "ocr_model";
    }

    @Override
    int baseSummaryRes() {
        return R.string.ai_advanced_ocr_summary_customer;
    }
}
