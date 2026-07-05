/*
 * Copyright (C) 2025 The Android Open Source Project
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

package com.android.settings.display;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.ImageDecoder;
import android.graphics.drawable.Drawable;
import android.content.ContentResolver;
import android.net.Uri;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import com.android.settings.R;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Activity for selecting QS header images from a gallery grid
 */
public class HeaderImageGalleryActivity extends Activity {
    private static final String TAG = "HeaderImageGalleryActivity";
    private static final String SYSUI_PACKAGE_NAME = "com.android.systemui";
    private static final int MAX_HEADER_IMAGES = 200;
    private static final int GRID_SPAN_COUNT = 3;

    /** Unicorn pack (qs_header_image_101..130). */
    private static final String[] UNICORN_HEADER_TITLES = {
            "Unicorn · Vaporwave Flight",
            "Unicorn · Float Reflection",
            "Unicorn · Pool Inflatable",
            "Unicorn · LEGO Pink",
            "Unicorn · LEGO Classic",
            "Unicorn · Ceramic Gold",
            "Unicorn · Yellow Horn",
            "Unicorn · Golden Statue",
            "Unicorn · Keyboard Performer",
            "Unicorn · Hat Walk",
            "Unicorn · Float on Water",
            "Unicorn · Pool Center",
            "Unicorn · Teal Floater",
            "Unicorn · Rainbow Cake",
            "Unicorn · Pink Cake",
            "Unicorn · Horse Cake",
            "Unicorn · Happy Sign",
            "Unicorn · Lollipops",
            "Unicorn · Cloud Cake",
            "Unicorn · Rainbow Dash",
            "Unicorn · Neon Sign",
            "Unicorn · Pink Plush",
            "Unicorn · Balloons",
            "Unicorn · MLP Plush",
            "Unicorn · Pastel Bubbles",
            "Unicorn · Rainbow Gradient",
            "Unicorn · Ice Cream",
            "Unicorn · Horses Cake",
            "Unicorn · Desserts",
            "Unicorn · Toy Shop",
    };

    /** Mixed pack (qs_header_image_131..150). */
    private static final String[] MIXED_HEADER_TITLES = {
            "Aurora Ocean",
            "Aurora Mountains",
            "Aurora Waterfall",
            "Coastal City",
            "Night Mountain",
            "Twilight Peak",
            "City Lights",
            "Blue Nebula",
            "Desert Dunes",
            "Ocean Horizon",
            "Forest Path",
            "Jungle Falls",
            "Morning Mist",
            "Tokyo Street",
            "Beach Sunset",
            "Northern Lights",
            "Sunset Pier",
            "Minimal Gradient",
            "Lake Mirror",
            "Aurora Lights",
    };

    /** Pack 3 (qs_header_image_151..170). */
    private static final String[] PACK3_HEADER_TITLES = {
            "Cherry Blossom Night",
            "Neon Rain",
            "Coffee Shop Neon",
            "Modern Office",
            "Seoul Night Street",
            "Snow Mountain",
            "Galaxy",
            "Wildflowers",
            "Bamboo Grove",
            "Cozy Desk",
            "Autumn Road",
            "Starry Camp",
            "Pink Sky",
            "Green Hills",
            "Coastal Road",
            "Fluid Abstract",
            "Chinese Lantern",
            "Rain Window",
            "Golden Wheat",
            "Neon Alley",
    };

    /** UK pack (qs_header_image_171..190). */
    private static final String[] UK_HEADER_TITLES = {
            "UK · London Skyline",
            "UK · Tower Bridge Night",
            "UK · London Eye",
            "UK · Red Bus & Big Ben",
            "UK · Westminster Bus",
            "UK · Oxford Street",
            "UK · Classic Red Bus",
            "UK · Stonehenge",
            "UK · Edinburgh",
            "UK · Scottish Highlands",
            "UK · Oxford University",
            "UK · Bath",
            "UK · Cotswolds",
            "UK · York Minster",
            "UK · Giant's Causeway",
            "UK · Lake District",
            "UK · Cornwall Coast",
            "UK · Snowdonia",
            "UK · British Pub",
            "UK · English Forest",
    };

