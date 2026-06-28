/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

/** Auto study mode (offline first, then AI) — can be disabled for direct model pick. */
public final class StudyHelperAutoMode {

    private StudyHelperAutoMode() {}

    public static boolean isEnabled(Context context) {
        return Settings.System.getInt(context.getContentResolver(),
                StudyHelperSettings.KEY_AUTO_MODE_ENABLED, 0) == 1;
    }

    /** Remember last non-Auto tier so disabling Auto restores a sensible model. */
    public static void rememberManualStudyMode(Context context, int mode) {
        if (mode == StudyHelperSettings.MODE_AUTO || mode == StudyHelperSettings.MODE_NONE) {
            return;
        }
        if (!StudyHelperDeviceProfile.isStudyModeSupported(context, mode)) {
            return;
        }
        Settings.System.putInt(context.getContentResolver(),
                StudyHelperSettings.KEY_LAST_MANUAL_STUDY_MODE, mode);
    }

    public static int getLastManualStudyMode(Context context) {
        int mode = Settings.System.getInt(context.getContentResolver(),
                StudyHelperSettings.KEY_LAST_MANUAL_STUDY_MODE,
                StudyHelperSettings.DEFAULT_MANUAL_STUDY_MODE);
        return StudyHelperDeviceProfile.sanitizeStudyMode(context, mode);
    }

    /** Switch off Auto routing — pick a direct model tier. */
    public static void migrateOffAuto(Context context) {
        int mode = Settings.System.getInt(context.getContentResolver(),
                StudyHelperSettings.KEY_STUDY_MODE, StudyHelperSettings.DEFAULT_STUDY_MODE);
        if (mode != StudyHelperSettings.MODE_AUTO) {
            return;
        }
        int target = getLastManualStudyMode(context);
        Settings.System.putInt(context.getContentResolver(),
                StudyHelperSettings.KEY_STUDY_MODE, target);
    }
}
