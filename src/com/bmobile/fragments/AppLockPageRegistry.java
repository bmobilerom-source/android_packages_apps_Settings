/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import com.android.settings.R;
import com.android.settings.applications.specialaccess.AppSecSettings;
import com.android.settings.deviceinfo.BMobileAccountsFragment;
import com.android.settings.deviceinfo.UserInfoFragement;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Catalog of Settings pages that can be protected with private page lock. */
final class AppLockPageRegistry {

    static final class Entry {
        final String preferenceKey;
        final String pageId;
        final int titleRes;
        final int summaryRes;

        Entry(String preferenceKey, String pageId, int titleRes, int summaryRes) {
            this.preferenceKey = preferenceKey;
            this.pageId = pageId;
            this.titleRes = titleRes;
            this.summaryRes = summaryRes;
        }
    }

    private static final List<Entry> ENTRIES = Collections.unmodifiableList(Arrays.asList(
            // Top-level Settings dashboards (parent profile)
            new Entry("app_lock_page_user_hub",
                    UserInfoFragement.class.getName(),
                    R.string.user_action_hub_title,
                    R.string.app_lock_page_user_hub_detail),
            // Hidden for now — re-enable when ready:
            // DisplayPageGrid, CustomDashboardSettings, BMobileDashboardSettings,
            // YrCustomDashboardSettings, KidsSafeDashboardSettings

            // Action hub destinations (Atomichub2 cards)
            new Entry("app_lock_page_accounts",
                    BMobileAccountsFragment.class.getName(),
                    R.string.bmobile_accounts_title,
                    R.string.app_lock_page_group_action_hub),
            new Entry("app_lock_page_apps",
                    SystemApplicationSettings.class.getName(),
                    R.string.apps_dashboard_title,
                    R.string.app_lock_page_group_action_hub),
            // Hidden for now — re-enable when ready:
            // BMobileSettingsFragment, DeviceTweaksSettings, SystemOptimizationSettings
            // new Entry("app_lock_page_bmobile_settings",
            //         BMobileSettingsFragment.class.getName(),
            //         R.string.bmobile_settings_title,
            //         R.string.app_lock_page_group_action_hub),
            new Entry("app_lock_page_study_helper",
                    StudyHelperSettingsFragment.class.getName(),
                    R.string.study_helper_title,
                    R.string.app_lock_page_group_action_hub),
            new Entry("app_lock_page_inbox_ai",
                    InboxAiSettingsFragment.class.getName(),
                    R.string.inbox_ai_title,
                    R.string.app_lock_page_group_action_hub),
            // new Entry("app_lock_page_device_tweaks",
            //         DeviceTweaksSettings.class.getName(),
            //         R.string.device_tweaks_title,
            //         R.string.app_lock_page_group_action_hub),
            // new Entry("app_lock_page_system_optimization",
            //         SystemOptimizationSettings.class.getName(),
            //         R.string.system_optimization_title,
            //         R.string.app_lock_page_group_action_hub),
            new Entry("app_lock_page_app_security",
                    AppSecSettings.class.getName(),
                    R.string.appsec_category_title,
                    R.string.app_lock_page_group_action_hub),

            // Installed apps (activity interceptor)
            new Entry("app_lock_page_aurora_store",
                    "com.aurora.store.MainActivity",
                    R.string.aurora_store_title,
                    R.string.app_lock_page_group_apps)
    ));

    private AppLockPageRegistry() {
    }

    static List<Entry> getEntries() {
        return ENTRIES;
    }

    static boolean containsPageId(String pageId) {
        for (Entry entry : ENTRIES) {
            if (entry.pageId.equals(pageId)) {
                return true;
            }
        }
        return false;
    }
}
