/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.content.Context;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import android.app.applock.AppLockCustomApp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Builds always-protected labels and optional page toggles. */
public class AppLockLockedPagesController extends BasePreferenceController {

    private static final String ALWAYS_CATEGORY_KEY = "app_lock_always_protected_category";
    private static final String OPTIONAL_CATEGORY_KEY = "app_lock_optional_pages_category";
    private static final String CUSTOM_CATEGORY_KEY = "app_lock_custom_apps_category";
    private static final String ALWAYS_KEY_PREFIX = "app_lock_always_";
    private static final String CUSTOM_KEY_PREFIX = "app_lock_custom_app_";

    private PreferenceScreen mScreen;

    public AppLockLockedPagesController(Context context) {
        super(context, ALWAYS_CATEGORY_KEY);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mScreen = screen;
        rebuildProtectedPages();
    }

    @Override
    public void updateState(Preference preference) {
        if (mScreen == null && preference != null && preference.getPreferenceManager() != null) {
            mScreen = preference.getPreferenceManager().getPreferenceScreen();
        }
        rebuildProtectedPages();
    }

    /** Refreshes always-protected labels and optional toggles. */
    public void refreshProtectedPages() {
        rebuildProtectedPages();
    }

    private void rebuildProtectedPages() {
        if (mScreen == null) {
            return;
        }
        AppLockHelper helper = AppLockHelper.get(mContext);
        boolean ready = helper != null && helper.isPasswordSet();

        rebuildAlwaysProtected(mScreen.findPreference(ALWAYS_CATEGORY_KEY), ready);
        rebuildOptionalPages(mScreen.findPreference(OPTIONAL_CATEGORY_KEY), ready);
        rebuildCustomApps(mScreen.findPreference(CUSTOM_CATEGORY_KEY), ready);
    }

    private void rebuildAlwaysProtected(PreferenceCategory category, boolean ready) {
        if (category == null) {
            return;
        }
        category.setVisible(ready);
        if (!ready) {
            clearDynamicChildren(category, ALWAYS_KEY_PREFIX);
            return;
        }

        int order = 0;
        Set<String> activeKeys = new HashSet<>();
        for (MasterLockPages.DisplayEntry entry : MasterLockPages.getDisplayEntries()) {
            String key = ALWAYS_KEY_PREFIX + entry.pageId.replace('.', '_');
            activeKeys.add(key);
            Preference row = category.findPreference(key);
            if (row == null) {
                row = new Preference(mContext);
                row.setKey(key);
                row.setSelectable(false);
                row.setPersistent(false);
                category.addPreference(row);
            }
            row.setOrder(order++);
            row.setTitle(entry.titleRes);
            row.setSummary(R.string.app_lock_always_protected_item_summary);
            row.setIcon(R.drawable.ic_lock);
        }
        removeStaleChildren(category, ALWAYS_KEY_PREFIX, activeKeys);
    }

    private void rebuildOptionalPages(PreferenceCategory category, boolean ready) {
        if (category == null) {
            return;
        }
        category.setVisible(ready);
        if (!ready) {
            clearDynamicChildren(category, "app_lock_page_");
            return;
        }

        int order = 0;
        Set<String> activeKeys = new HashSet<>();
        for (AppLockPageRegistry.Entry entry : AppLockPageRegistry.getEntries()) {
            activeKeys.add(entry.preferenceKey);
            SwitchPreference switchPref = category.findPreference(entry.preferenceKey);
            if (switchPref == null) {
                switchPref = new SwitchPreference(mContext);
                switchPref.setKey(entry.preferenceKey);
                switchPref.setTitle(entry.titleRes);
                switchPref.setSummary(entry.summaryRes);
                switchPref.setPersistent(false);
                switchPref.setOnPreferenceChangeListener((preference, newValue) ->
                        onPageToggled(entry.pageId, (boolean) newValue));
                category.addPreference(switchPref);
            }
            switchPref.setOrder(order++);
            updateSwitchState(switchPref, entry.pageId);
        }
        removeStaleChildren(category, "app_lock_page_", activeKeys);
    }

