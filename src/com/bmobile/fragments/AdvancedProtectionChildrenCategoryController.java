/*
 * Copyright (C) 2026 BashaMobile
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.core.BasePreferenceController;

/** Shows the customize-children category only while the master switch is on. */
public class AdvancedProtectionChildrenCategoryController extends BasePreferenceController {

    public AdvancedProtectionChildrenCategoryController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AdvancedProtectionHelper.isMasterEnabled(mContext)
                ? AVAILABLE
                : CONDITIONALLY_UNAVAILABLE;
    }
}
