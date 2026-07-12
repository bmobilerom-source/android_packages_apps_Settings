/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;

import com.android.settings.R;
import com.android.settings.applications.AppInfoBase;
import com.android.settings.applications.appinfo.DrawOverlayDetails;
import com.android.settings.core.SubSettingLauncher;
import com.android.internal.logging.nano.MetricsProto.MetricsEvent;

/** Starts/syncs BMobile Tutor overlay from Settings (foreground caller). */
public final class StudyHelperTutorBridge {

    private static final String TAG = "StudyHelperTutorBridge";
    private static final Uri STATUS_URI = Uri.parse("content://com.bmobile.tutor.status/status");

    private StudyHelperTutorBridge() {}

    public static boolean isTutorInstalled(Context context) {
        return StudyHelperPreferenceController.isInstalled(context);
    }

    /** Matches BMobileTutor low-RAM heuristic (Pixel 3 XL / 4 GB class). */
    public static boolean isLowRamDevice(Context context) {
        ActivityManager am = context.getSystemService(ActivityManager.class);
        if (am == null) {
            return true;
        }
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(info);
        return info.totalMem < 5_500_000_000L;
    }

    public static boolean canTutorDrawOverlays(Context context) {
        try {
            AppOpsManager appOps = context.getSystemService(AppOpsManager.class);
            if (appOps == null) {
                return false;
            }
            int uid = context.getPackageManager().getApplicationInfo(
                    StudyHelperSettings.PACKAGE_NAME, 0).uid;
            int mode = appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, uid,
                    StudyHelperSettings.PACKAGE_NAME);
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Opens Study Helper's own \"Allow display over other apps\" toggle (not the app list). */
    public static void openOverlayPermissionSettings(Context context) {
        if (!isTutorInstalled(context)) {
            return;
        }
        try {
            ApplicationInfo info = context.getPackageManager().getApplicationInfo(
                    StudyHelperSettings.PACKAGE_NAME, 0);
            Bundle args = new Bundle();
            args.putString(AppInfoBase.ARG_PACKAGE_NAME, StudyHelperSettings.PACKAGE_NAME);
            args.putInt(AppInfoBase.ARG_PACKAGE_UID, info.uid);
            new SubSettingLauncher(context)
                    .setDestination(DrawOverlayDetails.class.getName())
                    .setArguments(args)
                    .setTitleRes(R.string.study_helper_overlay_permission_title)
                    .setSourceMetricsCategory(MetricsEvent.CUSTOM_SETTINGS)
                    .launch();
            return;
        } catch (PackageManager.NameNotFoundException e) {
            Log.w(TAG, "Study Helper package missing for overlay screen", e);
        } catch (Exception e) {
            Log.w(TAG, "In-app overlay screen failed, trying intent fallback", e);
        }
        Intent intent = new Intent(Settings.ACTION_MANAGE_APP_OVERLAY_PERMISSION,
                Uri.parse("package:" + StudyHelperSettings.PACKAGE_NAME));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
            return;
        } catch (Exception e) {
            Log.w(TAG, "MANAGE_APP_OVERLAY_PERMISSION failed, using legacy intent", e);
        }
        intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + StudyHelperSettings.PACKAGE_NAME));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    public static void startDownload(Context context, int studyMode) {
        if (!isTutorInstalled(context)) {
            return;
        }
        if (Settings.System.getInt(context.getContentResolver(),
                StudyHelperSettings.KEY_HARD_OFFLINE, 0) == 1) {
            android.widget.Toast.makeText(context,
                    com.android.settings.R.string.study_helper_hard_offline_blocked,
                    android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        try {
            Intent intent = new Intent(StudyHelperSettings.ACTION_DOWNLOAD_MODEL);
            intent.setComponent(new ComponentName(
                    StudyHelperSettings.PACKAGE_NAME,
                    "com.bmobile.tutor.download.ModelDownloadService"));
            intent.putExtra("study_mode", studyMode);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Exception e) {
            Log.w(TAG, "Direct download start failed, using broadcast", e);
            Intent fallback = new Intent(StudyHelperSettings.ACTION_DOWNLOAD_MODEL);
            fallback.setPackage(StudyHelperSettings.PACKAGE_NAME);
            fallback.putExtra("study_mode", studyMode);
            context.sendBroadcast(fallback);
        }
    }

    public static boolean isDownloadInProgress(Context context) {
        TutorStatus status = readStatus(context);
        return status.downloadState == 1;
    }

    public static void notifySettingsChanged(Context context) {
        Intent intent = new Intent(StudyHelperSettings.ACTION_SETTINGS_CHANGED);
        intent.setPackage(StudyHelperSettings.PACKAGE_NAME);
        context.sendBroadcast(intent);
    }

    /** Start overlay FGS while Settings is in foreground (Android 12+ safe path). */
    public static void syncOverlay(Context context) {
        if (!isTutorInstalled(context)) {
            return;
        }
        notifySettingsChanged(context);
        try {
            Intent intent = new Intent(StudyHelperSettings.ACTION_START_OVERLAY);
            intent.setComponent(new ComponentName(
                    StudyHelperSettings.PACKAGE_NAME,
                    "com.bmobile.tutor.overlay.TutorOverlayService"));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (IllegalStateException e) {
            // Background FGS restriction — fall back to broadcast so tutor can defer.
            Log.w(TAG, "Could not start overlay FGS, using broadcast", e);
            Intent fallback = new Intent(StudyHelperSettings.ACTION_START_OVERLAY);
            fallback.setPackage(StudyHelperSettings.PACKAGE_NAME);
            context.sendBroadcast(fallback);
        } catch (RuntimeException e) {
            Log.w(TAG, "Could not start overlay service directly", e);
            Intent fallback = new Intent(StudyHelperSettings.ACTION_START_OVERLAY);
            fallback.setPackage(StudyHelperSettings.PACKAGE_NAME);
            try {
                context.sendBroadcast(fallback);
            } catch (RuntimeException ignored) {
            }
        }
    }

    public static void stopOverlay(Context context) {
        if (!isTutorInstalled(context)) {
            return;
        }
        notifySettingsChanged(context);
        try {
            Intent intent = new Intent();
            intent.setComponent(new ComponentName(
                    StudyHelperSettings.PACKAGE_NAME,
                    "com.bmobile.tutor.overlay.TutorOverlayService"));
            context.stopService(intent);
        } catch (Exception ignored) {
        }
    }

    public static TutorStatus readStatus(Context context) {
        TutorStatus status = new TutorStatus();
        if (context == null || !isTutorInstalled(context)) {
            return status;
        }
        try (Cursor c = context.getContentResolver().query(
                STATUS_URI, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                status.enabled = c.getInt(0) == 1;
                status.overlayGranted = c.getInt(1) == 1;
                status.modelMode = c.getInt(2);
                status.modelReady = c.getInt(3) == 1;
                status.modelBytes = c.getLong(4);
                status.modelLabel = c.getString(5);
                if (c.getColumnCount() > 6) {
                    status.downloadState = c.getInt(6);
                    status.downloadProgress = c.getInt(7);
                    status.downloadError = c.getString(8);
                }
                if (c.getColumnCount() > 9) {
                    status.installedModesMask = c.getInt(9);
                }
                if (c.getColumnCount() > 10) {
                    status.questionsToday = c.getInt(10);
                    status.questionsWeek = c.getInt(11);
                    status.flashcardCount = c.getInt(12);
                }
                if (c.getColumnCount() > 13) {
                    status.modelLoaded = c.getInt(13) == 1;
                }
                if (c.getColumnCount() > 14) {
                    status.hardOffline = c.getInt(14) == 1;
                }
                if (c.getColumnCount() > 15) {
                    status.historyTurns = c.getInt(15);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to read tutor status", e);
        }
        return status;
    }

    public static final class TutorStatus {
        public boolean enabled;
        public boolean overlayGranted;
        public int modelMode = StudyHelperSettings.MODE_NONE;
        public boolean modelReady;
        public long modelBytes;
        public String modelLabel = "";
        public int downloadState;
        public int downloadProgress;
        public String downloadError = "";
        public int installedModesMask;
        public int questionsToday;
        public int questionsWeek;
        public int flashcardCount;
        public boolean modelLoaded;
        public boolean hardOffline;
        public int historyTurns;
    }

    /** Query tutor status — also refreshes installed-model bitmask from disk. */
    public static TutorStatus refreshStatus(Context context) {
        return readStatus(context);
    }
}
