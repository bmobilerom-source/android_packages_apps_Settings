/*
 * Copyright (C) 2025 LineageOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.android.settings.widget;

import android.content.res.Resources;
import android.text.TextUtils;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.DropDownPreference;
import androidx.preference.EditTextPreference;
import androidx.preference.DialogPreference;
import androidx.preference.ListPreference;
import androidx.preference.MultiSelectListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.R;
import com.android.settings.accessibility.BalanceSeekBarPreference;
import com.android.settings.notification.VolumeSeekBarPreference;
import com.android.settings.spa.preference.ComposeMainSwitchPreference;
import com.android.settings.spa.preference.ComposePreference;
import com.android.settings.widget.HomepagePreference;
import com.android.settingslib.PrimarySwitchPreference;
import com.android.settingslib.RestrictedSwitchPreference;
import com.android.settingslib.widget.ActionButtonsPreference;
import com.android.settingslib.widget.BannerMessagePreference;
import com.android.settingslib.widget.FooterPreference;
import com.android.settingslib.widget.GroupSectionDividerMixin;
import com.android.settingslib.widget.IllustrationPreference;
import com.android.settingslib.widget.LayoutPreference;
import com.android.settingslib.widget.MainSwitchPreference;
import com.android.settingslib.widget.SelectorWithWidgetPreference;
import com.android.settingslib.widget.SettingsThemeHelper;
import com.android.settingslib.widget.TopIntroPreference;
import com.android.settingslib.widget.TwoTargetPreference;
import com.android.settingslib.widget.UsageProgressBarPreference;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Applies grouped adaptive card layouts to visible preferences on a screen.
 * Groups are built in list order and split whenever a non-candidate preference
 * (seek bar, illustration, main switch, etc.) sits between neighbors.
 */
public final class AdaptivePreferenceCardHelper {

    private static final String TAG = "AdaptivePrefCardHelper";
    private static final int DEFAULT_LAYOUT = androidx.preference.R.layout.preference;
    private static final String EXTRA_DYNAMIC_ADAPTIVE_CARD =
            "adaptive_preference_card_dynamic";

    /** Homepage grids and custom card dashboards (RecyclerView inside LayoutPreference). */
    private static final Set<String> EXCLUDED_FRAGMENT_CLASS_NAMES = new HashSet<>(Arrays.asList(
            "com.android.settings.homepage.TopLevelSettings",
            "com.android.settings.accessibility.AccessibilitySettings",
            "com.android.settings.network.NetworkDashboardFragment",
            "com.android.settings.network.NetworkProviderSettings",
            "com.android.settings.wifi.ConfigureWifiSettings",
            "com.android.settings.wifi.tether.WifiTetherSettings",
            "com.android.settings.wifi.tether.WifiHotspotSpeedSettings",
            "com.android.settings.wifi.tether.WifiHotspotSecuritySettings",
            "com.android.settings.wifi.savedaccesspoints2.SavedAccessPointsWifiSettings2",
            "com.android.settings.wifi.details.WifiNetworkDetailsFragment",
            "com.android.settings.network.tether.TetherSettings",
            "com.android.settings.display.ScreenTimeoutSettings",
            "com.bmobile.fragments.StudyHelperSettingsFragment",
            "com.bmobile.fragments.InboxAiSettingsFragment",
            "com.bmobile.fragments.InboxAiFeedFragment",
            "com.bmobile.fragments.InboxAiSetupFragment",
            "com.bmobile.fragments.InboxAiAdvancedFragment",
            "com.bmobile.fragments.InboxAiOutputFragment",
            "com.bmobile.fragments.InboxAiModelFragment",
            "com.bmobile.fragments.InboxAiSummarizeFragment",
            "com.bmobile.fragments.InboxAiPrivacyFragment",
            "com.bmobile.fragments.SecurityPrivacyGrid",
            "com.bmobile.fragments.YrSecurityPrivacyGrid",
            "com.bmobile.fragments.SystemGrid",
            "com.bmobile.fragments.YrSystemGrid",
            "com.bmobile.fragments.KsSystemGrid",
            "com.bmobile.fragments.BMobileExpressiveSettings",
            "com.bmobile.fragments.KidsSafeExpressiveSettings",
            "com.bmobile.fragments.FunDisplaySettings",
            "com.bmobile.fragments.BmobileDisplayPageGrid",
            "com.bmobile.fragments.DisplayPageGrid",
            "com.bmobile.fragments.YrDisplayPageGrid",
            "com.bmobile.fragments.KsDisplayPageGrid"
    ));

    private enum CardLayoutKind {
        PLAIN,
        SWITCH,
        TWO_TARGET,
        COMPOSE
    }

    private AdaptivePreferenceCardHelper() {}

    public static boolean isExcludedFragment(@Nullable String fragmentClassName) {
        return fragmentClassName != null
                && EXCLUDED_FRAGMENT_CLASS_NAMES.contains(fragmentClassName);
    }

    public static void apply(@Nullable PreferenceScreen screen) {
        applyIfNeeded(screen);
    }

