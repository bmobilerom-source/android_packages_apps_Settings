/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

/** Photo Check–seamless Study Helper hub. */
public final class StudyHelperHubActivity extends AppCompatActivity {

    private SwitchCompat mEnableSwitch;
    private TextView mStatOverlay;
    private TextView mStatModel;
    private TextView mStatusLine;
    private MaterialButton mDownloadBtn;
    private ContentObserver mObserver;
    private boolean mOverlayPromptShown;
    private boolean mAppLockPending;
    private boolean mUpdatingEnableSwitch;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mDebouncedRefresh = this::refreshUi;
    private final Runnable mPoll = new Runnable() {
        @Override
        public void run() {
            refreshUi();
            if (StudyHelperTutorBridge.isDownloadInProgress(StudyHelperHubActivity.this)) {
                mHandler.postDelayed(this, 1200L);
            }
        }
    };

    public static Intent createIntent(Context context) {
        return new Intent(context, StudyHelperHubActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_study_helper_hub);
        SystemAiHubUi.applyContentInsets(findViewById(R.id.study_helper_content_root),
                R.id.study_helper_toolbar, R.id.study_helper_scroll);
        SystemAiHubUi.setupToolbar(this, (MaterialToolbar) findViewById(R.id.study_helper_toolbar));

        mEnableSwitch = findViewById(R.id.study_helper_enable_switch);
        SystemAiUiHelper.applyBrandSwitchTint(mEnableSwitch);
        mStatOverlay = findViewById(R.id.study_helper_stat_overlay);
        mStatModel = findViewById(R.id.study_helper_stat_model);
        mStatusLine = findViewById(R.id.study_helper_status_line);
        mDownloadBtn = findViewById(R.id.study_helper_btn_download);

        mEnableSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (mUpdatingEnableSwitch) {
                return;
            }
            setEnabled(isChecked);
        });

        findViewById(R.id.study_helper_btn_download).setOnClickListener(v -> {
            StudyHelperDownloadController.requestDownloadFromUi(this);
            schedulePoll();
            refreshUi();
        });
        findViewById(R.id.study_helper_btn_overlay).setOnClickListener(v ->
                StudyHelperTutorBridge.openOverlayPermissionSettings(this));
        findViewById(R.id.study_helper_btn_more).setOnClickListener(v ->
                new SubSettingLauncher(this)
                        .setDestination(StudyHelperSettingsFragment.class.getName())
                        .setTitleRes(R.string.study_helper_cta_more)
                        .setSourceMetricsCategory(MetricsProto.MetricsEvent.CUSTOM_SETTINGS)
                        .launch());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (mObserver == null) {
            mObserver = new ContentObserver(mHandler) {
                @Override
                public void onChange(boolean selfChange, Uri uri) {
                    mHandler.removeCallbacks(mDebouncedRefresh);
                    mHandler.postDelayed(mDebouncedRefresh, 350L);
                }
            };
        }
        getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_ENABLED), false, mObserver);
        getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_MODEL_INSTALLED_MODE),
                false, mObserver);
        getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_STUDY_MODE), false, mObserver);
    }

    @Override
    protected void onStop() {
        if (mObserver != null) {
            getContentResolver().unregisterContentObserver(mObserver);
        }
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        final String pageId = getClass().getName();
        if (AppLockChecker.shouldChallenge(this, pageId)) {
            mAppLockPending = true;
            AppLockChecker.launchChallenge(this, pageId, AppLockChecker.REQUEST_APP_LOCK_CHALLENGE);
            return;
        }
        mAppLockPending = false;
        StudyHelperAutoMode.migrateOffAuto(this);
        refreshUi();
        maybePromptOverlay();
        schedulePoll();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == AppLockChecker.REQUEST_APP_LOCK_CHALLENGE) {
            mAppLockPending = false;
            if (AppLockChecker.handleChallengeResult(requestCode, resultCode)) {
                finish();
            }
        }
    }

    @Override
    protected void onPause() {
        mHandler.removeCallbacks(mPoll);
        mHandler.removeCallbacks(mDebouncedRefresh);
        // Only drop the unlock session when leaving this hub — not when opening
        // child Settings screens (avoids App Lock re-challenge / sticky back).
        if (!mAppLockPending && isFinishing()) {
            AppLockHelper helper = AppLockHelper.get(this);
            if (helper != null && helper.isPageProtected(getClass().getName())) {
                helper.revokeSession(getClass().getName());
            }
        }
        super.onPause();
    }

    private void schedulePoll() {
        mHandler.removeCallbacks(mPoll);
        if (StudyHelperTutorBridge.isDownloadInProgress(this)) {
            mHandler.post(mPoll);
        }
    }

    private void setEnabled(boolean enabled) {
        try {
            Settings.System.putInt(getContentResolver(), StudyHelperSettings.KEY_ENABLED,
                    enabled ? 1 : 0);
        } catch (RuntimeException e) {
            android.util.Log.w("StudyHelperHub", "Failed to write enable flag", e);
            return;
        }
        if (enabled) {
            if (!StudyHelperTutorBridge.canTutorDrawOverlays(this)) {
                StudyHelperTutorBridge.openOverlayPermissionSettings(this);
            } else {
                StudyHelperTutorBridge.syncOverlay(this);
            }
        } else {
            StudyHelperTutorBridge.stopOverlay(this);
        }
        refreshUi();
    }

    private void maybePromptOverlay() {
        if (mOverlayPromptShown || !StudyHelperPreferenceController.isInstalled(this)) {
            return;
        }
        boolean enabled = Settings.System.getInt(getContentResolver(),
                StudyHelperSettings.KEY_ENABLED, 0) == 1;
        if (!enabled || StudyHelperTutorBridge.canTutorDrawOverlays(this)) {
            return;
        }
        mOverlayPromptShown = true;
        new AlertDialog.Builder(this)
                .setTitle(R.string.study_helper_overlay_prompt_title)
                .setMessage(R.string.study_helper_overlay_prompt_message)
                .setPositiveButton(R.string.study_helper_open_overlay_settings,
                        (d, w) -> StudyHelperTutorBridge.openOverlayPermissionSettings(this))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void refreshUi() {
        try {
            StudyHelperTutorBridge.refreshStatus(this);
            StudyHelperTutorBridge.TutorStatus status = StudyHelperTutorBridge.readStatus(this);
            boolean enabled = Settings.System.getInt(getContentResolver(),
                    StudyHelperSettings.KEY_ENABLED, 0) == 1;
            boolean overlay = StudyHelperTutorBridge.canTutorDrawOverlays(this);

            mUpdatingEnableSwitch = true;
            mEnableSwitch.setChecked(enabled);
            mUpdatingEnableSwitch = false;

            mStatOverlay.setText(overlay
                    ? R.string.study_helper_stat_allowed : R.string.study_helper_stat_needed);
            mStatModel.setText(status.modelReady
                    ? R.string.study_helper_stat_ready : R.string.study_helper_stat_needed);

            mStatusLine.setText(formatStatus(status, enabled, overlay));
            mDownloadBtn.setEnabled(status.downloadState != 1);
            if (status.downloadState == 1) {
                mDownloadBtn.setText(getString(R.string.study_helper_download_progress,
                        status.downloadProgress));
            } else {
                mDownloadBtn.setText(R.string.study_helper_download_title);
            }
            // Only surface setup CTAs when something is missing / in progress.
            boolean needDownload = (enabled && !status.modelReady
                    && status.installedModesMask == 0)
                    || status.downloadState == 1
                    || status.downloadState == 3;
            mDownloadBtn.setVisibility(needDownload ? android.view.View.VISIBLE
                    : android.view.View.GONE);
            View overlayBtn = findViewById(R.id.study_helper_btn_overlay);
            if (overlayBtn != null) {
                overlayBtn.setVisibility(enabled && !overlay
                        ? android.view.View.VISIBLE : android.view.View.GONE);
            }
        } catch (RuntimeException e) {
            android.util.Log.w("StudyHelperHub", "refreshUi failed", e);
        }
    }

    private CharSequence formatStatus(StudyHelperTutorBridge.TutorStatus status,
            boolean enabled, boolean overlay) {
        if (!enabled) {
            return getString(R.string.study_helper_status_disabled);
        }
        if (status.downloadState == 1) {
            return getString(R.string.study_helper_status_downloading, status.downloadProgress);
        }
        if (status.downloadState == 3 && status.downloadError != null
                && !status.downloadError.isEmpty()) {
            return getString(R.string.study_helper_status_failed);
        }
        if (!overlay) {
            return getString(R.string.study_helper_status_need_overlay);
        }
        if (status.modelReady) {
            String label = status.modelLabel;
            if (status.modelMode == StudyHelperSettings.MODE_AUTO) {
                label = StudyHelperModeLabels.label(StudyHelperSettings.MODE_AUTO);
            }
            if (status.modelLoaded) {
                return getString(R.string.study_helper_status_ready_loaded, label,
                        status.questionsToday);
            }
            return getString(R.string.study_helper_status_ready, label);
        }
        if (status.modelBytes > 0 && status.installedModesMask == 0) {
            return getString(R.string.study_helper_download_corrupt);
        }
        if (status.installedModesMask != 0) {
            int studyMode = Settings.System.getInt(getContentResolver(),
                    StudyHelperSettings.KEY_STUDY_MODE, StudyHelperSettings.DEFAULT_STUDY_MODE);
            return getString(R.string.study_helper_status_switch_mode,
                    StudyHelperModeLabels.label(studyMode));
        }
        return getString(R.string.study_helper_status_overlay_only);
    }
}
