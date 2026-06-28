/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.bmobile.customization.AbstractIntListPreferenceController;

public class InboxAiModelModeController extends AbstractIntListPreferenceController {

    public InboxAiModelModeController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref instanceof ListPreference) {
            InboxAiDeviceProfile.applyModelModeEntries(mContext, (ListPreference) pref);
        }
    }

    @Override
    protected int getDefaultValue() {
        return InboxAiSettings.DEFAULT_MODEL_MODE;
    }

    @Override
    protected String getSettingKey() {
        return InboxAiSettings.KEY_MODEL_MODE;
    }

    @Override
    protected boolean isSecure() {
        return false;
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void updateState(Preference preference) {
        if (preference instanceof ListPreference) {
            ListPreference list = (ListPreference) preference;
            InboxAiDeviceProfile.applyModelModeEntries(mContext, list);
            migrateUnsupportedMode(list);
        }
        super.updateState(preference);
        if (!(preference instanceof ListPreference)) {
            return;
        }
        int mode = Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_MODEL_MODE, InboxAiSettings.DEFAULT_MODEL_MODE);
        InboxAiBridge.InboxStatus status = InboxAiBridge.readStatus(mContext);
        String modeLabel = InboxAiModeLabels.label(mode);
        if (InboxAiDeviceProfile.isLowRamDevice(mContext)) {
            preference.setSummary(mContext.getString(
                    R.string.inbox_ai_model_mode_summary_low_ram));
        } else if (status.modelReady && status.modelMode == mode) {
            preference.setSummary(mContext.getString(
                    R.string.inbox_ai_model_mode_active, modeLabel));
        } else if (InboxAiSettings.isModeBitSet(status.installedModesMask, mode)) {
            preference.setSummary(mContext.getString(
                    R.string.inbox_ai_model_mode_switch, modeLabel));
        } else {
            preference.setSummary(mContext.getString(R.string.inbox_ai_model_mode_summary));
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final boolean changed = super.onPreferenceChange(preference, newValue);
        if (changed) {
            InboxAiBridge.notifySettingsChanged(mContext);
        }
        return changed;
    }

    private void migrateUnsupportedMode(ListPreference list) {
        int mode = Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_MODEL_MODE, InboxAiSettings.DEFAULT_MODEL_MODE);
        int safe = InboxAiDeviceProfile.sanitizeModelMode(mContext, mode);
        if (safe == mode) {
            return;
        }
        Settings.System.putInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_MODEL_MODE, safe);
        list.setValue(Integer.toString(safe));
    }
}
