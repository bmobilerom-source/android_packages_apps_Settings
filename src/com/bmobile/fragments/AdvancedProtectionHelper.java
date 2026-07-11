/*
 * Copyright (C) 2026 BashaMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */

package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.util.Log;

import java.util.List;

/**
 * Applies / restores BMobile hardened device protection children.
 */
public final class AdvancedProtectionHelper {
    private static final String TAG = "AdvancedProtectionHelper";

    public static final String ACTION_PROFILE_LOOPBACK_CHANGED =
            "com.bmobile.action.PROFILE_LOOPBACK_CHANGED";
    public static final String EXTRA_ENABLED = "enabled";

    private static final long BITMASK_2G = TelephonyManager.NETWORK_TYPE_BITMASK_GSM
            | TelephonyManager.NETWORK_TYPE_BITMASK_GPRS
            | TelephonyManager.NETWORK_TYPE_BITMASK_EDGE
            | TelephonyManager.NETWORK_TYPE_BITMASK_CDMA
            | TelephonyManager.NETWORK_TYPE_BITMASK_1xRTT;

    private static final long BITMASK_3G = TelephonyManager.NETWORK_CLASS_BITMASK_3G;

    private AdvancedProtectionHelper() {}

    public static boolean isMasterEnabled(Context context) {
        return Settings.Secure.getInt(context.getContentResolver(),
                Settings.Secure.BMOBILE_ADVANCED_PROTECTION, 0) == 1;
    }

    /**
     * One-shot defaults: on first boot after flash/install, force master + children OFF.
     * Subsequent boots leave user choices intact.
     */
    public static void ensureFirstBootDefaults(Context context) {
        final var cr = context.getContentResolver();
        if (Settings.Secure.getInt(cr, Settings.Secure.BMOBILE_AP_DEFAULTS_INITIALIZED, 0)
                == 1) {
            // #region agent log
            try {
                AgentDebugLog.log("BOOT", "AdvancedProtectionHelper.ensureFirstBootDefaults",
                        "first_boot_skip", new org.json.JSONObject().put("alreadyInit", true));
            } catch (Throwable ignored) {
            }
            // #endregion
            return;
        }
        Log.i(TAG, "First boot: applying hardened protection defaults (all off)");
        // #region agent log
        try {
            AgentDebugLog.log("BOOT", "AdvancedProtectionHelper.ensureFirstBootDefaults",
                    "first_boot_apply", new org.json.JSONObject());
        } catch (Throwable ignored) {
        }
        // #endregion
        setChild(context, Settings.Secure.BMOBILE_AP_STRICT_PIN_LOCKOUT, false);
        setChild(context, Settings.Secure.BMOBILE_AP_BLOCK_UNKNOWN_SOURCES, false);
        setChild(context, Settings.Secure.BMOBILE_AP_USB_DATA_LOCKED, false);
        setChild(context, Settings.Secure.BMOBILE_AP_AUTO_REBOOT, false);
        setChild(context, Settings.Secure.BMOBILE_AP_DISABLE_2G, false);
        setChild(context, Settings.Secure.BMOBILE_AP_DISABLE_3G, false);
        setChild(context, Settings.Secure.BMOBILE_AP_BLOCK_PROFILE_LOOPBACK, false);
        Settings.Secure.putInt(cr, Settings.Secure.BMOBILE_ADVANCED_PROTECTION, 0);
        Settings.Secure.putInt(cr, Settings.Secure.BMOBILE_AP_DEFAULTS_INITIALIZED, 1);
        // #region agent log
        try {
            AgentDebugLog.log("BOOT", "AdvancedProtectionHelper.ensureFirstBootDefaults",
                    "first_boot_done",
                    new org.json.JSONObject()
                            .put("master", isMasterEnabled(context))
                            .put("initialized", Settings.Secure.getInt(cr,
                                    Settings.Secure.BMOBILE_AP_DEFAULTS_INITIALIZED, 0)));
        } catch (Throwable ignored) {
        }
        // #endregion
    }

