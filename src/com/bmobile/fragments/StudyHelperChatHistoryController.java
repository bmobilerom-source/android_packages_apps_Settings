/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Parent-searchable local Study Helper chat history (on-device only). */
public class StudyHelperChatHistoryController extends BasePreferenceController {

    private static final Uri HISTORY_URI =
            Uri.parse("content://com.bmobile.tutor.status/history");

    private PreferenceScreen mScreen;

    public StudyHelperChatHistoryController(Context context, String preferenceKey) {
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
        showHistoryDialog("");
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
        int turns = StudyHelperTutorBridge.readStatus(mContext).historyTurns;
        if (turns <= 0) {
            pref.setSummary(R.string.study_helper_chat_history_empty);
        } else {
            pref.setSummary(mContext.getResources().getQuantityString(
                    R.plurals.study_helper_chat_history_summary, turns, turns));
        }
    }

    private void showHistoryDialog(String initialQuery) {
        int pad = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16f,
                mContext.getResources().getDisplayMetrics());
        LinearLayout root = new LinearLayout(mContext);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad / 2, pad, pad / 2);

        EditText search = new EditText(mContext);
        search.setHint(R.string.study_helper_chat_history_search_hint);
        search.setSingleLine(true);
        if (initialQuery != null) {
            search.setText(initialQuery);
        }
        root.addView(search, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(mContext);
        TextView body = new TextView(mContext);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        body.setPadding(0, pad / 2, 0, 0);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Runnable refresh = () -> body.setText(loadHistoryText(search.getText().toString()));
        refresh.run();
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refresh.run();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        new AlertDialog.Builder(mContext)
                .setTitle(R.string.study_helper_chat_history_title)
                .setView(root)
                .setPositiveButton(android.R.string.ok, null)
                .setNeutralButton(R.string.study_helper_chat_history_clear, (d, w) -> {
                    try {
                        mContext.getContentResolver().delete(HISTORY_URI, null, null);
                        Toast.makeText(mContext, R.string.study_helper_chat_history_cleared,
                                Toast.LENGTH_SHORT).show();
                        refreshSummary();
                    } catch (Exception e) {
                        Toast.makeText(mContext, R.string.study_helper_chat_history_empty,
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private CharSequence loadHistoryText(String query) {
        Uri uri = HISTORY_URI;
        if (query != null && !query.trim().isEmpty()) {
            uri = HISTORY_URI.buildUpon().appendQueryParameter("q", query.trim()).build();
        }
        StringBuilder sb = new StringBuilder();
        try (Cursor c = mContext.getContentResolver().query(uri, null, null, null, null)) {
            if (c == null || !c.moveToFirst()) {
                return mContext.getString(R.string.study_helper_chat_history_empty);
            }
            do {
                String role = c.getString(0);
                String text = c.getString(1);
                boolean html = c.getInt(2) == 1;
                if (html && text != null) {
                    text = text.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
                }
                if ("user".equals(role)) {
                    sb.append(mContext.getString(R.string.study_helper_chat_history_child, text));
                } else {
                    sb.append(mContext.getString(R.string.study_helper_chat_history_helper, text));
                }
                sb.append("\n\n");
            } while (c.moveToNext());
        } catch (Exception e) {
            return mContext.getString(R.string.study_helper_chat_history_empty);
        }
        return sb.toString().trim();
    }
}
