/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.UserHandle;

import androidx.fragment.app.Fragment;

import android.app.applock.AppLockManager;

/**
 * Central gate for Settings fragments. Skips app lock settings screens and pages that are not
 * listed as locked.
 *
 * <p>Manual Activity template for non-Settings activities:
 * check {@link #shouldChallenge(Context, String)} in {@code onCreate} and launch
 * {@link AppLockManager#ACTION_APP_LOCK_CHALLENGE} with {@link AppLockManager#EXTRA_PAGE_ID} and
 * the original intent in {@link AppLockManager#EXTRA_ORIGINAL_INTENT}.
 */
public final class AppLockChecker {
    public static final int REQUEST_APP_LOCK_CHALLENGE = 2103;

    private static final String APP_LOCK_SETTINGS =
            "com.bmobile.fragments.AppLockSettings";
    private static final String APP_LOCK_SET_PASSWORD =
            "com.bmobile.fragments.AppLockSetPasswordActivity";

    private AppLockChecker() {
    }

    public static boolean shouldChallenge(Fragment fragment) {
        if (fragment == null || fragment.getContext() == null) {
            return false;
        }
        String pageId = fragment.getClass().getName();
        if (APP_LOCK_SETTINGS.equals(pageId)) {
            return false;
        }
        return shouldChallenge(fragment.getContext(), pageId);
    }

    public static boolean shouldChallenge(Context context, String pageId) {
        if (APP_LOCK_SETTINGS.equals(pageId) || APP_LOCK_SET_PASSWORD.equals(pageId)) {
            return false;
        }
        AppLockHelper helper = AppLockHelper.get(context);
        if (helper == null || !helper.isMasterLockReady()) {
            return false;
        }
        helper.ensureMandatoryPagesLocked();
        if (!helper.isPageProtected(pageId) && !MasterLockPages.isMandatory(pageId)) {
            return false;
        }
        return helper.needsUnlockChallenge(pageId);
    }

    public static void launchChallenge(Fragment fragment, String pageId) {
        if (fragment == null || fragment.getActivity() == null) {
            return;
        }
        Intent gate = buildGateIntent(fragment.requireContext(), pageId);
        fragment.startActivityForResult(gate, REQUEST_APP_LOCK_CHALLENGE);
    }

    /** Master-password gate for activities and preference controllers. */
    public static void launchChallenge(Activity activity, String pageId, int requestCode) {
        if (activity == null) {
            return;
        }
        Intent gate = buildGateIntent(activity, pageId);
        activity.startActivityForResult(gate, requestCode);
    }

    /** @deprecated Use {@link #launchChallenge(Fragment, String)} */
    public static void launchChallenge(Activity activity, String pageId) {
        if (activity == null) {
            return;
        }
        Intent gate = buildGateIntent(activity, pageId);
        activity.startActivity(gate);
    }

    private static Intent buildGateIntent(Context context, String pageId) {
        Intent gate = new Intent(AppLockManager.ACTION_APP_LOCK_CHALLENGE);
        gate.setComponent(new ComponentName("com.android.systemui",
                "com.android.systemui.applock.AppLockActivity"));
        gate.putExtra(AppLockManager.EXTRA_PAGE_ID, pageId);
        gate.putExtra(AppLockManager.EXTRA_RETURN_TO_CALLER, true);
        gate.putExtra(Intent.EXTRA_USER_ID, UserHandle.myUserId());
        gate.addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        return gate;
    }

    public static boolean handleChallengeResult(int requestCode, int resultCode) {
        return requestCode == REQUEST_APP_LOCK_CHALLENGE
                && resultCode == Activity.RESULT_CANCELED;
    }

    /** Drop the unlock session when leaving a protected page. */
    public static void revokeSession(Fragment fragment) {
        if (fragment == null || fragment.getContext() == null) {
            return;
        }
        String pageId = fragment.getClass().getName();
        if (APP_LOCK_SETTINGS.equals(pageId) || APP_LOCK_SET_PASSWORD.equals(pageId)) {
            return;
        }
        AppLockHelper helper = AppLockHelper.get(fragment.getContext());
        if (helper != null && helper.isPageProtected(pageId)) {
            helper.revokeSession(pageId);
        }
    }
}