    public static boolean setMasterEnabled(Context context, boolean enabled) {
        // #region agent log
        try {
            AgentDebugLog.log("B", "AdvancedProtectionHelper.setMasterEnabled", "master_toggle",
                    new org.json.JSONObject().put("enabled", enabled));
        } catch (Throwable ignored) {
        }
        // #endregion
        if (enabled) {
            setChild(context, Settings.Secure.BMOBILE_AP_STRICT_PIN_LOCKOUT, true);
            setChild(context, Settings.Secure.BMOBILE_AP_BLOCK_UNKNOWN_SOURCES, true);
            setChild(context, Settings.Secure.BMOBILE_AP_USB_DATA_LOCKED, true);
            setChild(context, Settings.Secure.BMOBILE_AP_AUTO_REBOOT, true);
            setChild(context, Settings.Secure.BMOBILE_AP_DISABLE_2G, true);
            setChild(context, Settings.Secure.BMOBILE_AP_DISABLE_3G, true);
            setChild(context, Settings.Secure.BMOBILE_AP_BLOCK_PROFILE_LOOPBACK, true);
        }
        final boolean ok = Settings.Secure.putInt(context.getContentResolver(),
                Settings.Secure.BMOBILE_ADVANCED_PROTECTION, enabled ? 1 : 0);
        // #region agent log
        try {
            AgentDebugLog.log("B", "AdvancedProtectionHelper.setMasterEnabled", "master_result",
                    new org.json.JSONObject().put("enabled", enabled).put("ok", ok));
        } catch (Throwable ignored) {
        }
        // #endregion
        if (ok && !enabled) {
            // Leaving children as-is so user can re-enable selectively; only clear master.
            Log.i(TAG, "Hardened protection master disabled; child toggles left unchanged");
        }
        return ok;
    }

    public static boolean isChildEnabled(Context context, String secureKey) {
        return Settings.Secure.getInt(context.getContentResolver(), secureKey, 0) == 1;
    }

    public static boolean setChild(Context context, String secureKey, boolean enabled) {
        final boolean wrote = Settings.Secure.putInt(context.getContentResolver(),
                secureKey, enabled ? 1 : 0);
        if (!wrote) {
            // #region agent log
            try {
                AgentDebugLog.log("B", "AdvancedProtectionHelper.setChild", "child_write_fail",
                        new org.json.JSONObject().put("key", secureKey).put("enabled", enabled));
            } catch (Throwable ignored) {
            }
            // #endregion
            return false;
        }
        try {
            applyChild(context, secureKey, enabled);
            // #region agent log
            try {
                AgentDebugLog.log("B", "AdvancedProtectionHelper.setChild", "child_applied",
                        new org.json.JSONObject().put("key", secureKey).put("enabled", enabled));
            } catch (Throwable ignored) {
            }
            // #endregion
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to apply " + secureKey, e);
            // #region agent log
            try {
                AgentDebugLog.log("B", "AdvancedProtectionHelper.setChild", "child_apply_error",
                        new org.json.JSONObject().put("key", secureKey)
                                .put("error", String.valueOf(e.getMessage())));
            } catch (Throwable ignored) {
            }
            // #endregion
            return false;
        }
    }

    private static void applyChild(Context context, String secureKey, boolean enabled) {
        switch (secureKey) {
            case Settings.Secure.BMOBILE_AP_STRICT_PIN_LOCKOUT:
                // Enforced in SystemUI via BmobileStrictPinLockout.
                break;
            case Settings.Secure.BMOBILE_AP_BLOCK_UNKNOWN_SOURCES:
                applyUnknownSourcesBlock(context, enabled);
                break;
            case Settings.Secure.BMOBILE_AP_USB_DATA_LOCKED:
                applyUsbDataLocked(context, enabled);
                break;
            case Settings.Secure.BMOBILE_AP_AUTO_REBOOT:
                applyAutoReboot(context, enabled);
                break;
            case Settings.Secure.BMOBILE_AP_DISABLE_2G:
            case Settings.Secure.BMOBILE_AP_DISABLE_3G:
                applyRadioRestrictions(context);
                break;
            case Settings.Secure.BMOBILE_AP_BLOCK_PROFILE_LOOPBACK:
                applyProfileLoopback(context, enabled);
                break;
            default:
                break;
        }
    }

    private static void applyUnknownSourcesBlock(Context context, boolean enabled) {
        final UserManager um = context.getSystemService(UserManager.class);
        if (um == null) {
            return;
        }
        um.setUserRestriction(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY, enabled);
        um.setUserRestriction(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES, enabled);
    }

    private static void applyUsbDataLocked(Context context, boolean enabled) {
        final var cr = context.getContentResolver();
        if (enabled) {
            final int previous = PrivacySecurityHelper.getUsbRestrictMode(context);
            Settings.Secure.putInt(cr, Settings.Secure.BMOBILE_AP_SAVED_TRUST_USB, previous);
            PrivacySecurityHelper.setUsbRestrictMode(context, 1);
        } else {
            final int saved = Settings.Secure.getInt(cr,
                    Settings.Secure.BMOBILE_AP_SAVED_TRUST_USB, 0);
            PrivacySecurityHelper.setUsbRestrictMode(context, saved);
        }
    }

