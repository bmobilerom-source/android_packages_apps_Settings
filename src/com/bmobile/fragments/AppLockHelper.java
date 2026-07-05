/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.content.Context;
import android.util.Log;

import android.app.applock.AppLockManager;

/** Thin wrapper around {@link AppLockManager} for Settings controllers. */
final class AppLockHelper {
    private static final String TAG = "AppLockHelper";

    private final AppLockManager mManager;

    private AppLockHelper(AppLockManager manager) {
        mManager = manager;
    }

    static AppLockHelper get(Context context) {
        if (context == null) {
            return null;
        }
        try {
            AppLockManager manager = context.getSystemService(AppLockManager.class);
            if (manager == null) {
                Log.w(TAG, "AppLockManager system service is not available");
            }
            return manager != null ? new AppLockHelper(manager) : null;
        } catch (RuntimeException e) {
            Log.w(TAG, "Failed to obtain AppLockManager", e);
            return null;
        }
    }

    boolean isEnabled() {
        return mManager.isEnabled();
    }

    void setEnabled(boolean enabled) {
        mManager.setEnabled(enabled);
    }

    boolean isPasswordSet() {
        return mManager.isPasswordSet();
    }

    void setPassword(String password) {
        mManager.setPassword(password);
    }

    boolean verifyPassword(String password) {
        return mManager.verifyPassword(password);
    }

    /** True when this page requires an unlock challenge right now. */
    boolean needsUnlockChallenge(String pageId) {
        return mManager.isPageLocked(pageId);
    }

    /** Master password is configured and private page lock is active. */
    boolean isMasterLockReady() {
        return isEnabled() && isPasswordSet();
    }

    /** Ensures former screen-lock pages stay enrolled in the protected-pages list. */
    void ensureMandatoryPagesLocked() {
        if (!isMasterLockReady()) {
            return;
        }
        for (String pageId : MasterLockPages.getPageIds()) {
            if (!isPageProtected(pageId)) {
                addLockedPage(pageId);
            }
        }
    }

    boolean isPageProtected(String pageId) {
        return mManager.isPageProtected(pageId);
    }

    void addLockedPage(String pageId) {
        mManager.addLockedPage(pageId);
    }

    void removeLockedPage(String pageId) {
        mManager.removeLockedPage(pageId);
    }

    android.app.applock.AppLockCustomApp[] getCustomLockedApps() {
        return mManager.getCustomLockedApps();
    }

    void addCustomLockedApp(String pageId, String packageName, String label) {
        mManager.addCustomLockedApp(
                new android.app.applock.AppLockCustomApp(pageId, packageName, label));
    }

    void removeCustomLockedApp(String pageId) {
        mManager.removeCustomLockedApp(pageId);
    }

    String[] getLockedPages() {
        return mManager.getLockedPages();
    }

    void revokeSession(String pageId) {
        mManager.revokeSession(pageId);
    }

    String getPinUiStyle() {
        return mManager.getPinUiStyle();
    }

    void setPinUiStyle(String style) {
        mManager.setPinUiStyle(style);
    }

    void registerCustomApp(String pageId, String packageName, String label) {
        addCustomLockedApp(pageId, packageName, label);
    }

    boolean hasCustomAppEntry(String pageId) {
        for (android.app.applock.AppLockCustomApp app : getCustomLockedApps()) {
            if (app != null && pageId.equals(app.pageId)) {
                return true;
            }
        }
        return false;
    }
}
