/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.R;

public class AiAdvancedSemanticToggleController extends AiAdvancedFlagToggleController {
    public AiAdvancedSemanticToggleController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    String settingsKey() {
        return StudyHelperSettings.KEY_SEMANTIC_RAG;
    }

    @Override
    int defaultValue() {
        return 0;
    }

    @Override
    String assetKind() {
        return "semantic_embedding";
    }

    @Override
    int baseSummaryRes() {
        return R.string.ai_advanced_semantic_summary;
    }
}
