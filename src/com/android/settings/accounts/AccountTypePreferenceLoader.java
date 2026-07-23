/*

 * Copyright (C) 2017 The Android Open Source Project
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

package com.android.settings.accounts;

import android.accounts.Account;
import android.accounts.AuthenticatorDescription;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.content.res.Resources.Theme;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.collection.ArraySet;
import androidx.preference.Preference;
import androidx.preference.Preference.OnPreferenceClickListener;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.location.LocationSettings;
import com.android.settings.utils.LocalClassLoaderContextThemeWrapper;
import com.android.settingslib.accounts.AuthenticatorHelper;
import com.android.settingslib.core.instrumentation.Instrumentable;

import java.util.Set;

/**
 * Class to load the preference screen to be added to the settings page for the specific account
 * type as specified in the account-authenticator.
 */
public class AccountTypePreferenceLoader {

    private static final String TAG = "AccountTypePrefLoader";
    private static final String ACCOUNT_KEY = "account"; // to pass to auth settings
    // Action name for the broadcast intent when the Google account preferences page is launching
    // the location settings.
    private static final String LAUNCHING_LOCATION_SETTINGS =
        "com.android.settings.accounts.LAUNCHING_LOCATION_SETTINGS";

    /**
     * microG registers Google account preference rows that target
     * {@code org.microg.gms.accountsettings.ui.MainActivity} with {@code exported=false}.
     * Settings cannot start that activity, so the rows appear dead. Route through the exported
     * {@code LoaderActivity} browse entry instead (same pattern Google apps use).
     */
    private static final String GMS_PACKAGE = "com.google.android.gms";
    private static final String MICROG_ACCOUNT_SETTINGS_LOADER =
            "org.microg.gms.accountsettings.ui.LoaderActivity";
    private static final String ACTION_GMS_ACCOUNT_BROWSE_SETTINGS =
            "com.google.android.gms.accountsettings.action.BROWSE_SETTINGS";
    private static final String ACTION_GMS_ACCOUNT_SECURITY_SETTINGS =
            "com.google.android.gms.accountsettings.SECURITY_SETTINGS";
    private static final String ACTION_GMS_ACCOUNT_PRIVACY_SETTINGS =
            "com.google.android.gms.accountsettings.PRIVACY_SETTINGS";
    private static final String ACTION_GMS_ACCOUNT_PREFERENCES_SETTINGS =
            "com.google.android.gms.accountsettings.ACCOUNT_PREFERENCES_SETTINGS";
    private static final String ACTION_GMS_MY_ACCOUNT =
            "com.google.android.gms.accountsettings.MY_ACCOUNT";
    private static final String EXTRA_GMS_ACCOUNT_NAME = "extra.accountName";
    private static final String EXTRA_GMS_SCREEN_ID = "extra.screenId";
    /** Browsable microG account-settings home screen (allowed by LoaderActivity). */
    private static final int MICROG_ACCOUNT_SETTINGS_HOME_SCREEN_ID = 1;

    private AuthenticatorHelper mAuthenticatorHelper;
    private UserHandle mUserHandle;
    private PreferenceFragmentCompat mFragment;

    public AccountTypePreferenceLoader(PreferenceFragmentCompat fragment,
            AuthenticatorHelper authenticatorHelper, UserHandle userHandle) {
        mFragment = fragment;
        mAuthenticatorHelper = authenticatorHelper;
        mUserHandle = userHandle;
    }

