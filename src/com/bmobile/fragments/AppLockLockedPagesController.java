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

/** Builds and manages per-page lock toggles under Protected pages. */
public class AppLockLockedPagesController extends BasePreferenceController {

    private static final String CATEGORY_KEY = "app_lock_locked_pages_category";
    private static final String CUSTOM_CATEGORY_KEY = "app_lock_custom_apps_category";
    private static final String EMPTY_KEY = "app_lock_locked_pages_empty";
    private static final String CUSTOM_KEY_PREFIX = "app_lock_custom_app_";

    private PreferenceScreen mScreen;

    public AppLockLockedPagesController(Context context) {
        super(context, CATEGORY_KEY);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        ensureScreen(screen);
        rebuildProtectedPages();
    }

    @Override
    public void updateState(Preference preference) {
        if (mScreen == null && preference != null && preference.getPreferenceManager() != null) {
            mScreen = preference.getPreferenceManager().getPreferenceScreen();
        }
        rebuildProtectedPages();
    }

    /** Refreshes the protected-pages list (catalog + user-picked apps). */
    public void refreshProtectedPages() {
        rebuildProtectedPages();
    }

    private void ensureScreen(PreferenceScreen screen) {
        mScreen = screen;
    }

    private void rebuildProtectedPages() {
        if (mScreen == null) {
            return;
        }
        PreferenceCategory catalogCategory = mScreen.findPreference(CATEGORY_KEY);
        if (catalogCategory == null) {
            return;
        }

        PreferenceCategory customCategory = ensureCustomAppsCategory(catalogCategory);

        Preference empty = mScreen.findPreference(EMPTY_KEY);
        if (empty != null) {
            empty.setVisible(false);
        }

        int order = 0;
        for (AppLockPageRegistry.Entry entry : AppLockPageRegistry.getEntries()) {
            SwitchPreference switchPref = ensureCatalogSwitch(catalogCategory, mScreen, entry);
            switchPref.setOrder(order++);
            updateSwitchState(switchPref, entry.pageId);
        }
        refreshCustomAppSwitches(customCategory, 0);
    }

    private PreferenceCategory ensureCustomAppsCategory(PreferenceCategory catalogCategory) {
        PreferenceCategory customCategory = mScreen.findPreference(CUSTOM_CATEGORY_KEY);
        if (customCategory == null) {
            customCategory = new PreferenceCategory(mContext);
            customCategory.setKey(CUSTOM_CATEGORY_KEY);
            customCategory.setTitle(R.string.app_lock_custom_apps_category);
            customCategory.setOrder(catalogCategory.getOrder() + 1);
            mScreen.addPreference(customCategory);
        }
        List<AppLockCustomApp> customApps = AppLockHelper.get(mContext) != null
                ? collectCustomApps(AppLockHelper.get(mContext))
                : Collections.emptyList();
        customCategory.setVisible(!customApps.isEmpty());
        return customCategory;
    }

    private SwitchPreference ensureCatalogSwitch(PreferenceCategory category,
            PreferenceScreen screen, AppLockPageRegistry.Entry entry) {
        SwitchPreference switchPref = screen.findPreference(entry.preferenceKey);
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
        return switchPref;
    }

    private void refreshCustomAppSwitches(PreferenceCategory customCategory, int startOrder) {
        AppLockHelper helper = AppLockHelper.get(mContext);
        Set<String> activeKeys = new HashSet<>();
        int order = startOrder;

        if (helper != null) {
            List<AppLockCustomApp> customApps = collectCustomApps(helper);
            customCategory.setVisible(!customApps.isEmpty());
            for (AppLockCustomApp app : customApps) {
                final String pageId = app.pageId;
                String key = customKeyFor(app.packageName);
                activeKeys.add(key);
                SwitchPreference switchPref = customCategory.findPreference(key);
                if (switchPref == null) {
                    switchPref = new SwitchPreference(mContext);
                    switchPref.setKey(key);
                    switchPref.setPersistent(false);
                    customCategory.addPreference(switchPref);
                }
                switchPref.setOnPreferenceChangeListener((preference, newValue) ->
                        onCustomPageToggled(pageId, (boolean) newValue));
                switchPref.setOrder(order++);
                switchPref.setTitle(app.label);
                switchPref.setSummary(app.packageName);
                updateSwitchState(switchPref, pageId);
            }
        } else {
            customCategory.setVisible(false);
        }

        for (int i = customCategory.getPreferenceCount() - 1; i >= 0; i--) {
            Preference pref = customCategory.getPreference(i);
            String key = pref.getKey();
            if (key != null && key.startsWith(CUSTOM_KEY_PREFIX) && !activeKeys.contains(key)) {
                customCategory.removePreference(pref);
            }
        }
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
        return onCustomPageToggled(pageId, checked);
    }

    private boolean onCustomPageToggled(String pageId, boolean checked) {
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
}