    private static final String DASHBOARD_TILE_PREF_KEY_PREFIX = "dashboard_tile_pref_";

    /**
     * Applies {@link R.layout#adaptive_preference_card} to dashboard-injected tiles that do not
     * already declare an adaptive layout (Live Caption, Now Playing, SafeAlert, etc.).
     *
     * @return true if any preference layout changed
     */
    public static boolean applyInjectedDashboardTileCards(@Nullable PreferenceGroup root) {
        if (root == null) {
            return false;
        }
        boolean changed = false;
        final List<Preference> injectables = new ArrayList<>();
        collectInjectedDashboardTiles(root, injectables);
        for (Preference preference : injectables) {
            if (hasAdaptiveClickableCardLayoutInternal(preference)
                    || hasAdaptiveSeekbarCardLayoutInternal(preference)) {
                continue;
            }
            if (preference.getLayoutResource() != R.layout.adaptive_preference_card) {
                preference.setLayoutResource(R.layout.adaptive_preference_card);
                preference.getExtras().remove(EXTRA_DYNAMIC_ADAPTIVE_CARD);
                changed = true;
            }
        }
        return changed;
    }

    private static void collectInjectedDashboardTiles(
            @NonNull PreferenceGroup group, @NonNull List<Preference> out) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference child = group.getPreference(i);
            if (child instanceof PreferenceGroup) {
                collectInjectedDashboardTiles((PreferenceGroup) child, out);
            }
            if (!isInjectedDashboardTile(child)) {
                continue;
            }
            if (child.isVisible() && child.isSelectable()) {
                out.add(child);
            }
        }
    }

    private static boolean isInjectedDashboardTile(@Nullable Preference preference) {
        if (preference == null) {
            return false;
        }
        final String key = preference.getKey();
        if (TextUtils.isEmpty(key)) {
            return false;
        }
        return key.startsWith(DASHBOARD_TILE_PREF_KEY_PREFIX)
                || TextUtils.equals(key, "live_caption")
                || TextUtils.equals(key, "now_playing");
    }

    /** Applies grouped/dynamic layouts and injected-tile cards. */
    public static boolean applyAllAndNotify(@Nullable PreferenceScreen screen) {
        if (screen == null) {
            return false;
        }
        boolean changed = applyIfNeeded(screen);
        changed |= applyInjectedDashboardTileCards(screen);
        return changed;
    }

    /** Applies grouped card layouts only when assignments change. Returns true if any row updated. */
    public static boolean applyIfNeeded(@Nullable PreferenceScreen screen) {
        if (screen == null) {
            return false;
        }

        sanitizeProtectedPreferenceLayouts(screen);
        boolean changed = ensureSeekBarCardLayouts(screen);

        final Map<Preference, Integer> targetLayouts = new HashMap<>();
        collectTargetLayouts(screen, targetLayouts);

        changed |= removeStaleDynamicLayouts(screen, targetLayouts);
        for (Map.Entry<Preference, Integer> entry : targetLayouts.entrySet()) {
            changed |= assignDynamicLayout(entry.getKey(), entry.getValue());
        }
        return changed;
    }

    /**
     * Assigns the correct adaptive seekbar card layout when XML {@code android:layout} was ignored
     * in favor of the themed {@code preference_widget_seekbar*} row.
     *
     * @return true if the preference layout changed
     */
    public static boolean ensureSeekBarCardLayout(@Nullable Preference preference) {
        if (preference == null || !isSeekBarPreference(preference)) {
            return false;
        }
        if (hasAdaptiveSeekbarCardLayoutInternal(preference)) {
            return false;
        }
        repairSeekBarLayout(preference);
        preference.getExtras().remove(EXTRA_DYNAMIC_ADAPTIVE_CARD);
        return true;
    }

    /** Walks the screen and repairs seekbar rows missing their card layout. */
    public static boolean ensureSeekBarCardLayouts(@Nullable PreferenceGroup root) {
        if (root == null) {
            return false;
        }
        boolean changed = false;
        for (int i = 0; i < root.getPreferenceCount(); i++) {
            final Preference child = root.getPreference(i);
            if (child instanceof PreferenceGroup) {
                changed |= ensureSeekBarCardLayouts((PreferenceGroup) child);
            }
            changed |= ensureSeekBarCardLayout(child);
        }
        return changed;
    }

    private static void collectTargetLayouts(
            @NonNull PreferenceGroup group, @NonNull Map<Preference, Integer> targetLayouts) {
        final List<Preference> currentGroup = new ArrayList<>();
        final List<Preference> warningGroup = new ArrayList<>();
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference child = group.getPreference(i);
            if (child instanceof PreferenceCategory) {
                flushGroupToMap(currentGroup, targetLayouts);
                flushWarningGroupToMap(warningGroup, targetLayouts);
                collectTargetLayouts((PreferenceCategory) child, targetLayouts);
            } else if (isSystemWarningCard(child)) {
                // Contiguous system warning cards stack into one visual group.
                flushGroupToMap(currentGroup, targetLayouts);
                warningGroup.add(child);
            } else if (isCardGroupSeparator(child)) {
                flushGroupToMap(currentGroup, targetLayouts);
                flushWarningGroupToMap(warningGroup, targetLayouts);
            } else if (isCardCandidate(child)) {
                flushWarningGroupToMap(warningGroup, targetLayouts);
                if (!currentGroup.isEmpty()) {
                    final CardLayoutKind incomingKind = getCardLayoutKind(child);
                    final CardLayoutKind lastKind = getCardLayoutKind(
                            currentGroup.get(currentGroup.size() - 1));
                    if (incomingKind != lastKind) {
                        flushGroupToMap(currentGroup, targetLayouts);
                    }
                }
                currentGroup.add(child);
            } else {
                flushGroupToMap(currentGroup, targetLayouts);
                flushWarningGroupToMap(warningGroup, targetLayouts);
            }
        }
        flushGroupToMap(currentGroup, targetLayouts);
        flushWarningGroupToMap(warningGroup, targetLayouts);
    }

    private static void flushGroupToMap(
            @NonNull List<Preference> cards, @NonNull Map<Preference, Integer> targetLayouts) {
        cards.removeIf(pref -> !pref.isVisible());
        final int size = cards.size();
        for (int i = 0; i < size; i++) {
            final Preference pref = cards.get(i);
            targetLayouts.put(pref, resolveLayout(getCardLayoutKind(pref), i, size));
        }
        cards.clear();
    }

    /** Assigns top / middle / bottom system-warning layouts to contiguous warning cards. */
    private static void flushWarningGroupToMap(
            @NonNull List<Preference> cards, @NonNull Map<Preference, Integer> targetLayouts) {
        cards.removeIf(pref -> pref == null || !pref.isVisible());
        final int size = cards.size();
        for (int i = 0; i < size; i++) {
            final Preference pref = cards.get(i);
            targetLayouts.put(pref, resolveWarningLayout(isSystemWarningComposeCard(pref), i, size));
        }
        cards.clear();
    }

    /**
     * Undo stale adaptive-card layout assignment on preferences that require bespoke views
     * (e.g. MainSwitch after a prior helper regression).
     */
    private static void sanitizeProtectedPreferenceLayouts(@NonNull PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference child = group.getPreference(i);
            if (child instanceof PreferenceGroup) {
                sanitizeProtectedPreferenceLayouts((PreferenceGroup) child);
            }
            if (child instanceof MainSwitchPreference
                    && hasAdaptiveClickableCardLayoutInternal(child)) {
                restoreMainSwitchLayout(child);
                child.getExtras().remove(EXTRA_DYNAMIC_ADAPTIVE_CARD);
            } else if (isSeekBarPreference(child)
                    && hasAdaptiveClickableCardLayoutInternal(child)
                    && !hasAdaptiveSeekbarCardLayoutInternal(child)) {
                repairSeekBarLayout(child);
                child.getExtras().remove(EXTRA_DYNAMIC_ADAPTIVE_CARD);
            }
        }
    }

    /** Restores the type-specific adaptive seekbar card layout for a preference row. */
    public static void repairSeekBarCardLayout(@NonNull Preference preference) {
        repairSeekBarLayout(preference);
    }

    private static void repairSeekBarLayout(@NonNull Preference preference) {
        if (preference instanceof LabeledSeekBarPreference) {
            preference.setLayoutResource(R.layout.adaptive_labeled_seekbar_card_progress);
        } else if (preference instanceof BalanceSeekBarPreference) {
            preference.setLayoutResource(R.layout.adaptive_balance_seekbar_card_progress);
        } else if (preference instanceof VolumeSeekBarPreference) {
            preference.setLayoutResource(R.layout.adaptive_volume_card_progress);
        } else if (preference instanceof SeekBarPreference) {
            SeekBarPreference.applyAdaptiveCardLayout((SeekBarPreference) preference);
        }
    }

    private static void restoreMainSwitchLayout(@NonNull Preference preference) {
        final boolean expressive = SettingsThemeHelper.isExpressiveTheme(preference.getContext());
        final int layout = expressive
                ? com.android.settingslib.widget.mainswitch.R.layout
                        .settingslib_expressive_main_switch_layout
                : com.android.settingslib.widget.mainswitch.R.layout.settingslib_main_switch_layout;
        preference.setLayoutResource(layout);
    }

    /** Preferences that own bespoke layouts must never receive dynamic card layouts. */
    private static boolean shouldAllowDynamicLayout(@NonNull Preference preference) {
        // Contiguous system-warning cards may be reassigned top/middle/bottom variants.
        if (isSystemWarningCard(preference)) {
            return true;
        }
        return !(preference instanceof GroupSectionDividerMixin
                || preference instanceof MainSwitchPreference
                || preference instanceof SettingsMainSwitchPreference
                || preference instanceof ComposeMainSwitchPreference
                || preference instanceof PrimarySwitchPreference
                || preference instanceof HomepagePreference
                || preference instanceof TwoTargetPreference
                || preference instanceof EditTextPreference
                || preference instanceof ListPreference
                || preference instanceof DropDownPreference
                || preference instanceof ActionButtonsPreference
                || preference instanceof ComposePreference
                || preference instanceof IllustrationPreference
                || preference instanceof LayoutPreference
                || preference instanceof TopIntroPreference
                || preference instanceof BannerMessagePreference
                || preference instanceof FooterPreference
                || isSwitchPreference(preference)
                || isSeekBarPreference(preference)
                || hasNonAdaptiveCustomLayout(preference));
    }

    private static boolean assignDynamicLayout(@NonNull Preference pref, int layout) {
        if (!shouldAllowDynamicLayout(pref)) {
            return false;
        }
        if (pref.getLayoutResource() == layout
                && pref.getExtras().getBoolean(EXTRA_DYNAMIC_ADAPTIVE_CARD, false)) {
            return false;
        }
        pref.setLayoutResource(layout);
        pref.getExtras().putBoolean(EXTRA_DYNAMIC_ADAPTIVE_CARD, true);
        return true;
    }

    private static boolean removeStaleDynamicLayouts(
            @NonNull PreferenceGroup group, @NonNull Map<Preference, Integer> targetLayouts) {
        boolean changed = false;
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference child = group.getPreference(i);
            if (child instanceof PreferenceCategory) {
                changed |= removeStaleDynamicLayouts((PreferenceCategory) child, targetLayouts);
                continue;
            }
            if (child.getExtras().getBoolean(EXTRA_DYNAMIC_ADAPTIVE_CARD, false)
                    && !targetLayouts.containsKey(child)) {
                child.getExtras().remove(EXTRA_DYNAMIC_ADAPTIVE_CARD);
                if (isSystemWarningCard(child)) {
                    child.setLayoutResource(isSystemWarningComposeCard(child)
                            ? R.layout.system_warning_preference_compose_card
                            : R.layout.system_warning_preference_card);
                } else if (shouldAllowDynamicLayout(child)) {
                    child.setLayoutResource(DEFAULT_LAYOUT);
                }
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Assign top / middle / bottom card layouts to an ordered list of rows (e.g. recent-app
     * lists). Includes non-selectable placeholder rows so empty-state banners stay in the stack.
     *
     * @return true if any preference layout changed
     */
    public static boolean applyListCardLayouts(@Nullable List<Preference> preferences) {
        if (preferences == null || preferences.isEmpty()) {
            return false;
        }
        final List<Preference> visible = new ArrayList<>();
        for (Preference preference : preferences) {
            if (preference != null && preference.isVisible()) {
                visible.add(preference);
            }
        }
        final int size = visible.size();
        if (size == 0) {
            return false;
        }
        boolean changed = false;
        for (int i = 0; i < size; i++) {
            final Preference preference = visible.get(i);
            final int layout = resolveLayout(CardLayoutKind.PLAIN, i, size);
            if (preference.getLayoutResource() == layout
                    && preference.getExtras().getBoolean(EXTRA_DYNAMIC_ADAPTIVE_CARD, false)) {
                continue;
            }
            preference.setLayoutResource(layout);
            preference.getExtras().putBoolean(EXTRA_DYNAMIC_ADAPTIVE_CARD, true);
            changed = true;
        }
        return changed;
    }

    /** Assign top / middle / bottom layouts to visible children of a category (runtime tiles). */
    public static boolean applyGroupedLayoutsToCategory(@Nullable PreferenceCategory category) {
        if (category == null) {
            return false;
        }
        final Map<Preference, Integer> targetLayouts = new HashMap<>();
        final List<Preference> group = new ArrayList<>();
        final List<Preference> warningGroup = new ArrayList<>();
        for (int i = 0; i < category.getPreferenceCount(); i++) {
            final Preference child = category.getPreference(i);
            if (isSystemWarningCard(child)) {
                flushGroupToMap(group, targetLayouts);
                warningGroup.add(child);
            } else if (isCardGroupSeparator(child)) {
                flushGroupToMap(group, targetLayouts);
                flushWarningGroupToMap(warningGroup, targetLayouts);
            } else if (isCardCandidate(child)) {
                flushWarningGroupToMap(warningGroup, targetLayouts);
                if (!group.isEmpty()) {
                    final CardLayoutKind incomingKind = getCardLayoutKind(child);
                    final CardLayoutKind lastKind = getCardLayoutKind(
                            group.get(group.size() - 1));
                    if (incomingKind != lastKind) {
                        flushGroupToMap(group, targetLayouts);
                    }
                }
                group.add(child);
            } else {
                flushGroupToMap(group, targetLayouts);
                flushWarningGroupToMap(warningGroup, targetLayouts);
            }
        }
        flushGroupToMap(group, targetLayouts);
        flushWarningGroupToMap(warningGroup, targetLayouts);
        boolean changed = false;
        for (Map.Entry<Preference, Integer> entry : targetLayouts.entrySet()) {
            changed |= assignDynamicLayout(entry.getKey(), entry.getValue());
        }
        return changed;
    }

    private static CardLayoutKind getCardLayoutKind(@NonNull Preference pref) {
        if (pref instanceof ComposePreference) {
            return CardLayoutKind.COMPOSE;
        }
        if (isTwoTargetCardPreference(pref)) {
            return CardLayoutKind.TWO_TARGET;
        }
        if (isSwitchPreference(pref)) {
            return CardLayoutKind.SWITCH;
        }
        return CardLayoutKind.PLAIN;
    }

    private static int resolveLayout(@NonNull CardLayoutKind kind, int index, int size) {
        final boolean single = size == 1;
        final boolean top = index == 0;
        final boolean bottom = index == size - 1;

        switch (kind) {
            case COMPOSE:
                if (single) return R.layout.adaptive_preference_compose_card;
                if (top) return R.layout.adaptive_preference_compose_card_top;
                if (bottom) return R.layout.adaptive_preference_compose_card_bottom;
                return R.layout.adaptive_preference_compose_card_middle;
            case SWITCH:
                if (single) return R.layout.adaptive_preference_card_top_switch;
                if (top) return R.layout.adaptive_preference_card_top_switch;
                if (bottom) return R.layout.adaptive_preference_card_bottom_switch;
                return R.layout.adaptive_preference_card_middle_switch;
            case TWO_TARGET:
                if (single) return R.layout.adaptive_preference_card_two_target;
                if (top) return R.layout.adaptive_preference_card_two_target_top;
                if (bottom) return R.layout.adaptive_preference_card_two_target_bottom;
                return R.layout.adaptive_preference_card_two_target_middle;
            case PLAIN:
            default:
                if (single) return R.layout.adaptive_preference_card;
                if (top) return R.layout.adaptive_preference_card_top;
                if (bottom) return R.layout.adaptive_preference_card_bottom;
                return R.layout.adaptive_preference_card_middle;
        }
    }

    private static int resolveWarningLayout(boolean compose, int index, int size) {
        final boolean single = size == 1;
        final boolean top = index == 0;
        final boolean bottom = index == size - 1;
        if (compose) {
            if (single) return R.layout.system_warning_preference_compose_card;
            if (top) return R.layout.system_warning_preference_compose_card_top;
            if (bottom) return R.layout.system_warning_preference_compose_card_bottom;
            return R.layout.system_warning_preference_compose_card_middle;
        }
        if (single) return R.layout.system_warning_preference_card;
        if (top) return R.layout.system_warning_preference_card_top;
        if (bottom) return R.layout.system_warning_preference_card_bottom;
        return R.layout.system_warning_preference_card_middle;
    }

    /** True when this preference uses a grouped adaptive card layout. */
    public static boolean hasAdaptiveCardLayout(@Nullable Preference preference) {
        return preference != null && hasAdaptiveClickableCardLayoutInternal(preference);
    }

    /** True when the inflated row includes an adaptive/system card {@code container}. */
    public static boolean hasAdaptiveCardContainer(@Nullable View itemView) {
        return itemView != null && itemView.findViewById(R.id.container) != null;
    }

    /**
     * Ripple card surfaces must not consume touches meant for row widgets (seekbar, spinner,
     * radio, switch) or the preference row click handler.
     */
    public static void releaseCardSurfaceTouchHandling(@Nullable View itemView) {
        final View cardSurface = findCardSurface(itemView);
        if (cardSurface == null) {
            return;
        }
        cardSurface.setClickable(false);
        cardSurface.setLongClickable(false);
        cardSurface.setFocusable(false);
        cardSurface.setOnClickListener(null);
        cardSurface.setOnTouchListener((v, event) -> false);
    }

    /** True for any preference row that hosts a draggable seekbar widget. */
    public static boolean isSeekBarRowPreference(@Nullable Preference preference) {
        return isSeekBarPreference(preference) || hasAdaptiveSeekbarCardLayoutInternal(preference);
    }

    /**
     * Ensures card ripples do not steal drags; the seekbar widget receives touches directly.
     * Also blocks RecyclerView from intercepting horizontal drags on the seekbar track.
     */
    public static void finalizeSeekBarRowTouchHandling(
            @Nullable View itemView, @Nullable View seekBar) {
        releaseCardSurfaceTouchHandling(itemView);
        if (itemView != null) {
            itemView.setClickable(false);
            itemView.setLongClickable(false);
        }
        if (seekBar != null) {
            seekBar.setClickable(true);
            seekBar.setEnabled(seekBar.isEnabled());
            seekBar.setFocusable(true);
            seekBar.setFocusableInTouchMode(true);
            seekBar.setOnTouchListener((v, event) -> {
                final int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    for (ViewParent parent = v.getParent(); parent != null;
                            parent = parent.getParent()) {
                        parent.requestDisallowInterceptTouchEvent(true);
                    }
                } else if (action == MotionEvent.ACTION_UP
                        || action == MotionEvent.ACTION_CANCEL) {
                    for (ViewParent parent = v.getParent(); parent != null;
                            parent = parent.getParent()) {
                        parent.requestDisallowInterceptTouchEvent(false);
                    }
                }
                return false;
            });
        }
    }

    @Nullable
    public static SeekBar findSeekBarInRow(@Nullable View itemView) {
        if (itemView == null) {
            return null;
        }
        View seekBar = itemView.findViewById(com.android.internal.R.id.seekbar);
        if (seekBar == null) {
            seekBar = itemView.findViewById(R.id.adaptive_preference_seekbar);
        }
        if (seekBar == null) {
            final View seekbarFrame = itemView.findViewById(R.id.seekbar_frame);
            if (seekbarFrame != null) {
                seekBar = seekbarFrame.findViewById(com.android.internal.R.id.seekbar);
            }
        }
        return seekBar instanceof SeekBar ? (SeekBar) seekBar : null;
    }

    /**
     * Activates a card-wrapped preference row. Uses {@link View#callOnClick()} so taps work even
     * when the row is not marked clickable (common for dialog and navigation preferences).
     */
    public static void activateCardRowClick(
            @NonNull Preference preference, @NonNull View itemView) {
        if (!preference.isEnabled() || !preference.isSelectable()) {
            return;
        }
        if (prefersDialogOnRowClick(preference)) {
            final PreferenceManager manager = preference.getPreferenceManager();
            if (manager != null) {
                final PreferenceManager.OnDisplayPreferenceDialogListener listener =
                        manager.getOnDisplayPreferenceDialogListener();
                if (listener != null) {
                    listener.onDisplayPreferenceDialog(preference);
                    return;
                }
            }
        }
        final Preference.OnPreferenceClickListener clickListener =
                preference.getOnPreferenceClickListener();
        if (clickListener != null && clickListener.onPreferenceClick(preference)) {
            return;
        }
        final PreferenceManager manager = preference.getPreferenceManager();
        if (manager != null) {
            final PreferenceManager.OnPreferenceTreeClickListener treeListener =
                    manager.getOnPreferenceTreeClickListener();
            if (treeListener != null && treeListener.onPreferenceTreeClick(preference)) {
                return;
            }
        }
        if (!itemView.callOnClick()) {
            itemView.setClickable(true);
            itemView.performClick();
        }
    }

    @Nullable
    private static View findCardSurface(@Nullable View itemView) {
        if (itemView == null) {
            return null;
        }
        View cardSurface = itemView.findViewById(R.id.container);
        if (cardSurface == null && itemView instanceof android.view.ViewGroup group
                && group.getChildCount() > 0) {
            cardSurface = group.getChildAt(0);
        }
        return cardSurface;
    }

    /**
     * Forward taps on the inner card surface to the preference row click handler.
     * Excludes seekbars, inline dropdown spinners, and dialog preferences so widgets
     * and {@link ListPreference} dialogs keep direct row touches.
     */
    public static boolean shouldBindAdaptiveCardClickTarget(@Nullable Preference preference) {
        if (preference == null || !preference.isSelectable()) {
            return false;
        }
        if (prefersDirectWidgetInteraction(preference)
                || prefersDialogOnRowClick(preference)) {
            return false;
        }
        if (preference instanceof SelectorWithWidgetPreference) {
            return hasAdaptiveClickableCardLayoutInternal(preference)
                    || hasAdaptiveSwitchCardLayoutInternal(preference);
        }
        return hasAdaptiveClickableCardLayoutInternal(preference)
                || hasAdaptiveSwitchCardLayoutInternal(preference)
                || hasAdaptiveTwoTargetCardLayoutInternal(preference)
                || hasSystemCardLayout(preference);
    }

    /** True when the row hosts a widget that must receive touches directly (not via itemView). */
    public static boolean prefersDirectWidgetInteraction(@Nullable Preference preference) {
        if (preference == null) {
            return false;
        }
        return isSeekBarPreference(preference)
                || hasAdaptiveSeekbarCardLayoutInternal(preference)
                || preference instanceof DropDownPreference
                || preference instanceof ActionButtonsPreference;
    }

    /**
     * True when the row opens a dialog on tap. Card surfaces must not intercept these touches.
     */
    public static boolean prefersDialogOnRowClick(@Nullable Preference preference) {
        if (preference == null) {
            return false;
        }
        return preference instanceof ListPreference
                || preference instanceof MultiSelectListPreference
                || preference instanceof EditTextPreference
                || preference instanceof DialogPreference;
    }

    /**
     * True when the row owns its own card background (adaptive, system, intro, footer, etc.).
     * Expressive list backgrounds must not be painted on these rows.
     */
    public static boolean shouldSuppressExpressiveRowBackground(
            @Nullable Preference preference) {
        if (preference == null) {
            return false;
        }
        if (hasAdaptiveClickableCardLayoutInternal(preference)
                || hasAdaptiveSeekbarCardLayoutInternal(preference)
                || hasAdaptiveSwitchCardLayoutInternal(preference)
                || hasSystemCardLayout(preference)) {
            return true;
        }
        return preference instanceof TopIntroPreference
                || preference instanceof FooterPreference
                || preference instanceof IllustrationPreference
                || preference instanceof LayoutPreference
                || preference instanceof BannerMessagePreference
                || preference instanceof TipCardPreference
                || preference instanceof UsageProgressBarPreference;
    }

    private static boolean hasExplicitAdaptiveCardLayout(@Nullable Preference preference) {
        if (preference == null
                || preference.getExtras().getBoolean(EXTRA_DYNAMIC_ADAPTIVE_CARD, false)) {
            return false;
        }
        return hasAdaptiveClickableCardLayoutInternal(preference)
                || hasAdaptiveSeekbarCardLayoutInternal(preference)
                || hasAdaptiveSwitchCardLayoutInternal(preference)
                || hasAdaptiveTwoTargetCardLayoutInternal(preference);
    }

    private static boolean isCardCandidate(@Nullable Preference preference) {
        if (preference == null || !preference.isVisible() || !preference.isSelectable()) {
            return false;
        }
        if (preference instanceof GroupSectionDividerMixin
                || preference instanceof MainSwitchPreference
                || preference instanceof SettingsMainSwitchPreference
                || preference instanceof ComposeMainSwitchPreference
                || preference instanceof PrimarySwitchPreference
                || preference instanceof HomepagePreference
                || preference instanceof TwoTargetPreference
                || preference instanceof EditTextPreference
                || preference instanceof ListPreference
                || preference instanceof DropDownPreference
                || preference instanceof ActionButtonsPreference
                || preference instanceof ComposePreference
                || isSwitchPreference(preference)) {
            return false;
        }
        if (hasExplicitAdaptiveCardLayout(preference)) {
            return false;
        }
        if (isSeekBarPreference(preference) || hasNonAdaptiveCustomLayout(preference)) {
            return false;
        }
        if (hasSystemCardLayout(preference)) {
            return false;
        }
        if (preference instanceof FooterPreference
                || preference instanceof IllustrationPreference
                || preference instanceof LayoutPreference
                || preference instanceof TopIntroPreference
                || preference instanceof BannerMessagePreference
                || preference instanceof TipCardPreference
                || preference instanceof UsageProgressBarPreference) {
            return false;
        }
        final String simpleName = preference.getClass().getSimpleName();
        if (simpleName.contains("SeekBar")
                || simpleName.contains("ProgressBar")
                || "BatteryHeaderTextPreference".equals(simpleName)) {
            return false;
        }
        return true;
    }

    /** Icon + title rows (RestrictedPreference, etc.) — not inline primary switches. */
    private static boolean isTwoTargetCardPreference(@NonNull Preference preference) {
        return preference instanceof TwoTargetPreference && preference.getIcon() != null;
    }

    private static boolean isSwitchPreference(@NonNull Preference preference) {
        if (preference instanceof SwitchPreference
                || preference instanceof SwitchPreferenceCompat
                || preference instanceof RestrictedSwitchPreference
                || preference instanceof SelectorWithWidgetPreference) {
            return true;
        }
        // Lineage SelfRemovingSwitchPreference and similar custom toggles.
        return preference.getClass().getName().contains("SwitchPreference");
    }

    /**
     * XML-declared adaptive cards or non-warning system cards (features / help / advice / AI).
     * Contiguous {@code system_warning_*} cards are grouped separately — see
     * {@link #flushWarningGroupToMap}.
     */
    private static boolean isCardGroupSeparator(@Nullable Preference preference) {
        if (preference == null) {
            return false;
        }
        if (isSystemWarningCard(preference)) {
            return false;
        }
        return hasExplicitAdaptiveCardLayout(preference) || hasSystemCardLayout(preference);
    }

    private static boolean isSystemWarningCard(@Nullable Preference preference) {
        if (preference == null) {
            return false;
        }
        final int layout = preference.getLayoutResource();
        if (layout == 0 || layout == DEFAULT_LAYOUT) {
            return false;
        }
        try {
            final String layoutName = preference.getContext().getResources()
                    .getResourceEntryName(layout);
            return layoutName.startsWith("system_warning_preference");
        } catch (Resources.NotFoundException e) {
            return false;
        }
    }

    private static boolean isSystemWarningComposeCard(@NonNull Preference preference) {
        if (preference instanceof ComposePreference) {
            return true;
        }
        final int layout = preference.getLayoutResource();
        if (layout == 0 || layout == DEFAULT_LAYOUT) {
            return false;
        }
        try {
            final String layoutName = preference.getContext().getResources()
                    .getResourceEntryName(layout);
            return layoutName.startsWith("system_warning_preference_compose");
        } catch (Resources.NotFoundException e) {
            return false;
        }
    }

    private static boolean hasSystemCardLayout(@NonNull Preference preference) {
        final int layout = preference.getLayoutResource();
        if (layout == 0 || layout == DEFAULT_LAYOUT) {
            return false;
        }
        try {
            final String layoutName = preference.getContext().getResources()
                    .getResourceEntryName(layout);
            return layoutName.startsWith("system_warning_preference")
                    || layoutName.startsWith("system_features_preference")
                    || layoutName.startsWith("system_help_preference")
                    || layoutName.startsWith("system_advice_preference")
                    || layoutName.startsWith("system_ai_card")
                    || layoutName.startsWith("system_ai_intro")
                    || layoutName.startsWith("system_ai_hero");
        } catch (Resources.NotFoundException e) {
            return false;
        }
    }

    private static boolean isSeekBarPreference(@NonNull Preference preference) {
        return preference instanceof SeekBarPreference
                || preference instanceof LabeledSeekBarPreference
                || preference instanceof BalanceSeekBarPreference
                || preference instanceof VolumeSeekBarPreference
                || preference instanceof androidx.preference.SeekBarPreference
                || preference.getClass().getSimpleName().contains("SeekBar");
    }

    private static boolean hasNonAdaptiveCustomLayout(@NonNull Preference preference) {
        final int layout = preference.getLayoutResource();
        if (layout == 0 || layout == DEFAULT_LAYOUT) {
            return false;
        }

        try {
            final Resources resources = preference.getContext().getResources();
            final String layoutName = resources.getResourceEntryName(layout);
            if (layoutName.startsWith("adaptive_preference_card")
                    || layoutName.startsWith("adaptive_preference_compose_card")
                    || layoutName.startsWith("adaptive_labeled_seekbar_card")
                    || layoutName.startsWith("adaptive_balance_seekbar_card")
                    || layoutName.startsWith("adaptive_vibration_card")
                    || layoutName.startsWith("adaptive_volume_card")) {
                return false;
            }
            if (TextUtils.equals(layoutName, "preference_compose")) {
                return false;
            }
            if (TextUtils.equals(layoutName, "switch_preference")
                    || TextUtils.equals(layoutName, "switch_preference_compat")
                    || TextUtils.equals(layoutName, "preference")
                    || TextUtils.equals(layoutName, "preference_material")) {
                return false;
            }
            return true;
        } catch (Resources.NotFoundException e) {
            // Authenticator-injected prefs (e.g. microG preferences_auth) often carry foreign
            // package layout IDs Settings cannot resolve. Treat as non-custom so adaptive cards
            // can replace the layout; otherwise rows keep a broken layout and taps look dead.
            Log.w(TAG, "Unknown layout resource on " + preference.getKey()
                    + "; allowing adaptive card layout", e);
            return false;
        }
    }


    private static boolean hasAdaptiveClickableCardLayoutInternal(@NonNull Preference preference) {
        final int layout = preference.getLayoutResource();
        if (layout == 0 || layout == DEFAULT_LAYOUT) {
            return false;
        }
        try {
            final String layoutName = preference.getContext().getResources()
                    .getResourceEntryName(layout);
            return (layoutName.startsWith("adaptive_preference_card")
                    || layoutName.startsWith("adaptive_preference_compose_card"))
                    && !layoutName.contains("seekbar")
                    && !layoutName.contains("_switch");
        } catch (Resources.NotFoundException e) {
            return false;
        }
    }

    private static boolean hasAdaptiveSeekbarCardLayoutInternal(@NonNull Preference preference) {
        final int layout = preference.getLayoutResource();
        if (layout == 0 || layout == DEFAULT_LAYOUT) {
            return false;
        }
        try {
            final String layoutName = preference.getContext().getResources()
                    .getResourceEntryName(layout);
            return layoutName.startsWith("adaptive_labeled_seekbar_card")
                    || layoutName.startsWith("adaptive_balance_seekbar_card")
                    || layoutName.startsWith("adaptive_vibration_card")
                    || layoutName.startsWith("adaptive_volume_card")
                    || layoutName.startsWith("adaptive_preference_card_seekbar");
        } catch (Resources.NotFoundException e) {
            return false;
        }
    }

    private static boolean hasAdaptiveSwitchCardLayoutInternal(@NonNull Preference preference) {
        final int layout = preference.getLayoutResource();
        if (layout == 0 || layout == DEFAULT_LAYOUT) {
            return false;
        }
        try {
            final String layoutName = preference.getContext().getResources()
                    .getResourceEntryName(layout);
            return layoutName.contains("_switch");
        } catch (Resources.NotFoundException e) {
            return false;
        }
    }

    private static boolean hasAdaptiveTwoTargetCardLayoutInternal(@NonNull Preference preference) {
        final int layout = preference.getLayoutResource();
        if (layout == 0 || layout == DEFAULT_LAYOUT) {
            return false;
        }
        try {
            final String layoutName = preference.getContext().getResources()
                    .getResourceEntryName(layout);
            return layoutName.contains("two_target");
        } catch (Resources.NotFoundException e) {
            return false;
        }
    }
}
