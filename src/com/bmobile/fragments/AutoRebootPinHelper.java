/*
 * Copyright (C) 2025 LineageOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.bmobile.fragments;

import android.app.Activity;
import android.content.Context;
import android.util.Log;

/**
 * Launches the master-password gate for sensitive Settings actions that previously used
 * {@code ConfirmDeviceCredentialActivity}.
 */
public final class AutoRebootPinHelper {
    private static final String TAG = "AutoRebootPinHelper";

    private AutoRebootPinHelper() {
    }

    /** True when master password protection is active and this target needs a challenge. */
    public static boolean requiresChallenge(Context context, String pageId) {
        return AppLockChecker.shouldChallenge(context, pageId);
    }

    /** True when private page lock is enabled and a master password is configured. */
    public static boolean isMasterLockReady(Context context) {
        AppLockHelper helper = AppLockHelper.get(context);
        return helper != null && helper.isMasterLockReady();
    }

    /** Opens the master-password gate; no-op when master lock is not configured. */
    public static void launchMasterLockConfirmation(Activity activity, String pageId,
            int requestCode) {
        if (activity == null) {
            Log.e(TAG, "Activity is null, cannot launch master lock confirmation");
            return;
        }
        if (!requiresChallenge(activity, pageId)) {
            Log.d(TAG, "Master lock challenge not required for " + pageId);
            return;
        }
        AppLockChecker.launchChallenge(activity, pageId, requestCode);
    }

    public static boolean isMasterLockConfirmed(int resultCode) {
        return resultCode == Activity.RESULT_OK;
    }

    /** @deprecated Use {@link #isMasterLockConfirmed(int)} */
    public static boolean isCredentialConfirmed(int resultCode) {
        return isMasterLockConfirmed(resultCode);
    }
}
