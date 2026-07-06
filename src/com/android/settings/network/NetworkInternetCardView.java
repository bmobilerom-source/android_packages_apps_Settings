/*
 * Copyright (C) 2025 BashaMobile
 *
 * Network Internet Settings Card View — 2x2 card grid for Network & internet.
 */

package com.android.settings.network;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.os.UserManager;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.network.telephony.SimRepository;
import com.android.settings.network.tether.TetherSettings;
import com.android.settingslib.TetherUtil;

/**
 * Custom view for network internet settings card navigation on {@link NetworkDashboardFragment}.
 */
public class NetworkInternetCardView extends LinearLayout {
    private static final String TAG = "NetworkInternetCardView";

    private View mInternetCard;
    private View mCallsSmsCard;
    private View mMobileNetworkCard;
    private View mTetherCard;

    public NetworkInternetCardView(Context context) {
        this(context, null);
    }

    public NetworkInternetCardView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public NetworkInternetCardView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        setupCardClicks();
        applyRestrictionAndCapabilityVisibility();
    }

    private void setupCardClicks() {
        mInternetCard = findViewById(R.id.network_card_internet);
        if (mInternetCard != null) {
            mInternetCard.setOnClickListener(v -> launchInternetSettings());
        }

        mCallsSmsCard = findViewById(R.id.network_card_calls_sms);
        if (mCallsSmsCard != null) {
            mCallsSmsCard.setOnClickListener(v -> launchCallsSmsSettings());
        }

        mMobileNetworkCard = findViewById(R.id.network_card_mobile_network);
        if (mMobileNetworkCard != null) {
            mMobileNetworkCard.setOnClickListener(v -> launchMobileNetworkSettings());
        }

        mTetherCard = findViewById(R.id.network_card_tether);
        if (mTetherCard != null) {
            mTetherCard.setOnClickListener(v -> launchTetherSettings());
        }
    }

    private void applyRestrictionAndCapabilityVisibility() {
        final Context context = getContext();
        final UserManager userManager = context.getSystemService(UserManager.class);

        if (mInternetCard != null) {
            final boolean blocked = userManager != null
                    && userManager.hasUserRestriction(UserManager.DISALLOW_CONFIG_WIFI);
            setCardEnabled(mInternetCard, !blocked);
        }

        if (mCallsSmsCard != null) {
            final boolean blocked = userManager != null
                    && userManager.hasUserRestriction(UserManager.DISALLOW_CONFIG_MOBILE_NETWORKS);
            final boolean simVisible = SubscriptionUtil.isSimHardwareVisible(context);
            setCardVisible(mCallsSmsCard, simVisible && !blocked);
        }

        if (mMobileNetworkCard != null) {
            final boolean showMobile = new SimRepository(context).showMobileNetworkPageEntrance();
            final boolean blocked = userManager != null
                    && userManager.hasUserRestriction(UserManager.DISALLOW_CONFIG_MOBILE_NETWORKS);
            setCardVisible(mMobileNetworkCard, showMobile && !blocked);
        }

        if (mTetherCard != null) {
            final boolean tetherAvailable = TetherUtil.isTetherAvailable(context);
            final boolean blocked = userManager != null
                    && userManager.hasUserRestriction(UserManager.DISALLOW_CONFIG_TETHERING);
            setCardVisible(mTetherCard, tetherAvailable && !blocked);
        }
    }

    private static void setCardVisible(View card, boolean visible) {
        card.setVisibility(visible ? VISIBLE : GONE);
    }

    private static void setCardEnabled(View card, boolean enabled) {
        card.setEnabled(enabled);
        card.setAlpha(enabled ? 1f : 0.45f);
    }

    private static final int SOURCE_METRICS_CATEGORY = SettingsEnums.SETTINGS_NETWORK_CATEGORY;

    private void launchInternetSettings() {
        try {
            new SubSettingLauncher(getContext())
                    .setDestination(NetworkProviderSettings.class.getName())
                    .setTitleRes(R.string.provider_internet_settings)
                    .setSourceMetricsCategory(SOURCE_METRICS_CATEGORY)
                    .launch();
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch Internet Settings", e);
        }
    }

    private void launchCallsSmsSettings() {
        try {
            new SubSettingLauncher(getContext())
                    .setDestination(NetworkProviderCallsSmsFragment.class.getName())
                    .setTitleRes(R.string.calls_and_sms)
                    .setSourceMetricsCategory(SOURCE_METRICS_CATEGORY)
                    .launch();
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch Calls and SMS Settings", e);
        }
    }

    private void launchMobileNetworkSettings() {
        try {
            new SubSettingLauncher(getContext())
                    .setDestination(MobileNetworkListFragment.class.getName())
                    .setTitleRes(R.string.provider_network_settings_title)
                    .setSourceMetricsCategory(SOURCE_METRICS_CATEGORY)
                    .launch();
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch Mobile Network Settings", e);
            try {
                Intent intent = new Intent(android.provider.Settings.ACTION_NETWORK_OPERATOR_SETTINGS);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(intent);
            } catch (Exception e2) {
                Log.e(TAG, "Failed to launch fallback Mobile Network Settings", e2);
            }
        }
    }

    private void launchTetherSettings() {
        try {
            new SubSettingLauncher(getContext())
                    .setDestination(TetherSettings.class.getName())
                    .setTitleRes(R.string.tether_settings_title_all)
                    .setSourceMetricsCategory(SOURCE_METRICS_CATEGORY)
                    .launch();
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch Tether Settings", e);
        }
    }
}
