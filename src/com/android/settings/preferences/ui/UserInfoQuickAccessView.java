/*
 * Embeds System Basic Defaults–style Quick Access cards on BMobile / YR User Info.
 */
package com.android.settings.preferences.ui;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.util.AttributeSet;
import android.widget.LinearLayout;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.homepage.DashboardStyleHelper;
import com.bmobile.fragments.SystemBasicDefaultsAdapter;

import java.util.ArrayList;
import java.util.List;

public class UserInfoQuickAccessView extends LinearLayout {

    public UserInfoQuickAccessView(Context context) {
        super(context);
    }

    public UserInfoQuickAccessView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public UserInfoQuickAccessView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        setupGrid();
    }

    private void setupGrid() {
        final RecyclerView rv = findViewById(R.id.system_basic_defaults_recycler);
        final Activity activity = findActivity(getContext());
        if (rv == null || activity == null) {
            return;
        }

        final GridLayoutManager layoutManager = new GridLayoutManager(getContext(), 3);
        rv.setLayoutManager(layoutManager);
        rv.setNestedScrollingEnabled(false);

        final List<SystemBasicDefaultsAdapter.CardItem> items = new ArrayList<>();
        final int type = SystemBasicDefaultsAdapter.CARD_TYPE_CIRCULAR_BUTTON;
        final boolean bmobile = DashboardStyleHelper.isBmobileStyle(
                DashboardStyleHelper.getDashboardStyle(getContext()));

        items.add(new SystemBasicDefaultsAdapter.CardItem(
                type,
                R.string.bmobile_accounts_title,
                R.string.bmobile_accounts_summary,
                R.drawable.ic_account_circle_24dp,
                "accounts"));

        if (bmobile) {
            items.add(new SystemBasicDefaultsAdapter.CardItem(
                    type,
                    R.string.userinfo_qa_store_title,
                    R.string.userinfo_qa_store_summary,
                    R.drawable.ic_apps_filled,
                    "aurora_store"));
        }

        if (isEmergencyInfoInstalled(getContext())) {
            items.add(new SystemBasicDefaultsAdapter.CardItem(
                    type,
                    R.string.bmobile_safealert_sos_mode_title,
                    R.string.bmobile_safealert_sos_mode_summary,
                    R.drawable.ic_settings_emergency_filled,
                    "sos_mode"));
            items.add(new SystemBasicDefaultsAdapter.CardItem(
                    type,
                    R.string.userinfo_qa_guides_title,
                    R.string.bmobile_kidsafety_guides_summary,
                    R.drawable.ic_settings_emergency_filled,
                    "kidsafety"));
        }

        items.add(new SystemBasicDefaultsAdapter.CardItem(
                type,
                R.string.yr_your_chat_title,
                R.string.yr_your_chat_summary,
                R.drawable.ic_notifications_filled,
                "arcane_chat"));
        items.add(new SystemBasicDefaultsAdapter.CardItem(
                type,
                R.string.daily_journal_title,
                R.string.daily_journal_summary,
                R.drawable.ic_settings_display_filled,
                "daily_you"));

        rv.setAdapter(new SystemBasicDefaultsAdapter(
                activity, items, MetricsProto.MetricsEvent.CUSTOM_SETTINGS));
    }

    private static boolean isEmergencyInfoInstalled(Context context) {
        try {
            context.getPackageManager().getPackageInfo("com.android.emergency", 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static Activity findActivity(Context context) {
        Context c = context;
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity) {
                return (Activity) c;
            }
            c = ((ContextWrapper) c).getBaseContext();
        }
        return null;
    }
}
