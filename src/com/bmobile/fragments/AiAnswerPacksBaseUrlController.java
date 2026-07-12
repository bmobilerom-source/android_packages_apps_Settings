/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.text.TextUtils;

import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class AiAnswerPacksBaseUrlController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private PreferenceScreen mScreen;

    public AiAnswerPacksBaseUrlController(Context context, String preferenceKey) {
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
        mScreen = screen;
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref instanceof EditTextPreference) {
            EditTextPreference edit = (EditTextPreference) pref;
            edit.setText(AiAssetBridge.getCatalogBaseUrl(mContext));
            edit.setOnPreferenceChangeListener(this);
        }
        refreshSummary();
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        refreshSummary();
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        String url = newValue == null ? "" : String.valueOf(newValue);
        boolean ok = AiAssetBridge.setCatalogBaseUrl(mContext, url);
        refreshSummary();
        return ok;
    }

    private void refreshSummary() {
        if (mScreen == null) {
            return;
        }
        Preference pref = mScreen.findPreference(getPreferenceKey());
        if (pref == null) {
            return;
        }
        String url = AiAssetBridge.getCatalogBaseUrl(mContext);
        if (TextUtils.isEmpty(url)) {
            pref.setSummary(R.string.ai_answer_packs_base_url_summary_empty);
        } else {
            pref.setSummary(mContext.getString(R.string.ai_answer_packs_base_url_summary, url));
        }
    }
}
