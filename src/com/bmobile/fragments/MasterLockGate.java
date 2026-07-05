/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.app.Activity;

import androidx.fragment.app.Fragment;

/** Master-password gate helper for {@link com.android.settings.dashboard.DashboardFragment}. */
public final class MasterLockGate {

    private boolean mChallengePending;

    public void onResume(Fragment fragment) {
        if (fragment == null || fragment.getContext() == null) {
            return;
        }
        String pageId = fragment.getClass().getName();
        if (AppLockChecker.shouldChallenge(fragment.getContext(), pageId)) {
            mChallengePending = true;
            AppLockChecker.launchChallenge(fragment, pageId);
        } else {
            mChallengePending = false;
        }
    }

    public void onPause(Fragment fragment) {
        if (!mChallengePending) {
            AppLockChecker.revokeSession(fragment);
        }
    }

    public boolean handleActivityResult(Fragment fragment, int requestCode, int resultCode) {
        if (requestCode != AppLockChecker.REQUEST_APP_LOCK_CHALLENGE) {
            return false;
        }
        mChallengePending = false;
        if (AppLockChecker.handleChallengeResult(requestCode, resultCode)
                && fragment.getActivity() != null) {
            fragment.getActivity().finish();
            return true;
        }
        return true;
    }

    public boolean isChallengePending() {
        return mChallengePending;
    }
}