    /**
     * Gets the preferences.xml file associated with a particular account type.
     * @param accountType the type of account
     * @return a PreferenceScreen inflated from accountPreferenceId.
     */
    public PreferenceScreen addPreferencesForType(final String accountType,
            PreferenceScreen parent) {
        PreferenceScreen prefs = null;
        if (mAuthenticatorHelper.containsAccountType(accountType)) {
            AuthenticatorDescription desc = null;
            try {
                desc = mAuthenticatorHelper.getAccountTypeDescription(accountType);
                if (desc != null && desc.accountPreferencesId != 0) {
                    Set<String> fragmentAllowList = generateFragmentAllowlist(parent);
                    // Load the context of the target package, then apply the
                    // base Settings theme (no references to local resources)
                    // and create a context theme wrapper so that we get the
                    // correct text colors. Control colors will still be wrong,
                    // but there's not much we can do about it since we can't
                    // reference local color resources.
                    final Context targetCtx = mFragment.getActivity().createPackageContextAsUser(
                            desc.packageName, 0, mUserHandle);
                    final Theme baseTheme = mFragment.getResources().newTheme();
                    baseTheme.applyStyle(
                            com.android.settingslib.widget.theme.R.style.Theme_SettingsBase, true);
                    final Context themedCtx =
                            new LocalClassLoaderContextThemeWrapper(getClass(), targetCtx, 0);
                    themedCtx.getTheme().setTo(baseTheme);
                    prefs = mFragment.getPreferenceManager().inflateFromResource(themedCtx,
                            desc.accountPreferencesId, parent);
                    // Ignore Fragments provided dynamically, as these are coming from external
                    // applications which must not have access to internal Settings' fragments.
                    // These preferences are rendered into Settings, so they also won't have access
                    // to their own Fragments, meaning there is no acceptable usage of
                    // android:fragment here.
                    filterBlockedFragments(prefs, fragmentAllowList);
                }
            } catch (PackageManager.NameNotFoundException e) {
                Log.w(TAG, "Couldn't load preferences.xml file from " + desc.packageName);
            } catch (Resources.NotFoundException e) {
                Log.w(TAG, "Couldn't load preferences.xml file from " + desc.packageName);
            }
        }
        return prefs;
    }

    /**
     * Recursively filters through the preference list provided by GoogleLoginService.
     *
     * This method removes all the invalid intent from the list, adds account name as extra into the
     * intent, and hack the location settings to start it as a fragment.
     */
    public void updatePreferenceIntents(PreferenceGroup prefs, final String acccountType,
            Account account) {
        final PackageManager pm = mFragment.getActivity().getPackageManager();
        for (int i = 0; i < prefs.getPreferenceCount(); ) {
            Preference pref = prefs.getPreference(i);
            // Nested PreferenceScreens that launch activities (microG k2/k3/k4) must not be
            // walked as groups — PreferenceScreen.onClick() no-ops when an intent is set, and
            // foreign layouts break adaptive-card taps. Flatten them to plain Preferences.
            if (pref instanceof PreferenceGroup
                    && !shouldFlattenMicrogAccountSettingsRow(pref, account)) {
                updatePreferenceIntents((PreferenceGroup) pref, acccountType, account);
            }
            Intent intent = pref.getIntent();
            if (shouldFlattenMicrogAccountSettingsRow(pref, account)) {
                // microG ships three rows that all open the same myaccount home — keep one.
                if (!isPrimaryMicrogAccountSettingsRow(pref)) {
                    prefs.removePreference(pref);
                    continue;
                }
                Preference replacement = createMicrogAccountSettingsPreference(
                        pref, account, acccountType, pm);
                if (replacement == null) {
                    prefs.removePreference(pref);
                    continue;
                }
                final int order = pref.getOrder();
                prefs.removePreference(pref);
                replacement.setOrder(order);
                prefs.addPreference(replacement);
                i++;
                continue;
            }
            if (intent != null) {
                // Hack. Launch "Location" as fragment instead of as activity.
                //
                // When "Location" is launched as activity via Intent, there's no "Up" button at the
                // top left, and if there's another running instance of "Location" activity, the
                // back stack would usually point to some other place so the user won't be able to
                // go back to the previous page by "back" key. Using fragment is a much easier
                // solution to those problems.
                //
                // If we set Intent to null and assign a fragment to the PreferenceScreen item here,
                // in order to make it work as expected, we still need to modify the container
                // PreferenceActivity, override onPreferenceStartFragment() and call
                // startPreferencePanel() there. In order to inject the title string there, more
                // dirty further hack is still needed. It's much easier and cleaner to listen to
                // preference click event here directly.
                if (TextUtils.equals(intent.getAction(),
                        android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS)) {
                    // The OnPreferenceClickListener overrides the click event completely. No intent
                    // will get fired.
                    pref.setOnPreferenceClickListener(new FragmentStarter(
                        LocationSettings.class.getName(), R.string.location_settings_title));
                } else {
                    intent = maybeRewriteMicrogAccountSettingsIntent(intent, account);
                    pref.setIntent(intent);
                    ResolveInfo ri = pm.resolveActivityAsUser(intent,
                        PackageManager.MATCH_DEFAULT_ONLY, mUserHandle.getIdentifier());
                    if (ri == null) {
                        prefs.removePreference(pref);
                        continue;
                    }
                    intent.putExtra(ACCOUNT_KEY, account);
                    // NEW_TASK puts microG accountsettings WebView in another task so Settings
                    // stays on top and taps look dead. Keep same-task for rewritten browse intents.
                    if (isRewrittenMicrogAccountSettingsIntent(intent)) {
                        intent.setFlags(intent.getFlags() & ~Intent.FLAG_ACTIVITY_NEW_TASK);
                    } else {
                        intent.setFlags(intent.getFlags() | Intent.FLAG_ACTIVITY_NEW_TASK);
                    }
                    pref.setOnPreferenceClickListener(
                            createAuthenticatorLaunchListener(pm, acccountType));
                }
            }
            i++;
        }
    }

