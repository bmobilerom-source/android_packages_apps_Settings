/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import com.android.settings.applications.specialaccess.AppSecSettings;
import com.android.settings.deviceinfo.BMobileUserInfoFragment;
import com.android.settings.deviceinfo.UserInfoFragement;
import com.android.settings.location.BLocationSettings;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Settings pages and actions that always use the master password instead of screen lock. */
final class MasterLockPages {

    /** Security grid header → Parent dashboard switch. */
    static final String SECURITY_GRID_PARENT_DASHBOARD =
            "com.bmobile.fragments.action.SecurityGridParentDashboard";

    private static final Set<String> MANDATORY_PAGE_IDS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    BMobileUserInfoFragment.class.getName(),
                    UserInfoFragement.class.getName(),
                    BMobileSettingsFragment.class.getName(),
                    BLocationSettings.class.getName(),
                    AppSecSettings.class.getName(),
                    SECURITY_GRID_PARENT_DASHBOARD
            )));

    private MasterLockPages() {
    }

    static boolean isMandatory(String pageId) {
        return pageId != null && MANDATORY_PAGE_IDS.contains(pageId);
    }

    static String[] getPageIds() {
        return MANDATORY_PAGE_IDS.toArray(new String[0]);
    }
}
