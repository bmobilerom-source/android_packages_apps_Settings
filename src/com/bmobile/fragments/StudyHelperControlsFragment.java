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

/** Power-user Study Helper controls (tiers, import, hard offline). */
public class StudyHelperControlsFragment extends SystemAiDashboardFragment {

    private static final String TAG = "StudyHelperControls";

    private ContentObserver mObserver;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mRefresh = () -> {
        updatePreferenceStates();
        StudyHelperTutorBridge.refreshStatus(requireContext());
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
        return R.xml.study_helper_controls_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        c.add(new StudyHelperStudyModeController(context, "study_helper_study_mode"));
        c.add(new StudyHelperAnswerProfileController(context, "study_helper_answer_profile"));
        c.add(new StudyHelperStreamingController(context, "study_helper_streaming"));
        c.add(new StudyHelperImportController(context, "study_helper_import"));
        c.add(new StudyHelperHardOfflineController(context, "study_helper_hard_offline"));
        return c;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mObserver == null) {
            mObserver = new ContentObserver(mHandler) {
                @Override
                public void onChange(boolean selfChange, Uri uri) {
                    mHandler.removeCallbacks(mRefresh);
                    mHandler.postDelayed(mRefresh, 300L);
                }
            };
        }
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_STUDY_MODE), false, mObserver);
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_ANSWER_PROFILE), false, mObserver);
        getContext().getContentResolver().registerContentObserver(
                Settings.System.getUriFor(StudyHelperSettings.KEY_MODEL_INSTALLED_MODE),
                false, mObserver);
    }

    @Override
    public void onStop() {
        if (mObserver != null) {
            getContext().getContentResolver().unregisterContentObserver(mObserver);
        }
        super.onStop();
    }

    @Override
    public void onResume() {
        super.onResume();
        updatePreferenceStates();
    }
}
