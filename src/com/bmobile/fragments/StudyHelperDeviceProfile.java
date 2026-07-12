/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.ListPreference;

import com.android.settings.R;

/**
 * Limits Study Helper options to what fits the device — Pixel 3 XL / crosshatch (4 GB)
 * hides heavy tiers (Swift/Better/Plus/Scholar/Historian) for now.
 */
public final class StudyHelperDeviceProfile {

    /** Same threshold as BMobileTutor ({@code TutorPerformanceBoost}). */
    private static final long LOW_RAM_BYTES = 5_500_000_000L;

    private StudyHelperDeviceProfile() {}

    public static boolean isLowRamDevice(Context context) {
        return StudyHelperTutorBridge.isLowRamDevice(context);
    }

    /**
     * Heavy catalog modes hidden on 4 GB for now (slow + poor quality under load).
     * Still present in code/catalog for later re-enable.
     */
    public static boolean isHeavyModeHiddenOnLowRam(int mode) {
        return mode == StudyHelperSettings.MODE_LOGIC      // Swift
                || mode == StudyHelperSettings.MODE_BETTER   // Better
                || mode == StudyHelperSettings.MODE_FACTS    // Plus
                || mode == StudyHelperSettings.MODE_SCHOLAR
                || mode == StudyHelperSettings.MODE_HISTORIAN;
    }

    public static boolean isStudyModeSupported(Context context, int mode) {
        if (mode == StudyHelperSettings.MODE_AUTO) {
            return StudyHelperAutoMode.isEnabled(context);
        }
        if (isLowRamDevice(context) && isHeavyModeHiddenOnLowRam(mode)) {
            return false;
        }
        return mode == StudyHelperSettings.MODE_TINY
                || mode == StudyHelperSettings.MODE_FLASH
                || mode == StudyHelperSettings.MODE_QUICK
                || mode == StudyHelperSettings.MODE_SMART
                || mode == StudyHelperSettings.MODE_BETTER
                || mode == StudyHelperSettings.MODE_LOGIC
                || mode == StudyHelperSettings.MODE_FACTS
                || mode == StudyHelperSettings.MODE_ULTIMATE
                || mode == StudyHelperSettings.MODE_SUPER
                || mode == StudyHelperSettings.MODE_SCHOLAR
                || mode == StudyHelperSettings.MODE_HISTORIAN
                || mode == StudyHelperSettings.MODE_CUSTOM;
    }

    public static int sanitizeStudyMode(Context context, int mode) {
        if (mode == StudyHelperSettings.MODE_AUTO && !StudyHelperAutoMode.isEnabled(context)) {
            return StudyHelperAutoMode.getLastManualStudyMode(context);
        }
        return isStudyModeSupported(context, mode)
                ? mode : StudyHelperSettings.DEFAULT_MANUAL_STUDY_MODE;
    }

    public static void applyStudyModeEntries(Context context, ListPreference list) {
        final boolean auto = StudyHelperAutoMode.isEnabled(context);
        if (isLowRamDevice(context)) {
            if (auto) {
                list.setEntries(R.array.study_helper_study_mode_entries_low_ram);
                list.setEntryValues(R.array.study_helper_study_mode_values_low_ram);
            } else {
                list.setEntries(R.array.study_helper_study_mode_manual_low_ram);
                list.setEntryValues(R.array.study_helper_study_mode_manual_values_low_ram);
            }
            return;
        }
        if (auto) {
            list.setEntries(R.array.study_helper_study_mode_entries);
            list.setEntryValues(R.array.study_helper_study_mode_values);
        } else {
            list.setEntries(R.array.study_helper_study_mode_manual);
            list.setEntryValues(R.array.study_helper_study_mode_manual_values);
        }
    }

    public static void applyAutoProfileEntries(Context context, ListPreference list) {
        if (isLowRamDevice(context)) {
            list.setEntries(R.array.study_helper_auto_profile_entries_low_ram);
            list.setEntryValues(R.array.study_helper_auto_profile_values_low_ram);
            return;
        }
        list.setEntries(R.array.study_helper_auto_profile_entries);
        list.setEntryValues(R.array.study_helper_auto_profile_values);
    }

