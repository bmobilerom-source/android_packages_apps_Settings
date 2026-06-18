/*
 * Copyright (C) 2025 BashaMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import androidx.annotation.Nullable;
import androidx.preference.PreferenceScreen;

import com.android.settings.widget.AdaptivePreferenceCardHelper;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Destinations reachable from {@link SystemGrid} (directly or one level deep).
 */
public final class SystemGridAdaptiveCards {

    private static final Set<String> DESTINATIONS = new HashSet<>(Arrays.asList(
            // System Grid cards
            "com.android.settings.gestures.GestureSettings",
            "com.android.settings.gestures.SystemNavigationGestureSettings",
            "com.android.settings.fuelgauge.batteryusage.PowerUsageSummary",
            "com.android.settings.language.LanguageSettings",
            "com.android.settings.datetime.DateTimeSettings",
            "org.lineageos.lineageparts.input.ButtonSettings",
            "org.lineageos.lineageparts.statusbar.StatusBarSettings",
            "com.android.settings.inputmethod.KeyboardSettings",
            "com.android.settings.backup.BackupSettingsFragment",
            "com.android.settings.emergency.EmergencyDashboardFragment",
            "com.bmobile.fragments.SystemSettingsAboutus",
            "com.android.settings.system.ResetDashboardFragment",

            // Gestures subtree
            "com.android.settings.gestures.SwipeToNotificationSettings",
            "com.android.settings.gestures.DoubleTapPowerSettings",
            "com.android.settings.gestures.DoubleTwistGestureSettings",
            "com.android.settings.gestures.OneHandedSettings",
            "com.android.settings.gestures.TapScreenGestureSettings",
            "com.android.settings.gestures.DoubleTapScreenSettings",
            "com.android.settings.gestures.PickupGestureSettings",
            "com.android.settings.gestures.PowerMenuSettings",
            "com.android.settings.gestures.PreventRingingGestureSettings",
            "com.android.settings.gestures.GestureNavigationSettingsFragment",
            "com.android.settings.gestures.ButtonNavigationSettingsFragment",

            // Languages subtree
            "com.android.settings.localepicker.LocaleListEditor",
            "com.android.settings.regionalpreferences.RegionalPreferencesEntriesFragment",
            "com.android.settings.language.DefaultVoiceInputPicker",
            "com.android.settings.tts.TextToSpeechSettings",

            // Date & time subtree
            "com.android.settings.datetime.timezone.TimeZoneSettings",

            // Keyboard subtree
            "com.android.settings.inputmethod.AvailableVirtualKeyboardFragment",
            "com.android.settings.inputmethod.PhysicalKeyboardFragment",
            "com.android.settings.inputmethod.SpellCheckersSettings",
            "com.android.settings.inputmethod.UserDictionaryList",

            // Battery subtree
            "com.android.settings.fuelgauge.batteryusage.PowerUsageAdvanced",
            "com.android.settings.fuelgauge.batterysaver.BatterySaverSettings",
            "com.android.settings.fuelgauge.SmartBatterySettings",

            // Emergency subtree
            "com.android.settings.emergency.EmergencyGestureSettings",

            // Lineage status bar subtree
            "org.lineageos.lineageparts.statusbar.DynamicIslandSettings",
            "org.lineageos.lineageparts.statusbar.NetworkTrafficSettings",
            "org.lineageos.lineageparts.statusbar.DynamicIslandMoreSettings"
    ));

    private SystemGridAdaptiveCards() {}

    public static boolean isDestination(@Nullable String className) {
        return className != null && DESTINATIONS.contains(className);
    }

    public static void applyIfDestination(@Nullable Object fragment,
            @Nullable PreferenceScreen screen) {
        if (fragment == null || screen == null) {
            return;
        }
        if (isDestination(fragment.getClass().getName())) {
            AdaptivePreferenceCardHelper.apply(screen);
        }
    }
}
