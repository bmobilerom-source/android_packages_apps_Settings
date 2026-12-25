/*
 * Copyright (C) 2025 The LineageOS Project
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
import android.content.Intent;
import android.provider.Settings;

import androidx.preference.ListPreference;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Applies Monet accent colors via the canonical ThemePicker / SystemUI overlay JSON contract.
 */
public final class MonetThemeApplier {
    private static final String OVERLAY_CATEGORY_COLOR = "android.theme.customization.accent_color";
    private static final String OVERLAY_CATEGORY_SYSTEM_PALETTE =
            "android.theme.customization.system_palette";
    private static final String OVERLAY_CATEGORY_THEME_STYLE =
            "android.theme.customization.theme_style";
    private static final String OVERLAY_COLOR_SOURCE = "android.theme.customization.color_source";
    private static final String OVERLAY_COLOR_INDEX = "android.theme.customization.color_index";
    private static final String OVERLAY_COLOR_BOTH = "android.theme.customization.color_both";
    private static final String OVERLAY_CHROMA_FACTOR = "android.theme.customization.chroma_factor";
    private static final String OVERLAY_NEUTRAL_CHROMA_FACTOR =
            "android.theme.customization.neutral_chroma_factor";
    private static final String OVERLAY_NEUTRAL_LUMINANCE_FACTOR =
            "android.theme.customization.neutral_luminance_factor";
    private static final String COLOR_SOURCE_PRESET = "preset";
    private static final String COLOR_SOURCE_HOME = "home_wallpaper";
    private static final String COLOR_SOURCE_LOCK = "lock_wallpaper";

    private MonetThemeApplier() {
    }

    public static boolean applyPreset(Context context, int seedColor, String style, int index) {
        String hex = String.format("%06X", 0xFFFFFF & seedColor);
        String styleName = normalizeStyle(style);

        try {
            JSONObject object = loadOrCreate(context);
            object.remove(OVERLAY_COLOR_BOTH);
            object.put(OVERLAY_CATEGORY_SYSTEM_PALETTE, hex);
            object.put(OVERLAY_CATEGORY_COLOR, hex);
            object.put(OVERLAY_CATEGORY_THEME_STYLE, styleName);
            object.put(OVERLAY_COLOR_SOURCE, COLOR_SOURCE_PRESET);
            object.put(OVERLAY_COLOR_INDEX, String.valueOf(index));
            return saveAndRefresh(context, object);
        } catch (JSONException e) {
            return false;
        }
    }

    public static boolean applyStyle(Context context, String style) {
        try {
            JSONObject object = loadOrCreate(context);
            object.put(OVERLAY_CATEGORY_THEME_STYLE, normalizeStyle(style));
            return saveAndRefresh(context, object);
        } catch (JSONException e) {
            return false;
        }
    }

    public static boolean applyChromaFactor(Context context, float chromaFactor) {
        try {
            JSONObject object = loadOrCreate(context);
            object.put(OVERLAY_CHROMA_FACTOR, chromaFactor);
            return saveAndRefresh(context, object);
        } catch (JSONException e) {
            return false;
        }
    }

    /**
     * Writes AOSP overlay JSON keys consumed by SystemUI ThemeOverlayController.
     * Portable across ROMs that honor THEME_CUSTOMIZATION_OVERLAY_PACKAGES.
     *
     * @param source UI value: {@code system}, {@code lock}, or {@code both}
     */
    public static boolean applyColorSource(Context context, String source) {
        try {
            JSONObject object = loadOrCreate(context);
            if ("lock".equals(source)) {
                object.put(OVERLAY_COLOR_SOURCE, COLOR_SOURCE_LOCK);
                object.put(OVERLAY_COLOR_BOTH, "0");
            } else if ("both".equals(source)) {
                object.put(OVERLAY_COLOR_SOURCE, COLOR_SOURCE_HOME);
                object.put(OVERLAY_COLOR_BOTH, "1");
            } else {
                object.put(OVERLAY_COLOR_SOURCE, COLOR_SOURCE_HOME);
                object.put(OVERLAY_COLOR_BOTH, "0");
            }
            return saveAndRefresh(context, object);
        } catch (JSONException e) {
            return false;
        }
    }

    /** Background (neutral) saturation multiplier for dark-mode tuning. */
    public static boolean applyNeutralChromaFactor(Context context, float factor) {
        try {
            JSONObject object = loadOrCreate(context);
            object.put(OVERLAY_NEUTRAL_CHROMA_FACTOR, factor);
            return saveAndRefresh(context, object);
        } catch (JSONException e) {
            return false;
        }
    }

    /** Background (neutral) lightness multiplier for dark-mode tuning. */
    public static boolean applyNeutralLuminanceFactor(Context context, float factor) {
        try {
            JSONObject object = loadOrCreate(context);
            object.put(OVERLAY_NEUTRAL_LUMINANCE_FACTOR, factor);
            return saveAndRefresh(context, object);
        } catch (JSONException e) {
            return false;
        }
    }

    /*
     * Deferred — enable with SystemUI tint logic (see docs/ROM_AI/monet/background-tint-investigation.md)
     *
     * public static boolean applyTintBackground(Context context, boolean enabled) { ... }
     * public static boolean applyBgColor(Context context, int color) { ... }
     */

    public static boolean clearToWallpaper(Context context) {
        boolean saved = Settings.Secure.putString(context.getContentResolver(),
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, "");
        if (saved) {
            triggerThemeRefresh(context);
        }
        return saved;
    }

