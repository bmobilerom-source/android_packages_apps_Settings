/*
 * Copyright (C) 2025 LineageOS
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

package com.android.settings.homepage;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.content.ContentResolver;
import android.content.Context;
import android.util.Log;

/**
 * Helper class for managing dashboard style settings.
 */
public class DashboardStyleHelper {
    private static final String TAG = "DashboardStyleHelper";
    private static final int DEFAULT_STYLE = 8; // BMobile Expressive (Home/Neo hidden from picker)

    public static int getDefaultStyle() {
        return DEFAULT_STYLE;
    }

    public static int getDashboardStyle(Context context) {
        if (context == null) {
            Log.w(TAG, "Context is null, returning default style");
            return DEFAULT_STYLE;
        }

        try {
            ContentResolver resolver = context.getContentResolver();
            if (resolver == null) {
                Log.w(TAG, "ContentResolver is null, returning default style");
                return DEFAULT_STYLE;
            }

            int style = DashboardSystemKeys.getDashboardStyle(resolver, DEFAULT_STYLE);
            if (!isValidStyle(style)) {
                Log.w(TAG, "Invalid stored style " + style + ", using default");
                return DEFAULT_STYLE;
            }
            Log.d(TAG, "Read dashboard style: " + style);
            return style;
        } catch (Exception e) {
            Log.e(TAG, "Error reading dashboard style", e);
            return DEFAULT_STYLE;
        }
    }

    public static int getPreferenceScreenResId(Context context) {
        return getPreferenceScreenResIdForStyle(getDashboardStyle(context));
    }

    /**
     * Maps {@code settings_dashboard_style} id → homepage XML.
     * Picker strings: {@code dashboard_style_top_level_*} in system_basic_strings.xml
     * (name matches XML basename). Removed ids: 3 Compact, 9 Security Extended.
     */
    public static int getPreferenceScreenResIdForStyle(int style) {
        switch (style) {
            case 0: // dashboard_style_top_level_settings — NOT aosp file
                return com.android.settings.R.xml.top_level_settings;
            case 1: // dashboard_style_top_level_epic
                return com.android.settings.R.xml.top_level_settings_epic;
            case 2: // dashboard_style_top_level_v2
                return com.android.settings.R.xml.top_level_settings_v2;
            case 4: // dashboard_style_top_level_material
                return com.android.settings.R.xml.top_level_settings_material;
            case 5: // dashboard_style_top_level_classic
                return com.android.settings.R.xml.top_level_settings_classic;
            case 6: // dashboard_style_top_level_custom_v2
                return com.android.settings.R.xml.top_level_settings_custom_v2;
            case 7: // BMobile Home (hidden from picker; kept for XML load if forced)
                return com.android.settings.R.xml.top_level_settings_fun_display;
            case 8: // dashboard_style_top_level_bmobile_expressive (default)
                return com.android.settings.R.xml.top_level_settings_bmobile_expressive;
            case 10: // dashboard_style_top_level_aosp → top_level_settings_aosp.xml
                return com.android.settings.R.xml.top_level_settings_aosp;
            case 11: // dashboard_style_top_level_oos11
                return com.android.settings.R.xml.top_level_settings_oos11;
            case 12: // dashboard_style_top_level_afterlabs_tab
                return com.android.settings.R.xml.top_level_settings_afterlabs_tab;
            case 13: // dashboard_style_top_level_afterlabs_grid
                return com.android.settings.R.xml.top_level_settings_afterlabs_grid;
            case 14: // dashboard_style_top_level_yr_expressive
                return com.android.settings.R.xml.top_level_settings_yr_expressive;
            case 15: // BMobile Neo (hidden from picker)
                return com.android.settings.R.xml.top_level_settings_bmobile_neo;
            case 16: // dashboard_style_top_level_ks_fun
                return com.android.settings.R.xml.top_level_settings_ks_fun;
            default:
                Log.w(TAG, "Unknown or removed style " + style + ", using default");
                return com.android.settings.R.xml.top_level_settings_bmobile_expressive;
        }
    }

