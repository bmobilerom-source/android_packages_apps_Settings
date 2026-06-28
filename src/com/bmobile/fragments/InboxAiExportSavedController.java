/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Copy all starred summaries to clipboard (offline). */
public class InboxAiExportSavedController extends BasePreferenceController {

    private static final Uri SAVED_FEED =
            Uri.parse("content://com.bmobile.inboxai.feed/messages?saved=1&limit=200");

    public InboxAiExportSavedController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        StringBuilder out = new StringBuilder();
        try (Cursor c = mContext.getContentResolver().query(SAVED_FEED, null, null, null, null)) {
            if (c != null) {
                while (c.moveToNext()) {
                    if (out.length() > 0) {
                        out.append("\n\n---\n\n");
                    }
                    String sender = c.getString(c.getColumnIndexOrThrow("sender"));
                    String title = c.getString(c.getColumnIndexOrThrow("title"));
                    String summary = c.getString(c.getColumnIndexOrThrow("summary"));
                    if (!TextUtils.isEmpty(sender)) {
                        out.append(sender).append('\n');
                    } else if (!TextUtils.isEmpty(title)) {
                        out.append(title).append('\n');
                    }
                    out.append(summary);
                }
            }
        } catch (Exception e) {
            Toast.makeText(mContext, R.string.inbox_ai_export_failed, Toast.LENGTH_SHORT).show();
            return true;
        }
        if (out.length() == 0) {
            Toast.makeText(mContext, R.string.inbox_ai_export_empty, Toast.LENGTH_SHORT).show();
            return true;
        }
        ClipboardManager cm = mContext.getSystemService(ClipboardManager.class);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Inbox AI saved", out.toString()));
        }
        Toast.makeText(mContext, R.string.inbox_ai_export_done, Toast.LENGTH_SHORT).show();
        return true;
    }
}
