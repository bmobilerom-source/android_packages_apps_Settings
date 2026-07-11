/*
 * Copyright (C) 2026 BashaMobile
 *
 * Hardened protection settings — dedicated page launched from Device Tweaks.
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settingslib.core.AbstractPreferenceController;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class AdvancedProtectionSettings extends DashboardFragment {

    private static final String TAG = "AdvancedProtectionSettings";
    public static final String PAGE_ID = "advanced_protection_settings";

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
        return R.xml.advanced_protection_settings;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Ensure one-shot defaults if this build landed after first BOOT_COMPLETED.
        AdvancedProtectionHelper.ensureFirstBootDefaults(requireContext());
        // #region agent log
        try {
            PreferenceScreen screen = getPreferenceScreen();
            JSONObject data = new JSONObject();
            final boolean masterOn = AdvancedProtectionHelper.isMasterEnabled(requireContext());
            final Preference customize = screen != null
                    ? screen.findPreference("ap_customize_category") : null;
            final Preference strictPin = screen != null
                    ? screen.findPreference("ap_strict_pin_lockout") : null;
            data.put("prefCount", screen != null ? screen.getPreferenceCount() : -1);
            data.put("masterOn", masterOn);
            data.put("hasLottie", screen != null
                    && screen.findPreference("advanced_protection_illustration") != null);
            data.put("customizeVisible", customize != null && customize.isVisible());
            data.put("strictPinVisible", strictPin != null && strictPin.isVisible());
            data.put("hasMoreSecurity", screen != null
                    && screen.findPreference("security_advanced_settings") != null);
            AgentDebugLog.log("A", "AdvancedProtectionSettings.onResume", "ap_page_opened", data);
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
        controllers.add(new AdvancedProtectionMasterController(context,
                "bmobile_advanced_protection"));
        controllers.add(new AdvancedProtectionChildrenCategoryController(context,
                "ap_customize_category"));
        controllers.add(new AdvancedProtectionChildController(context, "ap_strict_pin_lockout"));
        controllers.add(new AdvancedProtectionChildController(context,
                "ap_block_unknown_sources"));
        controllers.add(new AdvancedProtectionChildController(context, "ap_usb_data_locked"));
        controllers.add(new AdvancedProtectionChildController(context, "ap_auto_reboot"));
        controllers.add(new AdvancedProtectionChildController(context, "ap_disable_2g"));
        controllers.add(new AdvancedProtectionChildController(context, "ap_disable_3g"));
        controllers.add(new AdvancedProtectionChildController(context,
                "ap_block_profile_loopback"));
        return controllers;
    }
}
