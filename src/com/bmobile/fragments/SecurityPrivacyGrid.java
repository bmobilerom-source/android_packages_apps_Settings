/*
 * Copyright (C) 2022 EpicROM-AOSP
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 *
 */

package com.bmobile.fragments;

import com.android.internal.logging.nano.MetricsProto;

import android.app.Activity;
import android.os.Bundle;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.UserHandle;
import android.content.ContentResolver;
import android.content.res.Resources;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragment;
import androidx.preference.PreferenceManager;
import androidx.preference.SwitchPreference;
import androidx.preference.PreferenceScreen;
import androidx.preference.Preference.OnPreferenceChangeListener;
import android.provider.Settings;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.deviceinfo.UserInfoFragement;
import java.util.Locale;
import android.text.TextUtils;
import android.view.View;

import java.util.List;
import java.util.ArrayList;

public class SecurityPrivacyGrid extends SettingsPreferenceFragment implements
        OnPreferenceChangeListener {

    private static final int REQUEST_CODE_SECURITY_HEADER_CREDENTIAL = 2001;
    private static final String USER_HUB_PAGE_ID = UserInfoFragement.class.getName();

    /**
     * BMobile Security Grid — portable card dashboard.
     * Launch: Settings → Security, or
     * {@code adb shell am start -a com.android.settings.SECURITY_GRID_SETTINGS}
     */
    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        try {
            ensurePocketModeDefaultsOnce();
            addPreferencesFromResource(R.xml.securitygrid_settings);
        } catch (Exception e) {
            android.util.Log.e("SecurityPrivacyGrid", "Error in onCreate", e);
        }
    }

    private static final String POCKET_MODE_DEFAULTS_INITIALIZED = "pocket_mode_defaults_initialized";

    /**
     * Pocket Mode defaults to off on first run only; user can enable it later from the grid card.
     */
    private void ensurePocketModeDefaultsOnce() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        ContentResolver resolver = context.getContentResolver();
        try {
            if (Settings.Secure.getIntForUser(resolver, POCKET_MODE_DEFAULTS_INITIALIZED, 0,
                    UserHandle.USER_CURRENT) == 1) {
                return;
            }
            final String[] pocketKeys = {
                    "pocket_mode_enabled",
                    "always_on_pocket_mode_enabled",
                    "pocket_mode_disable_dt2w",
                    "pocket_mode_disable_fingerprint",
                    "pocket_mode_disable_lift_to_wake",
            };
            for (String key : pocketKeys) {
                Settings.Secure.putIntForUser(resolver, key, 0, UserHandle.USER_CURRENT);
            }
            Settings.Secure.putIntForUser(resolver, POCKET_MODE_DEFAULTS_INITIALIZED, 1,
                    UserHandle.USER_CURRENT);
        } catch (Exception e) {
            android.util.Log.w("SecurityPrivacyGrid", "Could not initialize pocket mode defaults", e);
        }
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupSecurityGrid();
    }

    @Override
    public void onResume() {
        super.onResume();
        setupSecurityGrid();
    }

    @Override
    protected boolean shouldApplyAdaptivePreferenceCards() {
        return false;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_SECURITY_HEADER_CREDENTIAL
                && AutoRebootPinHelper.isMasterLockConfirmed(resultCode)) {
            launchUserActionHub();
        }
    }

    private void onSecurityHeaderClicked() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        if (!AutoRebootPinHelper.isMasterLockReady(activity)) {
            android.widget.Toast.makeText(activity, R.string.securitygrid_master_lock_required,
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        if (AutoRebootPinHelper.requiresChallenge(activity, USER_HUB_PAGE_ID)) {
            AutoRebootPinHelper.launchMasterLockConfirmation(activity, USER_HUB_PAGE_ID,
                    REQUEST_CODE_SECURITY_HEADER_CREDENTIAL);
        } else {
            launchUserActionHub();
        }
    }

    /** Opens Parent User Info / Action Hub (master-password protected). */
    private void launchUserActionHub() {
        Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        new SubSettingLauncher(activity)
                .setDestination(USER_HUB_PAGE_ID)
                .setTitleRes(R.string.user_action_hub_title)
                .setSourceMetricsCategory(getMetricsCategory())
                .launch();
    }

    private void setupSecurityGrid() {
        try {
            PreferenceScreen screen = getPreferenceScreen();
            if (screen == null) {
                return;
            }
            
            androidx.preference.Preference layoutPref = screen.findPreference("securitygrid_recycler_pref");
            if (layoutPref == null || !(layoutPref instanceof com.android.settingslib.widget.LayoutPreference)) {
                return;
            }
            
            com.android.settingslib.widget.LayoutPreference lp =
                    (com.android.settingslib.widget.LayoutPreference) layoutPref;
            androidx.recyclerview.widget.RecyclerView rv =
                    lp.findViewById(R.id.securitygrid_recycler);
            if (rv == null) {
                return;
            }
            
            Context context = getContext();
            if (context == null) {
                return;
            }
            
            android.app.Activity activity = getActivity();
            if (activity == null) {
                return;
            }

            java.util.List<SecurityPrivacyGridAdapter.CardItem> items = new java.util.ArrayList<>();

            // Row 1: Security Header (wide, spans 2 columns) — master lock → User hub
            items.add(new SecurityPrivacyGridAdapter.CardItem(
                    SecurityPrivacyGridAdapter.CARD_TYPE_SECURITY_HEADER,
                    R.string.securitygrid_header_android_version,
                    R.string.securitygrid_header_android_version_summary,
                    null,
                    null));

            // Row 2: Screen lock (all unlock types) | Fingerprint (enroll / manage)
            items.add(new SecurityPrivacyGridAdapter.CardItem(
                    SecurityPrivacyGridAdapter.CARD_TYPE_SMALL,
                    R.string.securitygrid_screen_lock_title,
                    R.string.securitygrid_screen_lock_summary,
                    "com.android.settings.password.ChooseLockGeneric$ChooseLockGenericFragment",
                    null));

            items.add(new SecurityPrivacyGridAdapter.CardItem(
                    SecurityPrivacyGridAdapter.CARD_TYPE_SMALL,
                    R.string.securitygrid_fingerprint_title,
                    R.string.securitygrid_fingerprint_summary,
                    "com.android.settings.biometrics.fingerprint.FingerprintSettings"
                            + "$FingerprintSettingsFragment",
                    null));

            // Row 3: Pocket Mode
            items.add(new SecurityPrivacyGridAdapter.CardItem(
                    SecurityPrivacyGridAdapter.CARD_TYPE_SMALL,
                    R.string.securitygrid_pocket_mode_title,
                    R.string.securitygrid_pocket_mode_summary,
                    "com.bmobile.fragments.PocketModeSettings",
                    null));

            // Row 4: Special Access
            items.add(new SecurityPrivacyGridAdapter.CardItem(
                    SecurityPrivacyGridAdapter.CARD_TYPE_BUTTON,
                    R.string.securitygrid_special_access_title,
                    R.string.securitygrid_special_access_summary,
                    "com.android.settings.applications.specialaccess.SpecialAccessSettings",
                    null));

            // Row 5: Disable QS toggle (left), Window ignore secure toggle (right)
            items.add(new SecurityPrivacyGridAdapter.CardItem(
                    SecurityPrivacyGridAdapter.CARD_TYPE_SMALL,
                    R.string.securitygrid_disable_qs_title,
                    R.string.securitygrid_disable_qs_summary,
                    null,
                    null,
                    true,
                    android.provider.Settings.System.SECURE_LOCKSCREEN_QS_DISABLED));

            items.add(new SecurityPrivacyGridAdapter.CardItem(
                    SecurityPrivacyGridAdapter.CARD_TYPE_SMALL,
                    R.string.securitygrid_window_ignore_secure_title,
                    R.string.securitygrid_window_ignore_secure_summary,
                    null,
                    null,
                    true,
                    // WM/SystemUI honor Settings.Secure.DISABLE_SECURE_WINDOWS
                    android.provider.Settings.Secure.DISABLE_SECURE_WINDOWS));
            
            androidx.recyclerview.widget.GridLayoutManager layoutManager =
                    new androidx.recyclerview.widget.GridLayoutManager(context, 2);

            SecurityPrivacyGridAdapter adapter =
                    new SecurityPrivacyGridAdapter(activity, items, getMetricsCategory(),
                            this::onSecurityHeaderClicked);
            layoutManager.setSpanSizeLookup(
                    new androidx.recyclerview.widget.GridLayoutManager.SpanSizeLookup() {
                        @Override
                        public int getSpanSize(int position) {
                            return adapter.getSpanSizeForPosition(position);
                        }
                    });
            rv.setLayoutManager(layoutManager);
            rv.setAdapter(adapter);
            
            // Initialize SecurityInfoHeaderController for the security header card
            // Wait for the RecyclerView to layout, then find and initialize the header
            rv.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        // Find the security header view in the RecyclerView (first item, position 0)
                        androidx.recyclerview.widget.RecyclerView.ViewHolder vh = 
                            rv.findViewHolderForAdapterPosition(0);
                        if (vh != null && vh.itemView != null) {
                            // The included layout should be directly in the itemView
                            android.view.View headerView = vh.itemView.findViewById(R.id.securitygrid_header_content);
                            if (headerView == null) {
                                // Try finding the container from xd_about_phone_header
                                headerView = vh.itemView.findViewById(R.id.securitygrid_header_container);
                            }
                            if (headerView != null) {
                                // Initialize SecurityInfoHeaderController to populate the header
                                com.bmobile.fragments.SecurityInfoHeaderController headerController = 
                                    new com.bmobile.fragments.SecurityInfoHeaderController(getContext());
                                // The controller will populate the TextViews in the header layout
                                headerController.updateHeaderView(headerView);
                            } else {
                                android.util.Log.w("SecurityPrivacyGrid", "Security header view not found in RecyclerView");
                            }
                        }
                    } catch (Exception e) {
                        android.util.Log.e("SecurityPrivacyGrid", "Error initializing security header", e);
                    }
                }
            });
        } catch (Exception e) {
            android.util.Log.e("SecurityPrivacyGrid", "Error setting up SecurityPrivacyGrid", e);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        try {
            if (getActivity() != null) {
                ContentResolver resolver = getActivity().getContentResolver();
            }
        } catch (Exception e) {
            android.util.Log.e("SecurityPrivacyGrid", "Error in onPreferenceChange", e);
        }
        return false;
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.CUSTOM_SETTINGS;
    }
}
