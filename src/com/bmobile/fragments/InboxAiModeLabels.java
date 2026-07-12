/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

/** Human-readable labels for Inbox AI model tiers. */
public final class InboxAiModeLabels {

    private InboxAiModeLabels() {}

    public static String label(int mode) {
        switch (mode) {
            case InboxAiSettings.MODE_NONE:
                return "Diary";
            case InboxAiSettings.MODE_QUICK:
                return "Quick";
            case InboxAiSettings.MODE_BETTER:
                return "Better";
            case InboxAiSettings.MODE_LOGIC:
                return "Swift";
            case InboxAiSettings.MODE_SCHOLAR:
                return "Scholar";
            case InboxAiSettings.MODE_ULTIMATE:
                return "Ultimate";
            case InboxAiSettings.MODE_SUPER:
                return "Super";
            case InboxAiSettings.MODE_HISTORIAN:
                return "Historian";
            case InboxAiSettings.MODE_FACTS:
                return "Plus";
            case InboxAiSettings.MODE_TINY:
                return "Tiny";
            case InboxAiSettings.MODE_FLASH:
                return "Flash";
            case InboxAiSettings.MODE_SMART:
            default:
                return "Smart";
        }
    }
}
