/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.R;

public class AiAdvancedWhisperToggleController extends AiAdvancedFlagToggleController {
    public AiAdvancedWhisperToggleController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    String settingsKey() {
        return StudyHelperSettings.KEY_WHISPER_STT;
    }

    @Override
    int defaultValue() {
        return 0;
    }

    @Override
    String assetKind() {
        return "stt_model";
    }

    @Override
    int baseSummaryRes() {
        return R.string.ai_advanced_whisper_summary_customer;
    }
}
