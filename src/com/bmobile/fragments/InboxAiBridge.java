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

/** Starts/syncs BMobile Inbox AI from Settings (foreground caller). */
public final class InboxAiBridge {

    private static final String TAG = "InboxAiBridge";
    private static final Uri STATUS_URI = Uri.parse("content://com.bmobile.inboxai.status/status");

    private InboxAiBridge() {}

    public static boolean isInstalled(Context context) {
        return InboxAiPreferenceController.isInstalled(context);
    }

    public static boolean isLowRamDevice(Context context) {
        ActivityManager am = context.getSystemService(ActivityManager.class);
        if (am == null) {
            return true;
        }
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(info);
        return info.totalMem < 5_500_000_000L;
    }

    public static boolean canDrawOverlays(Context context) {
        try {
            AppOpsManager appOps = context.getSystemService(AppOpsManager.class);
            if (appOps == null) {
                return false;
            }
            int uid = context.getPackageManager().getApplicationInfo(
                    InboxAiSettings.PACKAGE_NAME, 0).uid;
            int mode = appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, uid,
                    InboxAiSettings.PACKAGE_NAME);
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static void openOverlayPermissionSettings(Context context) {
        if (!isInstalled(context)) {
            return;
        }
        try {
            ApplicationInfo info = context.getPackageManager().getApplicationInfo(
                    InboxAiSettings.PACKAGE_NAME, 0);
            Bundle args = new Bundle();
            args.putString(AppInfoBase.ARG_PACKAGE_NAME, InboxAiSettings.PACKAGE_NAME);
            args.putInt(AppInfoBase.ARG_PACKAGE_UID, info.uid);
            new SubSettingLauncher(context)
                    .setDestination(DrawOverlayDetails.class.getName())
                    .setArguments(args)
                    .setTitleRes(R.string.inbox_ai_overlay_permission_title)
                    .setSourceMetricsCategory(MetricsEvent.CUSTOM_SETTINGS)
                    .launch();
            return;
        } catch (PackageManager.NameNotFoundException e) {
            Log.w(TAG, "Inbox AI package missing for overlay screen", e);
        } catch (Exception e) {
            Log.w(TAG, "In-app overlay screen failed, trying intent fallback", e);
        }
        Intent intent = new Intent(Settings.ACTION_MANAGE_APP_OVERLAY_PERMISSION,
                Uri.parse("package:" + InboxAiSettings.PACKAGE_NAME));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
            return;
        } catch (Exception e) {
            Log.w(TAG, "MANAGE_APP_OVERLAY_PERMISSION failed, using legacy intent", e);
        }
        intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + InboxAiSettings.PACKAGE_NAME));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    public static void startDownload(Context context, int modelMode) {
        if (!isInstalled(context)) {
            return;
        }
        try {
            Intent intent = new Intent(InboxAiSettings.ACTION_DOWNLOAD_MODEL);
            intent.setComponent(new ComponentName(
                    InboxAiSettings.PACKAGE_NAME,
                    "com.bmobile.inboxai.download.ModelDownloadService"));
            intent.putExtra("model_mode", modelMode);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Exception e) {
            Log.w(TAG, "Direct download start failed, using broadcast", e);
            Intent fallback = new Intent(InboxAiSettings.ACTION_DOWNLOAD_MODEL);
            fallback.setPackage(InboxAiSettings.PACKAGE_NAME);
            fallback.putExtra("model_mode", modelMode);
            context.sendBroadcast(fallback);
        }
    }

    public static boolean isDownloadInProgress(Context context) {
        InboxStatus status = readStatus(context);
        return status.downloadState == 1;
    }

    public static void notifySettingsChanged(Context context) {
        Intent intent = new Intent(InboxAiSettings.ACTION_SETTINGS_CHANGED);
        intent.setPackage(InboxAiSettings.PACKAGE_NAME);
        context.sendBroadcast(intent);
    }

    /** Import shared GGUF from Study Helper (same catalog mode — one download on device). */
    public static void syncSharedModelFromTutor(Context context, int mode) {
        Intent intent = new Intent("com.bmobile.ai.action.SYNC_SHARED_MODEL");
        intent.setPackage(InboxAiSettings.PACKAGE_NAME);
        intent.putExtra("target_mode", mode);
        context.sendBroadcast(intent);
    }

    /** @deprecated use {@link #syncSharedModelFromTutor(Context, int)} */
    public static void syncSharedTinyFromTutor(Context context) {
        syncSharedModelFromTutor(context, InboxAiSettings.MODE_TINY);
    }

    public static InboxStatus readStatus(Context context) {
        InboxStatus status = new InboxStatus();
        if (!isInstalled(context)) {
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
                    status.countToday = c.getInt(10);
                    status.feedCount = c.getInt(11);
                }
                if (c.getColumnCount() > 12) {
                    status.modelLoaded = c.getInt(12) == 1;
                    status.modelLoadable = c.getInt(13) == 1;
                } else {
                    status.modelLoadable = status.modelReady;
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to read inbox status", e);
        }
        return status;
    }

    public static final class InboxStatus {
        public boolean enabled;
        public boolean overlayGranted;
        public int modelMode = InboxAiSettings.MODE_NONE;
        public boolean modelReady;
        public long modelBytes;
        public String modelLabel = "";
        public int downloadState;
        public int downloadProgress;
        public String downloadError = "";
        public int installedModesMask;
        public int countToday;
        public int feedCount;
        /** Currently mmap'd in process (may unload after idle). */
        public boolean modelLoaded;
        /** Selected / resolved tier is installed and device-suitable. */
        public boolean modelLoadable;
    }
}
