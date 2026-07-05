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
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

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
            Executors.newFixedThreadPool(3);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private final String mName;
    private final String mPackageName;
    private final int mDrawableResId;
    private final String mUri;
    private final boolean mIsCustom;
    private Drawable mCachedDrawable;
    private int mCachedTargetWidthPx;

    public HeaderImageInfo(String name, String packageName, int drawableResId, String uri,
            boolean isCustom) {
        mName = name;
        mPackageName = packageName;
        mDrawableResId = drawableResId;
        mUri = uri;
        mIsCustom = isCustom;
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
        if (targetWidthPx <= 0) {
            targetWidthPx = DEFAULT_THUMBNAIL_WIDTH_PX;
        }
        final Drawable cached = getCachedThumbnail(targetWidthPx);
        if (cached != null) {
            callback.accept(cached);
            return;
        }
        if (mDrawableResId == 0) {
            callback.accept(null);
            return;
        }
        final int widthPx = targetWidthPx;
        final Context appContext = context.getApplicationContext();
        THUMBNAIL_EXECUTOR.execute(() -> {
            final Drawable drawable = decodeThumbnail(appContext, widthPx);
            MAIN_HANDLER.post(() -> callback.accept(drawable));
        });
    }

    /** Warms the cache on a background thread. */
    public void preloadThumbnail(Context context, int targetWidthPx) {
        if (getCachedThumbnail(targetWidthPx) != null) {
            return;
        }
        final int widthPx = targetWidthPx <= 0 ? DEFAULT_THUMBNAIL_WIDTH_PX : targetWidthPx;
        final Context appContext = context.getApplicationContext();
        THUMBNAIL_EXECUTOR.execute(() -> decodeThumbnail(appContext, widthPx));
    }

    private Drawable decodeThumbnail(Context context, int targetWidthPx) {
        synchronized (this) {
            if (mCachedDrawable != null && mCachedTargetWidthPx == targetWidthPx) {
                return mCachedDrawable;
            }
        }
        try {
            final PackageManager pm = context.getPackageManager();
            final Resources res = pm.getResourcesForApplication(mPackageName);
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