    /**
     * microG registers Sign-in / Privacy / Account prefs as nested PreferenceScreens with intents.
     * Those rows keep GmsCore layout resource IDs Settings cannot resolve, so adaptive-card touch
     * forwarding never binds and taps appear dead.
     */
    private boolean shouldFlattenMicrogAccountSettingsRow(
            @Nullable Preference pref, @Nullable Account account) {
        if (pref == null || account == null) {
            return false;
        }
        if (!(pref instanceof PreferenceScreen)) {
            return false;
        }
        final Intent intent = pref.getIntent();
        if (intent != null && isMicrogAccountSettingsAction(intent.getAction())) {
            return isGmsAuthenticator(account);
        }
        // Keys from microG preferences_auth.xml (k2/k3/k4).
        final String key = pref.getKey();
        return isGmsAuthenticator(account)
                && (TextUtils.equals(key, "k2")
                || TextUtils.equals(key, "k3")
                || TextUtils.equals(key, "k4"));
    }

    /**
     * Keep only Sign-in &amp; security (k2 / SECURITY_SETTINGS). Drop Privacy and Account
     * preferences rows — with microG they open the same myaccount home screen.
     */
    private static boolean isPrimaryMicrogAccountSettingsRow(@NonNull Preference pref) {
        if (TextUtils.equals(pref.getKey(), "k2")) {
            return true;
        }
        final Intent intent = pref.getIntent();
        return intent != null
                && TextUtils.equals(intent.getAction(), ACTION_GMS_ACCOUNT_SECURITY_SETTINGS);
    }

    private boolean isGmsAuthenticator(@NonNull Account account) {
        AuthenticatorDescription desc =
                mAuthenticatorHelper.getAccountTypeDescription(account.type);
        return desc != null && TextUtils.equals(desc.packageName, GMS_PACKAGE);
    }

    @Nullable
    private Preference createMicrogAccountSettingsPreference(
            @NonNull Preference old,
            @NonNull Account account,
            @NonNull String accountType,
            @NonNull PackageManager pm) {
        Intent launch = buildMicrogAccountSettingsBrowseIntent(account);
        ResolveInfo ri = pm.resolveActivityAsUser(launch,
                PackageManager.MATCH_DEFAULT_ONLY, mUserHandle.getIdentifier());
        if (ri == null) {
            Log.w(TAG, "No resolve info for microG account settings browse intent");
            return null;
        }
        launch.putExtra(ACCOUNT_KEY, account);
        launch.setFlags(launch.getFlags() & ~Intent.FLAG_ACTIVITY_NEW_TASK);

        final Context prefContext = mFragment.getPreferenceManager().getContext();
        Preference pref = new Preference(prefContext);
        pref.setKey("microg_manage_google_account");
        pref.setTitle(R.string.microg_manage_google_account_title);
        pref.setSummary(old.getSummary());
        pref.setIcon(old.getIcon());
        pref.setEnabled(old.isEnabled());
        pref.setSelectable(true);
        // Drop foreign GmsCore layout IDs so Settings adaptive cards can style + bind clicks.
        pref.setLayoutResource(androidx.preference.R.layout.preference);
        pref.setIntent(launch);
        pref.setOnPreferenceClickListener(createAuthenticatorLaunchListener(pm, accountType));
        Log.i(TAG, "Collapsed microG account settings rows -> single Manage Google Account"
                + " (from key=" + old.getKey() + ")");
        return pref;
    }

