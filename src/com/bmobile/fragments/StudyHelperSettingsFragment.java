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

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

/** Advanced Study Helper options — hub covers power / overlay / download. */
public class StudyHelperSettingsFragment extends SystemAiDashboardFragment {

    private static final String TAG = "StudyHelperSettings";

    private ContentObserver mModelObserver;
    private final Handler mRefreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable mDebouncedRefresh = this::refreshLiveState;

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
        controllers.add(new StudyHelperQuickEnableController(context, "study_helper_enable"));
        controllers.add(new StudyHelperStudyModeController(context, "study_helper_study_mode"));
        controllers.add(new StudyHelperChatHistoryController(context, "study_helper_chat_history"));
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
                    mRefreshHandler.removeCallbacks(mDebouncedRefresh);
                    mRefreshHandler.postDelayed(mDebouncedRefresh, 350L);
                }
            };
        }
        final ContentObserver observer = mModelObserver;
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_STUDY_MODE),
                false, observer);
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_ANSWER_PROFILE),
                false, observer);
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_MODEL_INSTALLED_MODE),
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
    }

    @Override
    public void onPause() {
        mRefreshHandler.removeCallbacks(mDebouncedRefresh);
        super.onPause();
    }

    private void refreshLiveState() {
        final Context context = getContext();
        if (context == null || !isAdded()) {
            return;
        }
        StudyHelperTutorBridge.refreshStatus(context);
        updatePreferenceStates();
    }

    /** Auto mode is hidden — migrate legacy Auto selection to a direct model tier. */
    private void ensureAutoModeOff() {
        if (getContext() == null) {
            return;
        }
        StudyHelperAutoMode.migrateOffAuto(getContext());
    }
}
