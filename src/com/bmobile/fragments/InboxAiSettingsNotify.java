/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;

final class InboxAiSettingsNotify {
    private InboxAiSettingsNotify() {}

    static void ping(Context context) {
        context.sendBroadcast(new Intent(InboxAiSettings.ACTION_SETTINGS_CHANGED)
                .setPackage(InboxAiSettings.PACKAGE_NAME));
    }
}
