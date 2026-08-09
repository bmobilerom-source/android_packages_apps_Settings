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

    /** Supreme CPD pack (qs_header_image_101..119). */
    private static final String[] SUPREME_HEADER_TITLES = {
            "3200mg CBD Bears",
            "4800mg CBD Bears",
            "CBD Capsules 3600mg",
            "Chaga & Maitake",
            "Multivit Patches",
            "Peach Rings Grab Bag",
            "Strawberries Pack",
            "Matt Le Tissier",
            "Face Cream 100ml",
            "Exfoliator 50ml",
            "Edibles Bottles",
            "Edibles Strawberries",
            "Full Spectrum Oil 6000mg",
            "Cherries 4800mg",
            "Cubes 4800mg",
            "Peach Rings 4800mg",
            "Lion's Mane Focus",
            "Default Wallpaper",
            "200mg CBD Gummies"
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

        // Static headers only (animated QS packs removed).
        mAdapter.notifyDataSetChanged();
        mRecyclerView.setVisibility(View.VISIBLE);
        applyButton.setEnabled(true);
        noneButton.setEnabled(true);
        mRecyclerView.post(this::onGridLayoutReady);
        updateSelectionFromSettings();
        updatePreview();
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
        if (index >= 101 && index <= 119) {
            return SUPREME_HEADER_TITLES[index - 101];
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
