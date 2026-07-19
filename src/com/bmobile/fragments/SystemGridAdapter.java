package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;

import java.util.List;

class SystemGridAdapter extends RecyclerView.Adapter<SystemGridAdapter.CardVH> {

    private static final String TAG = "SystemGridAdapter";
    private static final String EMERGENCY_INFO_PACKAGE = "com.android.emergency";
    private static final String SAFEALERT_SETTINGS_ACTIVITY =
            "com.bmobile.safealert.ui.SafeAlertSettingsActivity";
    private static final String ACTION_OPEN_SETTINGS = "com.bmobile.safealert.OPEN_SETTINGS";
    private static final String EXTRA_INITIAL_SCREEN =
            "com.bmobile.safealert.extra.INITIAL_SCREEN";
    /** Opens SafeAlert SOS mode screen. */
    static final String SAFEALERT_SOS_DESTINATION = "safealert:sos_mode";
    static final String TAPTAP_DESTINATION =
            "component:com.kieronquinn.app.taptap/"
                    + "com.kieronquinn.app.taptap.ui.activities.MainActivity";

    static final int CARD_ALTERNATING = 0;
    static final int CARD_RESET = 2;
    static final int CARD_SYSTEM_FEATURES = 3;

    static class CardItem {
        final int cardStyle;
        final int iconResId;
        final int titleResId;
        final int summaryResId;
        final String destFragment;

        CardItem(int iconResId, int titleResId, int summaryResId, String destFragment) {
            this(CARD_ALTERNATING, iconResId, titleResId, summaryResId, destFragment);
        }

        CardItem(int cardStyle, int iconResId, int titleResId, int summaryResId,
                String destFragment) {
            this.cardStyle = cardStyle;
            this.iconResId = iconResId;
            this.titleResId = titleResId;
            this.summaryResId = summaryResId;
            this.destFragment = destFragment;
        }
    }

    static class CardVH extends RecyclerView.ViewHolder {
        final ImageView iconView;
        final TextView titleView;
        final TextView summaryView;

        CardVH(@NonNull View itemView) {
            super(itemView);
            this.iconView = itemView.findViewById(android.R.id.icon);
            this.titleView = itemView.findViewById(android.R.id.title);
            this.summaryView = itemView.findViewById(android.R.id.summary);
        }
    }

    private final Context context;
    private final List<CardItem> items;
    private final int sourceMetrics;

    SystemGridAdapter(Context context, List<CardItem> items, int sourceMetrics) {
        this.context = context;
        this.items = items;
        this.sourceMetrics = sourceMetrics;
    }

    private int getSafeMetrics() {
        return sourceMetrics > 0
                ? sourceMetrics
                : com.android.internal.logging.nano.MetricsProto.MetricsEvent.CUSTOM_SETTINGS;
    }