    public static int getCurrentSeedColor(Context context) {
        String current = Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES);
        if (current == null || current.isEmpty()) {
            return 0;
        }
        try {
            JSONObject object = new JSONObject(current);
            String hex = object.optString(OVERLAY_CATEGORY_SYSTEM_PALETTE, "");
            if (hex.isEmpty()) {
                hex = object.optString(OVERLAY_CATEGORY_COLOR, "");
            }
            if (hex.isEmpty()) {
                return 0;
            }
            return (int) Long.parseLong(hex, 16) | 0xFF000000;
        } catch (JSONException | NumberFormatException e) {
            return 0;
        }
    }

    public static String getCurrentStyle(Context context) {
        String current = Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES);
        if (current == null || current.isEmpty()) {
            return "tonal_spot";
        }
        try {
            JSONObject object = new JSONObject(current);
            String style = object.optString(OVERLAY_CATEGORY_THEME_STYLE, "TONAL_SPOT");
            return toUiStyleKey(style);
        } catch (JSONException e) {
            return "tonal_spot";
        }
    }

    private static JSONObject loadOrCreate(Context context) throws JSONException {
        String current = Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES);
        if (current != null && !current.isEmpty()) {
            return new JSONObject(current);
        }
        return new JSONObject();
    }

    private static boolean saveAndRefresh(Context context, JSONObject object) {
        final String json = object.toString();
        final String previous = Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES);
        if (json.equals(previous)) {
            return true;
        }
        boolean saved = Settings.Secure.putString(context.getContentResolver(),
                Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, json);
        if (saved) {
            triggerThemeRefresh(context);
        }
        return saved;
    }

    /** Binds a list preference only when the value exists in entryValues. */
    public static void bindListPreference(ListPreference preference, String value,
            String fallback) {
        if (preference == null) {
            return;
        }
        if (value != null && preference.findIndexOfValue(value) >= 0) {
            preference.setValue(value);
        } else {
            preference.setValue(fallback);
        }
    }

    private static String normalizeStyle(String style) {
        if (style == null || style.isEmpty()) {
            return "TONAL_SPOT";
        }
        final String key = style.toLowerCase().replace('-', '_');
        switch (key) {
            case "monochrome":
            case "monochromatic":
                return "MONOCHROMATIC";
            case "neutral":
            case "spritz":
                return "SPRITZ";
            case "tonal_spot":
            case "tonalspot":
                return "TONAL_SPOT";
            case "fruit_salad":
            case "fruitsalad":
                return "FRUIT_SALAD";
            case "vibrant":
                return "VIBRANT";
            case "expressive":
                return "EXPRESSIVE";
            case "rainbow":
                return "RAINBOW";
            case "content":
                return "CONTENT";
            case "fidelity":
                return "FIDELITY";
            default:
                final String upper = style.toUpperCase().replace('-', '_');
                switch (upper) {
                    case "MONOCHROME":
                        return "MONOCHROMATIC";
                    case "NEUTRAL":
                        return "SPRITZ";
                    case "TONALSPOT":
                        return "TONAL_SPOT";
                    case "FRUITSALAD":
                        return "FRUIT_SALAD";
                    default:
                        return upper;
                }
        }
    }

    /** Maps canonical overlay JSON style names back to Settings UI entry values. */
    private static String toUiStyleKey(String canonicalStyle) {
        if (canonicalStyle == null || canonicalStyle.isEmpty()) {
            return "tonal_spot";
        }
        switch (canonicalStyle.toUpperCase().replace('-', '_')) {
            case "MONOCHROMATIC":
            case "MONOCHROME":
                return "monochrome";
            case "TONAL_SPOT":
            case "TONALSPOT":
                return "tonal_spot";
            case "FRUIT_SALAD":
            case "FRUITSALAD":
                return "fruit_salad";
            case "SPRITZ":
            case "NEUTRAL":
                return "spritz";
            case "VIBRANT":
                return "vibrant";
            case "EXPRESSIVE":
                return "expressive";
            case "RAINBOW":
                return "rainbow";
            case "CONTENT":
                return "content";
            case "FIDELITY":
                return "fidelity";
            case "CLOCK":
            case "CLOCK_VIBRANT":
                return "tonal_spot";
            default:
                final String lower = canonicalStyle.toLowerCase().replace('-', '_');
                return isKnownUiStyle(lower) ? lower : "tonal_spot";
        }
    }

    private static boolean isKnownUiStyle(String style) {
        switch (style) {
            case "tonal_spot":
            case "spritz":
            case "vibrant":
            case "expressive":
            case "rainbow":
            case "fruit_salad":
            case "content":
            case "monochrome":
            case "fidelity":
                return true;
            default:
                return false;
        }
    }

    private static void triggerThemeRefresh(Context context) {
        // ThemeOverlayController observes THEME_CUSTOMIZATION_OVERLAY_PACKAGES.
        // CONFIGURATION_CHANGED recreates resumed activities (YouTube, Chrome, DuckDuckGo).
        try {
            Intent wallpaperIntent = new Intent(Intent.ACTION_WALLPAPER_CHANGED);
            wallpaperIntent.addFlags(Intent.FLAG_RECEIVER_INCLUDE_BACKGROUND);
            context.sendBroadcast(wallpaperIntent);
        } catch (Exception ignored) {
        }
    }
}
