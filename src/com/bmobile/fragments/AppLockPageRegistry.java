/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import com.android.settings.R;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Optional Settings pages the user can add to private page lock. */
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

    /** Mandatory pages are managed by {@link MasterLockPages} and not listed here. */
    private static final List<Entry> OPTIONAL_ENTRIES = Collections.unmodifiableList(
            Arrays.asList(
                    new Entry("app_lock_page_apps",
                            SystemApplicationSettings.class.getName(),
                            R.string.apps_dashboard_title,
                            R.string.app_lock_page_apps_summary),
                    new Entry("app_lock_page_study_helper",
                            StudyHelperSettingsFragment.class.getName(),
                            R.string.study_helper_title,
                            R.string.app_lock_page_study_helper_summary),
                    new Entry("app_lock_page_inbox_ai",
                            InboxAiSettingsFragment.class.getName(),
                            R.string.inbox_ai_title,
                            R.string.app_lock_page_inbox_ai_summary),
                    new Entry("app_lock_page_aurora_store",
                            "com.aurora.store.MainActivity",
                            R.string.aurora_store_title,
                            R.string.app_lock_page_aurora_store_summary),
                    new Entry("app_lock_page_hardened_protection",
                            AdvancedProtectionSettings.class.getName(),
                            R.string.ap_master_title,
                            R.string.ap_device_tweaks_link_summary)
            ));

    private AppLockPageRegistry() {
    }

    static List<Entry> getEntries() {
        return OPTIONAL_ENTRIES;
    }

    static boolean containsPageId(String pageId) {
        if (MasterLockPages.isMandatory(pageId)) {
            return true;
        }
        for (Entry entry : OPTIONAL_ENTRIES) {
            if (entry.pageId.equals(pageId)) {
                return true;
            }
        }
        return false;
    }
}