    @NonNull
    private Intent buildMicrogAccountSettingsBrowseIntent(@NonNull Account account) {
        final Intent rewritten = new Intent(ACTION_GMS_ACCOUNT_BROWSE_SETTINGS);
        rewritten.setComponent(new ComponentName(GMS_PACKAGE, MICROG_ACCOUNT_SETTINGS_LOADER));
        rewritten.putExtra(EXTRA_GMS_ACCOUNT_NAME, account.name);
        rewritten.putExtra(EXTRA_GMS_SCREEN_ID, MICROG_ACCOUNT_SETTINGS_HOME_SCREEN_ID);
        return rewritten;
    }

    @NonNull
    private OnPreferenceClickListener createAuthenticatorLaunchListener(
            @NonNull PackageManager pm, @NonNull String accountType) {
        return preference -> {
            Intent prefIntent = preference.getIntent();
            if (prefIntent == null) {
                Log.e(TAG, "Authenticator preference click with null intent key="
                        + preference.getKey());
                return true;
            }
            Log.i(TAG, "Launching authenticator intent key=" + preference.getKey()
                    + " intent=" + prefIntent);
            /*
             * Check the intent to see if it resolves to a exported=false
             * activity that doesn't share a uid with the authenticator.
             *
             * Otherwise the intent is considered unsafe in that it will be
             * exploiting the fact that settings has system privileges.
             */
            if (isSafeIntent(pm, prefIntent, accountType)) {
                // Explicitly set an empty ClipData to ensure that we don't offer to
                // promote any Uris contained inside for granting purposes
                prefIntent.setClipData(ClipData.newPlainText(null, null));
                // Keep microG accountsettings in the same task as Settings.
                if (isRewrittenMicrogAccountSettingsIntent(prefIntent)) {
                    prefIntent.setFlags(
                            prefIntent.getFlags() & ~Intent.FLAG_ACTIVITY_NEW_TASK);
                }
                try {
                    mFragment.getActivity().startActivityAsUser(prefIntent, mUserHandle);
                } catch (RuntimeException e) {
                    Log.e(TAG, "Failed to launch authenticator intent: " + prefIntent, e);
                }
            } else {
                Log.e(TAG,
                        "Refusing to launch authenticator intent because "
                                + "it exploits Settings permissions: "
                                + prefIntent);
            }
            return true;
        };
    }

    /**
     * Rewrites microG Google-account preference intents that target a non-exported activity so
     * Settings can open account security/privacy/preferences UI.
     */
    @VisibleForTesting
    Intent maybeRewriteMicrogAccountSettingsIntent(Intent original, Account account) {
        if (original == null || account == null) {
            return original;
        }
        final String action = original.getAction();
        if (!isMicrogAccountSettingsAction(action)) {
            return original;
        }
        // Only rewrite when the authenticator is GmsCore/microG.
        if (!isGmsAuthenticator(account)) {
            return original;
        }
        final Intent rewritten = buildMicrogAccountSettingsBrowseIntent(account);
        if (original.getExtras() != null) {
            rewritten.putExtras(original.getExtras());
            // Ensure browse extras win over anything copied above.
            rewritten.putExtra(EXTRA_GMS_ACCOUNT_NAME, account.name);
            rewritten.putExtra(EXTRA_GMS_SCREEN_ID, MICROG_ACCOUNT_SETTINGS_HOME_SCREEN_ID);
        }
        Log.i(TAG, "Rewrote microG account settings intent " + action + " -> "
                + ACTION_GMS_ACCOUNT_BROWSE_SETTINGS);
        return rewritten;
    }

    private static boolean isMicrogAccountSettingsAction(@Nullable String action) {
        return TextUtils.equals(action, ACTION_GMS_ACCOUNT_SECURITY_SETTINGS)
                || TextUtils.equals(action, ACTION_GMS_ACCOUNT_PRIVACY_SETTINGS)
                || TextUtils.equals(action, ACTION_GMS_ACCOUNT_PREFERENCES_SETTINGS)
                || TextUtils.equals(action, ACTION_GMS_MY_ACCOUNT);
    }

    private static boolean isRewrittenMicrogAccountSettingsIntent(@Nullable Intent intent) {
        if (intent == null) {
            return false;
        }
        if (!TextUtils.equals(intent.getAction(), ACTION_GMS_ACCOUNT_BROWSE_SETTINGS)) {
            return false;
        }
        final ComponentName component = intent.getComponent();
        return component != null
                && TextUtils.equals(component.getPackageName(), GMS_PACKAGE)
                && TextUtils.equals(component.getClassName(), MICROG_ACCOUNT_SETTINGS_LOADER);
    }

