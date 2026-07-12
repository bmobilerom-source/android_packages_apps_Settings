/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.SwitchPreference;
import androidx.preference.SwitchPreferenceCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.R;
import com.google.android.material.materialswitch.MaterialSwitch;

/** Applies Photo Check–like page background + brand-blue toggles to System AI surfaces. */
public final class SystemAiUiHelper {

    private SystemAiUiHelper() {}

    public static void applyPageChrome(@NonNull PreferenceFragmentCompat fragment) {
        final RecyclerView list = fragment.getListView();
        if (list == null) {
            return;
        }
        // One page surface only — painting every ancestor creates visible “layers”.
        list.setBackgroundResource(R.drawable.system_ai_page_bg);
        list.setClipToPadding(false);
        final int bottom = fragment.getResources().getDimensionPixelSize(
                R.dimen.system_ai_content_bottom);
        list.setPadding(list.getPaddingLeft(), list.getPaddingTop(),
                list.getPaddingRight(), Math.max(list.getPaddingBottom(), bottom));

        final View root = fragment.getView();
        if (root != null) {
            root.setBackgroundResource(R.drawable.system_ai_page_bg);
        }

        final Activity activity = fragment.getActivity();
        if (activity != null) {
            SystemAiHubUi.applySystemBars(activity);
        }

        bindSwitchWidgets(fragment);

        list.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(@NonNull View view) {
                tintSwitches(view);
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View view) {
            }
        });
        list.post(() -> {
            if (list.getAdapter() != null) {
                list.getAdapter().notifyDataSetChanged();
            }
            tintSwitches(list);
        });
    }

    /** Force brand-blue MaterialSwitch / SwitchCompat tint (hubs + preference rows). */
    public static void applyBrandSwitchTint(@NonNull View switchView) {
        if (switchView instanceof MaterialSwitch) {
            applyMaterialSwitchTint((MaterialSwitch) switchView);
        } else if (switchView instanceof SwitchCompat) {
            applySwitchCompatTint((SwitchCompat) switchView);
        }
    }

    /** Prefer SwitchCompat widget before preference rows bind (avoids MaterialSwitch FC). */
    public static void bindSwitchWidgets(@NonNull PreferenceFragmentCompat fragment) {
        if (fragment.getPreferenceScreen() == null) {
            return;
        }
        assignSwitchWidgetRecursive(fragment.getPreferenceScreen());
    }

    private static void assignSwitchWidgetRecursive(Preference preference) {
        if (preference instanceof PreferenceGroup) {
            PreferenceGroup group = (PreferenceGroup) preference;
            for (int i = 0; i < group.getPreferenceCount(); i++) {
                assignSwitchWidgetRecursive(group.getPreference(i));
            }
            return;
        }
        if (preference instanceof SwitchPreferenceCompat
                || preference instanceof SwitchPreference) {
            preference.setWidgetLayoutResource(R.layout.system_ai_preference_widget_switch);
        }
    }

    private static void tintSwitches(View root) {
        if (root == null) {
            return;
        }
        if (root instanceof MaterialSwitch) {
            applyMaterialSwitchTint((MaterialSwitch) root);
            return;
        }
        if (root instanceof SwitchCompat) {
            applySwitchCompatTint((SwitchCompat) root);
            return;
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                tintSwitches(group.getChildAt(i));
            }
        }
    }

    private static void applyMaterialSwitchTint(MaterialSwitch sw) {
        ColorStateList track = ContextCompat.getColorStateList(sw.getContext(),
                R.color.system_ai_switch_track);
        ColorStateList thumb = ContextCompat.getColorStateList(sw.getContext(),
                R.color.system_ai_switch_thumb);
        ColorStateList decoration = ContextCompat.getColorStateList(sw.getContext(),
                R.color.system_ai_switch_track_decoration);
        if (track != null) {
            sw.setTrackTintList(track);
        }
        if (thumb != null) {
            sw.setThumbTintList(thumb);
            sw.setThumbIconTintList(thumb);
        }
        if (decoration != null) {
            sw.setTrackDecorationTintList(decoration);
        }
    }

    private static void applySwitchCompatTint(SwitchCompat sw) {
        ColorStateList track = ContextCompat.getColorStateList(sw.getContext(),
                R.color.system_ai_switch_track);
        ColorStateList thumb = ContextCompat.getColorStateList(sw.getContext(),
                R.color.system_ai_switch_thumb);
        if (track != null) {
            sw.setTrackTintList(track);
        }
        if (thumb != null) {
            sw.setThumbTintList(thumb);
        }
    }
}
