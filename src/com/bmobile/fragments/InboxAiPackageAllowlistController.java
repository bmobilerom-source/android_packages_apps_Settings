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

import java.util.Locale;

/** One package name per line when allowlist is enabled. */
public class InboxAiPackageAllowlistController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String DEFAULT_LIST =
            "com.android.mms,com.google.android.apps.messaging,com.whatsapp,"
                    + "com.android.dialer,com.google.android.dialer,com.android.email,"
                    + "com.google.android.gm,org.telegram.messenger,org.thoughtcrime.securesms";

    public InboxAiPackageAllowlistController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref != null) {
            pref.setOnPreferenceChangeListener(this);
        }
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (!(preference instanceof EditTextPreference)) {
            return;
        }
        EditTextPreference edit = (EditTextPreference) preference;
        String value = Settings.System.getString(mContext.getContentResolver(),
                InboxAiSettings.KEY_PACKAGE_ALLOWLIST);
        boolean usingDefault = TextUtils.isEmpty(value);
        String display = usingDefault ? DEFAULT_LIST : value;
        edit.setText(display.replace(',', '\n'));
        if (usingDefault) {
            edit.setSummary(mContext.getString(R.string.inbox_ai_allowlist_default_summary));
        } else {
            edit.setSummary(mContext.getString(R.string.inbox_ai_allowlist_custom_summary,
                    countPackages(display)));
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (!(preference instanceof EditTextPreference)) {
            return false;
        }
        String text = normalizePackageList(String.valueOf(newValue));
        Settings.System.putString(mContext.getContentResolver(),
                InboxAiSettings.KEY_PACKAGE_ALLOWLIST, text);
        EditTextPreference edit = (EditTextPreference) preference;
        edit.setText(text.replace(',', '\n'));
        edit.setSummary(mContext.getString(R.string.inbox_ai_allowlist_custom_summary,
                countPackages(text)));
        return true;
    }

    static String defaultListCsv() {
        return DEFAULT_LIST + ",com.discord,com.snapchat.android";
    }

    static int countPackages(String raw) {
        if (TextUtils.isEmpty(raw)) {
            return 0;
        }
        int count = 0;
        for (String part : raw.split("[,\\s]+")) {
            if (!part.trim().isEmpty()) {
                count++;
            }
        }
        return count;
    }

    static String normalizePackageList(String raw) {
        if (TextUtils.isEmpty(raw)) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (String part : raw.split("[,\\n\\s]+")) {
            String pkg = part.trim().toLowerCase(Locale.US);
            if (pkg.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(',');
            }
            out.append(pkg);
        }
        return out.toString();
    }
}
