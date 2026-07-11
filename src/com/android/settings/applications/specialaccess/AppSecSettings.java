/*
 * Copyright (C) 2024 The Android Open Source Project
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

package com.android.settings.applications.specialaccess;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.UserHandle;

import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreference;

import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;
import com.bmobile.fragments.MasterLockGate;

import java.util.ArrayList;
import java.util.List;

@SearchIndexable
public class AppSecSettings extends DashboardFragment {

    private static final String TAG = "AppSecSettings";
    private final MasterLockGate mMasterLockGate = new MasterLockGate();

    private static final String[] HIDDEN_UI_PREFERENCE_KEYS = {
            "security_score_indicator",
            "appsec_intro",
            "block_location_settings_toggle",
            "block_app_dashboard_toggle",
            "block_account_dashboard_toggle",
            "block_safety_center_toggle",
            "block_device_tweaks_toggle",
            "block_system_optimization_toggle",
            "block_blocation_toggle",
    };

    // Controllers
    private BlockAppDashboardController mBlockAppDashboardController;
    private InstallAppWhitelistController mInstallAppWhitelistController;
    private BlockUsbPopupController mBlockUsbPopupController;
    private BlockLocationSettingsController mBlockLocationSettingsController;
    private BlockAccountDashboardController mBlockAccountDashboardController;
    private BlockSafetyCenterController mBlockSafetyCenterController;
    private BlockDeviceTweaksController mBlockDeviceTweaksController;
    private BlockSystemOptimizationController mBlockSystemOptimizationController;
    private BlockBLocationController mBlockBLocationController;
    private SecurityScoreController mSecurityScoreController;

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        initializeControllers();
        enforceHiddenUiPreferences();
    }

    /** Keep XML-hidden rows off-screen; controllers stay wired for secure settings state. */
    private void enforceHiddenUiPreferences() {
        final PreferenceScreen prefScreen = getPreferenceScreen();
        if (prefScreen == null) {
            return;
        }
        for (String key : HIDDEN_UI_PREFERENCE_KEYS) {
            final androidx.preference.Preference preference = prefScreen.findPreference(key);
            if (preference != null) {
                preference.setVisible(false);
            }
        }
    }

    private void initializeControllers() {
        final Context context = getContext();
        if (context == null) {
            return;
        }

        final PreferenceScreen prefScreen = getPreferenceScreen();
        if (prefScreen == null) {
            return;
        }
            // Initialize Block App Dashboard controller
            mBlockAppDashboardController = new BlockAppDashboardController(
                    context, "block_app_dashboard_toggle");
            if (mBlockAppDashboardController.getAvailabilityStatus() ==
                    com.android.settings.core.BasePreferenceController.AVAILABLE) {
                SwitchPreference blockPref = prefScreen.findPreference("block_app_dashboard_toggle");
                if (blockPref != null) {
                    mBlockAppDashboardController.updateState(blockPref);
                    blockPref.setOnPreferenceChangeListener((preference, newValue) -> {
                        boolean result = mBlockAppDashboardController.onPreferenceChange(preference, newValue);
                        refreshSecurityScore();
                        return result;
                    });
                }
            }

            // Initialize Install App Whitelist controller
            mInstallAppWhitelistController = new InstallAppWhitelistController(
                    context, "install_app_whitelist_toggle");
            if (mInstallAppWhitelistController.getAvailabilityStatus() ==
                    com.android.settings.core.BasePreferenceController.AVAILABLE) {
                SwitchPreference whitelistPref = prefScreen.findPreference("install_app_whitelist_toggle");
                if (whitelistPref != null) {
                    mInstallAppWhitelistController.updateState(whitelistPref);
                    whitelistPref.setOnPreferenceChangeListener((preference, newValue) -> {
                        boolean result = mInstallAppWhitelistController.onPreferenceChange(preference, newValue);
                        refreshSecurityScore();
                        return result;
                    });
                }
            }

            // Initialize Block USB Popup controller
            mBlockUsbPopupController = new BlockUsbPopupController(
                    context, "block_usb_popup_toggle");
            if (mBlockUsbPopupController.getAvailabilityStatus() ==
                    com.android.settings.core.BasePreferenceController.AVAILABLE) {
                SwitchPreference usbPopupPref = prefScreen.findPreference("block_usb_popup_toggle");
                if (usbPopupPref != null) {
                    mBlockUsbPopupController.displayPreference(prefScreen);
                    mBlockUsbPopupController.updateState(usbPopupPref);
                    usbPopupPref.setOnPreferenceChangeListener((preference, newValue) -> {
                        boolean result = mBlockUsbPopupController.onPreferenceChange(preference, newValue);
                        refreshSecurityScore();
                        return result;
                    });
                }
            }

            // Initialize Block Location Settings controller
            mBlockLocationSettingsController = new BlockLocationSettingsController(
                    context, "block_location_settings_toggle");
            if (mBlockLocationSettingsController.getAvailabilityStatus() ==
                    com.android.settings.core.BasePreferenceController.AVAILABLE) {
                SwitchPreference locationPref = prefScreen.findPreference("block_location_settings_toggle");
                if (locationPref != null) {
                    mBlockLocationSettingsController.updateState(locationPref);
                    locationPref.setOnPreferenceChangeListener((preference, newValue) -> {
                        boolean result = mBlockLocationSettingsController.onPreferenceChange(preference, newValue);
                        refreshSecurityScore();
                        return result;
                    });
                }
            }

            // Initialize Block Account Dashboard controller
            mBlockAccountDashboardController = new BlockAccountDashboardController(
                    context, "block_account_dashboard_toggle");
            if (mBlockAccountDashboardController.getAvailabilityStatus() ==
                    com.android.settings.core.BasePreferenceController.AVAILABLE) {
                SwitchPreference accountPref = prefScreen.findPreference("block_account_dashboard_toggle");
                if (accountPref != null) {
                    mBlockAccountDashboardController.updateState(accountPref);
                    accountPref.setOnPreferenceChangeListener((preference, newValue) -> {
                        boolean result = mBlockAccountDashboardController.onPreferenceChange(preference, newValue);
                        refreshSecurityScore();
                        return result;
                    });
                }
            }

            // Initialize Block Safety Center controller
            mBlockSafetyCenterController = new BlockSafetyCenterController(
                    context, "block_safety_center_toggle");
            if (mBlockSafetyCenterController.getAvailabilityStatus() ==
                    com.android.settings.core.BasePreferenceController.AVAILABLE) {
                SwitchPreference safetyCenterPref = prefScreen.findPreference("block_safety_center_toggle");
                if (safetyCenterPref != null) {
                    mBlockSafetyCenterController.updateState(safetyCenterPref);
                    safetyCenterPref.setOnPreferenceChangeListener((preference, newValue) -> {
                        boolean result = mBlockSafetyCenterController.onPreferenceChange(preference, newValue);
                        refreshSecurityScore();
                        return result;
                    });
                }
            }

            // Initialize Block Device Tweaks controller
            mBlockDeviceTweaksController = new BlockDeviceTweaksController(
                    context, "block_device_tweaks_toggle");
            if (mBlockDeviceTweaksController.getAvailabilityStatus() ==
                    com.android.settings.core.BasePreferenceController.AVAILABLE) {
                SwitchPreference deviceTweaksPref = prefScreen.findPreference("block_device_tweaks_toggle");
                if (deviceTweaksPref != null) {
                    mBlockDeviceTweaksController.updateState(deviceTweaksPref);
                    deviceTweaksPref.setOnPreferenceChangeListener((preference, newValue) -> {
                        boolean result = mBlockDeviceTweaksController.onPreferenceChange(preference, newValue);
                        refreshSecurityScore();
                        return result;
                    });
                }
            }

            // Initialize Block System Optimization controller
            mBlockSystemOptimizationController = new BlockSystemOptimizationController(
                    context, "block_system_optimization_toggle");
            if (mBlockSystemOptimizationController.getAvailabilityStatus() ==
                    com.android.settings.core.BasePreferenceController.AVAILABLE) {
                SwitchPreference systemOptPref = prefScreen.findPreference("block_system_optimization_toggle");
                if (systemOptPref != null) {
                    mBlockSystemOptimizationController.updateState(systemOptPref);
                    systemOptPref.setOnPreferenceChangeListener((preference, newValue) -> {
                        boolean result = mBlockSystemOptimizationController.onPreferenceChange(preference, newValue);
                        refreshSecurityScore();
                        return result;
                    });
                }
            }

            // Initialize Block Enhanced Location controller
            mBlockBLocationController = new BlockBLocationController(
                    context, "block_blocation_toggle");
            if (mBlockBLocationController.getAvailabilityStatus() ==
                    com.android.settings.core.BasePreferenceController.AVAILABLE) {
                SwitchPreference blocationPref = prefScreen.findPreference("block_blocation_toggle");
                if (blocationPref != null) {
                    mBlockBLocationController.updateState(blocationPref);
                    blocationPref.setOnPreferenceChangeListener((preference, newValue) -> {
                        boolean result = mBlockBLocationController.onPreferenceChange(preference, newValue);
                        refreshSecurityScore();
                        return result;
                    });
                }
            }

            // Initialize Security Score controller
            mSecurityScoreController = new SecurityScoreController(context, "security_score_indicator");
            if (mSecurityScoreController.getAvailabilityStatus() ==
                    com.android.settings.core.BasePreferenceController.AVAILABLE) {
                androidx.preference.Preference scorePref = prefScreen.findPreference("security_score_indicator");
                if (scorePref != null) {
                    mSecurityScoreController.updateState(scorePref);
                }
            }
    }

    /**
     * Refresh the security score when any toggle changes.
     */
    private void refreshSecurityScore() {
        if (mSecurityScoreController != null) {
            androidx.preference.Preference scorePref = getPreferenceScreen().findPreference("security_score_indicator");
            if (scorePref != null) {
                mSecurityScoreController.updateState(scorePref);
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        mMasterLockGate.onResume(this);
        if (mMasterLockGate.isChallengePending()) {
            return;
        }
        if (mBlockUsbPopupController == null) {
            initializeControllers();
        }
        if (mBlockUsbPopupController != null) {
            SwitchPreference usbPopupPref = getPreferenceScreen().findPreference("block_usb_popup_toggle");
            if (usbPopupPref != null) {
                mBlockUsbPopupController.updateState(usbPopupPref);
            }
        }
        refreshSecurityScore();
        enforceHiddenUiPreferences();
        final Context context = getContext();
        if (context != null) {
            // Strip push/a11y packages from the hide list and restore sticky bans/mutes.
            AppSecHiddenNotificationHelper.sanitizeAndRepair(context);
            if (AppSecHiddenNotificationHelper.isEnabled(context)) {
                // Re-bind silencer after Settings updates (needed for SYSTEM_FIXED apps like Aurora).
                AppSecHiddenNotificationHelper.ensureSilencerAccess(context, true);
                AppSecHiddenNotificationHelper.applyAll(context);
            }
            AuroraStorePermissionsGrantController.reapplyIfEnabled(context);
        }
        refreshHiddenNotificationApps();
    }

    @Override
    public void onPause() {
        mMasterLockGate.onPause(this);
        super.onPause();
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (mMasterLockGate.handleActivityResult(this, requestCode, resultCode)) {
            if (resultCode == android.app.Activity.RESULT_OK) {
                initializeControllers();
                wireHideNotificationUi();
                refreshHiddenNotificationApps();
            }
            return;
        }
        if (requestCode == REQUEST_PICK_HIDE_NOTIF_APP) {
            if (resultCode == Activity.RESULT_OK && data != null) {
                final String pkg = data.getAction();
                if (!TextUtils.isEmpty(pkg)) {
                    final Context ctx = requireContext();
                    final int msg;
                    if (AppSecHiddenNotificationHelper.isProtectedFromHide(ctx, pkg)) {
                        msg = R.string.appsec_hide_notif_protected;
                    } else if (AppSecHiddenNotificationHelper.addPackage(ctx, pkg)) {
                        msg = R.string.appsec_hide_notif_added;
                    } else {
                        msg = R.string.appsec_hide_notif_already_added;
                    }
                    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
                    refreshHiddenNotificationApps();
                }
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.appsec;
    }

    @Override
    protected List<com.android.settingslib.core.AbstractPreferenceController> createPreferenceControllers(
            Context context) {
        final List<com.android.settingslib.core.AbstractPreferenceController> controllers =
                new ArrayList<>();
        controllers.add(new com.bmobile.fragments.AdServicesPreferenceController(
                context, "ad_services_pref"));
        return controllers;
    }

    @Override
    public int getMetricsCategory() {
        return 0; // TODO: Add proper metrics category
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.appsec);
}
