/*
 * Copyright (C) 2025 BashaMobile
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
 */

package com.bmobile.fragments;

import com.android.internal.logging.nano.MetricsProto;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.View;

import androidx.preference.Preference;
import androidx.preference.Preference.OnPreferenceChangeListener;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.deviceinfo.UserInfoFragement;

/**
 * YR Security Grid — reduced card dashboard for YR dashboard styles.
 * Keeps security info header, Fingerprint, and Pocket Mode only.
 * Launch: {@code adb shell am start -a com.android.settings.YR_SECURITY_GRID_SETTINGS}
 */
public class YrSecurityPrivacyGrid extends SettingsPreferenceFragment implements
        OnPreferenceChangeListener {

    private static final int REQUEST_CODE_SECURITY_HEADER_CREDENTIAL = 2001;
    private static final String POCKET_MODE_DEFAULTS_INITIALIZED = "pocket_mode_defaults_initialized";
    private static final String USER_HUB_PAGE_ID = UserInfoFragement.class.getName();

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        try {
            ensurePocketModeDefaultsOnce();
            addPreferencesFromResource(R.xml.yr_securitygrid_settings);
        } catch (Exception e) {
            android.util.Log.e("YrSecurityPrivacyGrid", "Error in onCreate", e);
        }
    }

    /** Pocket Mode defaults to off on first run only; user can enable it later from the grid card. */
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
            android.util.Log.w("YrSecurityPrivacyGrid", "Could not initialize pocket mode defaults", e);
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

            androidx.preference.Preference layoutPref =
                    screen.findPreference("securitygrid_recycler_pref");
            if (layoutPref == null
                    || !(layoutPref instanceof com.android.settingslib.widget.LayoutPreference)) {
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

            // Row 1: Security Header (wide, spans 2 columns)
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

            rv.post(() -> {
                try {
                    androidx.recyclerview.widget.RecyclerView.ViewHolder vh =
                            rv.findViewHolderForAdapterPosition(0);
                    if (vh != null && vh.itemView != null) {
                        android.view.View headerView =
                                vh.itemView.findViewById(R.id.securitygrid_header_content);
                        if (headerView == null) {
                            headerView = vh.itemView.findViewById(R.id.securitygrid_header_container);
                        }
                        if (headerView != null) {
                            SecurityInfoHeaderController headerController =
                                    new SecurityInfoHeaderController(getContext());
                            headerController.updateHeaderView(headerView);
                        } else {
                            android.util.Log.w("YrSecurityPrivacyGrid",
                                    "Security header view not found in RecyclerView");
                        }
                    }
                } catch (Exception e) {
                    android.util.Log.e("YrSecurityPrivacyGrid",
                            "Error initializing security header", e);
                }
            });
        } catch (Exception e) {
            android.util.Log.e("YrSecurityPrivacyGrid", "Error setting up YrSecurityPrivacyGrid", e);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        return false;
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.CUSTOM_SETTINGS;
    }
}
