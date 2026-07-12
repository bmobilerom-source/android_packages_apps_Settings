/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.settings.dashboard.DashboardFragment;

/**
 * Dashboard base that applies Photo Check–style page chrome (soft page background,
 * bottom padding) used by System AI and its subpages.
 */
public abstract class SystemAiDashboardFragment extends DashboardFragment {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Bind SwitchCompat widgets before the Preference list inflates rows
        // (default Settings switch uses MaterialSwitch and can FC under SubSettings).
        SystemAiUiHelper.bindSwitchWidgets(this);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SystemAiUiHelper.applyPageChrome(this);
    }
}
