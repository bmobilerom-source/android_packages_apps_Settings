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

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.File;
import java.io.IOException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Data class for header image information
 */
public class HeaderImageInfo {
    private static final String TAG = "HeaderImageInfo";
    private static final int DEFAULT_THUMBNAIL_WIDTH_PX = 200;

    private static final ExecutorService THUMBNAIL_EXECUTOR =
            Executors.newFixedThreadPool(6);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static Resources sCachedSysUiResources;

    private final String mName;
    private final String mPackageName;
    private final int mDrawableResId;
    private final String mUri;
    private final boolean mIsCustom;
    private final String mLocalFilePath;
    private final boolean mIsAnimatedFile;
    private final String mResourceUri;
    private Drawable mCachedDrawable;
    private int mCachedTargetWidthPx;
    private boolean mDecodeInFlight;
    private final List<Consumer<Drawable>> mPendingCallbacks = new ArrayList<>();

    public HeaderImageInfo(String name, String packageName, int drawableResId, String uri,
            boolean isCustom) {
        this(name, packageName, drawableResId, uri, isCustom, null, false, null);
    }

    private HeaderImageInfo(String name, String packageName, int drawableResId, String uri,
            boolean isCustom, String localFilePath, boolean isAnimatedFile, String resourceUri) {
        mName = name;
        mPackageName = packageName;
        mDrawableResId = drawableResId;
        mUri = uri;
        mIsCustom = isCustom;
        mLocalFilePath = localFilePath;
        mIsAnimatedFile = isAnimatedFile;
        mResourceUri = resourceUri;
    }

    public static HeaderImageInfo fromLocalAnimatedFile(String name, String absolutePath) {
        return new HeaderImageInfo(name, "", 0, "file://" + absolutePath, true, absolutePath, true,
                null);
    }

    /** Animated GIF/WebP shipped in SystemUI {@code res/raw} (no /data/system copy). */
    public static HeaderImageInfo fromSystemUiAnimated(String name, String packageName, int rawResId,
            String resourceUri) {
        return new HeaderImageInfo(name, packageName, rawResId, resourceUri, false, null, true,
                resourceUri);
    }

    public boolean isFileHeader() {
        return (mLocalFilePath != null && !mLocalFilePath.isEmpty())
                || (mResourceUri != null && !mResourceUri.isEmpty());
    }

    /** Value stored in {@link android.provider.Settings.System#STATUS_BAR_FILE_HEADER_IMAGE}. */
    public String getHeaderSettingsValue() {
        if (mResourceUri != null && !mResourceUri.isEmpty()) {
            return mResourceUri;
        }
        return mLocalFilePath;
    }

    public String getResourceUri() {
        return mResourceUri;
    }

    public boolean isAnimatedFile() {
        return mIsAnimatedFile;
    }

    public String getLocalFilePath() {
        return mLocalFilePath;
    }

    public String getName() {
        return mName;
    }

    /** Returns a cached thumbnail if already decoded, otherwise null. */
    public Drawable getCachedThumbnail(int targetWidthPx) {
        if (targetWidthPx <= 0) {
            targetWidthPx = DEFAULT_THUMBNAIL_WIDTH_PX;
        }
        synchronized (this) {
            if (mCachedDrawable != null && mCachedTargetWidthPx == targetWidthPx) {
                return mCachedDrawable;
            }
        }
        return null;
    }

    /** Decodes off the main thread and delivers the result on the UI thread. */
    public void loadThumbnail(Context context, int targetWidthPx, Consumer<Drawable> callback) {
        final int widthPx =
                targetWidthPx <= 0 ? DEFAULT_THUMBNAIL_WIDTH_PX : targetWidthPx;
        final Drawable cached = getCachedThumbnail(widthPx);
        if (cached != null) {
            callback.accept(cached);
            return;
        }
        if (mResourceUri != null && !mResourceUri.isEmpty()) {
            decodeAsync(context, widthPx, callback,
                    () -> decodeResourceThumbnail(context, widthPx));
            return;
        }
        if (mLocalFilePath != null && !mLocalFilePath.isEmpty()) {
            decodeAsync(context, widthPx, callback, () -> decodeFileThumbnail(widthPx));
            return;
        }
        if (mDrawableResId == 0) {
            callback.accept(null);
            return;
        }
        decodeAsync(context, widthPx, callback,
                () -> decodeThumbnail(context.getApplicationContext(), widthPx));
    }

    private void decodeAsync(Context context, int targetWidthPx, Consumer<Drawable> callback,
            ThumbnailDecoder decoder) {
        synchronized (this) {
            mPendingCallbacks.add(callback);
            if (mDecodeInFlight) {
                return;
            }
            mDecodeInFlight = true;
        }
        THUMBNAIL_EXECUTOR.execute(() -> {
            final Drawable drawable = decoder.decode();
            final List<Consumer<Drawable>> callbacks;
            synchronized (HeaderImageInfo.this) {
                callbacks = new ArrayList<>(mPendingCallbacks);
                mPendingCallbacks.clear();
                mDecodeInFlight = false;
            }
            MAIN_HANDLER.post(() -> {
                for (Consumer<Drawable> pending : callbacks) {
                    pending.accept(drawable);
                }
            });
        });
    }

