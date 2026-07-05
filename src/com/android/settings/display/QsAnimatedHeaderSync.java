/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.display;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import com.android.settings.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Installs animated QS headers from APK assets into {@code /data/system/qs_header/animated/}.
 * No network download — headers ship in {@code assets/qs-header-animated/}.
 */
public final class QsAnimatedHeaderSync {
    private static final String TAG = "QsAnimatedHeaderSync";
    private static final File ANIM_DIR = new File("/data/system/qs_header/animated");
    private static final String KEY_PACK_VERSION = "qs_animated_header_pack_version";
    private static final String BAKED_HEADER_ID = "05_neon_background";
    private static final long MAX_FILE_BYTES = 20L * 1024L * 1024L;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private QsAnimatedHeaderSync() {}

    public interface Callback {
        void onProgress(int step, int total, CharSequence label);

        void onComplete(SyncResult result);

        void onError(String message);
    }

    public static final class SyncResult {
        public final List<HeaderImageInfo> animatedHeaders;
        public final boolean appliedDefault;
        public final String defaultPath;

        SyncResult(List<HeaderImageInfo> animatedHeaders, boolean appliedDefault,
                String defaultPath) {
            this.animatedHeaders = animatedHeaders;
            this.appliedDefault = appliedDefault;
            this.defaultPath = defaultPath;
        }
    }

    public static void sync(Context context, Callback callback) {
        EXECUTOR.execute(() -> {
            try {
                SyncResult result = ensureBundledAnimatedHeadersInstalled(context.getApplicationContext());
                if (callback != null) {
                    callback.onComplete(result);
                }
            } catch (Exception e) {
                Log.e(TAG, "Animated header install failed", e);
                if (callback != null) {
                    callback.onError(e.getMessage() != null ? e.getMessage() : "Install failed");
                }
            }
        });
    }

    /** Offline install: prefer SystemUI raw resources; fall back to APK asset copy. */
    public static SyncResult ensureBundledAnimatedHeadersInstalled(Context context) throws Exception {
        final ContentResolver resolver = context.getContentResolver();
        final BakedInstallResult baked = ensureBakedHeaderInstalled(context);
        final List<HeaderImageInfo> headers = new ArrayList<>(QsSystemUiAnimatedHeaders.load(context));

        if (headers.isEmpty()) {
            ensureAnimDirExists();
            try {
                headers.addAll(installBundledAnimatedCatalog(context));
            } catch (Exception bundledError) {
                Log.w(TAG, "Bundled animated catalog install failed", bundledError);
            }
        }

        if (headers.isEmpty() && baked.file != null) {
            headers.add(HeaderImageInfo.fromLocalAnimatedFile("Neon Background", baked.file.getAbsolutePath()));
        } else if (headers.isEmpty() && baked.appliedPath != null
                && baked.appliedPath.startsWith("android.resource://")) {
            headers.addAll(QsSystemUiAnimatedHeaders.load(context));
        }

        return finishSyncResult(resolver, dedupeAnimatedHeaders(headers), baked);
    }

    private static void ensureAnimDirExists() throws Exception {
        if (!ANIM_DIR.exists() && !ANIM_DIR.mkdirs()) {
            throw new IllegalStateException("Cannot create " + ANIM_DIR);
        }
    }

    /** @deprecated Use {@link #ensureBundledAnimatedHeadersInstalled}; network OTA is opt-in only. */
    public static SyncResult syncBlocking(Context context) throws Exception {
        SyncResult bundled = ensureBundledAnimatedHeadersInstalled(context);
        final String catalogUrl = resolveCatalogUrl(context);
        if (TextUtils.isEmpty(catalogUrl)) {
            return bundled;
        }
        // Optional OTA refresh when vendor sets persist.sys.qs_animated_header_catalog_url.
        try {
            return syncOptionalCatalogUpdate(context, bundled);
        } catch (Exception networkError) {
            Log.w(TAG, "Optional catalog update failed; using bundled pack", networkError);
            return bundled;
        }
    }

