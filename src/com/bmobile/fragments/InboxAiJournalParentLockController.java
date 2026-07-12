/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;

/**
 * Parent lock for Safety Journal — device credential required when opening the journal.
 * Default on. Backed by {@code bmobile_inboxai_journal_parent_lock}.
 */
public class InboxAiJournalParentLockController extends InboxAiSystemToggleController {

    public InboxAiJournalParentLockController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSettings.KEY_JOURNAL_PARENT_LOCK, 1);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        boolean ok = super.setChecked(isChecked);
        if (ok) {
            Intent intent = new Intent(InboxAiSettings.ACTION_SETTINGS_CHANGED);
            intent.setPackage(InboxAiSettings.PACKAGE_NAME);
            mContext.sendBroadcast(intent);
        }
        return ok;
    }
}
