/*
 * Copyright (C) 2026 BashaMobile
 *
 * One-page anti-forensic / hardening settings launched from Device Tweaks.
 */
package com.bmobile.fragments;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settingslib.core.AbstractPreferenceController;
import com.android.settingslib.core.lifecycle.Lifecycle;

import java.util.ArrayList;
import java.util.List;

public class AntiForensicSettings extends DashboardFragment {

    private static final String TAG = "AntiForensicSettings";
    public static final String PAGE_ID = "anti_forensic_settings";
    private static final int REQUEST_MASTER_LOCK = 7101;
    private static final String KEY_DURESS_SET = "duress_pin_set";

    private Runnable mPendingAfterUnlock;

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
        return R.xml.anti_forensic_settings;
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        super.onCreatePreferences(savedInstanceState, rootKey);
        Preference setPin = findPreference(KEY_DURESS_SET);
        if (setPin != null) {
            setPin.setOnPreferenceClickListener(p -> {
                runWithMasterLock(this::showSetDuressPinDialog);
                return true;
            });
            refreshDuressPinSummary();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshDuressPinSummary();
        // #region agent log
        try {
            final androidx.preference.PreferenceScreen screen = getPreferenceScreen();
            AgentDebugLog.log("A", "AntiForensicSettings.onResume", "subpage_opened",
                    new org.json.JSONObject()
                            .put("page", "anti_forensic")
                            .put("hasLottie", screen != null
                                    && screen.findPreference("anti_forensic_illustration") != null)
                            .put("hasWarningCategory", screen != null
                                    && screen.findPreference("anti_forensic_warning_category") != null)
                            .put("hasFeaturesCategory", screen != null
                                    && screen.findPreference("anti_forensic_features_category") != null)
                            .put("hasMacRandomization", screen != null
                                    && screen.findPreference("mac_randomization_switch") != null)
                            .put("duressOrder", preferenceOrder(screen, "duress_pin_main_switch"))
                            .put("telemetryOrder", preferenceOrder(screen, "telemetry_blocker_switch"))
                            .put("scrambleOrder", preferenceOrder(screen, "pin_scramble_switch")));
        } catch (Throwable ignored) {
        }
        // #endregion
    }

    private static int preferenceOrder(androidx.preference.PreferenceScreen screen, String key) {
        if (screen == null) {
            return -1;
        }
        final androidx.preference.Preference p = screen.findPreference(key);
        return p != null ? p.getOrder() : -1;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_MASTER_LOCK
                && AutoRebootPinHelper.isMasterLockConfirmed(resultCode)
                && mPendingAfterUnlock != null) {
            Runnable r = mPendingAfterUnlock;
            mPendingAfterUnlock = null;
            r.run();
        } else if (requestCode == REQUEST_MASTER_LOCK) {
            mPendingAfterUnlock = null;
        }
    }

    void runWithMasterLock(Runnable action) {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        if (!AutoRebootPinHelper.isMasterLockReady(activity)
                || !AutoRebootPinHelper.requiresChallenge(activity, PAGE_ID)) {
            action.run();
            return;
        }
        mPendingAfterUnlock = action;
        AutoRebootPinHelper.launchMasterLockConfirmation(activity, PAGE_ID, REQUEST_MASTER_LOCK);
    }

    private void refreshDuressPinSummary() {
        Preference setPin = findPreference(KEY_DURESS_SET);
        if (setPin == null) {
            return;
        }
        Context context = getContext();
        if (context == null) {
            return;
        }
        setPin.setSummary(PrivacySecurityHelper.hasDuressPinConfigured(context)
                ? R.string.duress_pin_configured_summary
                : R.string.duress_pin_not_configured_summary);
    }

    private void showSetDuressPinDialog() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * context.getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);

        EditText pin = new EditText(context);
        pin.setHint(R.string.duress_pin_set_hint);
        pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        layout.addView(pin);

        EditText confirm = new EditText(context);
        confirm.setHint(R.string.duress_pin_confirm_hint);
        confirm.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        layout.addView(confirm);

        new AlertDialog.Builder(context)
                .setTitle(R.string.duress_pin_set_dialog_title)
                .setView(layout)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String a = pin.getText() != null ? pin.getText().toString() : "";
                    String b = confirm.getText() != null ? confirm.getText().toString() : "";
                    if (a.length() < 4) {
                        Toast.makeText(context, R.string.duress_pin_too_short, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!a.matches("\\d+")) {
                        Toast.makeText(context, R.string.duress_pin_not_digits, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!a.equals(b)) {
                        Toast.makeText(context, R.string.duress_pin_mismatch, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (PrivacySecurityHelper.setDuressPinCode(context, a)) {
                        refreshDuressPinSummary();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        return buildPreferenceControllers(context, getSettingsLifecycle(), this);
    }

    private static List<AbstractPreferenceController> buildPreferenceControllers(
            Context context, Lifecycle lifecycle, AntiForensicSettings host) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new DuressPinMainSwitchController(context, "duress_pin_main_switch", host));
        controllers.add(new PinScrambleSwitchController(context, "pin_scramble_switch"));
        controllers.add(new UsbRestrictPreferenceController(context, "usb_restrict_mode"));
        controllers.add(new TelemetryBlockerSwitchController(context, "telemetry_blocker_switch"));
        return controllers;
    }
}
