/*
 * Copyright (C) 2025 the-jekts
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.bmobile.fragments;

import android.content.Context;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.search.SearchIndexable;

import com.android.settings.power.OnTheGoAlphaPreferenceController;
import com.android.settings.power.OnTheGoCameraPreferenceController;
import com.android.settings.power.OnTheGoPreferenceController;
import com.android.settings.power.OnTheGoServiceRestartPreferenceController;

import java.util.ArrayList;
import java.util.List;

/**
 * On-The-Go mode settings: camera overlay transparency and related options.
 * Opened from the Bmobile display page grid.
 */
@SearchIndexable
public class OnTheGoSettings extends DashboardFragment {

    private static final String TAG = "OnTheGoSettings";

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.system_settings_onthego;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.CUSTOM_SETTINGS;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        return buildControllers(context);
    }

    private static List<AbstractPreferenceController> buildControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new OnTheGoPreferenceController(context));
        controllers.add(new OnTheGoAlphaPreferenceController(context, "onthego_alpha"));
        controllers.add(new OnTheGoCameraPreferenceController(context, "onthego_camera"));
        controllers.add(new OnTheGoServiceRestartPreferenceController(
                context, "onthego_service_restart"));
        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.system_settings_onthego) {
                @Override
                public List<AbstractPreferenceController> createPreferenceControllers(
                        Context context) {
                    return buildControllers(context);
                }
            };
}
