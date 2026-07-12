/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

/** Power-user RAG knobs for Study Helper. */
public class AiAdvancedControlsFragment extends SystemAiDashboardFragment {

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.CUSTOM_SETTINGS;
    }

    @Override
    protected String getLogTag() {
        return "AiAdvancedControls";
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.ai_advanced_controls_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        c.add(new AiAdvancedMiniRagController(context, "ai_advanced_mini_rag"));
        c.add(new AiAdvancedSemanticToggleController(context, "ai_advanced_semantic_toggle"));
        return c;
    }
}
