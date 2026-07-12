/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.R;

public class AiAdvancedMiniRagController extends AiAdvancedFlagToggleController {
    public AiAdvancedMiniRagController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    String settingsKey() {
        return StudyHelperSettings.KEY_MINI_RAG;
    }

    @Override
    int defaultValue() {
        return 1;
    }

    @Override
    int baseSummaryRes() {
        return R.string.ai_advanced_mini_rag_summary;
    }
}
