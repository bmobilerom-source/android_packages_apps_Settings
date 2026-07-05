/*
 * Copyright (C) 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.bmobile.customization;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.text.TextUtils;
import android.util.ArrayMap;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settingslib.drawer.TileUtils;

public class ActiveEdgePreferenceController extends BasePreferenceController {

    private static final String ELMYRA_PACKAGE = "org.protonaosp.elmyra";
    private static final Uri SUMMARY_URI =
            Uri.parse("content://org.protonaosp.elmyra.settings.summary/entry");

    public ActiveEdgePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return isElmyraInstalled() ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        final Preference preference = screen.findPreference(getPreferenceKey());
        if (preference != null) {
            refreshSummary(preference);
        }
    }

    @Override
    public CharSequence getSummary() {
        final String summary = TileUtils.getTextFromUri(mContext, SUMMARY_URI, new ArrayMap<>(),
                TileUtils.META_DATA_PREFERENCE_SUMMARY);
        if (!TextUtils.isEmpty(summary)) {
            return summary;
        }
        return mContext.getString(R.string.summary_placeholder);
    }

    private boolean isElmyraInstalled() {
        try {
            mContext.getPackageManager().getPackageInfo(ELMYRA_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