    public static boolean hasStyleChanged(Context context, int cachedStyle) {
        if (context == null) {
            return false;
        }
        return getDashboardStyle(context) != cachedStyle;
    }

    public static boolean isValidStyle(int style) {
        // 3/9 retired; 7 BMobile Home and 15 BMobile Neo hidden from picker
        if (style == 3 || style == 7 || style == 9 || style == 15) {
            return false;
        }
        return (style >= 0 && style <= 8) || (style >= 10 && style <= 16);
    }

    /** BMobile-branded homepage layouts (Kathaleya, Everlides, Expressive, Icons, DynamicTabs). */
    public static boolean isBmobileStyle(int style) {
        return style == 4 || style == 6 || style == 8
                || style == 10 || style == 12;
    }

    /** YR-branded homepage layouts (Study, School, Social, Expressive). */
    public static boolean isYrStyle(int style) {
        return style == 1 || style == 11 || style == 13 || style == 14;
    }

    /** KidsSafe-branded homepage layouts (School, Fun). */
    public static boolean isKidsSafeStyle(int style) {
        return style == 5 || style == 16;
    }

    /** Parent (0) keeps the full Privacy dashboard; all other styles use Controls. */
    public static boolean usesPrivacyControlsPage(int style) {
        return style != 0;
    }

    /** Parent (0) only — DynamicTabs (12) uses standard BMobile user info without Parent hub. */
    public static boolean usesUserInfoActionHub(int style) {
        return style == 0;
    }

    /** Homepage profile card fragment for {@code style}. */
    @NonNull
    public static String getHomepageUserInfoFragmentClass(int style) {
        if (isKidsSafeStyle(style)) {
            return "com.android.settings.kidssafe.KidsSafeUserInfoFragment";
        }
        if (usesUserInfoActionHub(style)) {
            return "com.android.settings.deviceinfo.UserInfoFragement";
        }
        if (isYrStyle(style)) {
            return "com.android.settings.deviceinfo.YrUserInfoFragment";
        }
        return "com.android.settings.deviceinfo.BMobileUserInfoFragment";
    }

    /** Dashboard picker fragment for the brand that owns {@code style}. */
    @NonNull
    public static String getBrandDashboardFragmentClass(int style) {
        if (isBmobileStyle(style)) {
            return "com.bmobile.fragments.BMobileDashboardSettings";
        }
        if (isYrStyle(style)) {
            return "com.bmobile.fragments.YrCustomDashboardSettings";
        }
        if (isKidsSafeStyle(style)) {
            return "com.bmobile.fragments.KidsSafeDashboardSettings";
        }
        return "com.bmobile.fragments.CustomDashboardSettings";
    }

    /** Title string for the brand dashboard picker that owns {@code style}. */
    public static int getBrandDashboardTitleResId(int style) {
        if (isBmobileStyle(style)) {
            return com.android.settings.R.string.bmobile_dashboard_title;
        }
        if (isYrStyle(style)) {
            return com.android.settings.R.string.yr_custom_dashboard_title;
        }
        if (isKidsSafeStyle(style)) {
            return com.android.settings.R.string.kidssafe_dashboard_title;
        }
        return com.android.settings.R.string.custom_dashboard_title;
    }

    /** Summary string for the brand dashboard picker that owns {@code style}. */
    public static int getBrandDashboardSummaryResId(int style) {
        if (isBmobileStyle(style)) {
            return com.android.settings.R.string.bmobile_dashboard_summary;
        }
        if (isYrStyle(style)) {
            return com.android.settings.R.string.yr_custom_dashboard_summary;
        }
        if (isKidsSafeStyle(style)) {
            return com.android.settings.R.string.kidssafe_dashboard_summary;
        }
        return com.android.settings.R.string.custom_dashboard_summary;
    }

