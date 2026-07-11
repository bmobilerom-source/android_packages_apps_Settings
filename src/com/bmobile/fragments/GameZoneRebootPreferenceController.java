/*
 * Copyright (C) 2026 BMobile
 */

package com.bmobile.fragments;

import android.content.Context;
import android.os.PowerManager;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class GameZoneRebootPreferenceController extends BasePreferenceController {

    public GameZoneRebootPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return false;
        }
        try {
            PowerManager pm = mContext.getSystemService(PowerManager.class);
            if (pm != null) {
                pm.reboot("game_zone");
                return true;
            }
        } catch (Throwable t) {
            Toast.makeText(mContext, R.string.bmobile_game_zone_reboot_failed, Toast.LENGTH_LONG)
                    .show();
        }
        return true;
    }
}
