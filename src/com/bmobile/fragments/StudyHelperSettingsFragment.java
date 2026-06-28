/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import androidx.appcompat.app.AlertDialog;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

/** Parent settings for BMobile Study Helper — System dashboard entry only. */
public class StudyHelperSettingsFragment extends DashboardFragment {

    private static final String TAG = "StudyHelperSettings";

    private StudyHelperDownloadController mDownloadController;
    private StudyHelperStatusController mStatusController;
    private StudyHelperActivitySummaryController mActivityController;
    private ContentObserver mModelObserver;
    private boolean mOverlayPromptShown;
    private final Handler mRefreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable mRefreshRunnable = new Runnable() {
        @Override
        public void run() {
            refreshLiveState();
            if (getContext() != null
                    && StudyHelperTutorBridge.isDownloadInProgress(getContext())) {
                mRefreshHandler.postDelayed(this, 1000L);
            }
        }
    };

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.CUSTOM_SETTINGS;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.study_helper_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new StudyHelperEnableController(context, "study_helper_enable"));
        controllers.add(new StudyHelperLauncherStyleController(context, "study_helper_launcher_style"));
        controllers.add(new StudyHelperStudyModeController(context, "study_helper_study_mode"));
        controllers.add(new StudyHelperAutoModeEnableController(context, "study_helper_auto_mode_enable"));
        controllers.add(new StudyHelperAutoLlmController(context, "study_helper_auto_llm"));
        controllers.add(new StudyHelperAutoProfileController(context, "study_helper_auto_profile"));
        mDownloadController = new StudyHelperDownloadController(context, "study_helper_download");
        controllers.add(mDownloadController);
        mStatusController = new StudyHelperStatusController(context, "study_helper_status");
        controllers.add(mStatusController);
        mActivityController = new StudyHelperActivitySummaryController(context, "study_helper_activity");
        controllers.add(mActivityController);
        controllers.add(new StudyHelperOverlayPermissionController(context,
                "study_helper_overlay_permission"));
        controllers.add(new StudyHelperEraseController(context, "study_helper_erase"));
        return controllers;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mModelObserver == null) {
            mModelObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange, Uri uri) {
                    refreshLiveState();
                }
            };
        }
        final ContentObserver observer = mModelObserver;
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_MODEL_INSTALLED_MODE),
                false, observer);
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_STUDY_MODE),
                false, observer);
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_AUTO_PROFILE),
                false, observer);
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_AUTO_LLM_MODE),
                false, observer);
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_AUTO_MODE_ENABLED),
                false, observer);
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_ENABLED),
                false, observer);
    }

    @Override
    public void onStop() {
        if (mModelObserver != null) {
            getContext().getContentResolver().unregisterContentObserver(mModelObserver);
        }
        super.onStop();
    }

    @Override
    public void onResume() {
        super.onResume();
        ensureAutoModeOff();
        updatePreferenceStates();
        refreshLiveState();
        maybeSyncOverlay();
        maybePromptOverlayPermission();
        mRefreshHandler.removeCallbacks(mRefreshRunnable);
        mRefreshHandler.post(mRefreshRunnable);
    }

    /** One-tap path to the Study Helper overlay toggle when still missing. */
    private void maybePromptOverlayPermission() {
        if (!StudyHelperPreferenceController.isInstalled(getContext())
                || getActivity() == null
                || mOverlayPromptShown) {
            return;
        }
        final boolean enabled = Settings.System.getInt(getContext().getContentResolver(),
                StudyHelperSettings.KEY_ENABLED, 0) == 1;
        if (!enabled || StudyHelperTutorBridge.canTutorDrawOverlays(getContext())) {
            return;
        }
        mOverlayPromptShown = true;
        new AlertDialog.Builder(getActivity())
                .setTitle(R.string.study_helper_overlay_prompt_title)
                .setMessage(R.string.study_helper_overlay_prompt_message)
                .setPositiveButton(R.string.study_helper_open_overlay_settings,
                        (d, w) -> StudyHelperTutorBridge.openOverlayPermissionSettings(
                                getContext()))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public void onPause() {
        mRefreshHandler.removeCallbacks(mRefreshRunnable);
        super.onPause();
    }

    private void refreshLiveState() {
        StudyHelperTutorBridge.refreshStatus(getContext());
        if (mDownloadController != null) {
            mDownloadController.refreshSummary();
        }
        if (mStatusController != null) {
            mStatusController.refreshSummary();
        }
        if (mActivityController != null) {
            mActivityController.refreshSummary();
        }
        updatePreferenceStates();
    }

    private void maybeSyncOverlay() {
        if (!StudyHelperPreferenceController.isInstalled(getContext())) {
            return;
        }
        final boolean enabled = Settings.System.getInt(getContext().getContentResolver(),
                StudyHelperSettings.KEY_ENABLED, 0) == 1;
        if (enabled && StudyHelperTutorBridge.canTutorDrawOverlays(getContext())) {
            StudyHelperTutorBridge.syncOverlay(getContext());
        }
    }

    /** Auto mode is hidden — migrate legacy Auto selection to a direct model tier. */
    private void ensureAutoModeOff() {
        if (getContext() == null) {
            return;
        }
        StudyHelperAutoMode.migrateOffAuto(getContext());
    }
}
