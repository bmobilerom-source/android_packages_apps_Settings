/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

/** Human-readable labels for Study Helper model tiers. */
public final class StudyHelperModeLabels {

    private StudyHelperModeLabels() {}

    public static String label(int mode) {
        switch (mode) {
            case StudyHelperSettings.MODE_QUICK:
                return "Quick";
            case StudyHelperSettings.MODE_BETTER:
                return "Better";
            case StudyHelperSettings.MODE_LOGIC:
                return "Swift";
            case StudyHelperSettings.MODE_SCHOLAR:
                return "Scholar";
            case StudyHelperSettings.MODE_ULTIMATE:
                return "Ultimate";
            case StudyHelperSettings.MODE_SUPER:
                return "Super";
            case StudyHelperSettings.MODE_HISTORIAN:
                return "Historian";
            case StudyHelperSettings.MODE_FACTS:
                return "Plus";
            case StudyHelperSettings.MODE_TINY:
                return "Tiny";
            case StudyHelperSettings.MODE_FLASH:
                return "Flash";
            case StudyHelperSettings.MODE_AUTO:
                return "Auto";
            case StudyHelperSettings.MODE_CUSTOM:
                return "Custom";
            case StudyHelperSettings.MODE_SMART:
            default:
                return "Smart";
        }
    }
}
