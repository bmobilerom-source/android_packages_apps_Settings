/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

/** P2 — HTTPS answer-pack catalog UI. */
public class AiAnswerPacksFragment extends SystemAiDashboardFragment {

    private static final String TAG = "AiAnswerPacks";

    private ContentObserver mObserver;
    private final Handler mHandler = new Handler(Looper.getMainLooper());

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.CUSTOM_SETTINGS;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.ai_answer_packs_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> list = new ArrayList<>();
        list.add(new AiAnswerPacksBaseUrlController(context, "ai_answer_packs_base_url"));
        list.add(new AiAnswerPacksDownloadController(context,
                "ai_answer_packs_download_recommended"));
        return list;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshPackList();
        updatePreferenceStates();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mObserver == null) {
            mObserver = new ContentObserver(mHandler) {
                @Override
                public void onChange(boolean selfChange) {
                    mHandler.post(() -> {
                        refreshPackList();
                        updatePreferenceStates();
                    });
                }
            };
        }
        getContext().getContentResolver().registerContentObserver(
                AiAssetBridge.ASSET_PROGRESS_URI, true, mObserver);
    }

    @Override
    public void onStop() {
        if (mObserver != null) {
            getContext().getContentResolver().unregisterContentObserver(mObserver);
        }
        super.onStop();
    }

    private void refreshPackList() {
        PreferenceScreen screen = getPreferenceScreen();
        if (screen == null) {
            return;
        }
        PreferenceCategory category = screen.findPreference("ai_answer_packs_list");
        if (category == null) {
            return;
        }
        category.removeAll();
        List<AiAssetBridge.AssetRow> packs = AiAssetBridge.readAnswerPacks(getContext());
        if (packs.isEmpty()) {
            Preference empty = new Preference(getPrefContext());
            empty.setTitle(R.string.study_helper_not_installed);
            empty.setSelectable(false);
            category.addPreference(empty);
            return;
        }
        int order = 0;
        for (AiAssetBridge.AssetRow pack : packs) {
            Preference pref = new Preference(getPrefContext());
            pref.setKey("pack_" + pack.id);
            pref.setTitle(pack.label + (pack.recommended ? " ★" : ""));
            String state = getString(pack.installed
                    ? R.string.ai_answer_packs_item_ready
                    : R.string.ai_answer_packs_item_missing);
            pref.setSummary(getString(R.string.ai_answer_packs_item_summary, state, pack.id));
            pref.setSelectable(false);
            pref.setOrder(order++);
            pref.setLayoutResource(R.layout.system_ai_card_preference);
            category.addPreference(pref);
        }
    }
}
