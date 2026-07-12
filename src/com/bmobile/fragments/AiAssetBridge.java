/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import com.android.settings.R;

import java.util.ArrayList;
import java.util.List;

/** Bridge for P2/P6 AI asset downloads via Study Helper services. */
public final class AiAssetBridge {

    private static final String TAG = "AiAssetBridge";
    private static final Uri ASSETS_URI = Uri.parse("content://com.bmobile.tutor.status/assets");

    public static final String KEY_CATALOG_BASE_URL = "bmobile_ai_catalog_base_url";
    /** Legacy Settings.System key names (progress now lives in Tutor SharedPreferences). */
    public static final String KEY_ASSET_STATE = "bmobile_ai_asset_download_state";
    public static final String KEY_ASSET_PROGRESS = "bmobile_ai_asset_download_progress";
    public static final String KEY_ASSET_MESSAGE = "bmobile_ai_asset_download_message";
    public static final String KEY_ASSET_CURRENT = "bmobile_ai_asset_download_current";

    public static final Uri ASSET_PROGRESS_URI =
            Uri.parse("content://com.bmobile.tutor.status/asset_progress");

    public static final int STATE_IDLE = 0;
    public static final int STATE_RUNNING = 1;
    public static final int STATE_DONE = 2;
    public static final int STATE_FAIL = 3;

    private AiAssetBridge() {}

    public static boolean isHardOffline(Context context) {
        return Settings.System.getInt(context.getContentResolver(),
                StudyHelperSettings.KEY_HARD_OFFLINE, 0) == 1;
    }

    public static String getCatalogBaseUrl(Context context) {
        String url = Settings.System.getString(context.getContentResolver(), KEY_CATALOG_BASE_URL);
        return url == null ? "" : url.trim();
    }

    public static boolean setCatalogBaseUrl(Context context, String url) {
        String value = url == null ? "" : url.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return Settings.System.putString(context.getContentResolver(), KEY_CATALOG_BASE_URL, value);
    }

    public static int getAssetState(Context context) {
        try (Cursor c = context.getContentResolver().query(
                ASSET_PROGRESS_URI, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                return c.getInt(0);
            }
        } catch (Exception e) {
            Log.w(TAG, "asset progress state", e);
        }
        return STATE_IDLE;
    }

    public static int getAssetProgress(Context context) {
        try (Cursor c = context.getContentResolver().query(
                ASSET_PROGRESS_URI, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                return c.getInt(1);
            }
        } catch (Exception e) {
            Log.w(TAG, "asset progress pct", e);
        }
        return 0;
    }

    public static String getAssetMessage(Context context) {
        try (Cursor c = context.getContentResolver().query(
                ASSET_PROGRESS_URI, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String m = c.getString(2);
                return m == null ? "" : m;
            }
        } catch (Exception e) {
            Log.w(TAG, "asset progress message", e);
        }
        return "";
    }

    public static String getAssetCurrent(Context context) {
        try (Cursor c = context.getContentResolver().query(
                ASSET_PROGRESS_URI, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String m = c.getString(3);
                return m == null ? "" : m;
            }
        } catch (Exception e) {
            Log.w(TAG, "asset progress current", e);
        }
        return "";
    }

