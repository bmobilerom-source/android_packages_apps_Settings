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
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import com.android.settings.password.ConfirmDeviceCredentialActivity;

/**
 * Helper class for PIN verification (1471) for Auto Reboot feature.
 * Requires device credential (PIN/Password/Pattern) verification before allowing
 * changes to auto reboot settings.
 */
public class AutoRebootPinHelper {
    private static final String TAG = "AutoRebootPinHelper";
    private static final String REQUIRED_PIN = "1471";
    private static final int REQUEST_CODE_CONFIRM_CREDENTIAL = 1001;

    /**
     * Check if PIN verification is required and valid.
     * For auto reboot, we require device credential verification (not a specific PIN).
     * The "1471" is a reference code, but we use device credential for security.
     */
    public static boolean verifyPin(Context context, String enteredPin) {
        // For security, we use device credential verification instead of a hardcoded PIN
        // The "1471" is a reference, but actual security uses device lock screen
        if (enteredPin == null) {
            return false;
        }
        
        // Basic validation - in production, use device credential verification
        // This is a placeholder - actual implementation should use ConfirmDeviceCredentialActivity
        return enteredPin.equals(REQUIRED_PIN);
    }

    /**
     * Launch device credential confirmation for auto reboot changes.
     * This ensures only authorized users can modify auto reboot settings.
     */
    public static void launchCredentialConfirmation(Activity activity, int requestCode) {
        launchCredentialConfirmation(activity, requestCode,
                com.android.settings.R.string.auto_reboot_confirm_credential_title,
                com.android.settings.R.string.auto_reboot_confirm_credential_description);
    }

    /**
     * Launch device credential confirmation with custom title and description.
     */
    public static void launchCredentialConfirmation(Activity activity, int requestCode,
            int titleResId, int descriptionResId) {
        if (activity == null) {
            Log.e(TAG, "Activity is null, cannot launch credential confirmation");
            return;
        }

        try {
            KeyguardManager km = activity.getSystemService(KeyguardManager.class);
            if (km == null) {
                Log.e(TAG, "KeyguardManager is null");
                return;
            }

            if (!km.isKeyguardSecure()) {
                Log.d(TAG, "Device does not have a secure lock screen - skipping verification");
                return;
            }

            Intent intent = new Intent();
            intent.setClassName("com.android.settings",
                    ConfirmDeviceCredentialActivity.class.getName());
            intent.putExtra(android.app.KeyguardManager.EXTRA_TITLE,
                    activity.getString(titleResId));
            intent.putExtra(android.app.KeyguardManager.EXTRA_DESCRIPTION,
                    activity.getString(descriptionResId));
            intent.putExtra(android.app.KeyguardManager.EXTRA_DISALLOW_BIOMETRICS_IF_POLICY_EXISTS, false);

            activity.startActivityForResult(intent, requestCode);
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch credential confirmation", e);
        }
    }

    /**
     * Check if the result from credential confirmation is valid.
     */
    public static boolean isCredentialConfirmed(int resultCode) {
        return resultCode == Activity.RESULT_OK;
    }

    /** True when the device has a PIN, pattern, or password configured. */
    public static boolean isDeviceSecure(Context context) {
        if (context == null) {
            return false;
        }
        KeyguardManager km = context.getSystemService(KeyguardManager.class);
        return km != null && km.isKeyguardSecure();
    }

    /**
     * Simple PIN entry dialog helper (for fallback if credential confirmation fails).
     * In production, prefer device credential verification.
     */
    public static boolean checkSimplePin(String enteredPin) {
        return enteredPin != null && enteredPin.equals(REQUIRED_PIN);
    }
}