    private interface ThumbnailDecoder {
        Drawable decode();
    }

    /** Warms the cache on a background thread. */
    public void preloadThumbnail(Context context, int targetWidthPx) {
        if (getCachedThumbnail(targetWidthPx) != null) {
            return;
        }
        loadThumbnail(context, targetWidthPx, drawable -> { /* cache only */ });
    }

    private Drawable decodeResourceThumbnail(Context context, int targetWidthPx) {
        synchronized (this) {
            if (mCachedDrawable != null && mCachedTargetWidthPx == targetWidthPx) {
                return mCachedDrawable;
            }
        }
        try {
            ImageDecoder.Source source =
                    ImageDecoder.createSource(context.getContentResolver(), Uri.parse(mResourceUri));
            Drawable drawable = ImageDecoder.decodeDrawable(source, (decoder, info, s) -> {
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                final int width = info.getSize().getWidth();
                if (width > targetWidthPx && targetWidthPx > 0) {
                    float scale = targetWidthPx / (float) width;
                    decoder.setTargetSize(
                            Math.max(1, Math.round(width * scale)),
                            Math.max(1, Math.round(info.getSize().getHeight() * scale)));
                }
            });
            synchronized (this) {
                mCachedDrawable = drawable;
                mCachedTargetWidthPx = targetWidthPx;
            }
            return drawable;
        } catch (IOException e) {
            Log.w(TAG, "Failed to load resource thumbnail: " + mResourceUri, e);
            return null;
        }
    }

    private Drawable decodeFileThumbnail(int targetWidthPx) {
        synchronized (this) {
            if (mCachedDrawable != null && mCachedTargetWidthPx == targetWidthPx) {
                return mCachedDrawable;
            }
        }
        try {
            File file = new File(mLocalFilePath);
            if (!file.isFile()) {
                return null;
            }
            ImageDecoder.Source source = ImageDecoder.createSource(file);
            Drawable drawable = ImageDecoder.decodeDrawable(source, (decoder, info, s) -> {
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                final int width = info.getSize().getWidth();
                if (width > targetWidthPx && targetWidthPx > 0) {
                    float scale = targetWidthPx / (float) width;
                    decoder.setTargetSize(
                            Math.max(1, Math.round(width * scale)),
                            Math.max(1, Math.round(info.getSize().getHeight() * scale)));
                }
            });
            synchronized (this) {
                mCachedDrawable = drawable;
                mCachedTargetWidthPx = targetWidthPx;
            }
            return drawable;
        } catch (IOException e) {
            Log.w(TAG, "Failed to load file thumbnail: " + mLocalFilePath, e);
            return null;
        }
    }

    private Drawable decodeThumbnail(Context context, int targetWidthPx) {
        synchronized (this) {
            if (mCachedDrawable != null && mCachedTargetWidthPx == targetWidthPx) {
                return mCachedDrawable;
            }
        }
        try {
            final Resources res = getResources(context);
            if (res == null) {
                return null;
            }
            final BitmapFactory.Options boundsOpts = new BitmapFactory.Options();
            boundsOpts.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(res, mDrawableResId, boundsOpts);

            final BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = calculateInSampleSize(
                    boundsOpts.outWidth, boundsOpts.outHeight, targetWidthPx);
            decodeOpts.inPreferredConfig = Bitmap.Config.RGB_565;

            final Bitmap bitmap = BitmapFactory.decodeResource(res, mDrawableResId, decodeOpts);
            if (bitmap == null) {
                return null;
            }
            final Drawable drawable = new BitmapDrawable(context.getResources(), bitmap);
            synchronized (this) {
                mCachedDrawable = drawable;
                mCachedTargetWidthPx = targetWidthPx;
            }
            return drawable;
        } catch (Exception e) {
            Log.w(TAG, "Failed to load thumbnail: " + mPackageName + " resId=" + mDrawableResId, e);
            return null;
        }
    }

    private Resources getResources(Context context) throws PackageManager.NameNotFoundException {
        synchronized (HeaderImageInfo.class) {
            if (sCachedSysUiResources != null) {
                return sCachedSysUiResources;
            }
            sCachedSysUiResources = context.getPackageManager()
                    .getResourcesForApplication(mPackageName);
            return sCachedSysUiResources;
        }
    }

    private static int calculateInSampleSize(int width, int height, int reqWidth) {
        int inSampleSize = 1;
        if (width > reqWidth) {
            final int halfWidth = width / 2;
            while (halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    public String getUri() {
        return mUri;
    }

    public boolean isCustom() {
        return mIsCustom;
    }

    @Override
    public String toString() {
        return "HeaderImageInfo{" +
                "name='" + mName + '\'' +
                ", uri='" + mUri + '\'' +
                ", isCustom=" + mIsCustom +
                '}';
    }
}
