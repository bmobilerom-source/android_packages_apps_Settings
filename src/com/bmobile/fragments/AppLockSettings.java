/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.preference.Preference;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.core.OnActivityResultListener;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.core.lifecycle.Lifecycle;
import com.android.settingslib.search.SearchIndexable;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable
public class AppLockSettings extends DashboardFragment implements OnActivityResultListener {

    private static final String TAG = "AppLockSettings";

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
        return R.xml.app_lock_settings;
    }

    @Override
    public void onResume() {
        super.onResume();
        // #region agent log
        try {
            AgentDebugLog.log("A", "AppLockSettings.onResume", "subpage_opened",
                    new org.json.JSONObject()
                            .put("page", "app_lock")
                            .put("hasLottie", findPreference("app_lock_illustration") != null)
                            .put("hasTitleHeader", false));
        } catch (Throwable ignored) {
        }
        // #endregion
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK) {
            return;
        }
        if (requestCode == AppLockSetPasswordPreferenceController.REQUEST_SET_PASSWORD
                || requestCode == AppLockChangePasswordPreferenceController.REQUEST_CHANGE_PASSWORD) {
            updatePreferenceStates();
            AppLockLockedPagesController pagesController =
                    (AppLockLockedPagesController) use(AppLockLockedPagesController.class);
            if (pagesController != null) {
                Preference category = findPreference("app_lock_optional_pages_category");
                if (category != null) {
                    pagesController.updateState(category);
                }
            }
        }
    }

    /** Refreshes catalog + registered app toggles after the picker returns. */
    public void refreshRegisteredAppsUi() {
        updatePreferenceStates();
        AppLockLockedPagesController pagesController =
                (AppLockLockedPagesController) use(AppLockLockedPagesController.class);
        if (pagesController != null && getPreferenceScreen() != null) {
            pagesController.displayPreference(getPreferenceScreen());
        }
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        return buildPreferenceControllers(context, getSettingsLifecycle(), this);
    }

    private static List<AbstractPreferenceController> buildPreferenceControllers(
            Context context, Lifecycle lifecycle, AppLockSettings fragment) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new AppLockEnableController(context, "app_lock_enable"));
        controllers.add(new AppLockPinUiStyleController(context, "app_lock_pin_ui_style"));
        controllers.add(new AppLockSetPasswordPreferenceController(context, "app_lock_set_password"));
        controllers.add(new AppLockChangePasswordPreferenceController(context,
                "app_lock_change_password"));
        controllers.add(new AppLockLockedPagesController(context));
        controllers.add(new AppLockAddAppPreferenceController(context, fragment));
        return controllers;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.app_lock_settings);
}