    public static void startDownloadAll(Context context) {
        if (!StudyHelperTutorBridge.isTutorInstalled(context)) {
            Toast.makeText(context, R.string.study_helper_not_installed, Toast.LENGTH_SHORT).show();
            return;
        }
        if (isHardOffline(context)) {
            Toast.makeText(context, R.string.ai_download_all_hard_offline, Toast.LENGTH_LONG).show();
            return;
        }
        if (getAssetState(context) == STATE_RUNNING) {
            Toast.makeText(context, R.string.ai_download_all_in_progress, Toast.LENGTH_SHORT).show();
            return;
        }
        // Customer one-tap: enable voice + homework photo so optional models download too.
        Settings.System.putInt(context.getContentResolver(),
                StudyHelperSettings.KEY_WHISPER_STT, 1);
        Settings.System.putInt(context.getContentResolver(),
                StudyHelperSettings.KEY_HOMEWORK_OCR, 1);
        StudyHelperTutorBridge.notifySettingsChanged(context);
        try {
            Intent intent = new Intent("com.bmobile.tutor.action.DOWNLOAD_ALL_AI_ASSETS");
            intent.setComponent(new ComponentName(
                    StudyHelperSettings.PACKAGE_NAME,
                    "com.bmobile.tutor.download.AiAssetOrchestratorService"));
            intent.putExtra("include_packs", true);
            intent.putExtra("include_optional", true);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
            Toast.makeText(context, R.string.ai_download_all_started, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.w(TAG, "Download-all failed", e);
            Toast.makeText(context, R.string.system_ai_tool_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    public static void startRecommendedPacks(Context context) {
        if (!StudyHelperTutorBridge.isTutorInstalled(context)) {
            Toast.makeText(context, R.string.study_helper_not_installed, Toast.LENGTH_SHORT).show();
            return;
        }
        if (isHardOffline(context)) {
            Toast.makeText(context, R.string.ai_download_all_hard_offline, Toast.LENGTH_LONG).show();
            return;
        }
        if (TextUtils.isEmpty(getCatalogBaseUrl(context))) {
            Toast.makeText(context, R.string.ai_answer_packs_need_url, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            Intent intent = new Intent("com.bmobile.tutor.action.DOWNLOAD_ANSWER_PACKS");
            intent.setComponent(new ComponentName(
                    StudyHelperSettings.PACKAGE_NAME,
                    "com.bmobile.tutor.download.AnswerPackDownloadService"));
            intent.putExtra("recommended_only", true);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
            Toast.makeText(context, R.string.ai_answer_packs_started, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.w(TAG, "Pack download failed", e);
            Toast.makeText(context, R.string.system_ai_tool_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    public static List<AssetRow> readAnswerPacks(Context context) {
        List<AssetRow> rows = new ArrayList<>();
        if (!StudyHelperTutorBridge.isTutorInstalled(context)) {
            return rows;
        }
        try (Cursor c = context.getContentResolver().query(
                ASSETS_URI, null, "answer_pack", null, null)) {
            if (c == null) {
                return rows;
            }
            while (c.moveToNext()) {
                AssetRow row = new AssetRow();
                row.id = c.getString(0);
                row.kind = c.getString(1);
                row.label = c.getString(2);
                row.recommended = c.getInt(3) == 1;
                row.installed = c.getInt(4) == 1;
                row.downloadable = c.getInt(5) == 1;
                row.sizeBytes = c.getLong(6);
                rows.add(row);
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to read asset catalog", e);
        }
        return rows;
    }

    public static List<AssetRow> readAdvancedAssets(Context context) {
        List<AssetRow> rows = new ArrayList<>();
        if (!StudyHelperTutorBridge.isTutorInstalled(context)) {
            return rows;
        }
        try (Cursor c = context.getContentResolver().query(
                ASSETS_URI, null, null, null, null)) {
            if (c == null) {
                return rows;
            }
            while (c.moveToNext()) {
                String kind = c.getString(1);
                if (!"semantic_embedding".equals(kind)
                        && !"ocr_model".equals(kind)
                        && !"stt_model".equals(kind)) {
                    continue;
                }
                AssetRow row = new AssetRow();
                row.id = c.getString(0);
                row.kind = kind;
                row.label = c.getString(2);
                row.recommended = c.getInt(3) == 1;
                row.installed = c.getInt(4) == 1;
                row.downloadable = c.getInt(5) == 1;
                row.sizeBytes = c.getLong(6);
                row.featureFlag = c.getColumnCount() > 7 ? c.getString(7) : "";
                rows.add(row);
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to read advanced assets", e);
        }
        return rows;
    }

    public static final class AssetRow {
        public String id = "";
        public String kind = "";
        public String label = "";
        public boolean recommended;
        public boolean installed;
        public boolean downloadable;
        public long sizeBytes;
        public String featureFlag = "";
    }
}