    private static SyncResult syncOptionalCatalogUpdate(Context context, SyncResult bundled)
            throws Exception {
        final ContentResolver resolver = context.getContentResolver();
        final List<HeaderImageInfo> headers = new ArrayList<>(bundled.animatedHeaders);
        final String catalogUrl = resolveCatalogUrl(context);
        if (TextUtils.isEmpty(catalogUrl)) {
            return bundled;
        }
        final JSONObject catalog = fetchJson(catalogUrl);
        final int version = catalog.optInt("version", 1);
        final String defaultId = catalog.optString("default_id", "");
        final JSONArray items = catalog.getJSONArray("items");
        final String baseUrl = catalogBaseUrl(catalogUrl);

        final int installedVersion = Settings.System.getIntForUser(resolver, KEY_PACK_VERSION, 0,
                android.os.UserHandle.USER_CURRENT);

        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            String id = item.getString("id");
            String title = item.optString("title", id);
            String path = item.getString("path");
            long expectedSize = item.optLong("size_bytes", -1);

            File local = localFileFor(id, path);
            if (!local.isFile() || local.length() == 0
                    || (expectedSize > 0 && local.length() != expectedSize)
                    || installedVersion < version) {
                downloadToFile(baseUrl + path, local, expectedSize);
            }
            if (BAKED_HEADER_ID.equals(id)) {
                continue;
            }
            headers.add(HeaderImageInfo.fromLocalAnimatedFile(title, local.getAbsolutePath()));
        }

        Settings.System.putIntForUser(resolver, KEY_PACK_VERSION, version,
                android.os.UserHandle.USER_CURRENT);

        boolean appliedDefault = bundled.appliedDefault;
        String defaultPath = bundled.defaultPath;
        if (!appliedDefault && !TextUtils.isEmpty(defaultId)) {
            File defaultFile = findLocalFile(defaultId, items);
            if (defaultFile != null && defaultFile.isFile() && shouldApplyDefault(resolver)) {
                defaultPath = defaultFile.getAbsolutePath();
                applyFileHeader(resolver, defaultPath);
                appliedDefault = true;
            }
        }

