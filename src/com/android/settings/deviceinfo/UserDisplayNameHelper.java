/*
 * Shared display name for YR and KidsSafe Settings personalization.
 */
package com.android.settings.deviceinfo;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.android.settings.R;

/**
 * Single private prefs store for the chosen first name shown on YR / KidsSafe surfaces.
 * Migrates legacy {@code yr_user_profile} / {@code kidssafe_user_profile} values on first read.
 */
public final class UserDisplayNameHelper {

    private static final String PREFS_NAME = "settings_user_display_name";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String LEGACY_YR_PREFS = "yr_user_profile";
    private static final String LEGACY_KS_PREFS = "kidssafe_user_profile";
    private static final int MAX_LENGTH = 40;

    private UserDisplayNameHelper() {
    }

    @NonNull
    public static String getDisplayName(@NonNull Context context) {
        final SharedPreferences prefs = prefs(context);
        String name = prefs.getString(KEY_DISPLAY_NAME, "");
        if (!TextUtils.isEmpty(name)) {
            return name;
        }
        name = migrateLegacy(context, prefs);
        return name != null ? name : "";
    }

    public static void setDisplayName(@NonNull Context context, @Nullable String raw) {
        final String sanitized = sanitize(raw);
        prefs(context).edit().putString(KEY_DISPLAY_NAME, sanitized).commit();
        // Keep legacy stores in sync for any leftover readers.
        context.getSharedPreferences(LEGACY_YR_PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_DISPLAY_NAME, sanitized).commit();
        context.getSharedPreferences(LEGACY_KS_PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_DISPLAY_NAME, sanitized).commit();
    }

    /** Saved name, or {@code emptyFallbackRes} when unset. */
    @NonNull
    public static String getEffectiveName(@NonNull Context context,
            @StringRes int emptyFallbackRes) {
        final String saved = getDisplayName(context);
        if (!TextUtils.isEmpty(saved)) {
            return saved;
        }
        return context.getString(emptyFallbackRes);
    }

    /**
     * Homepage header label: User Hub saved name, else system user name,
     * else Branding Studio default ({@code branding_yr_user_name}), else tap hint.
     */
    @NonNull
    public static String getHomepageProfileLabel(@NonNull Context context,
            @Nullable String systemUserName) {
        final String saved = getDisplayName(context);
        if (!TextUtils.isEmpty(saved)) {
            return saved;
        }
        if (!TextUtils.isEmpty(systemUserName)) {
            return systemUserName;
        }
        final String brandDefault = context.getString(R.string.branding_yr_user_name);
        if (!TextUtils.isEmpty(brandDefault)) {
            return brandDefault;
        }
        return context.getString(R.string.kidssafe_owner_name_hint);
    }

    /** YR homepage / grid card title: saved name, else static “YR User Info”. */
    @NonNull
    public static String getYrHomepageCardTitle(@NonNull Context context) {
        final String saved = getDisplayName(context);
        if (!TextUtils.isEmpty(saved)) {
            return saved;
        }
        return context.getString(R.string.yr_user_info_card_title);
    }

    /** “Alex's Settings”, or {@code emptyFallbackRes} when no name. */
    @NonNull
    public static String getPersonalizedSettingsTitle(@NonNull Context context,
            @StringRes int emptyFallbackRes) {
        final String saved = getDisplayName(context);
        if (!TextUtils.isEmpty(saved)) {
            return context.getString(R.string.personalized_settings_title, saved);
        }
        return context.getString(emptyFallbackRes);
    }

    /** Appends “, Name” to a time-of-day greeting when a name is set. */
    @NonNull
    public static String formatGreetingWithName(@NonNull Context context,
            @NonNull String greeting) {
        final String saved = getDisplayName(context);
        if (TextUtils.isEmpty(saved)) {
            return greeting;
        }
        return context.getString(R.string.dashboard_greeting_with_name, greeting, saved);
    }

    @NonNull
    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Nullable
    private static String migrateLegacy(@NonNull Context context,
            @NonNull SharedPreferences shared) {
        String legacy = context.getSharedPreferences(LEGACY_YR_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_DISPLAY_NAME, "");
        if (TextUtils.isEmpty(legacy)) {
            legacy = context.getSharedPreferences(LEGACY_KS_PREFS, Context.MODE_PRIVATE)
                    .getString(KEY_DISPLAY_NAME, "");
        }
        if (TextUtils.isEmpty(legacy)) {
            return null;
        }
        final String sanitized = sanitize(legacy);
        shared.edit().putString(KEY_DISPLAY_NAME, sanitized).commit();
        return sanitized;
    }

    @NonNull
    private static String sanitize(@Nullable String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim().replaceAll("\\s+", " ");
        if (trimmed.length() > MAX_LENGTH) {
            trimmed = trimmed.substring(0, MAX_LENGTH).trim();
        }
        return trimmed;
    }
}
