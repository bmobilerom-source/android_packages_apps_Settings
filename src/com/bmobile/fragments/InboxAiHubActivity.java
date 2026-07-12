/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import androidx.appcompat.widget.SwitchCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

/** Photo Check–seamless Inbox AI hub. */
public final class InboxAiHubActivity extends AppCompatActivity {

    private SwitchCompat mEnableSwitch;
    private TextView mEnableHint;
    private TextView mStatAccess;
    private TextView mStatPower;
    private TextView mStatFeed;
    private TextView mStatusLine;
    private MaterialButton mFeedBtn;
    private BroadcastReceiver mReceiver;
    private boolean mAppLockPending;
    private boolean mUpdatingEnableSwitch;
    private final Handler mHandler = new Handler(Looper.getMainLooper());

    public static Intent createIntent(Context context) {
        return new Intent(context, InboxAiHubActivity.class);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inbox_ai_hub);
        SystemAiHubUi.applyContentInsets(findViewById(R.id.inbox_ai_content_root),
                R.id.inbox_ai_toolbar, R.id.inbox_ai_scroll);
        SystemAiHubUi.setupToolbar(this, (MaterialToolbar) findViewById(R.id.inbox_ai_toolbar));

        mEnableSwitch = findViewById(R.id.inbox_ai_enable_switch);
        SystemAiUiHelper.applyBrandSwitchTint(mEnableSwitch);
        mEnableHint = findViewById(R.id.inbox_ai_enable_hint);
        mStatAccess = findViewById(R.id.inbox_ai_stat_access);
        mStatPower = findViewById(R.id.inbox_ai_stat_power);
        mStatFeed = findViewById(R.id.inbox_ai_stat_feed);
        mStatusLine = findViewById(R.id.inbox_ai_status_line);
        mFeedBtn = findViewById(R.id.inbox_ai_btn_feed);

        mEnableSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (mUpdatingEnableSwitch) {
                return;
            }
            setEnabled(isChecked);
        });

        findViewById(R.id.inbox_ai_btn_setup).setOnClickListener(v -> openFragment(
                InboxAiSettingsFragment.class.getName(), R.string.inbox_ai_advanced_title));
        findViewById(R.id.inbox_ai_btn_feed).setOnClickListener(v -> openFragment(
                InboxAiFeedFragment.class.getName(), R.string.inbox_ai_feed_title));
        View journal = findViewById(R.id.inbox_ai_btn_journal);
        if (journal != null) {
            journal.setOnClickListener(v -> openJournal());
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (mReceiver == null) {
            mReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refreshUi();
                }
            };
        }
        IntentFilter filter = new IntentFilter();
        filter.addAction(InboxAiSettings.ACTION_FEED_CHANGED);
        filter.addAction(InboxAiSettings.ACTION_MODEL_DOWNLOAD_COMPLETE);
        registerReceiver(mReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onStop() {
        if (mReceiver != null) {
            unregisterReceiver(mReceiver);
        }
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        final String pageId = getClass().getName();
        if (AppLockChecker.shouldChallenge(this, pageId)) {
            mAppLockPending = true;
            AppLockChecker.launchChallenge(this, pageId, AppLockChecker.REQUEST_APP_LOCK_CHALLENGE);
            return;
        }
        mAppLockPending = false;
        refreshUi();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == AppLockChecker.REQUEST_APP_LOCK_CHALLENGE) {
            mAppLockPending = false;
            if (AppLockChecker.handleChallengeResult(requestCode, resultCode)) {
                finish();
            }
        }
    }

    @Override
    protected void onPause() {
        // Only drop the unlock session when leaving this hub. Revoking on every pause
        // (child SubSettings / Journal) forces App Lock again and feels like a back hang.
        if (!mAppLockPending && isFinishing()) {
            AppLockHelper helper = AppLockHelper.get(this);
            if (helper != null && helper.isPageProtected(getClass().getName())) {
                helper.revokeSession(getClass().getName());
            }
        }
        super.onPause();
    }

    private void setEnabled(boolean enabled) {
        boolean wrote = Settings.System.putInt(getContentResolver(), InboxAiSettings.KEY_ENABLED,
                enabled ? 1 : 0);
        if (!wrote) {
            Toast.makeText(this, R.string.inbox_ai_enable_write_failed, Toast.LENGTH_SHORT).show();
            mUpdatingEnableSwitch = true;
            mEnableSwitch.setChecked(!enabled);
            mUpdatingEnableSwitch = false;
            return;
        }
        InboxAiBridge.notifySettingsChanged(this);
        refreshUi();
    }

    private void openFragment(String destination, int titleRes) {
        new SubSettingLauncher(this)
                .setDestination(destination)
                .setTitleRes(titleRes)
                .setSourceMetricsCategory(MetricsProto.MetricsEvent.CUSTOM_SETTINGS)
                .launch();
    }

    private void openJournal() {
        Intent intent = new Intent("com.bmobile.inboxai.action.OPEN_JOURNAL");
        intent.setPackage(InboxAiSettings.PACKAGE_NAME);
        intent.putExtra("page", "schedule");
        if (intent.resolveActivity(getPackageManager()) == null) {
            Toast.makeText(this, R.string.system_ai_tool_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(intent);
    }

    private void refreshUi() {
        mHandler.post(() -> {
            boolean enabled = Settings.System.getInt(getContentResolver(),
                    InboxAiSettings.KEY_ENABLED, 0) == 1;
            int granted = InboxAiPermissionHelper.countGranted(this);
            InboxAiBridge.InboxStatus status = InboxAiBridge.readStatus(this);

            mUpdatingEnableSwitch = true;
            mEnableSwitch.setChecked(enabled);
            mUpdatingEnableSwitch = false;

            mStatAccess.setText(granted + "/3");
            mStatPower.setText(enabled ? R.string.inbox_ai_stat_on : R.string.inbox_ai_stat_off);
            mStatFeed.setText(String.valueOf(Math.max(0, status.countToday)));

            if (!enabled) {
                if (granted < 3) {
                    mEnableHint.setText(getString(R.string.inbox_ai_enable_summary_setup_first,
                            granted));
                    mStatusLine.setText(getString(R.string.inbox_ai_setup_summary_progress,
                            granted));
                } else {
                    mEnableHint.setText(R.string.inbox_ai_enable_summary_ready_to_turn_on);
                    mStatusLine.setText(R.string.inbox_ai_setup_summary_ready);
                }
            } else {
                String label = status.modelReady
                        ? InboxAiModeLabels.label(status.modelMode) : "heuristic";
                CharSequence onSummary = getString(R.string.inbox_ai_enable_summary_on,
                        status.countToday, label);
                mEnableHint.setText(onSummary);
                mStatusLine.setText(onSummary);
            }

            mFeedBtn.setEnabled(enabled);
        });
    }
}
