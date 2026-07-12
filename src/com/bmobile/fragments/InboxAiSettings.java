/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

/** Shared Settings.System keys for BMobile Inbox AI. */
public final class InboxAiSettings {

    public static final String PACKAGE_NAME = "com.bmobile.inboxai";
    public static final String ACTION_ERASE_ALL = "com.bmobile.inboxai.action.ERASE_ALL";
    public static final String ACTION_FEED_CHANGED = "com.bmobile.inboxai.action.FEED_CHANGED";
    public static final String ACTION_DOWNLOAD_MODEL = "com.bmobile.inboxai.action.DOWNLOAD_MODEL";
    public static final String ACTION_MODEL_DOWNLOAD_COMPLETE =
            "com.bmobile.inboxai.action.MODEL_DOWNLOAD_COMPLETE";
    public static final String ACTION_SETTINGS_CHANGED = "com.bmobile.inboxai.action.SETTINGS_CHANGED";

    public static final String KEY_ENABLED = "bmobile_inboxai_enabled";
    public static final String KEY_OUT_NOTIF = "bmobile_inboxai_out_notif";
    public static final String KEY_OUT_FEED = "bmobile_inboxai_out_feed";
    public static final String KEY_OUT_AOD = "bmobile_inboxai_out_aod";
    public static final String KEY_OUT_OVERLAY = "bmobile_inboxai_out_overlay";
    public static final String KEY_INGEST_CALLS = "bmobile_inboxai_ingest_calls";
    public static final String KEY_INGEST_INCOMING = "bmobile_inboxai_ingest_incoming";
    public static final String KEY_MODEL_MODE = "bmobile_inboxai_model_mode";
    public static final String KEY_MODEL_INSTALLED_MASK = "bmobile_inboxai_model_installed_mode";
    public static final String KEY_FEED_SAVED_ONLY = "bmobile_inboxai_feed_saved_only";
    public static final String KEY_ERASE_DELETE_MODELS = "bmobile_inboxai_erase_delete_models";
    public static final String KEY_RETENTION_DAYS = "bmobile_inboxai_retention_days";
    public static final String KEY_ALLOWLIST_ENABLED = "bmobile_inboxai_allowlist_enabled";
    public static final String KEY_PACKAGE_ALLOWLIST = "bmobile_inboxai_package_allowlist";
    public static final String KEY_ALLOWLIST_CONTACTS = "bmobile_inboxai_allowlist_contacts";
    public static final String KEY_GATE_SCREEN_OFF = "bmobile_inboxai_gate_screen_off";
    public static final String KEY_GATE_DND = "bmobile_inboxai_gate_dnd";
    public static final String KEY_OVERLAY_URGENT_ONLY = "bmobile_inboxai_overlay_urgent_only";
    public static final String KEY_DIGEST_ENABLED = "bmobile_inboxai_digest_enabled";
    public static final String KEY_DIGEST_MORNING = "bmobile_inboxai_digest_morning_hour";
    public static final String KEY_DIGEST_EVENING = "bmobile_inboxai_digest_evening_hour";
    public static final String KEY_FEED_VIEW = "bmobile_inboxai_feed_view";
    public static final String KEY_JOURNAL_ENABLED = "bmobile_inboxai_journal_enabled";
    public static final String KEY_JOURNAL_SNIPPETS = "bmobile_inboxai_journal_snippets";
    public static final String KEY_JOURNAL_PARENT_LOCK = "bmobile_inboxai_journal_parent_lock";
    public static final String KEY_QUIET_HOURS_ENABLED = "bmobile_inboxai_quiet_hours_enabled";
    public static final String KEY_QUIET_START = "bmobile_inboxai_quiet_start_hour";
    public static final String KEY_QUIET_END = "bmobile_inboxai_quiet_end_hour";
    public static final String KEY_DIAGNOSTICS = "bmobile_inboxai_diagnostics";
    public static final String KEY_LAST_ERASE_MS = "bmobile_inboxai_last_erase_ms";

    public static final int DEFAULT_DIGEST_MORNING = 8;
    public static final int DEFAULT_DIGEST_EVENING = 18;
    public static final int DEFAULT_QUIET_START = 22;
    public static final int DEFAULT_QUIET_END = 7;
    public static final String DEFAULT_FEED_VIEW = "grouped";

    public static final int DEFAULT_RETENTION_DAYS = 30;

    public static final int MODE_NONE = -1;
    public static final int MODE_QUICK = 0;
    public static final int MODE_SMART = 1;
    public static final int MODE_BETTER = 2;
    public static final int MODE_LOGIC = 3;
    public static final int MODE_SCHOLAR = 4;
    public static final int MODE_ULTIMATE = 5;
    public static final int MODE_HISTORIAN = 6;
    public static final int MODE_FACTS = 7;
    public static final int MODE_TINY = 9;
    public static final int MODE_FLASH = 10;
    public static final int MODE_SUPER = 11;
    public static final int MODE_HIGHEST_CATALOG = MODE_SUPER;
    public static final int DEFAULT_MODEL_MODE = MODE_NONE;

    private InboxAiSettings() {}

    public static int modeToBit(int mode) {
        if (mode < MODE_QUICK || mode > MODE_HIGHEST_CATALOG) {
            return 0;
        }
        return 1 << mode;
    }

    public static boolean isModeBitSet(int mask, int mode) {
        return (mask & modeToBit(mode)) != 0;
    }
}
