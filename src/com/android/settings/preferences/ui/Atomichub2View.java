/*
 * Copyright (C) 2025 LineageOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.android.settings.preferences.ui;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.util.AttributeSet;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.bmobile.fragments.SystemAiHubActivity;

/**
 * Self-contained widget container for Atomichub2 that wires click actions for all cards.
 */
public class Atomichub2View extends LinearLayout {

    private static final String AURORA_STORE_PACKAGE = "com.aurora.store";
    private static final String MICROG_PACKAGE = "com.google.android.gms";
    private static final String MICROG_SETTINGS_ACTIVITY = "org.microg.gms.ui.SettingsActivity";
    private static final String KIDSHUB_PACKAGE = "com.bmobile.kidshub";
    private static final String KIDSHUB_ACTIVITY = "com.bmobile.kidshub.ui.HomeActivity";

    public Atomichub2View(Context context) {
        super(context);
    }

    public Atomichub2View(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public Atomichub2View(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        bindActions();
    }

    private void bindActions() {
        Activity activity = findActivity(getContext());

        View card1 = findViewById(R.id.card1_2);
        View card2 = findViewById(R.id.card2_2);
        View card3 = findViewById(R.id.card3_2);
        View card4 = findViewById(R.id.card4_2);
        View card5 = findViewById(R.id.card5_2);
        View cardKidsHub = findViewById(R.id.card_kidshub_2);
        View card6 = findViewById(R.id.card6_2);
        View card7 = findViewById(R.id.card7_2);
        View bigCard = findViewById(R.id.card2);

        setInteractiveClick(card1, () -> launchFragment(activity,
                "com.android.settings.deviceinfo.BMobileAccountsFragment",
                R.string.bmobile_accounts_title));
        setInteractiveClick(card2, () -> launchFragment(activity,
                "com.bmobile.fragments.SystemApplicationSettings",
                R.string.apps_dashboard_title));
        setInteractiveClick(card3, () -> launchFragment(activity,
                "com.android.settings.location.BLocationSettings",
                R.string.location_privacy_dashboard_title));
        setInteractiveClick(card4, () -> launchFragment(activity,
                "com.bmobile.fragments.CustomDashboardSettings",
                R.string.custom_dashboard_title));
        setInteractiveClick(card5, () -> launchFragment(activity,
                "com.bmobile.fragments.DeviceTweaksSettings",
                R.string.device_tweaks_title));
        setInteractiveClick(cardKidsHub, () -> launchKidsHub(activity));
        setInteractiveClick(card6, () -> launchMicroGSettings(activity));
        setInteractiveClick(card7, () -> launchAuroraStore(activity));
        setInteractiveClick(bigCard, () -> launchSystemAiHub(activity));
    }

    private void launchKidsHub(Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            Intent launch = activity.getPackageManager().getLaunchIntentForPackage(
                    KIDSHUB_PACKAGE);
            if (launch == null) {
                launch = new Intent();
                launch.setClassName(KIDSHUB_PACKAGE, KIDSHUB_ACTIVITY);
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(launch);
        } catch (Exception e) {
            android.util.Log.e("Atomichub2View", "Failed to launch Kids Hub", e);
            Toast.makeText(activity, R.string.kidshub_not_installed, Toast.LENGTH_SHORT).show();
        }
    }

    private void launchSystemAiHub(Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            activity.startActivity(SystemAiHubActivity.createIntent(activity));
        } catch (Exception e) {
            android.util.Log.e("Atomichub2View", "Failed to launch System AI hub", e);
        }
    }

    private void setInteractiveClick(View v, Runnable action) {
        if (v == null || action == null) {
            return;
        }
        v.setClickable(true);
        v.setFocusable(true);
        v.setFocusableInTouchMode(false);
        v.setHapticFeedbackEnabled(true);
        v.setOnClickListener(view -> action.run());
    }

    private void launchFragment(Activity activity, String fragmentClass, int titleResId) {
        if (activity == null) {
            return;
        }
        try {
            new SubSettingLauncher(activity)
                    .setDestination(fragmentClass)
                    .setTitleRes(titleResId)
                    .setSourceMetricsCategory(MetricsProto.MetricsEvent.CUSTOM_SETTINGS)
                    .launch();
        } catch (Exception e) {
            android.util.Log.e("Atomichub2View", "Failed to launch fragment: " + fragmentClass, e);
        }
    }

    private void launchApp(Activity activity, String packageName, String activityClass) {
        if (activity == null) {
            return;
        }
        try {
            Intent intent = new Intent();
            intent.setClassName(packageName, activityClass);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            android.util.Log.e("Atomichub2View", "Failed to launch app: " + packageName, e);
        }
    }

    private void launchMicroGSettings(Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setComponent(new ComponentName(MICROG_PACKAGE, MICROG_SETTINGS_ACTIVITY));
            intent.addCategory(Intent.CATEGORY_DEFAULT);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            android.util.Log.e("Atomichub2View", "Failed to launch MicroG settings", e);
            Toast.makeText(activity, R.string.bmobile_microg_summary, Toast.LENGTH_SHORT).show();
        }
    }

    private void launchAuroraStore(Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            Intent launch = activity.getPackageManager().getLaunchIntentForPackage(
                    AURORA_STORE_PACKAGE);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.startActivity(launch);
                return;
            }
            Toast.makeText(activity, R.string.aurora_store_summary, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            android.util.Log.e("Atomichub2View", "Failed to launch Aurora Store", e);
            Toast.makeText(activity, R.string.aurora_store_summary, Toast.LENGTH_SHORT).show();
        }
    }

    private Activity findActivity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                return (Activity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }
}
