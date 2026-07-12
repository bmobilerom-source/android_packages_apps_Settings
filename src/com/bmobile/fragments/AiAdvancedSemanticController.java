/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

public class AiAdvancedSemanticController extends AiAdvancedAssetStatusController {
    public AiAdvancedSemanticController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    String kind() {
        return "semantic_embedding";
    }
}
