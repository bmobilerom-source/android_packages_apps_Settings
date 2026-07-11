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

import android.content.Context;
import android.os.Bundle;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import com.android.settingslib.core.AbstractPreferenceController;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Device Tweaks Settings for Anatolia
 * Provides charging and developer security features
 */
public class DeviceTweaksSettings extends DashboardFragment {

    private static final String TAG = "DeviceTweaksSettings";

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.CUSTOM_SETTINGS;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.device_tweaks_settings;
    }

    @Override
    public void onResume() {
        super.onResume();
        // #region agent log
        try {
            PreferenceScreen screen = getPreferenceScreen();
            JSONObject data = new JSONObject();
            data.put("prefCount", screen != null ? screen.getPreferenceCount() : -1);
            data.put("hasUsbDebugging", screen != null && screen.findPreference("usb_debugging") != null);
            data.put("hasUsbRestrict", screen != null && screen.findPreference("usb_restrict_mode") != null);
            data.put("hasApLink", screen != null && screen.findPreference("advanced_protection_settings") != null);
            data.put("hasAutoReboot", screen != null && screen.findPreference("auto_reboot_settings") != null);
            data.put("hasAntiForensic", screen != null && screen.findPreference("anti_forensic_settings") != null);
            data.put("hasAppLock", screen != null && screen.findPreference("app_lock_settings") != null);
            data.put("hasUsageGlow", screen != null && screen.findPreference("usage_glow_settings") != null);
            data.put("hasBackup", screen != null && screen.findPreference("nav_settings_backup_restore") != null);
            data.put("hasMoreSecurity", screen != null && screen.findPreference("security_advanced_settings") != null);
            data.put("hasSysOpt", screen != null && screen.findPreference("system_optimization_settings") != null);
            AgentDebugLog.log("A", "DeviceTweaksSettings.onResume", "hub_opened", data);
        } catch (Throwable ignored) {
        }
        // #endregion
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        return buildPreferenceControllers(context);
    }

    private static List<AbstractPreferenceController> buildPreferenceControllers(
            Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();

        // Charging & Display Settings
        controllers.add(new FastChargingController(context, "fast_charging"));
        controllers.add(new StayAwakeChargingController(context, "stay_awake_charging"));

        // Developer & USB Security
        controllers.add(new UsbDebuggingController(context, "usb_debugging"));
        controllers.add(new UsbRestrictPreferenceController(context, "usb_restrict_mode"));

        // Usage Glow (product package; hides if not installed)
        controllers.add(new UsageGlowController(context, "usage_glow_settings"));

        return controllers;
    }
}
