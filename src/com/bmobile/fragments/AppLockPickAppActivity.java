/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.app.ListActivity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import com.android.settings.R;
import com.android.settings.development.AppViewHolder;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Picker for adding an installed app to private page lock. */
public class AppLockPickAppActivity extends ListActivity {

    public static final String EXTRA_PAGE_ID = "app_lock_page_id";
    public static final String EXTRA_PACKAGE_NAME = "app_lock_package_name";
    public static final String EXTRA_APP_LABEL = "app_lock_app_label";

    private static final String[] EXCLUDED_PACKAGES = {
            "com.android.systemui",
    };

    private AppListAdapter mAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle(R.string.app_lock_add_installed_app_title);
        if (getActionBar() != null) {
            getActionBar().setDisplayHomeAsUpEnabled(true);
        }
        mAdapter = new AppListAdapter(this);
        if (mAdapter.getCount() == 0) {
            setResult(RESULT_CANCELED);
            finish();
            return;
        }
        setListAdapter(mAdapter);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            setResult(RESULT_CANCELED);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onListItemClick(ListView list, View view, int position, long id) {
        LaunchableApp app = mAdapter.getItem(position);
        if (app == null || app.pageId == null) {
            return;
        }
        Intent result = new Intent();
        result.putExtra(EXTRA_PAGE_ID, app.pageId);
        result.putExtra(EXTRA_PACKAGE_NAME, app.packageName);
        result.putExtra(EXTRA_APP_LABEL, app.label);
        setResult(RESULT_OK, result);
        finish();
    }

    private static final class LaunchableApp {
        final ApplicationInfo info;
        final CharSequence label;
        final String packageName;
        final String pageId;

        LaunchableApp(ApplicationInfo info, CharSequence label, String packageName,
                String pageId) {
            this.info = info;
            this.label = label;
            this.packageName = packageName;
            this.pageId = pageId;
        }
    }

    private final class AppListAdapter extends ArrayAdapter<LaunchableApp> {
        private final LayoutInflater mInflater;

        AppListAdapter(Context context) {
            super(context, 0);
            mInflater = LayoutInflater.from(context);
            PackageManager pm = context.getPackageManager();
            AppLockHelper helper = AppLockHelper.get(context);
            List<LaunchableApp> apps = new ArrayList<>();

            for (ApplicationInfo info : pm.getInstalledApplications(0)) {
                if (isExcludedPackage(info.packageName)) {
                    continue;
                }
                Intent launch = pm.getLaunchIntentForPackage(info.packageName);
                if (launch == null || launch.getComponent() == null) {
                    continue;
                }
                String pageId = launch.getComponent().getClassName();
                if (AppLockPageRegistry.containsPageId(pageId)) {
                    continue;
                }
                if (helper != null && (helper.isPageProtected(pageId)
                        || helper.hasCustomAppEntry(pageId))) {
                    continue;
                }
                CharSequence label = info.loadLabel(pm);
                apps.add(new LaunchableApp(info, label, info.packageName, pageId));
            }

            Collections.sort(apps, LABEL_COMPARATOR);
            addAll(apps);
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            AppViewHolder holder = AppViewHolder.createOrRecycle(mInflater, convertView);
            View row = holder.rootView;
            LaunchableApp app = getItem(position);
            holder.appName.setText(app.label);
            holder.appIcon.setImageDrawable(app.info.loadIcon(getPackageManager()));
            holder.summary.setText(app.packageName);
            holder.disabled.setVisibility(View.GONE);
            holder.widget.setVisibility(View.GONE);
            return row;
        }
    }

    private static boolean isExcludedPackage(String packageName) {
        for (String excluded : EXCLUDED_PACKAGES) {
            if (excluded.equals(packageName)) {
                return true;
            }
        }
        return false;
    }

    private static final Comparator<LaunchableApp> LABEL_COMPARATOR = (a, b) ->
            Collator.getInstance().compare(a.label.toString(), b.label.toString());
}