    // Build allowlist from existing Fragments in PreferenceGroup
    @VisibleForTesting
    Set<String> generateFragmentAllowlist(@Nullable PreferenceGroup prefs) {
        Set<String> fragmentAllowList = new ArraySet<>();
        if (prefs == null) {
            return fragmentAllowList;
        }

        for (int i = 0; i < prefs.getPreferenceCount(); i++) {
            Preference pref = prefs.getPreference(i);
            if (pref instanceof PreferenceGroup) {
                fragmentAllowList.addAll(generateFragmentAllowlist((PreferenceGroup) pref));
            }

            String fragmentName = pref.getFragment();
            if (!TextUtils.isEmpty(fragmentName)) {
                fragmentAllowList.add(fragmentName);
            }
        }
        return fragmentAllowList;
    }

    // Block clicks on any Preference with android:fragment that is not contained in the allowlist
    @VisibleForTesting
    void filterBlockedFragments(@Nullable PreferenceGroup prefs,
            @NonNull Set<String> allowedFragments) {
        if (prefs == null) {
            return;
        }
        for (int i = 0; i < prefs.getPreferenceCount(); i++) {
            Preference pref = prefs.getPreference(i);
            if (pref instanceof PreferenceGroup) {
                filterBlockedFragments((PreferenceGroup) pref, allowedFragments);
            }

            String fragmentName = pref.getFragment();
            if (fragmentName != null && !allowedFragments.contains(fragmentName)) {
                pref.setOnPreferenceClickListener(preference -> true);
            }
        }
    }

    /**
     * Determines if the supplied Intent is safe. A safe intent is one that
     * will launch an exported=true activity or owned by the same uid as the
     * authenticator supplying the intent.
     */
    @VisibleForTesting
    boolean isSafeIntent(PackageManager pm, Intent intent, String accountType) {
        if (TextUtils.equals(intent.getScheme(), ContentResolver.SCHEME_CONTENT)) {
            Log.e(TAG, "Intent with a content scheme is unsafe.");
            return false;
        }

        AuthenticatorDescription authDesc =
                mAuthenticatorHelper.getAccountTypeDescription(accountType);
        ResolveInfo resolveInfo = pm.resolveActivityAsUser(intent, 0, mUserHandle.getIdentifier());
        if (resolveInfo == null) {
            return false;
        }
        ActivityInfo resolvedActivityInfo = resolveInfo.activityInfo;
        ApplicationInfo resolvedAppInfo = resolvedActivityInfo.applicationInfo;
        try {
            // Allows to launch only authenticator owned activities.
            ApplicationInfo authenticatorAppInf = pm.getApplicationInfo(authDesc.packageName, 0);
            if (resolvedAppInfo.uid == authenticatorAppInf.uid) {
                // Explicitly set the component to be same as authenticator to
                // prevent launching arbitrary activities.
                intent.setComponent(resolvedActivityInfo.getComponentName());
                return true;
            } else {
                return false;
            }
        } catch (NameNotFoundException e) {
            Log.e(TAG,
                "Intent considered unsafe due to exception.",
                e);
            return false;
        }
    }

    /** Listens to a preference click event and starts a fragment */
    private class FragmentStarter
        implements Preference.OnPreferenceClickListener {
        private final String mClass;
        private final int mTitleRes;

        /**
         * @param className the class name of the fragment to be started.
         * @param title the title resource id of the started preference panel.
         */
        public FragmentStarter(String className, int title) {
            mClass = className;
            mTitleRes = title;
        }

        @Override
        public boolean onPreferenceClick(Preference preference) {
            final int metricsCategory = (mFragment instanceof Instrumentable)
                    ? ((Instrumentable) mFragment).getMetricsCategory()
                    : Instrumentable.METRICS_CATEGORY_UNKNOWN;
            new SubSettingLauncher(preference.getContext())
                    .setTitleRes(mTitleRes)
                    .setDestination(mClass)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch();

            // Hack: announce that the Google account preferences page is launching the location
            // settings
            if (mClass.equals(LocationSettings.class.getName())) {
                Intent intent = new Intent(LAUNCHING_LOCATION_SETTINGS);
                mFragment.getActivity().sendBroadcast(
                    intent, android.Manifest.permission.WRITE_SECURE_SETTINGS);
            }
            return true;
        }
    }

}