    private void rebuildCustomApps(PreferenceCategory category, boolean ready) {
        if (category == null) {
            return;
        }
        if (!ready) {
            category.setVisible(false);
            clearDynamicChildren(category, CUSTOM_KEY_PREFIX);
            return;
        }

        AppLockHelper helper = AppLockHelper.get(mContext);
        Set<String> activeKeys = new HashSet<>();
        int order = 0;

        if (helper != null) {
            List<AppLockCustomApp> customApps = collectCustomApps(helper);
            category.setVisible(!customApps.isEmpty());
            for (AppLockCustomApp app : customApps) {
                final String pageId = app.pageId;
                String key = customKeyFor(app.packageName);
                activeKeys.add(key);
                SwitchPreference switchPref = category.findPreference(key);
                if (switchPref == null) {
                    switchPref = new SwitchPreference(mContext);
                    switchPref.setKey(key);
                    switchPref.setPersistent(false);
                    category.addPreference(switchPref);
                }
                switchPref.setOnPreferenceChangeListener((preference, newValue) ->
                        onPageToggled(pageId, (boolean) newValue));
                switchPref.setOrder(order++);
                switchPref.setTitle(app.label);
                switchPref.setSummary(app.packageName);
                updateSwitchState(switchPref, pageId);
            }
        } else {
            category.setVisible(false);
        }

        removeStaleChildren(category, CUSTOM_KEY_PREFIX, activeKeys);
    }

    private List<AppLockCustomApp> collectCustomApps(AppLockHelper helper) {
        List<AppLockCustomApp> apps = new ArrayList<>();
        Set<String> seenPageIds = new HashSet<>();

        AppLockCustomApp[] stored = helper.getCustomLockedApps();
        if (stored != null) {
            for (AppLockCustomApp app : stored) {
                if (app == null || app.pageId == null) {
                    continue;
                }
                apps.add(app);
                seenPageIds.add(app.pageId);
            }
        }

        String[] lockedPages = helper.getLockedPages();
        if (lockedPages == null) {
            return apps;
        }
        for (String pageId : lockedPages) {
            if (seenPageIds.contains(pageId) || AppLockPageRegistry.containsPageId(pageId)) {
                continue;
            }
            AppLockCustomApp resolved = AppLockAppResolver.resolve(mContext, pageId);
            if (resolved == null) {
                continue;
            }
            apps.add(resolved);
            seenPageIds.add(pageId);
            if (!helper.hasCustomAppEntry(pageId)) {
                helper.addCustomLockedApp(resolved.pageId, resolved.packageName, resolved.label);
            }
        }
        return apps;
    }

    private static String customKeyFor(String packageName) {
        return CUSTOM_KEY_PREFIX + packageName.replace('.', '_');
    }

    private void updateSwitchState(SwitchPreference preference, String pageId) {
        AppLockHelper helper = AppLockHelper.get(mContext);
        if (helper == null) {
            preference.setEnabled(false);
            preference.setChecked(false);
            preference.setSummary(R.string.app_lock_service_unavailable);
            return;
        }
        if (!helper.isPasswordSet()) {
            preference.setEnabled(false);
            preference.setChecked(false);
            return;
        }
        preference.setEnabled(true);
        preference.setChecked(helper.isPageProtected(pageId));
    }

    private boolean onPageToggled(String pageId, boolean checked) {
        if (!checked && MasterLockPages.isMandatory(pageId)) {
            return false;
        }
        AppLockHelper helper = AppLockHelper.get(mContext);
        if (helper == null) {
            Toast.makeText(mContext, R.string.app_lock_service_unavailable, Toast.LENGTH_LONG)
                    .show();
            return false;
        }
        if (!helper.isPasswordSet()) {
            Toast.makeText(mContext, R.string.app_lock_set_password_title, Toast.LENGTH_SHORT)
                    .show();
            return false;
        }
        if (checked) {
            if (helper.hasCustomAppEntry(pageId)) {
                helper.addLockedPage(pageId);
            } else {
                AppLockCustomApp resolved = AppLockAppResolver.resolve(mContext, pageId);
                if (resolved != null) {
                    helper.addCustomLockedApp(resolved.pageId, resolved.packageName,
                            resolved.label);
                } else {
                    helper.addLockedPage(pageId);
                }
            }
        } else {
            helper.removeLockedPage(pageId);
        }
        return true;
    }

    private static void removeStaleChildren(PreferenceCategory category, String keyPrefix,
            Set<String> activeKeys) {
        for (int i = category.getPreferenceCount() - 1; i >= 0; i--) {
            Preference pref = category.getPreference(i);
            String key = pref.getKey();
            if (key != null && key.startsWith(keyPrefix) && !activeKeys.contains(key)) {
                category.removePreference(pref);
            }
        }
    }

    private static void clearDynamicChildren(PreferenceCategory category, String keyPrefix) {
        for (int i = category.getPreferenceCount() - 1; i >= 0; i--) {
            Preference pref = category.getPreference(i);
            String key = pref.getKey();
            if (key != null && key.startsWith(keyPrefix)) {
                category.removePreference(pref);
            }
        }
    }
}
