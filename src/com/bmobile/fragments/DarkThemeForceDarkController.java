/*
 * Copyright (C) 2026 BashaMobile
 */
package com.bmobile.fragments;

import android.content.Context;
import android.os.SystemProperties;
import android.view.ThreadedRenderer;

import androidx.preference.Preference;
import androidx.preference.TwoStatePreference;

import com.android.settings.core.TogglePreferenceController;
import com.android.settingslib.development.SystemPropPoker;

/** User-facing force-dark toggle for the Dark theme page (not Developer Options). */
public class DarkThemeForceDarkController extends TogglePreferenceController {

    public DarkThemeForceDarkController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return SystemProperties.getBoolean(ThreadedRenderer.DEBUG_FORCE_DARK, false);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        SystemProperties.set(ThreadedRenderer.DEBUG_FORCE_DARK, isChecked ? "true" : null);
        SystemPropPoker.getInstance().poke();
        return true;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference instanceof TwoStatePreference) {
            ((TwoStatePreference) preference).setChecked(isChecked());
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
