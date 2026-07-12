/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.app.ListActivity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import com.android.settings.R;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Multi-select checklist of installed apps for Inbox AI allowlist. */
public class InboxAiAllowedAppsActivity extends ListActivity {

    private static final String DEFAULT_PACKAGES =
            "com.android.mms,com.google.android.apps.messaging,com.whatsapp,"
                    + "com.android.dialer,com.google.android.dialer,com.android.email,"
                    + "com.google.android.gm,org.telegram.messenger,org.thoughtcrime.securesms,"
                    + "com.discord,com.snapchat.android";

    private AllowedAppsAdapter mAdapter;
    private final Set<String> mSelected = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.inbox_ai_allowed_apps);
        setTitle(R.string.inbox_ai_allowed_apps_title);
        if (getActionBar() != null) {
            getActionBar().setDisplayHomeAsUpEnabled(true);
        }
        mSelected.addAll(readSelectedPackages());
        mAdapter = new AllowedAppsAdapter(this);
        setListAdapter(mAdapter);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.inbox_ai_allowed_apps, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        }
        if (id == R.id.inbox_ai_allowed_apps_save) {
            saveSelection();
            setResult(RESULT_OK);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onListItemClick(android.widget.ListView l, View v, int position, long id) {
        AllowedApp app = mAdapter.getItem(position);
        if (app == null) {
            return;
        }
        CheckBox box = v.findViewById(R.id.inbox_ai_allowed_app_check);
        boolean checked = !mSelected.contains(app.packageName);
        if (checked) {
            mSelected.add(app.packageName);
        } else {
            mSelected.remove(app.packageName);
        }
        if (box != null) {
            box.setChecked(checked);
        }
    }

    private Set<String> readSelectedPackages() {
        Set<String> out = new HashSet<>();
        String raw = Settings.System.getString(getContentResolver(),
                InboxAiSettings.KEY_PACKAGE_ALLOWLIST);
        if (TextUtils.isEmpty(raw)) {
            raw = DEFAULT_PACKAGES;
        }
        for (String part : raw.split("[,\\s]+")) {
            String pkg = part.trim().toLowerCase(Locale.US);
            if (!pkg.isEmpty()) {
                out.add(pkg);
            }
        }
        return out;
    }

    private void saveSelection() {
        StringBuilder sb = new StringBuilder();
        List<String> sorted = new ArrayList<>(mSelected);
        Collections.sort(sorted);
        for (String pkg : sorted) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(pkg);
        }
        try {
            Settings.System.putString(getContentResolver(),
                    InboxAiSettings.KEY_PACKAGE_ALLOWLIST, sb.toString());
            Settings.System.putInt(getContentResolver(),
                    InboxAiSettings.KEY_ALLOWLIST_ENABLED, 1);
        } catch (SecurityException | IllegalArgumentException e) {
            android.util.Log.w("InboxAiAllowedApps", "Could not write allowlist", e);
        }
        InboxAiSettingsNotify.ping(this);
    }

    private static final class AllowedApp {
        final ApplicationInfo info;
        final CharSequence label;
        final String packageName;

        AllowedApp(ApplicationInfo info, CharSequence label, String packageName) {
            this.info = info;
            this.label = label;
            this.packageName = packageName;
        }
    }

    private final class AllowedAppsAdapter extends ArrayAdapter<AllowedApp> {
        private final LayoutInflater mInflater;
        private final PackageManager mPm;

        AllowedAppsAdapter(Context context) {
            super(context, 0);
            mInflater = LayoutInflater.from(context);
            mPm = context.getPackageManager();
            List<AllowedApp> apps = loadApps();
            Collator collator = Collator.getInstance(Locale.getDefault());
            Collections.sort(apps, (a, b) -> collator.compare(a.label, b.label));
            addAll(apps);
        }

        private List<AllowedApp> loadApps() {
            Set<String> defaults = new HashSet<>();
            for (String part : DEFAULT_PACKAGES.split(",")) {
                defaults.add(part.trim().toLowerCase(Locale.US));
            }
            Set<String> seen = new HashSet<>();
            List<AllowedApp> apps = new ArrayList<>();
            for (ApplicationInfo info : mPm.getInstalledApplications(0)) {
                if (info == null || TextUtils.isEmpty(info.packageName)) {
                    continue;
                }
                String pkg = info.packageName.toLowerCase(Locale.US);
                if (seen.contains(pkg) || InboxAiSettings.PACKAGE_NAME.equals(pkg)) {
                    continue;
                }
                Intent launch = mPm.getLaunchIntentForPackage(info.packageName);
                boolean defaultMessaging = defaults.contains(pkg);
                if (launch == null && !defaultMessaging && !mSelected.contains(pkg)) {
                    continue;
                }
                CharSequence label = mPm.getApplicationLabel(info);
                apps.add(new AllowedApp(info, label, pkg));
                seen.add(pkg);
            }
            return apps;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View row = convertView;
            if (row == null) {
                row = mInflater.inflate(R.layout.inbox_ai_allowed_app_row, parent, false);
            }
            AllowedApp app = getItem(position);
            if (app == null) {
                return row;
            }
            CheckBox box = row.findViewById(R.id.inbox_ai_allowed_app_check);
            ImageView icon = row.findViewById(R.id.inbox_ai_allowed_app_icon);
            TextView label = row.findViewById(R.id.inbox_ai_allowed_app_label);
            TextView pkg = row.findViewById(R.id.inbox_ai_allowed_app_package);
            if (box != null) {
                box.setOnCheckedChangeListener(null);
                box.setChecked(mSelected.contains(app.packageName));
                // Row click handles toggle — avoid double-fire FCs from nested listeners.
                box.setClickable(false);
                box.setFocusable(false);
            }
            if (icon != null) {
                try {
                    icon.setImageDrawable(app.info.loadIcon(mPm));
                } catch (RuntimeException e) {
                    icon.setImageDrawable(mPm.getDefaultActivityIcon());
                }
            }
            if (label != null) {
                label.setText(app.label);
            }
            if (pkg != null) {
                pkg.setText(app.packageName);
            }
            return row;
        }
    }
}