    private RecyclerView mRecyclerView;
    private HeaderImageAdapter mAdapter;
    private ImageView mPreviewImage;
    private TextView mSelectedImageText;

    private Uri mSelectedImageUri = null;
    private String mSelectedFilePath = null;
    private boolean mSelectedIsFileHeader = false;
    private int mSelectedPosition = -1;
    private List<HeaderImageInfo> mImages = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.header_image_gallery);

        mPreviewImage = findViewById(R.id.preview_image);
        mSelectedImageText = findViewById(R.id.selected_image_text);
        mRecyclerView = findViewById(R.id.image_grid);

        final GridLayoutManager layoutManager = new GridLayoutManager(this, GRID_SPAN_COUNT);
        layoutManager.setInitialPrefetchItemCount(GRID_SPAN_COUNT * 4);
        mRecyclerView.setLayoutManager(layoutManager);
        mRecyclerView.setHasFixedSize(true);
        mRecyclerView.setItemViewCacheSize(GRID_SPAN_COUNT * 8);
        if (mRecyclerView.getItemAnimator() instanceof SimpleItemAnimator animator) {
            animator.setSupportsChangeAnimations(false);
            animator.setChangeDuration(0);
        }

        mImages = loadStaticHeaderImages();
        mAdapter = new HeaderImageAdapter(this, mImages, this::onImageSelected);
        mRecyclerView.setAdapter(mAdapter);
        mRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                prefetchVisibleAndAhead(recyclerView, dy);
            }
        });

        Button applyButton = findViewById(R.id.btn_apply);
        Button cancelButton = findViewById(R.id.btn_cancel);
        Button noneButton = findViewById(R.id.btn_none);

        applyButton.setOnClickListener(v -> applySelection());
        cancelButton.setOnClickListener(v -> finish());
        noneButton.setOnClickListener(v -> selectNone());

        // Static headers show immediately; bundled animated headers load from SystemUI raw resources.
        prependAnimatedHeaders(QsSystemUiAnimatedHeaders.load(getApplicationContext()));
        mAdapter.notifyDataSetChanged();
        mRecyclerView.setVisibility(View.VISIBLE);
        applyButton.setEnabled(true);
        noneButton.setEnabled(true);
        mRecyclerView.post(this::onGridLayoutReady);
        updateSelectionFromSettings();
        updatePreview();

        installBundledAnimatedHeadersQuietly();
    }

    /** Copies bundled GIFs from APK assets — no network download. */
    private void installBundledAnimatedHeadersQuietly() {
        new Thread(() -> {
            QsAnimatedHeaderSync.SyncResult result = null;
            Exception error = null;
            try {
                result = QsAnimatedHeaderSync.ensureBundledAnimatedHeadersInstalled(
                        getApplicationContext());
            } catch (Exception e) {
                error = e;
                Log.w(TAG, "Bundled animated header install failed", e);
            }
            final QsAnimatedHeaderSync.SyncResult syncResult = result;
            final Exception installError = error;
            runOnUiThread(() -> onBundledAnimatedHeadersReady(syncResult, installError));
        }, "QsHeaderGalleryInstall").start();
    }

    private void onBundledAnimatedHeadersReady(@Nullable QsAnimatedHeaderSync.SyncResult syncResult,
            @Nullable Exception installError) {
        if (syncResult != null && !syncResult.animatedHeaders.isEmpty()) {
            prependAnimatedHeaders(syncResult.animatedHeaders);
        } else {
            prependAnimatedHeaders(QsAnimatedHeaderSync.loadInstalledAnimatedHeaders());
        }
        if (mAdapter != null) {
            mAdapter.notifyDataSetChanged();
        }
        updateSelectionFromSettings();
        updatePreview();
        if (syncResult != null && syncResult.appliedDefault) {
            mSelectedImageText.setText(R.string.qs_header_animated_default_applied);
        } else if (installError != null && !hasAnimatedHeadersInGallery()) {
            mSelectedImageText.setText(getString(
                    R.string.qs_header_animated_install_failed,
                    installError.getMessage() != null ? installError.getMessage() : "unknown"));
        }
    }

    private boolean hasAnimatedHeadersInGallery() {
        for (HeaderImageInfo info : mImages) {
            if (info.isAnimatedFile()) {
                return true;
            }
        }
        return false;
    }

    private void prependAnimatedHeaders(List<HeaderImageInfo> animated) {
        if (animated == null || animated.isEmpty()) {
            return;
        }
        java.util.Set<String> existingPaths = new java.util.HashSet<>();
        for (HeaderImageInfo info : mImages) {
            if (info.getLocalFilePath() != null) {
                existingPaths.add(info.getLocalFilePath());
            }
            if (info.getHeaderSettingsValue() != null) {
                existingPaths.add(info.getHeaderSettingsValue());
            }
        }
        int insertAt = 0;
        for (HeaderImageInfo info : animated) {
            final String path = info.getHeaderSettingsValue();
            if (path != null && existingPaths.add(path)) {
                mImages.add(insertAt++, info);
            }
        }
    }

    private void onGridLayoutReady() {
        final int gridWidth = mRecyclerView.getWidth()
                - mRecyclerView.getPaddingLeft()
                - mRecyclerView.getPaddingRight();
        final int targetWidthPx = gridWidth > 0
                ? gridWidth / GRID_SPAN_COUNT
                : getResources().getDisplayMetrics().widthPixels / GRID_SPAN_COUNT;
        mAdapter.setThumbnailTargetWidthPx(targetWidthPx);
        preloadThumbnails(targetWidthPx);
        prefetchVisibleAndAhead(mRecyclerView, 0);
    }

    /** Prefetch thumbnails for visible rows plus several rows in the scroll direction. */
    private void prefetchVisibleAndAhead(@NonNull RecyclerView recyclerView, int scrollDy) {
        if (!(recyclerView.getLayoutManager() instanceof GridLayoutManager layoutManager)) {
            return;
        }
        final int firstVisible = layoutManager.findFirstVisibleItemPosition();
        if (firstVisible == RecyclerView.NO_POSITION) {
            return;
        }
        final int lastVisible = layoutManager.findLastVisibleItemPosition();
        final int aheadRows = 8;
        final int aheadItems = aheadRows * GRID_SPAN_COUNT;
        final int prefetchStart;
        final int prefetchEnd;
        if (scrollDy >= 0) {
            prefetchStart = firstVisible;
            prefetchEnd = Math.min(mImages.size() - 1, lastVisible + aheadItems);
        } else {
            prefetchStart = Math.max(0, firstVisible - aheadItems);
            prefetchEnd = lastVisible;
        }
        mAdapter.prefetchRange(prefetchStart, prefetchEnd);
    }

    private void onImageSelected(HeaderImageInfo imageInfo, int position) {
        mSelectedPosition = position;
        mSelectedIsFileHeader = imageInfo.isFileHeader();
        if (mSelectedIsFileHeader) {
            mSelectedFilePath = imageInfo.getHeaderSettingsValue();
            mSelectedImageUri = Uri.parse(imageInfo.getUri());
        } else {
            mSelectedFilePath = null;
            mSelectedImageUri = Uri.parse(imageInfo.getUri());
        }
        mAdapter.setSelectedPosition(position);
        if (mSelectedImageText != null) {
            mSelectedImageText.setText(imageInfo.getName());
        }
        updatePreview();
    }

    private void updateSelectionFromSettings() {
        final ContentResolver resolver = getContentResolver();
        final String provider = Settings.System.getStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER, UserHandle.USER_CURRENT);
        if ("file".equals(provider)) {
            final String filePath = Settings.System.getStringForUser(resolver,
                    Settings.System.STATUS_BAR_FILE_HEADER_IMAGE, UserHandle.USER_CURRENT);
            if (filePath != null && !filePath.isEmpty()) {
                mSelectedIsFileHeader = true;
                mSelectedFilePath = filePath;
                if (filePath.startsWith("android.resource://")) {
                    mSelectedImageUri = Uri.parse(filePath);
                } else {
                    mSelectedImageUri = Uri.parse("file://" + filePath);
                }
                selectPositionForHeaderValue(filePath);
                return;
            }
        }

        String currentUri = Settings.System.getStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE, UserHandle.USER_CURRENT);
        mSelectedIsFileHeader = false;
        mSelectedFilePath = null;
        if (currentUri != null && !currentUri.isEmpty()) {
            mSelectedImageUri = Uri.parse(currentUri);
            for (int i = 0; i < mImages.size(); i++) {
                if (mImages.get(i).getUri().equals(currentUri)) {
                    mSelectedPosition = i;
                    mAdapter.setSelectedPosition(i);
                    break;
                }
            }
        }
    }

    private void selectPositionForHeaderValue(String headerValue) {
        for (int i = 0; i < mImages.size(); i++) {
            HeaderImageInfo info = mImages.get(i);
            if (!info.isFileHeader()) {
                continue;
            }
            if (headerValue.equals(info.getHeaderSettingsValue())
                    || headerValue.equals(info.getLocalFilePath())
                    || headerValue.equals(info.getResourceUri())) {
                mSelectedPosition = i;
                mAdapter.setSelectedPosition(i);
                if (mSelectedImageText != null) {
                    mSelectedImageText.setText(info.getName());
                }
                return;
            }
        }
    }

    private void applySelection() {
        final ContentResolver resolver = getContentResolver();
        if (mSelectedIsFileHeader && mSelectedFilePath != null) {
            QsAnimatedHeaderSync.applyFileHeader(resolver, mSelectedFilePath);
            Settings.System.putStringForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE, null,
                    UserHandle.USER_CURRENT);
        } else if (mSelectedImageUri != null) {
            final String uriString = mSelectedImageUri.toString();
            Settings.System.putStringForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE, uriString,
                    UserHandle.USER_CURRENT);
            Settings.System.putIntForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER, 1,
                    UserHandle.USER_CURRENT);
            Settings.System.putStringForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER, "static",
                    UserHandle.USER_CURRENT);
            Settings.System.putStringForUser(resolver,
                    Settings.System.STATUS_BAR_FILE_HEADER_IMAGE, null,
                    UserHandle.USER_CURRENT);
            notifyHeaderSettingsChanged(resolver);
        } else {
            Settings.System.putStringForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE, null,
                    UserHandle.USER_CURRENT);
            Settings.System.putStringForUser(resolver,
                    Settings.System.STATUS_BAR_FILE_HEADER_IMAGE, null,
                    UserHandle.USER_CURRENT);
            Settings.System.putIntForUser(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER, 0,
                    UserHandle.USER_CURRENT);
            notifyHeaderSettingsChanged(resolver);
        }

        Intent result = new Intent();
        result.putExtra("selected_image",
                mSelectedIsFileHeader ? mSelectedFilePath : (
                        mSelectedImageUri != null ? mSelectedImageUri.toString() : null));
        setResult(RESULT_OK, result);
        finish();
    }

    private static void notifyHeaderSettingsChanged(ContentResolver resolver) {
        resolver.notifyChange(
                Settings.System.getUriFor(Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE),
                null, false);
        resolver.notifyChange(
                Settings.System.getUriFor(Settings.System.STATUS_BAR_CUSTOM_HEADER),
                null, false);
        resolver.notifyChange(
                Settings.System.getUriFor(Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER),
                null, false);
    }

    private void selectNone() {
        mSelectedImageUri = null;
        mSelectedFilePath = null;
        mSelectedIsFileHeader = false;
        mSelectedPosition = -1;
        mAdapter.setSelectedPosition(-1);
        if (mSelectedImageText != null) {
            mSelectedImageText.setText(R.string.qs_header_image_none_selected);
        }
        updatePreview();
    }

    private void updatePreview() {
        if (mSelectedIsFileHeader && mSelectedFilePath != null) {
            Drawable drawable = loadDrawableFromFile(mSelectedFilePath);
            if (drawable != null) {
                mPreviewImage.setImageDrawable(drawable);
                return;
            }
        }
        if (mSelectedImageUri == null) {
            mPreviewImage.setImageResource(R.drawable.ic_settings_display);
            return;
        }
        Drawable drawable = loadDrawableFromHeaderUri(mSelectedImageUri.toString());
        if (drawable != null) {
            mPreviewImage.setImageDrawable(drawable);
            return;
        }
        mPreviewImage.setImageResource(R.drawable.ic_settings_display);
    }

    private List<HeaderImageInfo> loadStaticHeaderImages() {
        List<HeaderImageInfo> images = new ArrayList<>();
        try {
            final Resources sysuiRes = getPackageManager().getResourcesForApplication(SYSUI_PACKAGE_NAME);
            for (int i = 1; i <= MAX_HEADER_IMAGES; i++) {
                final String drawableName = "qs_header_image_" + i;
                final int resId = sysuiRes.getIdentifier(drawableName, "drawable", SYSUI_PACKAGE_NAME);
                if (resId == 0) {
                    continue;
                }
                // This URI format matches what StaticHeaderProvider expects ("pkg/name").
                final String uri = SYSUI_PACKAGE_NAME + "/" + drawableName;
                images.add(new HeaderImageInfo(titleForIndex(i), SYSUI_PACKAGE_NAME, resId, uri, false));
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to load SystemUI header images", e);
        }
        if (images.isEmpty()) {
            Log.w(TAG, "No qs_header_image_* drawables found in " + SYSUI_PACKAGE_NAME
                    + ". Apply the SystemUI custom-header image pack ([2/2] QS patch).");
        }
        return images;
    }

    private static String titleForIndex(int index) {
        if (index >= 101 && index <= 130) {
            return UNICORN_HEADER_TITLES[index - 101];
        }
        if (index >= 131 && index <= 150) {
            return MIXED_HEADER_TITLES[index - 131];
        }
        if (index >= 151 && index <= 170) {
            return PACK3_HEADER_TITLES[index - 151];
        }
        if (index >= 171 && index <= 190) {
            return UK_HEADER_TITLES[index - 171];
        }
        return "Header " + index;
    }

    private void preloadThumbnails(int targetWidthPx) {
        for (HeaderImageInfo image : mImages) {
            image.preloadThumbnail(getApplicationContext(), targetWidthPx);
        }
    }

    @Nullable
    private Drawable loadDrawableFromFile(@NonNull String path) {
        try {
            return ImageDecoder.decodeDrawable(ImageDecoder.createSource(new File(path)));
        } catch (Exception e) {
            Log.w(TAG, "Failed to load file preview: " + path, e);
            return null;
        }
    }

    @Nullable
    private Drawable loadDrawableFromHeaderUri(@NonNull String headerUri) {
        if (headerUri.startsWith("android.resource://")) {
            try {
                return ImageDecoder.decodeDrawable(
                        ImageDecoder.createSource(getContentResolver(), Uri.parse(headerUri)));
            } catch (Exception e) {
                Log.w(TAG, "Failed to load resource preview: " + headerUri, e);
                return null;
            }
        }
        if (headerUri.startsWith("file://")) {
            return loadDrawableFromFile(headerUri.substring("file://".length()));
        }
        try {
            String packageName = SYSUI_PACKAGE_NAME;
            String drawableName = headerUri;
            int slashIndex = headerUri.indexOf('/');
            if (slashIndex > 0 && slashIndex < headerUri.length() - 1) {
                packageName = headerUri.substring(0, slashIndex);
                drawableName = headerUri.substring(slashIndex + 1);
            }
            final Resources res = getPackageManager().getResourcesForApplication(packageName);
            final int resId = res.getIdentifier(drawableName, "drawable", packageName);
            if (resId == 0) {
                return null;
            }
            return res.getDrawable(resId, null);
        } catch (Exception e) {
            Log.w(TAG, "Failed to load drawable for preview: " + headerUri, e);
            return null;
        }
    }
}