    @NonNull
    @Override
    public CardVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        final int layoutRes;
        if (viewType == CARD_RESET) {
            layoutRes = R.layout.system_grid_reset_card;
        } else if (viewType == CARD_SYSTEM_FEATURES) {
            layoutRes = R.layout.system_grid_study_helper_card;
        } else {
            layoutRes = (viewType == 0)
                    ? R.layout.system_grid_card_left
                    : R.layout.system_grid_card_right;
        }
        View view = LayoutInflater.from(parent.getContext())
                .inflate(layoutRes, parent, false);
        return new CardVH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardVH holder, int position) {
        CardItem item = items.get(position);
        if (holder.iconView != null) {
            if (item.iconResId != 0 && item.cardStyle == CARD_SYSTEM_FEATURES) {
                holder.iconView.setVisibility(View.VISIBLE);
                holder.iconView.setImageResource(item.iconResId);
            } else {
                holder.iconView.setVisibility(View.GONE);
            }
        }
        holder.titleView.setText(item.titleResId);
        if (item.summaryResId != 0) {
            holder.summaryView.setVisibility(View.VISIBLE);
            holder.summaryView.setText(item.summaryResId);
        } else {
            holder.summaryView.setVisibility(View.GONE);
        }
        holder.itemView.setOnClickListener(v -> launchDestination(item));
    }

    private void launchDestination(CardItem item) {
        if (item.destFragment.startsWith("url:")) {
            try {
                android.net.Uri uri = android.net.Uri.parse(item.destFragment.substring(4));
                Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (Exception e) {
                Log.e("SystemGridAdapter", "Failed to open URL: " + item.destFragment, e);
                showUnavailableToast();
            }
        } else if (item.destFragment.startsWith("component:")) {
            String[] parts = item.destFragment.substring("component:".length()).split("/", 2);
            if (parts.length == 2) {
                launchComponent(parts[0], parts[1]);
            } else {
                showUnavailableToast();
            }
        } else if (item.destFragment.startsWith("safealert:")) {
            final String screen = item.destFragment.substring("safealert:".length());
            launchSafeAlert("sos_mode".equals(screen) ? "sos_mode" : null);
        } else if (item.destFragment.contains("com.android.systemui.tuner.TunerActivity")) {
            launchComponent("com.android.systemui",
                    "com.android.systemui.tuner.TunerActivity");
        } else if (item.destFragment.contains("UserBackupSettingsActivity")) {
            launchComponent("com.android.settings",
                    "com.android.settings.backup.UserBackupSettingsActivity");
        } else if (item.destFragment.contains("TransportActivity")) {
            try {
                new SubSettingLauncher(context)
                        .setDestination(com.android.settings.backup.transport
                                .TransportFragment.class.getName())
                        .setTitleRes(R.string.backup_transport_title)
                        .setSourceMetricsCategory(getSafeMetrics())
                        .launch();
            } catch (Exception e) {
                Log.e("SystemGridAdapter", "Failed to launch TransportFragment", e);
                showUnavailableToast();
            }
        } else if (item.destFragment.startsWith("org.lineageos.lineageparts.")) {
            launchComponent("org.lineageos.lineageparts", item.destFragment);
        } else if (item.destFragment.contains("AppDashboardFragment")
                || item.destFragment.contains("applications.AppDashboardFragment")) {
            try {
                new SubSettingLauncher(context)
                        .setDestination(com.android.settings.applications
                                .AppDashboardFragment.class.getName())
                        .setTitleRes(item.titleResId)
                        .setSourceMetricsCategory(getSafeMetrics())
                        .launch();
            } catch (Exception e) {
                Log.e("SystemGridAdapter", "Failed to launch AppDashboardFragment", e);
                showUnavailableToast();
            }
        } else {
            try {
                new SubSettingLauncher(context)
                        .setDestination(item.destFragment)
                        .setTitleRes(item.titleResId)
                        .setArguments(new Bundle())
                        .setSourceMetricsCategory(getSafeMetrics())
                        .launch();
            } catch (Exception e) {
                Log.e("SystemGridAdapter", "Failed to launch fragment: "
                        + item.destFragment, e);
                showUnavailableToast();
            }
        }
    }

    private void launchSafeAlert(@androidx.annotation.Nullable String initialScreen) {
        if (!isEmergencyInfoInstalled()) {
            Toast.makeText(context, R.string.bmobile_safealert_not_installed,
                    Toast.LENGTH_LONG).show();
            return;
        }
        try {
            Intent intent = new Intent(ACTION_OPEN_SETTINGS);
            intent.setClassName(EMERGENCY_INFO_PACKAGE, SAFEALERT_SETTINGS_ACTIVITY);
            if (initialScreen != null) {
                intent.putExtra(EXTRA_INITIAL_SCREEN, initialScreen);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to open SafeAlert", e);
            Toast.makeText(context, R.string.bmobile_safealert_open_failed,
                    Toast.LENGTH_LONG).show();
        }
    }

    private boolean isEmergencyInfoInstalled() {
        try {
            context.getPackageManager().getPackageInfo(EMERGENCY_INFO_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private void launchComponent(String packageName, String className) {
        try {
            ComponentName component = new ComponentName(packageName, className);
            PackageManager pm = context.getPackageManager();
            pm.getActivityInfo(component, 0);
            Intent intent = new Intent();
            intent.setComponent(component);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (PackageManager.NameNotFoundException e) {
            Log.e("SystemGridAdapter", "Activity not found: " + className, e);
            showUnavailableToast();
        } catch (SecurityException e) {
            Log.e("SystemGridAdapter", "Permission denied to launch: " + className, e);
            showUnavailableToast();
        } catch (Exception e) {
            Log.e("SystemGridAdapter", "Failed to launch: " + className, e);
            showUnavailableToast();
        }
    }

    private void showUnavailableToast() {
        Toast.makeText(context, R.string.system_tuner_not_available,
                Toast.LENGTH_SHORT).show();
    }

    private boolean isFullWidthCard(CardItem item) {
        return item.cardStyle == CARD_RESET || item.cardStyle == CARD_SYSTEM_FEATURES;
    }

    @Override
    public int getItemViewType(int position) {
        CardItem item = items.get(position);
        if (item.cardStyle == CARD_RESET) {
            return CARD_RESET;
        }
        if (item.cardStyle == CARD_SYSTEM_FEATURES) {
            return CARD_SYSTEM_FEATURES;
        }
        int columnIndex = 0;
        for (int i = 0; i < position; i++) {
            if (!isFullWidthCard(items.get(i))) {
                columnIndex++;
            }
        }
        return columnIndex % 2;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}
