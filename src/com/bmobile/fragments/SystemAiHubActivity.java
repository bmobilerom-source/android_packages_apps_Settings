/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.settings.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;

/** System AI hub: Study Helper / Photo Check / Inbox AI only. */
public final class SystemAiHubActivity extends AppCompatActivity {

    public static Intent createIntent(Context context) {
        return new Intent(context, SystemAiHubActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_system_ai_hub);
        SystemAiHubUi.applyContentInsets(findViewById(R.id.system_ai_content_root),
                R.id.system_ai_toolbar, R.id.system_ai_scroll);
        SystemAiHubUi.setupToolbar(this, findViewById(R.id.system_ai_toolbar));

        MaterialCardView studyCard = findViewById(R.id.system_ai_card_study);
        MaterialCardView photoCard = findViewById(R.id.system_ai_card_photo);
        MaterialCardView inboxCard = findViewById(R.id.system_ai_card_inbox);

        studyCard.setOnClickListener(v -> openStudyHelper());
        photoCard.setOnClickListener(v -> openPhotoCheckApp());
        inboxCard.setOnClickListener(v -> openInboxAi());

        refreshStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void refreshStatus() {
        boolean study = StudyHelperPreferenceController.isInstalled(this);
        boolean photo = PhotoCheckPreferenceController.isInstalled(this);
        boolean inbox = InboxAiPreferenceController.isInstalled(this);

        setCardEnabled(R.id.system_ai_card_study, study);
        setCardEnabled(R.id.system_ai_card_photo, photo);
        setCardEnabled(R.id.system_ai_card_inbox, inbox);

        TextView status = findViewById(R.id.system_ai_status_line);
        if (status != null) {
            status.setText(study && photo && inbox
                    ? R.string.system_ai_status_all_ready
                    : R.string.system_ai_status_partial);
        }
    }

    private void setCardEnabled(int viewId, boolean enabled) {
        View card = findViewById(viewId);
        if (card != null) {
            card.setEnabled(enabled);
            card.setAlpha(enabled ? 1f : 0.45f);
        }
    }

    private void openStudyHelper() {
        if (!StudyHelperPreferenceController.isInstalled(this)) {
            Toast.makeText(this, R.string.system_ai_tool_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(StudyHelperHubActivity.createIntent(this));
    }

    private void openInboxAi() {
        if (!InboxAiPreferenceController.isInstalled(this)) {
            Toast.makeText(this, R.string.system_ai_tool_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(InboxAiHubActivity.createIntent(this));
    }

    private void openPhotoCheckApp() {
        if (!PhotoCheckPreferenceController.isInstalled(this)) {
            Toast.makeText(this, R.string.system_ai_tool_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = getPackageManager().getLaunchIntentForPackage(
                PhotoCheckSettings.PACKAGE_NAME);
        if (intent == null) {
            intent = new Intent();
            intent.setClassName(PhotoCheckSettings.PACKAGE_NAME,
                    PhotoCheckSettings.PACKAGE_NAME + ".ui.PhotoCheckActivity");
        } else {
            intent.setFlags(0);
        }
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.system_ai_tool_unavailable, Toast.LENGTH_SHORT).show();
        }
    }
}
