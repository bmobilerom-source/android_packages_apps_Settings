/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.View;
import android.view.Window;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.IdRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.android.settings.R;
import com.google.android.material.appbar.MaterialToolbar;

/** Shared chrome for System AI / Study Helper / Inbox AI hub activities. */
public final class SystemAiHubUi {

    private SystemAiHubUi() {}

    /** Match status + nav bar colors / icon contrast. Does not change fit-system-windows. */
    public static void applySystemBars(Activity activity) {
        if (activity == null) {
            return;
        }
        final Window window = activity.getWindow();
        if (window == null) {
            return;
        }
        final int bar = ContextCompat.getColor(activity, R.color.system_ai_toolbar_bg);
        window.setStatusBarColor(bar);
        window.setNavigationBarColor(bar);
        final WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        if (controller != null) {
            final boolean lightUi = (activity.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_YES;
            controller.setAppearanceLightStatusBars(lightUi);
            controller.setAppearanceLightNavigationBars(lightUi);
        }
    }

    /** Hub activities: draw behind cutout; pad toolbar/scroll via insets. */
    public static void applyHubWindow(Activity activity) {
        applySystemBars(activity);
        if (activity != null && activity.getWindow() != null) {
            WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        }
    }

    public static void applyContentInsets(View root, @IdRes int toolbarId, @IdRes int scrollId) {
        if (root == null) {
            return;
        }
        if (root.getContext() instanceof Activity) {
            applyHubWindow((Activity) root.getContext());
        }
        final int padBottom = root.getResources().getDimensionPixelSize(
                R.dimen.system_ai_content_bottom);
        final View toolbar = root.findViewById(toolbarId);
        final View scroll = root.findViewById(scrollId);
        final int toolbarPadL = toolbar != null ? toolbar.getPaddingLeft() : 0;
        final int toolbarPadR = toolbar != null ? toolbar.getPaddingRight() : 0;
        final int toolbarPadB = toolbar != null ? toolbar.getPaddingBottom() : 0;
        final int scrollPadL = scroll != null ? scroll.getPaddingLeft() : 0;
        final int scrollPadT = scroll != null ? scroll.getPaddingTop() : 0;
        final int scrollPadR = scroll != null ? scroll.getPaddingRight() : 0;
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            // Include displayCutout so titles clear the notch on Pixel / cutout devices.
            final Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout());
            if (toolbar != null) {
                toolbar.setPadding(toolbarPadL + bars.left, bars.top,
                        toolbarPadR + bars.right, toolbarPadB);
            }
            if (scroll != null) {
                scroll.setPadding(scrollPadL + bars.left, scrollPadT,
                        scrollPadR + bars.right, bars.bottom + padBottom);
            }
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
    }

    public static void setupToolbar(AppCompatActivity activity, MaterialToolbar toolbar) {
        if (toolbar == null) {
            return;
        }
        applyHubWindow(activity);
        final int fg = ContextCompat.getColor(activity, R.color.system_ai_toolbar_fg);
        toolbar.setBackgroundColor(ContextCompat.getColor(activity, R.color.system_ai_toolbar_bg));
        toolbar.setTitleTextColor(fg);
        toolbar.setNavigationIconTint(fg);
        activity.setSupportActionBar(toolbar);
        if (activity.getSupportActionBar() != null) {
            activity.getSupportActionBar().setDisplayShowTitleEnabled(true);
            activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        // Finish immediately — predictive back via dispatcher often needs several gestures
        // on stacked Settings hub activities.
        toolbar.setNavigationOnClickListener(v -> activity.finish());
        activity.getOnBackPressedDispatcher().addCallback(activity, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                activity.finish();
            }
        });
    }
}