    public static void applyAutoLlmEntries(Context context, ListPreference list) {
        if (isLowRamDevice(context)) {
            list.setEntries(R.array.study_helper_auto_llm_entries_low_ram);
            list.setEntryValues(R.array.study_helper_auto_llm_values_low_ram);
            return;
        }
        list.setEntries(R.array.study_helper_auto_llm_entries);
        list.setEntryValues(R.array.study_helper_auto_llm_values);
    }

    /** Clamps Auto AI model to modes offered on this device. */
    public static int sanitizeAutoLlmMode(Context context, int mode) {
        if (mode == StudyHelperSettings.MODE_TINY
                || mode == StudyHelperSettings.MODE_FLASH) {
            return mode;
        }
        if (isStudyModeSupported(context, mode) && mode != StudyHelperSettings.MODE_AUTO) {
            return mode;
        }
        return StudyHelperSettings.DEFAULT_AUTO_LLM_MODE;
    }

    /** Next model to download for Auto — Tiny-first on low-RAM, then parent Auto LLM. */
    public static int resolveAutoDownloadMode(Context context, int installedMask) {
        if (isLowRamDevice(context)
                && !StudyHelperSettings.isModeBitSet(installedMask, StudyHelperSettings.MODE_TINY)
                && isStudyModeSupported(context, StudyHelperSettings.MODE_TINY)) {
            return StudyHelperSettings.MODE_TINY;
        }
        int preferred = android.provider.Settings.System.getInt(
                context.getContentResolver(),
                StudyHelperSettings.KEY_AUTO_LLM_MODE,
                StudyHelperSettings.DEFAULT_AUTO_LLM_MODE);
        preferred = sanitizeAutoLlmMode(context, preferred);
        if (!StudyHelperSettings.isModeBitSet(installedMask, preferred)) {
            return preferred;
        }
        if (isLowRamDevice(context)) {
            if (!StudyHelperSettings.isModeBitSet(installedMask, StudyHelperSettings.MODE_FLASH)
                    && isStudyModeSupported(context, StudyHelperSettings.MODE_FLASH)) {
                return StudyHelperSettings.MODE_FLASH;
            }
            if (!StudyHelperSettings.isModeBitSet(installedMask, StudyHelperSettings.MODE_QUICK)
                    && isStudyModeSupported(context, StudyHelperSettings.MODE_QUICK)) {
                return StudyHelperSettings.MODE_QUICK;
            }
            if (!StudyHelperSettings.isModeBitSet(installedMask, StudyHelperSettings.MODE_SMART)
                    && isStudyModeSupported(context, StudyHelperSettings.MODE_SMART)) {
                return StudyHelperSettings.MODE_SMART;
            }
            return StudyHelperSettings.MODE_NONE;
        }
        if (!StudyHelperSettings.isModeBitSet(installedMask, StudyHelperSettings.MODE_SMART)) {
            return StudyHelperSettings.MODE_SMART;
        }
        int profile = android.provider.Settings.System.getInt(
                context.getContentResolver(),
                StudyHelperSettings.KEY_AUTO_PROFILE,
                StudyHelperSettings.AUTO_PROFILE_SPEED);
        if (profile == StudyHelperSettings.AUTO_PROFILE_ACCURACY
                && !StudyHelperSettings.isModeBitSet(installedMask,
                        StudyHelperSettings.MODE_HISTORIAN)
                && isStudyModeSupported(context, StudyHelperSettings.MODE_HISTORIAN)) {
            return StudyHelperSettings.MODE_HISTORIAN;
        }
        if (profile == StudyHelperSettings.AUTO_PROFILE_SPEED
                && !StudyHelperSettings.isModeBitSet(installedMask,
                        StudyHelperSettings.MODE_QUICK)) {
            return StudyHelperSettings.MODE_QUICK;
        }
        return StudyHelperSettings.MODE_NONE;
    }
}