    private static void applyAutoReboot(Context context, boolean enabled) {
        PrivacySecurityHelper.setAutoRebootEnabled(context, enabled);
        if (enabled && PrivacySecurityHelper.getAutoRebootInterval(context)
                <= 0) {
            PrivacySecurityHelper.setAutoRebootInterval(context,
                    PrivacySecurityHelper.DEFAULT_AUTO_REBOOT_DELAY_MS);
        }
        final Intent configIntent = new Intent("com.bmobile.action.AUTO_REBOOT_CONFIG_CHANGED");
        context.sendBroadcastAsUser(configIntent, UserHandle.CURRENT);
    }

    private static void applyRadioRestrictions(Context context) {
        final boolean disable2g = isChildEnabled(context, Settings.Secure.BMOBILE_AP_DISABLE_2G);
        final boolean disable3g = isChildEnabled(context, Settings.Secure.BMOBILE_AP_DISABLE_3G);
        final SubscriptionManager sm = context.getSystemService(SubscriptionManager.class);
        final TelephonyManager baseTm = context.getSystemService(TelephonyManager.class);
        if (sm == null || baseTm == null) {
            return;
        }
        final List<SubscriptionInfo> subs = sm.getActiveSubscriptionInfoList();
        if (subs == null || subs.isEmpty()) {
            Log.w(TAG, "No active subscriptions for radio restriction");
            return;
        }
        for (SubscriptionInfo info : subs) {
            final TelephonyManager tm = baseTm.createForSubscriptionId(info.getSubscriptionId());
            try {
                applyRadioForSub(context, tm, disable2g, disable3g);
            } catch (Exception e) {
                Log.e(TAG, "Radio restrict failed for sub " + info.getSubscriptionId(), e);
            }
        }
    }

    private static void applyRadioForSub(Context context, TelephonyManager tm,
            boolean disable2g, boolean disable3g) {
        // 2G via dedicated reason (same as AOSP Allow 2G toggle).
        long allowed2g = tm.getAllowedNetworkTypesForReason(
                TelephonyManager.ALLOWED_NETWORK_TYPES_REASON_ENABLE_2G);
        if (disable2g) {
            allowed2g &= ~BITMASK_2G;
        } else {
            allowed2g |= BITMASK_2G;
        }
        tm.setAllowedNetworkTypesForReason(
                TelephonyManager.ALLOWED_NETWORK_TYPES_REASON_ENABLE_2G, allowed2g);

        // 3G via USER reason bitmask (restore from saved when both radios re-enabled).
        long userTypes = tm.getAllowedNetworkTypesForReason(
                TelephonyManager.ALLOWED_NETWORK_TYPES_REASON_USER);
        final String saved = Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.BMOBILE_AP_SAVED_NETWORK_TYPES);
        if (disable3g) {
            if (saved == null || saved.isEmpty()) {
                Settings.Secure.putString(context.getContentResolver(),
                        Settings.Secure.BMOBILE_AP_SAVED_NETWORK_TYPES,
                        Long.toString(userTypes));
            }
            userTypes &= ~BITMASK_3G;
            userTypes &= ~BITMASK_2G;
            tm.setAllowedNetworkTypesForReason(
                    TelephonyManager.ALLOWED_NETWORK_TYPES_REASON_USER, userTypes);
        } else if (!disable2g && saved != null && !saved.isEmpty()) {
            try {
                final long restored = Long.parseLong(saved);
                tm.setAllowedNetworkTypesForReason(
                        TelephonyManager.ALLOWED_NETWORK_TYPES_REASON_USER, restored);
                Settings.Secure.putString(context.getContentResolver(),
                        Settings.Secure.BMOBILE_AP_SAVED_NETWORK_TYPES, "");
            } catch (NumberFormatException e) {
                Log.w(TAG, "Bad saved network types", e);
            }
        } else if (!disable3g) {
            // Re-enable 3G bits on USER reason without wiping other prefs.
            long restoreBase = userTypes;
            if (saved != null && !saved.isEmpty()) {
                try {
                    restoreBase = Long.parseLong(saved);
                } catch (NumberFormatException ignored) {
                }
            }
            userTypes |= (restoreBase & BITMASK_3G);
            tm.setAllowedNetworkTypesForReason(
                    TelephonyManager.ALLOWED_NETWORK_TYPES_REASON_USER, userTypes);
        }
    }

    private static void applyProfileLoopback(Context context, boolean enabled) {
        Settings.Global.putInt(context.getContentResolver(),
                "bmobile_block_cross_user_loopback", enabled ? 1 : 0);
        final Intent i = new Intent(ACTION_PROFILE_LOOPBACK_CHANGED);
        i.putExtra(EXTRA_ENABLED, enabled);
        context.sendBroadcastAsUser(i, UserHandle.ALL);
        Log.i(TAG, "Profile loopback isolation requested enabled=" + enabled);
    }
}
