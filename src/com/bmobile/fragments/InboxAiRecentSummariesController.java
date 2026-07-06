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

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.core.SubSettingLauncher;

/** Opens the full summary feed page; shows a short preview on the main screen. */
public class InboxAiRecentSummariesController extends BasePreferenceController {

    private static final Uri FEED_URI =
            Uri.parse("content://com.bmobile.inboxai.feed/messages?limit=50");

    private PreferenceScreen mScreen;

    public InboxAiRecentSummariesController(Context context, String preferenceKey) {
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

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        new SubSettingLauncher(mContext)
                .setDestination(InboxAiFeedFragment.class.getName())
                .setTitleRes(R.string.inbox_ai_feed_title)
                .setSourceMetricsCategory(MetricsEvent.CUSTOM_SETTINGS)
                .launch();
        return true;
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
                InboxAiSettings.KEY_ENABLED, 0) != 1) {
            pref.setSummary(mContext.getString(R.string.inbox_ai_feed_empty));
            return;
        }
        boolean savedOnly = Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_FEED_SAVED_ONLY, 0) == 1;
        Uri feedUri = savedOnly
                ? Uri.parse("content://com.bmobile.inboxai.feed/messages?limit=50&saved=1")
                : FEED_URI;
        int count = 0;
        try (Cursor c = mContext.getContentResolver().query(feedUri, null, null, null, null)) {
            if (c != null) {
                count = c.getCount();
            }
        } catch (Exception ignored) {
        }
        if (count == 0) {
            pref.setSummary(savedOnly
                    ? mContext.getString(R.string.inbox_ai_feed_saved_empty)
                    : mContext.getString(R.string.inbox_ai_feed_empty));
        } else {
            pref.setSummary(mContext.getResources().getQuantityString(
                    R.plurals.inbox_ai_feed_open_summary, count, count));
        }
    }
}
