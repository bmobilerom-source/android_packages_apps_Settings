/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import com.android.settings.R;
import com.android.settings.applications.specialaccess.AppSecSettings;
import com.android.settings.deviceinfo.BMobileUserInfoFragment;
import com.android.settings.deviceinfo.UserInfoFragement;
import com.android.settings.location.BLocationSettings;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Settings pages and actions that always use the master password instead of screen lock. */
final class MasterLockPages {

    static final class DisplayEntry {
        final String pageId;
        final int titleRes;

        DisplayEntry(String pageId, int titleRes) {
            this.pageId = pageId;
            this.titleRes = titleRes;
        }
    }

    private static final Set<String> MANDATORY_PAGE_IDS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    BMobileUserInfoFragment.class.getName(),
                    UserInfoFragement.class.getName(),
                    BMobileSettingsFragment.class.getName(),
                    BLocationSettings.class.getName(),
                    AppSecSettings.class.getName()
            )));

    /** Human-readable always-protected rows (no duplicate legacy class names). */
    private static final List<DisplayEntry> DISPLAY_ENTRIES = Collections.unmodifiableList(
            Arrays.asList(
                    new DisplayEntry(UserInfoFragement.class.getName(),
                            R.string.user_action_hub_title),
                    new DisplayEntry(BMobileSettingsFragment.class.getName(),
                            R.string.bmobile_settings_title),
                    new DisplayEntry(AppSecSettings.class.getName(),
                            R.string.appsec_category_title),
                    new DisplayEntry(BLocationSettings.class.getName(),
                            R.string.location_privacy_dashboard_title)
            ));

    private MasterLockPages() {
    }

    static boolean isMandatory(String pageId) {
        return pageId != null && MANDATORY_PAGE_IDS.contains(pageId);
    }

    static String[] getPageIds() {
        return MANDATORY_PAGE_IDS.toArray(new String[0]);
    }

    static List<DisplayEntry> getDisplayEntries() {
        return DISPLAY_ENTRIES;
    }
}