        return new SyncResult(dedupeAnimatedHeaders(headers), appliedDefault, defaultPath);
    }

    private static List<HeaderImageInfo> dedupeAnimatedHeaders(List<HeaderImageInfo> headers) {
        final List<HeaderImageInfo> out = new ArrayList<>();
        final java.util.Set<String> seen = new java.util.HashSet<>();
        for (HeaderImageInfo info : headers) {
            final String path = info.getHeaderSettingsValue();
            if (path == null || !seen.add(path)) {
                continue;
            }
            out.add(info);
        }
        out.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return out;
    }

    private static SyncResult finishSyncResult(ContentResolver resolver, List<HeaderImageInfo> headers,
            BakedInstallResult baked) {
        boolean appliedDefault = baked.appliedDefault;
        String defaultPath = baked.appliedPath;
        if (!appliedDefault && shouldApplyDefault(resolver)) {
            for (HeaderImageInfo info : headers) {
                final String value = info.getHeaderSettingsValue();
                if (value != null) {
                    applyFileHeader(resolver, value);
                    appliedDefault = true;
                    defaultPath = value;
                    break;
                }
            }
        }
        return new SyncResult(headers, appliedDefault, defaultPath);
    }

    /** Copies {@code assets/qs-header-animated/} GIFs into {@link #ANIM_DIR}. */
    private static List<HeaderImageInfo> installBundledAnimatedCatalog(Context context)
            throws Exception {
        ensureAnimDirExists();
        final List<HeaderImageInfo> installed = new ArrayList<>();
        final String catalogJson = readAssetText(context, "qs-header-animated/catalog.json");
        if (TextUtils.isEmpty(catalogJson)) {
            return installed;
        }
        final JSONObject catalog = new JSONObject(catalogJson);
        final JSONArray items = catalog.getJSONArray("items");
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            final String id = item.getString("id");
            final String title = item.optString("title", id);
            final String path = item.getString("path");
            final File dest = localFileFor(id, path);
            if (!dest.isFile() || dest.length() == 0) {
                if (!copyAssetToFile(context, "qs-header-animated/" + path, dest)) {
                    Log.w(TAG, "Missing bundled animated asset: qs-header-animated/" + path);
                    continue;
                }
            }
            installed.add(HeaderImageInfo.fromLocalAnimatedFile(title, dest.getAbsolutePath()));
        }
        return installed;
    }

    private static String readAssetText(Context context, String assetPath) {
        try (InputStream in = context.getAssets().open(assetPath);
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean copyAssetToFile(Context context, String assetPath, File dest) {
        try {
            dest.getParentFile().mkdirs();
            try (InputStream in = context.getAssets().open(assetPath);
                    FileOutputStream out = new FileOutputStream(dest, false)) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                long total = 0;
                while ((read = in.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_FILE_BYTES) {
                        return false;
                    }
                    out.write(buffer, 0, read);
                }
                out.flush();
            }
            dest.setReadable(true, false);
            dest.setReadable(true, true);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to copy asset " + assetPath, e);
            return false;
        }
    }

    /**
     * Applies the default bundled animated header from SystemUI raw resources when none is set.
     * Falls back to copying Settings APK assets into {@link #ANIM_DIR} when raw resources are absent.
     */
    public static BakedInstallResult ensureBakedHeaderInstalled(Context context) {
        ContentResolver resolver = context.getContentResolver();
        final String resourceUri = QsSystemUiAnimatedHeaders.getDefaultResourceUri(context);
        if (!TextUtils.isEmpty(resourceUri)) {
            boolean applied = false;
            if (shouldApplyDefault(resolver)) {
                applyFileHeader(resolver, resourceUri);
                applied = true;
                Log.i(TAG, "Applied bundled animated QS header resource: " + resourceUri);
            }
            return new BakedInstallResult(null, applied, resourceUri);
        }

        try {
            ensureAnimDirExists();
        } catch (Exception e) {
            Log.e(TAG, "Failed to create " + ANIM_DIR, e);
            return new BakedInstallResult(null, false, null);
        }
        File dest = localFileFor(BAKED_HEADER_ID, "gifs/05_neon_background.gif");
        if (!dest.isFile() || dest.length() == 0) {
            if (!copyAssetToFile(context, "qs-header-animated/gifs/05_neon_background.gif", dest)
                    && !copyRawResource(context, R.raw.qs_header_baked_default, dest)) {
                return new BakedInstallResult(null, false, null);
            }
        }
        boolean applied = false;
        String appliedPath = null;
        if (shouldApplyDefault(resolver)) {
            appliedPath = dest.getAbsolutePath();
            applyFileHeader(resolver, appliedPath);
            applied = true;
            Log.i(TAG, "Applied baked animated QS header: " + appliedPath);
        }
        return new BakedInstallResult(dest, applied, appliedPath);
    }

    public static final class BakedInstallResult {
        public final File file;
        public final boolean appliedDefault;
        public final String appliedPath;

        BakedInstallResult(File file, boolean appliedDefault, String appliedPath) {
            this.file = file;
            this.appliedDefault = appliedDefault;
            this.appliedPath = appliedPath;
        }
    }

    private static boolean copyRawResource(Context context, int rawResId, File dest) {
        try {
            dest.getParentFile().mkdirs();
            try (InputStream in = context.getResources().openRawResource(rawResId);
                    FileOutputStream out = new FileOutputStream(dest, false)) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                long total = 0;
                while ((read = in.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_FILE_BYTES) {
                        Log.e(TAG, "Baked header exceeds size cap");
                        return false;
                    }
                    out.write(buffer, 0, read);
                }
                out.flush();
            }
            dest.setReadable(true, false);
            dest.setReadable(true, true);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to copy baked QS header", e);
            return false;
        }
    }

    public static List<HeaderImageInfo> loadInstalledAnimatedHeaders() {
        List<HeaderImageInfo> headers = new ArrayList<>();
        File[] files = ANIM_DIR.listFiles(
                (dir, name) -> name.endsWith(".gif") || name.endsWith(".webp"));
        if (files == null) {
            return headers;
        }
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (File file : files) {
            if (!seen.add(file.getAbsolutePath())) {
                continue;
            }
            String title = titleFromFilename(file.getName());
            headers.add(HeaderImageInfo.fromLocalAnimatedFile(title, file.getAbsolutePath()));
        }
        headers.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return headers;
    }

    private static boolean shouldApplyDefault(ContentResolver resolver) {
        final String provider = Settings.System.getStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER,
                android.os.UserHandle.USER_CURRENT);
        final String filePath = Settings.System.getStringForUser(resolver,
                Settings.System.STATUS_BAR_FILE_HEADER_IMAGE,
                android.os.UserHandle.USER_CURRENT);
        final String staticUri = Settings.System.getStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE,
                android.os.UserHandle.USER_CURRENT);
        if ("file".equals(provider) && !TextUtils.isEmpty(filePath)) {
            return false;
        }
        return TextUtils.isEmpty(staticUri);
    }

    public static void applyFileHeader(ContentResolver resolver, String absolutePath) {
        Settings.System.putStringForUser(resolver,
                Settings.System.STATUS_BAR_FILE_HEADER_IMAGE,
                absolutePath, android.os.UserHandle.USER_CURRENT);
        Settings.System.putIntForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER,
                1, android.os.UserHandle.USER_CURRENT);
        Settings.System.putStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER,
                "file", android.os.UserHandle.USER_CURRENT);

        notifyFileHeaderChanged(resolver);
    }

    /**
     * After boot, ensure the persisted file header still exists and ping SystemUI to reload.
     * Handles the race where SystemUI starts before Settings copies bundled headers.
     */
    public static void revalidatePersistedFileHeader(Context context) {
        final ContentResolver resolver = context.getContentResolver();
        final String provider = Settings.System.getStringForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER,
                android.os.UserHandle.USER_CURRENT);
        if (!"file".equals(provider)) {
            return;
        }
        final int enabled = Settings.System.getIntForUser(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER, 0,
                android.os.UserHandle.USER_CURRENT);
        if (enabled != 1) {
            return;
        }
        String filePath = Settings.System.getStringForUser(resolver,
                Settings.System.STATUS_BAR_FILE_HEADER_IMAGE,
                android.os.UserHandle.USER_CURRENT);
        if (TextUtils.isEmpty(filePath)) {
            return;
        }
        if (isRemovedPatternHeader(context, filePath)) {
            final String replacement = QsSystemUiAnimatedHeaders.getDefaultResourceUri(context);
            if (!TextUtils.isEmpty(replacement)) {
                applyFileHeader(resolver, replacement);
                notifyFileHeaderChanged(resolver);
                Log.i(TAG, "Migrated removed Pattern animated header to default");
            }
            return;
        }
        if (QsSystemUiAnimatedHeaders.isBundledResourceUri(context, filePath)) {
            notifyFileHeaderChanged(resolver);
            Log.i(TAG, "Revalidated bundled animated QS header resource");
            return;
        }
        File file = new File(filePath);
        if (!file.isFile() || file.length() == 0) {
            Log.w(TAG, "Persisted header missing at boot, reinstalling bundled pack: " + filePath);
            ensureBakedHeaderInstalled(context);
            filePath = Settings.System.getStringForUser(resolver,
                    Settings.System.STATUS_BAR_FILE_HEADER_IMAGE,
                    android.os.UserHandle.USER_CURRENT);
            file = !TextUtils.isEmpty(filePath) && !filePath.startsWith("android.resource://")
                    ? new File(filePath) : null;
        }
        if ((file != null && file.isFile() && file.length() > 0)
                || QsSystemUiAnimatedHeaders.isBundledResourceUri(context, filePath)) {
            notifyFileHeaderChanged(resolver);
            Log.i(TAG, "Revalidated persisted QS file header: " + filePath);
        }
    }

    private static boolean isRemovedPatternHeader(Context context, String filePath) {
        if (TextUtils.isEmpty(filePath)) {
            return false;
        }
        if (filePath.contains("13_pattern")) {
            return true;
        }
        if (!filePath.startsWith("android.resource://")) {
            return false;
        }
        try {
            final android.content.res.Resources sysuiRes =
                    context.getPackageManager().getResourcesForApplication(
                            QsSystemUiAnimatedHeaders.SYSUI_PACKAGE);
            final android.net.Uri uri = android.net.Uri.parse(filePath);
            final java.util.List<String> segments = uri.getPathSegments();
            if (segments == null || segments.isEmpty()) {
                return false;
            }
            final int resId = Integer.parseInt(segments.get(segments.size() - 1));
            return "qs_header_anim_13_pattern".equals(sysuiRes.getResourceEntryName(resId));
        } catch (Exception e) {
            return false;
        }
    }

    private static void notifyFileHeaderChanged(ContentResolver resolver) {
        resolver.notifyChange(
                Settings.System.getUriFor(Settings.System.STATUS_BAR_FILE_HEADER_IMAGE),
                null, false);
        resolver.notifyChange(
                Settings.System.getUriFor(Settings.System.STATUS_BAR_CUSTOM_HEADER),
                null, false);
        resolver.notifyChange(
                Settings.System.getUriFor(Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER),
                null, false);
    }

    private static File findLocalFile(String id, JSONArray items) throws Exception {
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            if (id.equals(item.getString("id"))) {
                return localFileFor(id, item.getString("path"));
            }
        }
        File fallback = new File(ANIM_DIR, id + ".gif");
        return fallback.isFile() ? fallback : null;
    }

    private static File localFileFor(String id, String catalogPath) {
        String ext = ".gif";
        int dot = catalogPath.lastIndexOf('.');
        if (dot >= 0) {
            ext = catalogPath.substring(dot);
        }
        return new File(ANIM_DIR, id + ext);
    }

    private static String titleFromFilename(String filename) {
        String base = filename;
        int dot = base.lastIndexOf('.');
        if (dot > 0) {
            base = base.substring(0, dot);
        }
        return base.replace('_', ' ');
    }

    private static String resolveCatalogUrl(Context context) {
        String override = SystemProperties.get("persist.sys.qs_animated_header_catalog_url", "");
        if (!TextUtils.isEmpty(override)) {
            return override;
        }
        String base = context.getString(R.string.qs_animated_header_catalog_base_url);
        if (!TextUtils.isEmpty(base)) {
            if (base.endsWith("/")) {
                return base + "qs-header-animated/catalog.json";
            }
            return base + "/qs-header-animated/catalog.json";
        }
        final String direct = context.getString(R.string.qs_animated_header_catalog_url);
        return TextUtils.isEmpty(direct) ? null : direct;
    }

    private static String catalogBaseUrl(String catalogUrl) {
        int slash = catalogUrl.lastIndexOf('/');
        if (slash <= 0) {
            return catalogUrl;
        }
        return catalogUrl.substring(0, slash + 1);
    }

    private static JSONObject fetchJson(String urlString) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlString).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(60000);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("Accept", "application/json");
        try {
            final int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IllegalStateException("Catalog HTTP " + code);
            }
            try (InputStream in = new BufferedInputStream(conn.getInputStream());
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                return new JSONObject(sb.toString());
            }
        } finally {
            conn.disconnect();
        }
    }

    private static void downloadToFile(String urlString, File dest, long expectedSize)
            throws Exception {
        dest.getParentFile().mkdirs();
        File tmp = new File(dest.getAbsolutePath() + ".part");
        HttpURLConnection conn = (HttpURLConnection) new URL(urlString).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(120000);
        conn.setInstanceFollowRedirects(true);
        try {
            final int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IllegalStateException("Download HTTP " + code + " for " + urlString);
            }
            long total = 0;
            try (InputStream in = new BufferedInputStream(conn.getInputStream());
                    FileOutputStream out = new FileOutputStream(tmp, false)) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    total += read;
                    if (total > MAX_FILE_BYTES) {
                        throw new IllegalStateException("File too large: " + dest.getName());
                    }
                    out.write(buffer, 0, read);
                }
                out.flush();
            }
            if (expectedSize > 0 && total != expectedSize) {
                Log.w(TAG, "Size mismatch for " + dest.getName() + ": expected " + expectedSize
                        + " got " + total);
            }
            if (!tmp.renameTo(dest)) {
                throw new IllegalStateException("Failed to finalize " + dest.getName());
            }
            dest.setReadable(true, false);
            dest.setReadable(true, true);
        } finally {
            conn.disconnect();
            if (tmp.exists()) {
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
            }
        }
    }
}
