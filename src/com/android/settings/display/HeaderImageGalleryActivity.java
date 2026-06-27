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
import android.graphics.drawable.Drawable;
import android.content.ContentResolver;
import android.net.Uri;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import com.android.settings.R;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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

    private Uri mSelectedImageUri = null;
    private int mSelectedPosition = -1;
    private List<HeaderImageInfo> mImages = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.header_image_gallery);

        mPreviewImage = findViewById(R.id.preview_image);
        mRecyclerView = findViewById(R.id.image_grid);

        final GridLayoutManager layoutManager = new GridLayoutManager(this, GRID_SPAN_COUNT);
        layoutManager.setInitialPrefetchItemCount(6);
        mRecyclerView.setLayoutManager(layoutManager);
        mRecyclerView.setHasFixedSize(true);
        mRecyclerView.setItemViewCacheSize(12);
        if (mRecyclerView.getItemAnimator() instanceof SimpleItemAnimator animator) {
            animator.setSupportsChangeAnimations(false);
            animator.setChangeDuration(0);
        }

        mImages = loadHeaderImages();
        mAdapter = new HeaderImageAdapter(this, mImages, this::onImageSelected);
        mRecyclerView.setAdapter(mAdapter);

        mRecyclerView.post(this::onGridLayoutReady);

        Button applyButton = findViewById(R.id.btn_apply);
        Button cancelButton = findViewById(R.id.btn_cancel);
        Button noneButton = findViewById(R.id.btn_none);

        applyButton.setOnClickListener(v -> applySelection());
        cancelButton.setOnClickListener(v -> finish());
        noneButton.setOnClickListener(v -> selectNone());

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
    }

    private void onImageSelected(HeaderImageInfo imageInfo, int position) {
        mSelectedImageUri = Uri.parse(imageInfo.getUri());
        mSelectedPosition = position;
        mAdapter.setSelectedPosition(position);
        updatePreview();
    }

    private void updateSelectionFromSettings() {
        String currentUri = Settings.System.getString(getContentResolver(),
                Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE);
        if (currentUri != null && !currentUri.isEmpty()) {
            mSelectedImageUri = Uri.parse(currentUri);
            // Find the position of the current selection
            for (int i = 0; i < mImages.size(); i++) {
                if (mImages.get(i).getUri().equals(currentUri)) {
                    mSelectedPosition = i;
                    mAdapter.setSelectedPosition(i);
                    break;
                }
            }
        }
    }

    private void applySelection() {
        final ContentResolver resolver = getContentResolver();
        final String uriString = mSelectedImageUri != null ? mSelectedImageUri.toString() : null;

        Settings.System.putStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE, uriString,
                UserHandle.USER_CURRENT);
        Settings.System.putIntForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER, uriString != null ? 1 : 0,
                UserHandle.USER_CURRENT);
        Settings.System.putStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER, "static",
                UserHandle.USER_CURRENT);

        notifyHeaderSettingsChanged(resolver);

        Intent result = new Intent();
        result.putExtra("selected_image", uriString);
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
        mSelectedPosition = -1;
        mAdapter.setSelectedPosition(-1);
        updatePreview();
    }

    private void updatePreview() {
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

    private List<HeaderImageInfo> loadHeaderImages() {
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
        final ExecutorService executor = Executors.newFixedThreadPool(2);
        for (HeaderImageInfo image : mImages) {
            executor.execute(() -> image.getThumbnail(getApplicationContext(), targetWidthPx));
        }
        executor.shutdown();
    }

    @Nullable
    private Drawable loadDrawableFromHeaderUri(@NonNull String headerUri) {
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
