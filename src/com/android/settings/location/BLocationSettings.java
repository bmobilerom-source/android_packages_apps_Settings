/*
 * Copyright (C) 2024 The Android Open Source Project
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

package com.android.settings.location;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;
import com.bmobile.fragments.MasterLockGate;

/**
 * Fragment for enhanced location privacy and status settings.
 * Provides advanced location controls beyond basic location toggle.
 */
@SearchIndexable
public class BLocationSettings extends DashboardFragment {
    private static final String TAG = "BLocationSettings";
    private final MasterLockGate mMasterLockGate = new MasterLockGate();

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.LOCATION;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.blocation;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);

        use(LocationPrivacyIndicatorsController.class);
        LocationPrecisionController precisionController = use(LocationPrecisionController.class);
        LocationServiceStatusController statusController = use(LocationServiceStatusController.class);
        use(LocationPrivacyFooterController.class);
        use(MockLocationController.class);
        use(MockLocationWarningController.class);

        getSettingsLifecycle().addObserver(statusController);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getActivity().setTitle(R.string.location_privacy_dashboard_title);
    }

    @Override
    public void onResume() {
        super.onResume();
        mMasterLockGate.onResume(this);
    }

    @Override
    public void onPause() {
        mMasterLockGate.onPause(this);
        super.onPause();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (mMasterLockGate.handleActivityResult(this, requestCode, resultCode)) {
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    /**
     * For Search.
     */
    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.blocation);
}
