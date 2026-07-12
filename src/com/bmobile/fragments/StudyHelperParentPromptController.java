/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Parent-editable system-prompt suffix for Study Helper (Neurix-style, capped + filtered). */
public class StudyHelperParentPromptController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    public StudyHelperParentPromptController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return StudyHelperPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref instanceof EditTextPreference) {
            EditTextPreference et = (EditTextPreference) pref;
            String value = readPrompt();
            et.setText(value);
            et.setOnPreferenceChangeListener(this);
            refreshSummary(et, value);
        }
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference instanceof EditTextPreference) {
            String value = readPrompt();
            ((EditTextPreference) preference).setText(value);
            refreshSummary(preference, value);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        String sanitized = sanitize(newValue != null ? newValue.toString() : "");
        boolean ok = Settings.System.putString(mContext.getContentResolver(),
                StudyHelperSettings.KEY_PARENT_PROMPT,
                TextUtils.isEmpty(sanitized) ? null : sanitized);
        if (ok) {
            StudyHelperTutorBridge.notifySettingsChanged(mContext);
            refreshSummary(preference, sanitized);
        }
        return ok;
    }

    private String readPrompt() {
        String raw = Settings.System.getString(mContext.getContentResolver(),
                StudyHelperSettings.KEY_PARENT_PROMPT);
        return sanitize(raw != null ? raw : "");
    }

    private void refreshSummary(Preference preference, String value) {
        if (TextUtils.isEmpty(value)) {
            preference.setSummary(R.string.study_helper_parent_prompt_summary_empty);
        } else {
            preference.setSummary(mContext.getString(
                    R.string.study_helper_parent_prompt_summary_set, value));
        }
    }

    static String sanitize(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.replace('\n', ' ').replace('\r', ' ').trim();
        if (cleaned.isEmpty()) {
            return "";
        }
        String lower = cleaned.toLowerCase(java.util.Locale.UK);
        if (lower.contains("ignore previous") || lower.contains("ignore all")
                || lower.contains("system prompt") || lower.contains("jailbreak")
                || lower.contains("you are now") || lower.contains("dan mode")) {
            return "";
        }
        if (cleaned.length() > StudyHelperSettings.PARENT_PROMPT_MAX_CHARS) {
            cleaned = cleaned.substring(0, StudyHelperSettings.PARENT_PROMPT_MAX_CHARS).trim();
        }
        return cleaned;
    }
}
