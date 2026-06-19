/*
 * Copyright (C) 2025 LineageOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.android.settings.widget;

import android.content.res.Resources;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;
import androidx.preference.TwoStatePreference;

import com.android.settings.R;
import com.android.settings.accessibility.BalanceSeekBarPreference;
import com.android.settings.notification.VolumeSeekBarPreference;
import com.android.settings.spa.preference.ComposePreference;
import com.android.settingslib.PrimarySwitchPreference;
import com.android.settingslib.RestrictedSwitchPreference;
import com.android.settingslib.widget.BannerMessagePreference;
import com.android.settingslib.widget.FooterPreference;
import com.android.settingslib.widget.IllustrationPreference;
import com.android.settingslib.widget.LayoutPreference;
import com.android.settingslib.widget.TopIntroPreference;

import java.util.ArrayList;
import java.util.List;

/**
 * Applies grouped adaptive card layouts to visible preferences on a screen.
 * Skips seek bars, decorative preferences, and items that already declare a custom layout.
 */
public final class AdaptivePreferenceCardHelper {

    private static final String TAG = "AdaptivePrefCardHelper";
    private static final int DEFAULT_LAYOUT = androidx.preference.R.layout.preference;

    private AdaptivePreferenceCardHelper() {}

    public static void apply(@Nullable PreferenceScreen screen) {
        if (screen == null) {
            return;
        }

        clearAdaptiveCardLayouts(screen);

        final List<Preference> rootCards = new ArrayList<>();
        for (int i = 0; i < screen.getPreferenceCount(); i++) {
            final Preference child = screen.getPreference(i);
            if (child instanceof PreferenceCategory) {
                applyToCategory((PreferenceCategory) child);
            } else if (isCardCandidate(child)) {
                rootCards.add(child);
            }
        }
        applyLayoutGroup(rootCards);
    }

    private static void applyToCategory(@NonNull PreferenceCategory category) {
        final List<Preference> cards = new ArrayList<>();
        for (int i = 0; i < category.getPreferenceCount(); i++) {
            final Preference child = category.getPreference(i);
            if (child instanceof PreferenceCategory) {
                applyToCategory((PreferenceCategory) child);
                continue;
            }
            if (isCardCandidate(child)) {
                cards.add(child);
            }
        }
        applyLayoutGroup(cards);
    }

    private static void applyLayoutGroup(@NonNull List<Preference> cards) {
        cards.removeIf(pref -> !pref.isVisible());
        final int size = cards.size();
        if (size == 0) {
            return;
        }

        for (int i = 0; i < size; i++) {
            final Preference pref = cards.get(i);
            final boolean isSwitch = isSwitchPreference(pref);
            final boolean isCompose = pref instanceof ComposePreference;
            final int layout;
            if (size == 1) {
                layout = isCompose
                        ? R.layout.adaptive_preference_compose_card
                        : isSwitch
                                ? R.layout.adaptive_preference_card_top_switch
                                : R.layout.adaptive_preference_card;
            } else if (i == 0) {
                layout = isCompose
                        ? R.layout.adaptive_preference_compose_card_top
                        : isSwitch
                                ? R.layout.adaptive_preference_card_top_switch
                                : R.layout.adaptive_preference_card_top;
            } else if (i == size - 1) {
                layout = isCompose
                        ? R.layout.adaptive_preference_compose_card_bottom
                        : isSwitch
                                ? R.layout.adaptive_preference_card_bottom_switch
                                : R.layout.adaptive_preference_card_bottom;
            } else {
                layout = isCompose
                        ? R.layout.adaptive_preference_compose_card_middle
                        : isSwitch
                                ? R.layout.adaptive_preference_card_middle_switch
                                : R.layout.adaptive_preference_card_middle;
            }
            pref.setLayoutResource(layout);
        }
    }

    /** True when this preference uses a grouped adaptive card layout. */
    public static boolean hasAdaptiveCardLayout(@Nullable Preference preference) {
        return preference != null && hasAdaptiveCardLayoutInternal(preference);
    }