    /** Network & internet dashboard (card grid lives in network_provider_internet.xml). */
    @NonNull
    public static String getNetworkDashboardFragmentClass() {
        return "com.android.settings.network.NetworkDashboardFragment";
    }

    /** Display page grid fragment class for the brand that owns {@code style}. */
    @NonNull
    public static String getBrandDisplayPageGridFragmentClass(int style) {
        if (isBmobileStyle(style)) {
            return "com.bmobile.fragments.BmobileDisplayPageGrid";
        }
        if (isYrStyle(style)) {
            return "com.bmobile.fragments.YrDisplayPageGrid";
        }
        if (isKidsSafeStyle(style)) {
            return "com.bmobile.fragments.KsDisplayPageGrid";
        }
        return "com.bmobile.fragments.DisplayPageGrid";
    }

    /** Security grid fragment for {@code style} — YR styles use the reduced grid. */
    @NonNull
    public static String getSecurityGridFragmentClass(int style) {
        if (isYrStyle(style)) {
            return RestrictedDashboardContentHelper.YR_SECURITY_PRIVACY_GRID_FRAGMENT;
        }
        return RestrictedDashboardContentHelper.SECURITY_PRIVACY_GRID_FRAGMENT;
    }

    /** System grid fragment class for the brand that owns {@code style}. */
    @NonNull
    public static String getBrandSystemGridFragmentClass(int style) {
        if (isYrStyle(style)) {
            return RestrictedDashboardContentHelper.YR_SYSTEM_GRID_FRAGMENT;
        }
        if (isKidsSafeStyle(style)) {
            return RestrictedDashboardContentHelper.KS_SYSTEM_GRID_FRAGMENT;
        }
        return RestrictedDashboardContentHelper.SYSTEM_GRID_FRAGMENT;
    }

    /**
     * Resolves the user-visible label for a dashboard style id.
     */
    @NonNull
    public static String getStyleLabel(@NonNull Context context, int style) {
        // Never surface the Parent label in picker / active-layout summaries.
        if (style == 0) {
            return context.getString(com.android.settings.R.string.dashboard_style_summary);
        }
        String[] values = context.getResources()
                .getStringArray(com.android.settings.R.array.settings_dashboard_style_values);
        String[] entries = context.getResources()
                .getStringArray(com.android.settings.R.array.settings_dashboard_style_entries);
        for (int i = 0; i < values.length && i < entries.length; i++) {
            try {
                if (Integer.parseInt(values[i]) == style) {
                    return entries[i];
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return context.getString(com.android.settings.R.string.dashboard_style_summary);
    }

    public static final String FULL_SOUND_SETTINGS_FRAGMENT =
            "com.android.settings.notification.SoundSettings";
    public static final String KS_SOUND_SETTINGS_FRAGMENT =
            "com.bmobile.fragments.KsSoundSettings";

    /** KidsSafe dashboard styles use the slim sound page (styles 5 and 16). */
    public static boolean usesSimplifiedSoundPage(int style) {
        return isKidsSafeStyle(style);
    }

    public static boolean usesSimplifiedSoundPage(@Nullable Context context) {
        return context != null && usesSimplifiedSoundPage(getDashboardStyle(context));
    }

    @NonNull
    public static String getSoundSettingsFragmentClass(@Nullable Context context) {
        return usesSimplifiedSoundPage(context)
                ? KS_SOUND_SETTINGS_FRAGMENT
                : FULL_SOUND_SETTINGS_FRAGMENT;
    }

    @Nullable
    public static String resolveSoundSettingsDestination(@Nullable Context context,
            @Nullable String fragmentName) {
        if (context == null || fragmentName == null) {
            return fragmentName;
        }
        if (FULL_SOUND_SETTINGS_FRAGMENT.equals(fragmentName)
                && usesSimplifiedSoundPage(context)) {
            return KS_SOUND_SETTINGS_FRAGMENT;
        }
        return fragmentName;
    }
}
