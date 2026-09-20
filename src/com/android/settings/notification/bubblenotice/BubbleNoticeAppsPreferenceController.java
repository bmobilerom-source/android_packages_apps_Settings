/*
 * Copyright (C) 2026 The LineageOS Project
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

package com.android.settings.notification.bubblenotice;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import lineageos.providers.LineageSettings;

/** Simple app picker for Bubble Notice (installed apps only). */
public class BubbleNoticeAppsPreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceClickListener {

    private static final String[] PREFERRED_PACKAGES = new String[] {
            "com.android.messaging",
            "com.bmobile.safealert",
    };

    private Preference mPreference;

    public BubbleNoticeAppsPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(androidx.preference.PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
        if (mPreference != null) {
            updateState(mPreference);
        }
    }

    @Override
    public void updateState(Preference preference) {
        preference.setOnPreferenceClickListener(this);
        preference.setSummary(buildSummary());
    }

    @Override
    public CharSequence getSummary() {
        return buildSummary();
    }

    private CharSequence buildSummary() {
        int count = readEnabledApps().size();
        if (count == 0) {
            return mContext.getString(R.string.bubble_notice_apps_summary_none);
        }
        return mContext.getString(R.string.bubble_notice_apps_summary_count, count);
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        showAppPicker();
        return true;
    }

    private void showAppPicker() {
        PackageManager pm = mContext.getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(launcher, 0);
        List<AppEntry> apps = new ArrayList<>();
        for (ResolveInfo info : resolved) {
            if (info.activityInfo == null) {
                continue;
            }
            String pkg = info.activityInfo.packageName;
            if (TextUtils.isEmpty(pkg) || "android".equals(pkg)) {
                continue;
            }
            CharSequence label = info.loadLabel(pm);
            apps.add(new AppEntry(pkg, label != null ? label.toString() : pkg));
        }
        Collections.sort(apps, (a, b) -> a.label.compareToIgnoreCase(b.label));
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        List<AppEntry> unique = new ArrayList<>();
        for (AppEntry app : apps) {
            if (seen.add(app.packageName)) {
                unique.add(app);
            }
        }

        Set<String> selected = new LinkedHashSet<>(readEnabledApps());
        CharSequence[] labels = new CharSequence[unique.size()];
        boolean[] checked = new boolean[unique.size()];
        for (int i = 0; i < unique.size(); i++) {
            labels[i] = unique.get(i).label;
            checked[i] = selected.contains(unique.get(i).packageName);
        }

        new AlertDialog.Builder(mContext)
                .setTitle(R.string.bubble_notice_apps_dialog_title)
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                    String pkg = unique.get(which).packageName;
                    if (isChecked) {
                        selected.add(pkg);
                    } else {
                        selected.remove(pkg);
                    }
                })
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    writeEnabledApps(selected);
                    if (mPreference != null) {
                        mPreference.setSummary(buildSummary());
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private Set<String> readEnabledApps() {
        String raw = LineageSettings.System.getStringForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_ENABLED_APPS,
                UserHandle.USER_CURRENT);
        if (raw == null) {
            raw = Settings.System.getStringForUser(
                    mContext.getContentResolver(),
                    LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_ENABLED_APPS,
                    UserHandle.USER_CURRENT);
        }
        if (raw == null || TextUtils.isEmpty(raw.trim())) {
            Set<String> seeded = seedPreferredInstalledApps();
            writeEnabledApps(seeded);
            return seeded;
        }
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (TextUtils.isEmpty(raw)) {
            return out;
        }
        for (String part : raw.split(",")) {
            String pkg = part.trim();
            if (!pkg.isEmpty()) {
                out.add(pkg);
            }
        }
        return out;
    }

    private Set<String> seedPreferredInstalledApps() {
        PackageManager pm = mContext.getPackageManager();
        LinkedHashSet<String> seeded = new LinkedHashSet<>();
        for (String pkg : PREFERRED_PACKAGES) {
            try {
                pm.getApplicationInfo(pkg, 0);
                seeded.add(pkg);
            } catch (PackageManager.NameNotFoundException ignored) {
                // Skip packages that are not installed.
            }
        }
        return seeded;
    }

    private void writeEnabledApps(Set<String> apps) {
        String value = TextUtils.join(",", apps);
        LineageSettings.System.putStringForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_ENABLED_APPS,
                value,
                UserHandle.USER_CURRENT);
        Settings.System.putStringForUser(
                mContext.getContentResolver(),
                LineageSettings.System.STATUS_BAR_BUBBLE_NOTICE_ENABLED_APPS,
                value,
                UserHandle.USER_CURRENT);
    }

    private static final class AppEntry {
        final String packageName;
        final String label;

        AppEntry(String packageName, String label) {
            this.packageName = packageName;
            this.label = label;
        }
    }
}
