/*
 * Copyright (C) 2026 BMobile
 */

package com.bmobile.fragments;

import android.app.role.RoleManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.UserHandle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

import java.util.concurrent.CompletableFuture;

public class GameZoneMainSwitchController extends TogglePreferenceController {

    public static final String SECURE_KEY = "game_zone_enabled";
    private static final String GAMEHUB_PACKAGE = "com.bmobile.gamehub";
    private static final String ACTION_ENFORCE = "com.bmobile.gamezone.ENFORCE_HOME";

    private PreferenceScreen mScreen;

    public GameZoneMainSwitchController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        try {
            mContext.getPackageManager().getPackageInfo(GAMEHUB_PACKAGE, 0);
            return AVAILABLE;
        } catch (PackageManager.NameNotFoundException e) {
            return UNSUPPORTED_ON_DEVICE;
        }
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getInt(mContext.getContentResolver(), SECURE_KEY, 0) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        final boolean ok = Settings.Secure.putInt(
                mContext.getContentResolver(), SECURE_KEY, isChecked ? 1 : 0);
        if (ok) {
            mContext.getContentResolver().notifyChange(
                    Settings.Secure.getUriFor(SECURE_KEY), null, false);

            Intent enforce = new Intent(ACTION_ENFORCE);
            enforce.setPackage(GAMEHUB_PACKAGE);
            enforce.putExtra("enabled", isChecked);
            mContext.sendBroadcast(enforce);

            try {
                RoleManager rm = mContext.getSystemService(RoleManager.class);
                if (rm != null) {
                    String target = isChecked ? GAMEHUB_PACKAGE : "com.android.launcher3";
                    CompletableFuture<Boolean> future = new CompletableFuture<>();
                    rm.addRoleHolderAsUser(
                            RoleManager.ROLE_HOME,
                            target,
                            RoleManager.MANAGE_HOLDERS_FLAG_DONT_KILL_APP,
                            UserHandle.of(UserHandle.myUserId()),
                            mContext.getMainExecutor(),
                            future::complete);
                }
            } catch (Throwable t) {
                // Game Hub still enforces via broadcast.
            }

            Toast.makeText(
                    mContext,
                    isChecked
                            ? R.string.bmobile_game_zone_enable_toast
                            : R.string.bmobile_game_zone_disable_toast,
                    Toast.LENGTH_LONG).show();
            refreshUi();
        }
        return ok;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mScreen = screen;
        refreshUi();
    }

    @Override
    public void updateState(Preference preference) {
        if (preference == null) {
            refreshUi();
            return;
        }
        super.updateState(preference);
    }

    private void refreshUi() {
        if (mScreen == null) {
            return;
        }
        Preference switchPref = mScreen.findPreference(getPreferenceKey());
        if (switchPref != null) {
            super.updateState(switchPref);
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
