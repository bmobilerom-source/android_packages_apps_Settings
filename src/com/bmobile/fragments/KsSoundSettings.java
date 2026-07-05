/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package com.bmobile.fragments;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.settings.R;
import com.android.settings.homepage.DashboardStyleHelper;
import com.android.settings.notification.AlarmRingtonePreferenceController;
import com.android.settings.notification.NotificationRingtonePreferenceController;
import com.android.settings.notification.PhoneRingtonePreferenceController;
import com.android.settings.notification.SoundSettings;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.search.SearchIndexable;

import java.util.Arrays;
import java.util.List;

/**
 * KidsSafe slim sound page: volume sliders and ringtone pickers only.
 */
@SearchIndexable
public class KsSoundSettings extends SoundSettings {

    private static final String TAG = "KsSoundSettings";

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.ks_sound_settings;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected void wireAudioOutputControllers() {
        // Slim page has no media-output or take-call-on-device prefs.
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        return Arrays.asList(
                new PhoneRingtonePreferenceController(context),
                new NotificationRingtonePreferenceController(context),
                new AlarmRingtonePreferenceController(context));
    }

    @Override
    public @Nullable String getPreferenceScreenBindingKey(@NonNull Context context) {
        return null;
    }

    @Override
    protected boolean onApplyExtraAdaptivePreferenceCards() {
        return false;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.ks_sound_settings) {

                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    return DashboardStyleHelper.usesSimplifiedSoundPage(context);
                }

                @Override
                public List<AbstractPreferenceController> createPreferenceControllers(
                        Context context) {
                    return Arrays.asList(
                            new PhoneRingtonePreferenceController(context),
                            new NotificationRingtonePreferenceController(context),
                            new AlarmRingtonePreferenceController(context));
                }
            };
}
