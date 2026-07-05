/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.display;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.content.res.Resources;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads bundled animated QS headers from SystemUI {@code res/raw/qs_header_anim_*} resources,
 * the same way static headers come from SystemUI drawables (no {@code /data/system} copy required).
 */
public final class QsSystemUiAnimatedHeaders {
    private static final String TAG = "QsSystemUiAnimatedHeaders";
    static final String SYSUI_PACKAGE = "com.android.systemui";
    private static final String RAW_PREFIX = "qs_header_anim_";
    private static final String DEFAULT_ID = "05_neon_background";

    private QsSystemUiAnimatedHeaders() {}

    public static List<HeaderImageInfo> load(Context context) {
        final List<HeaderImageInfo> headers = new ArrayList<>();
        final Resources sysuiRes = getSystemUiResources(context);
        if (sysuiRes == null) {
            return headers;
        }
        final JSONObject catalog = readCatalog(context);
        if (catalog == null) {
            return headers;
        }
        try {
            final JSONArray items = catalog.getJSONArray("items");
            for (int i = 0; i < items.length(); i++) {
                final JSONObject item = items.getJSONObject(i);
                final String id = item.getString("id");
                final String title = item.optString("title", id);
                final HeaderImageInfo info = headerForId(sysuiRes, id, title);
                if (info != null) {
                    headers.add(info);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to parse animated header catalog", e);
        }
        return headers;
    }

    /** Resource URI for the baked-in default animated header. */
    public static String getDefaultResourceUri(Context context) {
        return resourceUriForId(context, DEFAULT_ID);
    }

    public static String resourceUriForId(Context context, String catalogId) {
        final Resources sysuiRes = getSystemUiResources(context);
        if (sysuiRes == null || TextUtils.isEmpty(catalogId)) {
            return null;
        }
        final String rawName = RAW_PREFIX + catalogId;
        final int resId = sysuiRes.getIdentifier(rawName, "raw", SYSUI_PACKAGE);
        if (resId == 0) {
            return null;
        }
        return new Uri.Builder()
                .scheme("android.resource")
                .authority(SYSUI_PACKAGE)
                .appendPath(String.valueOf(resId))
                .build()
                .toString();
    }

    public static boolean isBundledResourceUri(Context context, String uriString) {
        if (TextUtils.isEmpty(uriString) || !uriString.startsWith("android.resource://")) {
            return false;
        }
        try {
            final Uri uri = Uri.parse(uriString);
            if (!SYSUI_PACKAGE.equals(uri.getAuthority())) {
                return false;
            }
            final Resources sysuiRes = getSystemUiResources(context);
            if (sysuiRes == null) {
                return false;
            }
            final List<String> segments = uri.getPathSegments();
            if (segments == null || segments.isEmpty()) {
                return false;
            }
            final int resId = Integer.parseInt(segments.get(segments.size() - 1));
            final String type = sysuiRes.getResourceTypeName(resId);
            final String name = sysuiRes.getResourceEntryName(resId);
            return "raw".equals(type) && name.startsWith(RAW_PREFIX);
        } catch (Exception e) {
            return false;
        }
    }

    private static HeaderImageInfo headerForId(Resources sysuiRes, String catalogId, String title) {
        final String rawName = RAW_PREFIX + catalogId;
        final int resId = sysuiRes.getIdentifier(rawName, "raw", SYSUI_PACKAGE);
        if (resId == 0) {
            Log.w(TAG, "Missing SystemUI raw header: " + rawName);
            return null;
        }
        final String uri = new Uri.Builder()
                .scheme("android.resource")
                .authority(SYSUI_PACKAGE)
                .appendPath(String.valueOf(resId))
                .build()
                .toString();
        return HeaderImageInfo.fromSystemUiAnimated(title, SYSUI_PACKAGE, resId, uri);
    }

    private static Resources getSystemUiResources(Context context) {
        try {
            return context.getPackageManager().getResourcesForApplication(SYSUI_PACKAGE);
        } catch (PackageManager.NameNotFoundException e) {
            Log.e(TAG, "SystemUI package not found", e);
            return null;
        }
    }

    private static JSONObject readCatalog(Context context) {
        final String json = readCatalogText(context, SYSUI_PACKAGE, "qs-header-animated/catalog.json");
        if (!TextUtils.isEmpty(json)) {
            try {
                return new JSONObject(json);
            } catch (Exception e) {
                Log.w(TAG, "Invalid SystemUI animated catalog", e);
            }
        }
        final String settingsJson =
                readCatalogText(context, context.getPackageName(), "qs-header-animated/catalog.json");
        if (TextUtils.isEmpty(settingsJson)) {
            return null;
        }
        try {
            return new JSONObject(settingsJson);
        } catch (Exception e) {
            Log.w(TAG, "Invalid Settings animated catalog", e);
            return null;
        }
    }

    private static String readCatalogText(Context context, String packageName, String assetPath) {
        try {
            final Context pkgContext = context.createPackageContext(packageName, 0);
            final AssetManager assets = pkgContext.getAssets();
            try (InputStream in = assets.open(assetPath);
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                return sb.toString();
            }
        } catch (Exception e) {
            return null;
        }
    }
}
