/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.Log;

import com.android.settings.applications.AppInfoBase;
import com.android.settings.applications.specialaccess.notificationaccess.NotificationAccessDetails;
import com.android.settings.core.SubSettingLauncher;
import com.android.internal.logging.nano.MetricsProto.MetricsEvent;

/** Opens Inbox AI permission screens directly from Settings. */
public final class InboxAiPermissionHelper {

    private static final String TAG = "InboxAiPerm";

    public static final ComponentName NOTIFICATION_LISTENER = new ComponentName(
            InboxAiSettings.PACKAGE_NAME,
            "com.bmobile.inboxai.ingest.MessageNotificationListenerService");

    private InboxAiPermissionHelper() {}

    public static int countGranted(Context context) {
        int n = 0;
        if (isNotificationListenerEnabled(context)) {
            n++;
        }
        if (hasSmsPermission(context)) {
            n++;
        }
        if (InboxAiBridge.canDrawOverlays(context)) {
            n++;
        }
        return n;
    }

    public static boolean isNotificationListenerEnabled(Context context) {
        return InboxAiSystemToggleController.isNotificationListenerEnabled(context);
    }

    public static boolean hasSmsPermission(Context context) {
        try {
            Context app = context.createPackageContext(InboxAiSettings.PACKAGE_NAME, 0);
            return app.checkSelfPermission(Manifest.permission.READ_SMS)
                    == PackageManager.PERMISSION_GRANTED;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static void openNotificationAccess(Context context) {
        try {
            ApplicationInfo info = context.getPackageManager().getApplicationInfo(
                    InboxAiSettings.PACKAGE_NAME, 0);
            Bundle args = new Bundle();
            args.putString(AppInfoBase.ARG_PACKAGE_NAME, InboxAiSettings.PACKAGE_NAME);
            args.putInt(AppInfoBase.ARG_PACKAGE_UID, info.uid);
            Bundle extras = new Bundle();
            extras.putString(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    NOTIFICATION_LISTENER.flattenToString());
            new SubSettingLauncher(context)
                    .setDestination(NotificationAccessDetails.class.getName())
                    .setTitleRes(com.android.settings.R.string.manage_notification_access_title)
                    .setSourceMetricsCategory(MetricsEvent.CUSTOM_SETTINGS)
                    .setArguments(args)
                    .setExtras(extras)
                    .setUserHandle(UserHandle.getUserHandleForUid(info.uid))
                    .launch();
            return;
        } catch (PackageManager.NameNotFoundException e) {
            Log.w(TAG, "Inbox AI missing, opening listener list", e);
        }
        Intent intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    public static void openSmsPermission(Context context) {
        if (tryManageSinglePermission(context, Manifest.permission.READ_SMS)) {
            return;
        }
        if (tryManageAllPermissions(context)) {
            return;
        }
        openAppDetails(context);
    }

    public static void openOverlayPermission(Context context) {
        InboxAiBridge.openOverlayPermissionSettings(context);
    }

    private static boolean tryManageSinglePermission(Context context, String permission) {
        try {
            ApplicationInfo info = context.getPackageManager().getApplicationInfo(
                    InboxAiSettings.PACKAGE_NAME, 0);
            Intent intent = new Intent(Intent.ACTION_MANAGE_APP_PERMISSION);
            intent.putExtra(Intent.EXTRA_PACKAGE_NAME, InboxAiSettings.PACKAGE_NAME);
            intent.putExtra(Intent.EXTRA_PERMISSION_NAME, permission);
            intent.putExtra(Intent.EXTRA_USER, UserHandle.getUserHandleForUid(info.uid));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "MANAGE_APP_PERMISSION failed for " + permission, e);
            return false;
        }
    }

    private static boolean tryManageAllPermissions(Context context) {
        try {
            String controller = context.getPackageManager().getPermissionControllerPackageName();
            if (controller == null) {
                return false;
            }
            Intent intent = new Intent(Intent.ACTION_MANAGE_APP_PERMISSIONS);
            intent.setPackage(controller);
            intent.putExtra(Intent.EXTRA_PACKAGE_NAME, InboxAiSettings.PACKAGE_NAME);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "MANAGE_APP_PERMISSIONS failed", e);
            return false;
        }
    }

    static void openAppDetails(Context context) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + InboxAiSettings.PACKAGE_NAME));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }
}
