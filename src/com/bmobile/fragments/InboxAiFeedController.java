/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class InboxAiFeedController extends BasePreferenceController {

    private static final Uri FEED_URI = Uri.parse("content://com.bmobile.inboxai.feed/messages?limit=8");

    private PreferenceScreen mScreen;

    public InboxAiFeedController(Context context, String preferenceKey) {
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
        mScreen = screen;
        refreshSummary();
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        refreshSummary();
    }

    public void refreshSummary() {
        if (mScreen == null) {
            return;
        }
        Preference pref = mScreen.findPreference(getPreferenceKey());
        if (pref == null) {
            return;
        }
        if (Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_ENABLED, 0) != 1
                || Settings.System.getInt(mContext.getContentResolver(),
                        InboxAiSettings.KEY_OUT_FEED, 1) != 1) {
            pref.setSummary(mContext.getString(R.string.inbox_ai_feed_empty));
            return;
        }
        boolean savedOnly = Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_FEED_SAVED_ONLY, 0) == 1;
        Uri feedUri = savedOnly
                ? Uri.parse("content://com.bmobile.inboxai.feed/messages?limit=8&saved=1")
                : FEED_URI;
        StringBuilder lines = new StringBuilder();
        try (Cursor c = mContext.getContentResolver().query(feedUri, null, null, null, null)) {
            if (c != null) {
                while (c.moveToNext()) {
                    if (lines.length() > 0) {
                        lines.append('\n');
                    }
                    lines.append(c.getString(c.getColumnIndexOrThrow("display_line")));
                }
            }
        } catch (Exception ignored) {
        }
        if (TextUtils.isEmpty(lines)) {
            pref.setSummary(savedOnly
                    ? mContext.getString(R.string.inbox_ai_feed_saved_empty)
                    : mContext.getString(R.string.inbox_ai_feed_empty));
        } else {
            pref.setSummary(lines.toString());
        }
    }
}
