/*
 * Copyright (C) 2025 LineageOS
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
package com.android.settings.awaken.fragments;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.Preference.OnPreferenceChangeListener;
import androidx.preference.SwitchPreferenceCompat;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.display.HeaderImageGalleryActivity;
import com.android.settings.display.HeaderImageInfo;
import com.android.settings.display.QsSystemUiAnimatedHeaders;
import com.android.settings.display.QsAnimatedHeaderSync;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settings.widget.SeekBarPreference;
import com.android.settingslib.search.SearchIndexable;
import android.provider.SearchIndexableResource;

import java.util.ArrayList;
import java.util.List;
import java.io.File;

@SearchIndexable
public class QsHeader extends SettingsPreferenceFragment implements OnPreferenceChangeListener {

    private static final String KEY_QS_HEADER_ENABLE = "qs_header_enable";
    private static final String KEY_QS_HEADER_IMAGE_GALLERY = "qs_header_image_gallery";
    private static final String KEY_QS_HEADER_HEIGHT = "qs_header_height";
    private static final String KEY_QS_IOS_STYLE = "qs_ios_style";
    /** Matches [com.android.systemui.qs.panels.ui.compose.QS_IOS_STYLE_DEFAULT]. */
    private static final int DEFAULT_QS_IOS_STYLE = 1;
    private static final String GALLERY_PROVIDER = "static";
    private static final int DEFAULT_HEADER_HEIGHT = 156;

    private Preference mHeaderImageGallery;
    private SeekBarPreference mHeaderHeight;
    private ListPreference mQsIosStyle;
    private boolean mAnimatedBootstrapStarted;

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.qs_header;
    }

    @Override
    protected boolean shouldApplyAdaptivePreferenceCards() {
        return false;
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        super.onCreatePreferences(savedInstanceState, rootKey);
        initPreferences();
    }

    private void initPreferences() {
        final ContentResolver resolver = requireContext().getContentResolver();
        ensureHeaderEnabled(resolver);

        final SwitchPreferenceCompat headerEnable = findPreference(KEY_QS_HEADER_ENABLE);
        if (headerEnable != null) {
            // Developer: hidden toggle — header remains enabled via ensureHeaderEnabled().
            headerEnable.setVisible(false);
            headerEnable.setChecked(true);
        }

        mHeaderImageGallery = findPreference(KEY_QS_HEADER_IMAGE_GALLERY);
        if (mHeaderImageGallery != null) {
            mHeaderImageGallery.setOnPreferenceClickListener(pref -> {
                ensureHeaderEnabled(requireContext().getContentResolver());
                startActivity(new Intent(requireContext(), HeaderImageGalleryActivity.class));
                return true;
            });
        }

        mHeaderHeight = findPreference(KEY_QS_HEADER_HEIGHT);
        if (mHeaderHeight != null) {
            mHeaderHeight.setVisible(true);
            mHeaderHeight.setLayoutResource(R.layout.adaptive_preference_card_seekbar);
            final int height = Settings.System.getIntForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER_HEIGHT,
                    DEFAULT_HEADER_HEIGHT, UserHandle.USER_CURRENT);
            mHeaderHeight.setProgress(height);
            mHeaderHeight.setOnPreferenceChangeListener(this);
            updateHeaderHeightSummary(height);
        }

        mQsIosStyle = findPreference(KEY_QS_IOS_STYLE);
        if (mQsIosStyle != null) {
            ensureDefaultQsStyle(resolver);
            final int style = Settings.System.getIntForUser(resolver, KEY_QS_IOS_STYLE,
                    DEFAULT_QS_IOS_STYLE, UserHandle.USER_CURRENT);
            mQsIosStyle.setValue(String.valueOf(style));
            mQsIosStyle.setOnPreferenceChangeListener(this);
            updateQsIosStyleSummary(style);
        }

        updateGallerySummary();
    }

    @Override
    public void onResume() {
        super.onResume();
        final ContentResolver resolver = requireContext().getContentResolver();
        ensureHeaderEnabled(resolver);

        final SwitchPreferenceCompat headerEnable = findPreference(KEY_QS_HEADER_ENABLE);
        if (headerEnable != null) {
            headerEnable.setVisible(false);
            headerEnable.setChecked(true);
        }

        if (mHeaderHeight != null) {
            mHeaderHeight.setVisible(true);
            final int height = Settings.System.getIntForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER_HEIGHT,
                    DEFAULT_HEADER_HEIGHT, UserHandle.USER_CURRENT);
            mHeaderHeight.setProgress(height);
            updateHeaderHeightSummary(height);
        }
        if (mQsIosStyle != null) {
            ensureDefaultQsStyle(resolver);
            final int style = Settings.System.getIntForUser(resolver, KEY_QS_IOS_STYLE,
                    DEFAULT_QS_IOS_STYLE, UserHandle.USER_CURRENT);
            mQsIosStyle.setValue(String.valueOf(style));
            updateQsIosStyleSummary(style);
        }
        updateGallerySummary();
        maybeBootstrapAnimatedHeaders();
    }

    private void maybeBootstrapAnimatedHeaders() {
        if (mAnimatedBootstrapStarted) {
            return;
        }
        mAnimatedBootstrapStarted = true;
        new Thread(() -> {
            try {
                QsAnimatedHeaderSync.ensureBundledAnimatedHeadersInstalled(
                        requireContext().getApplicationContext());
            } catch (Exception ignored) {
                // Bundled pack only — no network.
            }
            if (getActivity() != null && isAdded()) {
                requireActivity().runOnUiThread(this::updateGallerySummary);
            }
        }, "QsHeaderBootstrap").start();
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.CUSTOM_SETTINGS;
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final ContentResolver resolver = requireContext().getContentResolver();
        if (preference == mHeaderHeight) {
            final int height = (Integer) newValue;
            final boolean success = Settings.System.putIntForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER_HEIGHT,
                    height, UserHandle.USER_CURRENT);
            if (success) {
                notifyCustomHeaderChanged(resolver);
                resolver.notifyChange(
                        Settings.System.getUriFor(
                                Settings.System.STATUS_BAR_CUSTOM_HEADER_HEIGHT),
                        null, false);
                updateHeaderHeightSummary(height);
            }
            return success;
        }
        if (preference == mQsIosStyle) {
            final int style = Integer.parseInt((String) newValue);
            final boolean success = Settings.System.putIntForUser(resolver, KEY_QS_IOS_STYLE, style,
                    UserHandle.USER_CURRENT);
            if (success) {
                if (style >= 0) {
                    Settings.System.putIntForUser(resolver, "qs_ios_control_panel", 0,
                            UserHandle.USER_CURRENT);
                    Settings.System.putIntForUser(resolver, "qs_ios_circular_tiles", 0,
                            UserHandle.USER_CURRENT);
                } else if (style == -1) {
                    // True legacy: risingOS header widgets, not legacy boolean remapping.
                    Settings.System.putIntForUser(resolver, "qs_ios_control_panel", 0,
                            UserHandle.USER_CURRENT);
                    Settings.System.putIntForUser(resolver, "qs_ios_circular_tiles", 0,
                            UserHandle.USER_CURRENT);
                }
                resolver.notifyChange(Settings.System.getUriFor(KEY_QS_IOS_STYLE), null, false);
                updateQsIosStyleSummary(style);
            }
            return success;
        }
        return false;
    }

    /** Writes the factory default style the first time QS Header settings are opened. */
    private static void ensureDefaultQsStyle(ContentResolver resolver) {
        if (Settings.System.getStringForUser(resolver, KEY_QS_IOS_STYLE,
                UserHandle.USER_CURRENT) == null) {
            Settings.System.putIntForUser(resolver, KEY_QS_IOS_STYLE, DEFAULT_QS_IOS_STYLE,
                    UserHandle.USER_CURRENT);
            Settings.System.putIntForUser(resolver, "qs_ios_control_panel", 0,
                    UserHandle.USER_CURRENT);
            Settings.System.putIntForUser(resolver, "qs_ios_circular_tiles", 0,
                    UserHandle.USER_CURRENT);
        }
    }

    /** Custom header is always enabled; preserve file provider when animated header is active. */
    private static void ensureHeaderEnabled(ContentResolver resolver) {
        if (Settings.System.getIntForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER,
                1, UserHandle.USER_CURRENT) != 1) {
            Settings.System.putIntForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER,
                    1, UserHandle.USER_CURRENT);
            notifyCustomHeaderChanged(resolver);
        }
        final String provider = Settings.System.getStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER, UserHandle.USER_CURRENT);
        if ("file".equals(provider)) {
            return;
        }
        if (!GALLERY_PROVIDER.equals(provider)) {
            Settings.System.putStringForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER,
                    GALLERY_PROVIDER, UserHandle.USER_CURRENT);
            notifyCustomHeaderChanged(resolver);
        }
    }

    private void updateGallerySummary() {
        if (mHeaderImageGallery == null || !isAdded()) {
            return;
        }
        final Context context = getContext();
        if (context == null) {
            return;
        }
        final ContentResolver resolver = context.getContentResolver();
        final String provider = Settings.System.getStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER, UserHandle.USER_CURRENT);
        if ("file".equals(provider)) {
            final String path = Settings.System.getStringForUser(resolver,
                    Settings.System.STATUS_BAR_FILE_HEADER_IMAGE, UserHandle.USER_CURRENT);
            if (!TextUtils.isEmpty(path)) {
                String label = new File(path).getName();
                if (path.startsWith("android.resource://")) {
                    for (HeaderImageInfo info : QsSystemUiAnimatedHeaders.load(context)) {
                        if (path.equals(info.getHeaderSettingsValue())) {
                            label = info.getName();
                            break;
                        }
                    }
                }
                mHeaderImageGallery.setSummary(getString(
                        R.string.qs_header_animated_selected, label));
                return;
            }
        }
        final String currentImage = Settings.System.getStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE, UserHandle.USER_CURRENT);
        if (!TextUtils.isEmpty(currentImage)) {
            mHeaderImageGallery.setSummary(R.string.qs_header_image_custom_selected);
        } else {
            mHeaderImageGallery.setSummary(R.string.qs_header_image_summary);
        }
    }

    private void updateHeaderHeightSummary(int height) {
        if (mHeaderHeight != null) {
            mHeaderHeight.setSummary(getString(R.string.qs_header_height_summary_value, height));
        }
    }

    private void updateQsIosStyleSummary(int style) {
        if (mQsIosStyle == null) {
            return;
        }
        final int summaryRes;
        switch (style) {
            case 0:
                summaryRes = R.string.qs_ios_style_stock;
                break;
            case 1:
                summaryRes = R.string.qs_ios_style_panel_top;
                break;
            case 2:
                summaryRes = R.string.qs_ios_style_circular_bottom;
                break;
            case 3:
                summaryRes = R.string.qs_ios_style_nothing;
                break;
            case 4:
                summaryRes = R.string.qs_ios_style_nothing_bento;
                break;
            case 5:
                summaryRes = R.string.qs_ios_style_nothing_ios;
                break;
            case 6:
                summaryRes = R.string.qs_ios_style_material_labeled;
                break;
            default:
                summaryRes = R.string.qs_ios_style_legacy;
                break;
        }
        mQsIosStyle.setSummary(getString(summaryRes));
    }

    private static void notifyCustomHeaderChanged(ContentResolver resolver) {
        resolver.notifyChange(
                Settings.System.getUriFor(Settings.System.STATUS_BAR_CUSTOM_HEADER),
                null, false);
        resolver.notifyChange(
                Settings.System.getUriFor(Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER),
                null, false);
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider() {
                @Override
                public List<SearchIndexableResource> getXmlResourcesToIndex(Context context,
                        boolean enabled) {
                    final ArrayList<SearchIndexableResource> result = new ArrayList<>();
                    final SearchIndexableResource sir = new SearchIndexableResource(context);
                    sir.xmlResId = R.xml.qs_header;
                    result.add(sir);
                    return result;
                }
            };
}
