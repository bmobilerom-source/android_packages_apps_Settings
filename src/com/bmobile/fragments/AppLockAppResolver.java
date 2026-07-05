/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import android.app.applock.AppLockCustomApp;

/** Resolves launcher activity metadata for user-picked protected apps. */
final class AppLockAppResolver {

    private AppLockAppResolver() {
    }

    static AppLockCustomApp resolve(Context context, String pageId) {
        if (context == null || pageId == null || pageId.isEmpty()) {
            return null;
        }
        PackageManager pm = context.getPackageManager();
        for (ApplicationInfo info : pm.getInstalledApplications(0)) {
            Intent launch = pm.getLaunchIntentForPackage(info.packageName);
            if (launch == null || launch.getComponent() == null) {
                continue;
            }
            if (!pageId.equals(launch.getComponent().getClassName())) {
                continue;
            }
            CharSequence label = info.loadLabel(pm);
            return new AppLockCustomApp(pageId, info.packageName,
                    label != null ? label.toString() : info.packageName);
        }
        return null;
    }
}