    private static boolean isCardCandidate(@Nullable Preference preference) {
        if (preference == null || !preference.isVisible()) {
            return false;
        }
        if (isSeekBarPreference(preference) || hasNonAdaptiveCustomLayout(preference)) {
            return false;
        }
        if (preference instanceof FooterPreference
                || preference instanceof IllustrationPreference
                || preference instanceof LayoutPreference
                || preference instanceof TopIntroPreference
                || preference instanceof BannerMessagePreference) {
            return false;
        }
        final String simpleName = preference.getClass().getSimpleName();
        if (simpleName.contains("SeekBar")
                || simpleName.contains("ProgressBar")
                || "TipCardPreference".equals(simpleName)
                || "BatteryHeaderTextPreference".equals(simpleName)) {
            return false;
        }
        return true;
    }

    private static boolean isSwitchPreference(@NonNull Preference preference) {
        return preference instanceof SwitchPreferenceCompat
                || preference instanceof TwoStatePreference
                || preference instanceof PrimarySwitchPreference
                || preference instanceof RestrictedSwitchPreference;
    }

    private static boolean isSeekBarPreference(@NonNull Preference preference) {
        return preference instanceof SeekBarPreference
                || preference instanceof LabeledSeekBarPreference
                || preference instanceof BalanceSeekBarPreference
                || preference instanceof VolumeSeekBarPreference
                || preference instanceof androidx.preference.SeekBarPreference
                || preference.getClass().getSimpleName().contains("SeekBar");
    }

    private static boolean hasNonAdaptiveCustomLayout(@NonNull Preference preference) {
        final int layout = preference.getLayoutResource();
        if (layout == 0 || layout == DEFAULT_LAYOUT) {
            return false;
        }

        try {
            final Resources resources = preference.getContext().getResources();
            final String layoutName = resources.getResourceEntryName(layout);
            if (layoutName.startsWith("adaptive_preference_card")
                    || layoutName.startsWith("adaptive_preference_compose_card")) {
                return false;
            }
            if (layoutName.contains("preference_card") || layoutName.contains("_card_")) {
                return true;
            }
            if (TextUtils.equals(layoutName, "preference_compose")) {
                return false;
            }
            if (TextUtils.equals(layoutName, "switch_preference")
                    || TextUtils.equals(layoutName, "switch_preference_compat")
                    || TextUtils.equals(layoutName, "preference")
                    || TextUtils.equals(layoutName, "preference_material")
                    || TextUtils.equals(layoutName, "preference_two_target")
                    || TextUtils.equals(layoutName, "settingslib_expressive_preference_two_target")
                    || layoutName.startsWith("preference_two_target")
                    || layoutName.startsWith("preference_credential")
                    || layoutName.startsWith("restricted_preference")) {
                return false;
            }
        } catch (Resources.NotFoundException e) {
            Log.w(TAG, "Unknown layout resource on " + preference.getKey(), e);
            return true;
        }
        return false;
    }

    private static void clearAdaptiveCardLayouts(@NonNull PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference child = group.getPreference(i);
            if (child instanceof PreferenceCategory) {
                clearAdaptiveCardLayouts((PreferenceCategory) child);
                continue;
            }
            if (hasAdaptiveCardLayoutInternal(child)) {
                child.setLayoutResource(DEFAULT_LAYOUT);
            }
        }
    }

    private static boolean hasAdaptiveCardLayoutInternal(@NonNull Preference preference) {
        final int layout = preference.getLayoutResource();
        if (layout == 0 || layout == DEFAULT_LAYOUT) {
            return false;
        }
        try {
            final String layoutName = preference.getContext().getResources()
                    .getResourceEntryName(layout);
            return layoutName.startsWith("adaptive_preference_card")
                    || layoutName.startsWith("adaptive_preference_compose_card");
        } catch (Resources.NotFoundException e) {
            return false;
        }
    }
}
