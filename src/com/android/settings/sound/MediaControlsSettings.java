/*
 * Copyright (C) 2020 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.sound;

import static android.provider.Settings.Secure.MEDIA_CONTROLS_LOCK_SCREEN;
import static android.provider.Settings.Secure.MEDIA_CONTROLS_RECOMMENDATION;
import static android.provider.Settings.Secure.MEDIA_CONTROLS_RESUME;

import android.app.settings.SettingsEnums;
import android.os.Bundle;
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

/**
 * Media control settings located in the sound menu
 */
@SearchIndexable
public class MediaControlsSettings extends DashboardFragment {

    private static final String TAG = "MediaControlsSettings";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Pin media player + lock screen media stay on; toggles are hidden from this page.
        Settings.Secure.putInt(getContentResolver(), MEDIA_CONTROLS_RESUME, 1);
        Settings.Secure.putInt(getContentResolver(), MEDIA_CONTROLS_LOCK_SCREEN, 1);
        // Assistant recommendations off; toggle hidden from this page.
        Settings.Secure.putInt(getContentResolver(), MEDIA_CONTROLS_RECOMMENDATION, 0);
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.media_controls_settings;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.MEDIA_CONTROLS_SETTINGS;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.media_controls_settings);
}
