package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.GridLayoutManager;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;

import android.provider.Settings;

import android.os.UserHandle;
import android.content.res.ColorStateList;
import android.graphics.Color;

import java.util.List;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

class SecurityPrivacyGridAdapter extends RecyclerView.Adapter<SecurityPrivacyGridAdapter.CardVH> {
    static final int CARD_TYPE_STANDARD = 0;
    static final int CARD_TYPE_MONET_COLOR = 1;
    static final int CARD_TYPE_LOCKSCREEN = 2;
    static final int CARD_TYPE_THEME_PACKS = 3;
    static final int CARD_TYPE_WIDE = 4;
    static final int CARD_TYPE_SMALL = 5;
    static final int CARD_TYPE_WALLPAPERS = 6;
    static final int CARD_TYPE_BUTTON = 7;
    static final int CARD_TYPE_TIME_DISPLAY = 8;
    static final int CARD_TYPE_PLACEHOLDER = 9; // Empty placeholder for grid alignment
    static final int CARD_TYPE_SECURITY_HEADER = 10; // Security info header card

    static class CardItem {
        final int cardType;
        final int titleResId;
        final int summaryResId;
        final String destFragment;
        final Integer iconResId;
        final boolean isToggle;
        final String toggleKey; // Settings.Secure or Settings.System key for toggle state
        
        CardItem(int cardType, int titleResId, int summaryResId, String destFragment, Integer iconResId) {
            this(cardType, titleResId, summaryResId, destFragment, iconResId, false, null);
        }
        
        CardItem(int cardType, int titleResId, int summaryResId, String destFragment, Integer iconResId, boolean isToggle, String toggleKey) {
            this.cardType = cardType;
            this.titleResId = titleResId;
            this.summaryResId = summaryResId;
            this.destFragment = destFragment;
            this.iconResId = iconResId;
            this.isToggle = isToggle;
            this.toggleKey = toggleKey;
        }
    }

    static class CardVH extends RecyclerView.ViewHolder {
        final ImageView iconView;
        final TextView titleView;
        final TextView summaryView;
        final LinearLayout colorSwatchesLayout;
        final android.widget.TextClock lockscreenClock;
        final TextView timeDisplay;
        final LinearLayout themePacksButtons;
        final View themePackButtonLeft;
        final View themePackButtonRight;
        final android.widget.TextClock aodClock;
        
        CardVH(@NonNull View itemView) {
            super(itemView);
            this.iconView = itemView.findViewById(android.R.id.icon);
            this.titleView = itemView.findViewById(android.R.id.title);
            this.summaryView = itemView.findViewById(android.R.id.summary);
            this.colorSwatchesLayout = itemView.findViewById(R.id.color_swatches_layout);
            this.lockscreenClock = itemView.findViewById(R.id.lockscreen_clock_preview);
            this.timeDisplay = itemView.findViewById(R.id.time_display);
            this.themePacksButtons = itemView.findViewById(R.id.theme_pack_buttons_layout);
            this.themePackButtonLeft = itemView.findViewById(R.id.theme_pack_button_left);
            this.themePackButtonRight = itemView.findViewById(R.id.theme_pack_button_right);
            this.aodClock = itemView.findViewById(R.id.card_clock);
        }
    }

    private final android.app.Activity activity;
    private final List<CardItem> items;
    private final int sourceMetrics;
    private final Runnable headerClickListener;

    SecurityPrivacyGridAdapter(android.app.Activity activity, List<CardItem> items,
            int sourceMetrics) {
        this(activity, items, sourceMetrics, null);
    }

    SecurityPrivacyGridAdapter(android.app.Activity activity, List<CardItem> items,
            int sourceMetrics, Runnable headerClickListener) {
        this.activity = activity;
        this.items = items;
        this.sourceMetrics = sourceMetrics;
        this.headerClickListener = headerClickListener;
    }

    int getSpanSizeForPosition(int position) {
        if (position >= 0 && position < items.size()) {
            CardItem item = items.get(position);
            if (item != null
                    && (item.cardType == CARD_TYPE_WIDE
                    || item.cardType == CARD_TYPE_SECURITY_HEADER)) {
                return 2;
            }
        }
        return 1;
    }

    @NonNull
    @Override
    public CardVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutRes;
        switch (viewType) {
            case CARD_TYPE_MONET_COLOR:
                layoutRes = R.layout.securitygrid_card_monet_color;
                break;
            case CARD_TYPE_LOCKSCREEN:
                layoutRes = R.layout.securitygrid_card_lockscreen;
                break;
            case CARD_TYPE_THEME_PACKS:
                layoutRes = R.layout.securitygrid_card_theme_packs;
                break;
            case CARD_TYPE_WALLPAPERS:
                layoutRes = R.layout.securitygrid_card_wallpapers;
                break;
            case CARD_TYPE_WIDE:
                layoutRes = R.layout.securitygrid_card_wide;
                break;
            case CARD_TYPE_SMALL:
                layoutRes = R.layout.securitygrid_card_small;
                break;
            case 100: // Left button
                layoutRes = R.layout.securitygrid_card_button_left;
                break;
            case 101: // Right button
                layoutRes = R.layout.securitygrid_card_button_right;
                break;
            case CARD_TYPE_TIME_DISPLAY:
                layoutRes = R.layout.securitygrid_card_time_display;
                break;
            case CARD_TYPE_PLACEHOLDER:
                layoutRes = R.layout.securitygrid_card_placeholder;
                break;
            case CARD_TYPE_SECURITY_HEADER:
                layoutRes = R.layout.securitygrid_card_header;
                break;
            default:
                layoutRes = R.layout.securitygrid_card_standard;
                break;
        }
        View view = LayoutInflater.from(parent.getContext())
                .inflate(layoutRes, parent, false);
        return new CardVH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CardVH holder, int position) {
        try {
            if (position < 0 || position >= items.size()) {
                return;
            }
            
            CardItem item = items.get(position);
            if (item == null) {
                return;
            }
            
            // Set title and summary
            if (holder.titleView != null) {
                if (item.isToggle && item.toggleKey != null) {
                    boolean isEnabled = isToggleEnabled(item.toggleKey);
                    int stateLabelRes = isEnabled ? R.string.securitygrid_toggle_on
                            : R.string.securitygrid_toggle_off;
                    holder.titleView.setText(activity.getString(item.titleResId) + " · "
                            + activity.getString(stateLabelRes));
                    holder.titleView.setTextColor(isEnabled
                            ? activity.getColor(R.color.securitygrid_toggle_on_text)
                            : resolvePrimaryTextColor());
                } else {
                    holder.titleView.setText(item.titleResId);
                    holder.titleView.setTextColor(resolvePrimaryTextColor());
                }
            }
            if (holder.summaryView != null) {
                if (item.isToggle && item.toggleKey != null) {
                    bindToggleSummary(holder, item, isToggleEnabled(item.toggleKey));
                } else if (item.summaryResId != 0) {
                    holder.summaryView.setText(item.summaryResId);
                    holder.summaryView.setVisibility(View.GONE);
                } else {
                    holder.summaryView.setVisibility(View.GONE);
                }
            }
            
            // Handle icon - show icons for small cards, hide for others
            // Hide icons if not available to prevent crashes
            if (holder.iconView != null) {
                if (item.cardType == CARD_TYPE_SMALL && item.iconResId != null) {
                    try {
                        holder.iconView.setImageResource(item.iconResId);
                        holder.iconView.setVisibility(View.VISIBLE);
                    } catch (android.content.res.Resources.NotFoundException e) {
                        Log.w("SecurityPrivacyGridAdapter", "Icon not found: " + item.iconResId, e);
                        holder.iconView.setVisibility(View.GONE);
                    }
                } else {
                    holder.iconView.setVisibility(View.GONE);
                }
            }
            
            // Handle special card types
            if (item.cardType == CARD_TYPE_MONET_COLOR && holder.colorSwatchesLayout != null) {
                holder.colorSwatchesLayout.setVisibility(View.VISIBLE);
            }
            
            // Handle LockScreen card - TextClock handles time automatically
            if (item.cardType == CARD_TYPE_LOCKSCREEN && holder.lockscreenClock != null) {
                // TextClock will automatically update, no manual setting needed
                holder.lockscreenClock.setVisibility(View.VISIBLE);
            }
            
            // Handle Theme Packs buttons - make them independently clickable
            if (item.cardType == CARD_TYPE_THEME_PACKS) {
                if (holder.themePackButtonLeft != null) {
                    holder.themePackButtonLeft.setOnClickListener(v -> {
                        // Launch left button action (e.g., icon pack)
                        launchDestination(item.destFragment, item.titleResId);
                    });
                }
                if (holder.themePackButtonRight != null) {
                    holder.themePackButtonRight.setOnClickListener(v -> {
                        // Launch right button action (e.g., font pack)
                        launchDestination(item.destFragment, item.titleResId);
                    });
                }
                
                // Make the card itself non-clickable since buttons handle clicks
                holder.itemView.setClickable(false);
                holder.itemView.setFocusable(false);
            }
            
            // Handle AOD card - TextClock handles time automatically
            if (item.cardType == CARD_TYPE_WIDE && holder.aodClock != null) {
                // TextClock will automatically update, no manual setting needed
                holder.aodClock.setVisibility(View.VISIBLE);
            }
            
            // Handle Time Display card
            if (item.cardType == CARD_TYPE_TIME_DISPLAY && holder.timeDisplay != null) {
                // For time display card, we can use TextClock or update manually
                // TextClock is already in the layout, it will update automatically
            }
            
            // Security Header card — master-password gated; opens User hub (Action Hub)
            if (item.cardType == CARD_TYPE_SECURITY_HEADER) {
                holder.itemView.setClickable(true);
                holder.itemView.setFocusable(true);
                holder.itemView.setOnClickListener(v -> {
                    if (headerClickListener != null) {
                        headerClickListener.run();
                    }
                });
            }
            
            // Ensure all cards are visible (no placeholder cards)
            holder.itemView.setVisibility(View.VISIBLE);

            // Reset card chrome before per-type handling (RecyclerView recycle safety)
            if (!item.isToggle) {
                holder.itemView.setBackgroundResource(R.drawable.adaptive_preference_card_background);
                holder.itemView.setBackgroundTintList(null);
            }
            
            // Handle toggle cards
            if (item.isToggle && item.toggleKey != null) {
                holder.itemView.setClickable(true);
                holder.itemView.setFocusable(true);

                boolean isEnabled = isToggleEnabled(item.toggleKey);
                applyToggleCardVisual(holder, isEnabled);
                bindToggleSummary(holder, item, isEnabled);

                holder.itemView.setOnClickListener(v -> {
                    Log.d("SecurityPrivacyGridAdapter", "Toggle card clicked: " + item.toggleKey);
                    if (!toggleStatusbarFeature(item.toggleKey)) {
                        return;
                    }
                    v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                    holder.itemView.post(() -> {
                        int toggledPosition = holder.getBindingAdapterPosition();
                        if (toggledPosition != RecyclerView.NO_POSITION) {
                            notifyItemChanged(toggledPosition);
                        }
                    });
                });
            } else if (item.cardType != CARD_TYPE_SECURITY_HEADER && item.destFragment != null && !item.destFragment.isEmpty()) {
                // Set click listener for regular cards - skip for security header (non-clickable)
                holder.itemView.setClickable(true);
                holder.itemView.setFocusable(true);
                holder.itemView.setOnClickListener(v -> {
                    try {
                        Log.d("SecurityPrivacyGridAdapter", "Card clicked: " + activity.getString(item.titleResId) + ", launching: " + item.destFragment);
                        launchDestination(item.destFragment, item.titleResId);
                    } catch (Exception e) {
                        Log.e("SecurityPrivacyGridAdapter", "Error launching destination: " + item.destFragment, e);
                        Toast.makeText(activity, "Error opening " + activity.getString(item.titleResId), 
                                Toast.LENGTH_SHORT).show();
                    }
                });
            } else if (item.cardType != CARD_TYPE_SECURITY_HEADER && !item.isToggle
                    && (item.destFragment == null || item.destFragment.isEmpty())) {
                // Card has no destination - make it non-clickable (toggle cards handled above)
                holder.itemView.setClickable(false);
                holder.itemView.setFocusable(false);
                Log.w("SecurityPrivacyGridAdapter", "Card has no destination: "
                        + activity.getString(item.titleResId));
            }
        } catch (Exception e) {
            Log.e("SecurityPrivacyGridAdapter", "Error in onBindViewHolder at position " + position, e);
        }
    }

    @Override
    public int getItemViewType(int position) {
        try {
            if (position >= 0 && position < items.size()) {
                CardItem item = items.get(position);
                if (item != null) {
                    // For buttons, use position to determine left/right
                    if (item.cardType == CARD_TYPE_BUTTON) {
                        return (position % 2 == 0) ? 100 : 101; // 100 = left button, 101 = right button
                    }
                    return item.cardType;
                }
            }
        } catch (Exception e) {
            Log.e("SecurityPrivacyGridAdapter", "Error in getItemViewType", e);
        }
        return CARD_TYPE_STANDARD;
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        try {
            GridLayoutManager layoutManager = (GridLayoutManager) recyclerView.getLayoutManager();
            if (layoutManager != null) {
                layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
                    @Override
                    public int getSpanSize(int position) {
                        try {
                            if (position >= 0 && position < items.size()) {
                                CardItem item = items.get(position);
                                if (item != null) {
                                    int cardType = item.cardType;
                                    // Wide cards and security header span 2 columns
                                    if (cardType == CARD_TYPE_WIDE || cardType == CARD_TYPE_SECURITY_HEADER) {
                                        return 2;
                                    }
                                    // LockScreen card spans 2 rows visually (but still 1 column)
                                    // This is handled by making it tall, not by span size
                                }
                            }
                        } catch (Exception e) {
                            Log.e("SecurityPrivacyGridAdapter", "Error in getSpanSize", e);
                        }
                        return 1;
                    }
                });
            }
        } catch (Exception e) {
            Log.e("SecurityPrivacyGridAdapter", "Error in onAttachedToRecyclerView", e);
        }
    }

    @Override
    public int getItemCount() { 
        return items.size(); 
    }
    
    /**
     * Launch destination fragment or activity - following InfinitySuite pattern
     * Adapted for Settings app using SubSettingLauncher
     */
    private void launchDestination(String destFragment, int titleResId) {
        Log.d("SecurityPrivacyGridAdapter", "Launching destination: " + destFragment + " with title: " + titleResId);
        // If no destination, use Anatolia main page as fallback
        if (destFragment == null || destFragment.isEmpty()) {
            Log.w("SecurityPrivacyGridAdapter", "Empty destination fragment, using Anatolia as fallback");
            destFragment = "com.android.settings.security.SecuritySettings";
        }
        
        try {
            // Handle special intent markers
            if (destFragment != null && destFragment.startsWith("INTENT:")) {
                String intentAction = destFragment.substring(7); // Remove "INTENT:" prefix
                if (Intent.ACTION_REVIEW_ACCESSIBILITY_SERVICES.equals(intentAction)) {
                    launchAccessibilityUsageIntent();
                    return;
                }
            }
            
            // Handle Wallpaper picker activity (like InfinitySuite)
            if (destFragment.contains("WallpaperSettings") || destFragment.contains("wallpaper")) {
                launchWallpaperPickerActivity();
                return;
            }
            
            // Handle LineageParts activities
            if (destFragment.startsWith("org.lineageos.lineageparts.")) {
                launchLineagePartsActivity(destFragment);
            } else if (destFragment.contains("UserBackupSettingsActivity")) {
                launchUserBackupActivity();
            } else {
                // Launch fragment via SubSettingLauncher (Settings app standard)
                // If fragment doesn't exist, it will fall back to Anatolia
                try {
                    launchSettingsFragment(destFragment, titleResId);
                } catch (Exception e) {
                    Log.w("SecurityPrivacyGridAdapter", "Fragment not found: " + destFragment + ", using Anatolia fallback", e);
                    // Fallback to Anatolia main page
                    try {
                        launchSettingsFragment("com.android.settings.security.SecuritySettings",
                                R.string.securitygrid_title);
                    } catch (Exception ex) {
                        // If even Anatolia fails, show error
                        showErrorToast();
                    }
                }
            }
        } catch (Exception e) {
            Log.e("SecurityPrivacyGridAdapter", "Failed to launch: " + destFragment, e);
            // Final fallback to Anatolia
            try {
                launchSettingsFragment("com.android.settings.security.SecuritySettings",
                        R.string.securitygrid_title);
            } catch (Exception fallbackException) {
                showErrorToast();
            }
        }
    }
    
    private void launchAccessibilityUsageIntent() {
        try {
            Intent intent = new Intent(Intent.ACTION_REVIEW_ACCESSIBILITY_SERVICES);
            String packageName = activity.getPackageManager().getPermissionControllerPackageName();
            if (packageName != null) {
                intent.setPackage(packageName);
            }
            activity.startActivity(intent);
        } catch (Exception e) {
            Log.e("SecurityPrivacyGridAdapter", "Failed to launch accessibility usage", e);
            showErrorToast();
        }
    }
    
    private void launchWallpaperPickerActivity() {
        try {
            Intent intent = new Intent();
            intent.setClassName("com.android.wallpaper", 
                "com.android.customization.picker.CustomizationPickerActivity");
            activity.startActivity(intent);
        } catch (Exception e) {
            Log.e("SecurityPrivacyGridAdapter", "Failed to launch wallpaper picker", e);
            showErrorToast();
        }
    }
    
    private void launchLineagePartsActivity(String className) throws Exception {
        ComponentName component = new ComponentName("org.lineageos.lineageparts", className);
        PackageManager pm = activity.getPackageManager();
        pm.getActivityInfo(component, 0);
        Intent intent = new Intent();
        intent.setComponent(component);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(intent);
    }
    
    private void launchUserBackupActivity() throws Exception {
        ComponentName component = new ComponentName("com.android.settings", 
            "com.android.settings.backup.UserBackupSettingsActivity");
        PackageManager pm = activity.getPackageManager();
        pm.getActivityInfo(component, 0);
        Intent intent = new Intent();
        intent.setComponent(component);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(intent);
    }
    
    private void launchSettingsFragment(String destFragment, int titleResId) {
        new SubSettingLauncher(activity)
            .setDestination(destFragment)
            .setTitleRes(titleResId)
            .setArguments(new Bundle())
            .setSourceMetricsCategory(sourceMetrics)
            .launch();
    }
    
    private void showErrorToast() {
        Toast.makeText(activity, R.string.securitygrid_unavailable, 
            Toast.LENGTH_SHORT).show();
    }
    
    private void bindToggleSummary(@NonNull CardVH holder, @NonNull CardItem item, boolean isEnabled) {
        if (holder.summaryView == null) {
            return;
        }
        int stateLabelRes = isEnabled ? R.string.securitygrid_toggle_on : R.string.securitygrid_toggle_off;
        int detailRes = getToggleDetailStringRes(item.toggleKey, isEnabled);
        holder.summaryView.setText(activity.getString(stateLabelRes) + " — "
                + activity.getString(detailRes));
        holder.summaryView.setVisibility(View.VISIBLE);
        holder.summaryView.setTextColor(isEnabled
                ? activity.getColor(R.color.securitygrid_toggle_on_text)
                : resolveSecondaryTextColor());
        if (holder.titleView != null) {
            CharSequence title = activity.getString(item.titleResId);
            holder.itemView.setContentDescription(title + ", "
                    + activity.getString(stateLabelRes));
        }
    }

    private int getToggleDetailStringRes(String toggleKey, boolean isEnabled) {
        if (Settings.System.SECURE_LOCKSCREEN_QS_DISABLED.equals(toggleKey)) {
            return isEnabled ? R.string.securitygrid_disable_qs_state_on
                    : R.string.securitygrid_disable_qs_state_off;
        }
        if (Settings.Secure.DISABLE_SECURE_WINDOWS.equals(toggleKey)
                || Settings.Global.WINDOW_IGNORE_SECURE.equals(toggleKey)) {
            return isEnabled ? R.string.securitygrid_window_ignore_secure_state_on
                    : R.string.securitygrid_window_ignore_secure_state_off;
        }
        return isEnabled ? R.string.securitygrid_toggle_on : R.string.securitygrid_toggle_off;
    }

    private void applyToggleCardVisual(@NonNull CardVH holder, boolean isEnabled) {
        holder.itemView.setBackgroundResource(R.drawable.adaptive_preference_card_background);
        if (isEnabled) {
            holder.itemView.setBackgroundTintList(ColorStateList.valueOf(
                    activity.getColor(R.color.securitygrid_toggle_on_card_tint)));
        } else {
            holder.itemView.setBackgroundTintList(null);
        }
    }

    private int resolveSecondaryTextColor() {
        android.util.TypedValue typedValue = new android.util.TypedValue();
        if (activity.getTheme().resolveAttribute(android.R.attr.textColorSecondary,
                typedValue, true)) {
            return typedValue.data;
        }
        return Color.GRAY;
    }

    private int resolvePrimaryTextColor() {
        android.util.TypedValue typedValue = new android.util.TypedValue();
        if (activity.getTheme().resolveAttribute(android.R.attr.textColorPrimary,
                typedValue, true)) {
            return typedValue.data;
        }
        return Color.BLACK;
    }

    /**
     * Check if a toggle is enabled based on Settings key.
     * Disable QS lives in {@link Settings.System}; window ignore secure in
     * {@link Settings.Secure#DISABLE_SECURE_WINDOWS} (WindowManager path).
     */
    private boolean isToggleEnabled(String toggleKey) {
        try {
            if (Settings.System.SECURE_LOCKSCREEN_QS_DISABLED.equals(toggleKey)) {
                return Settings.System.getIntForUser(activity.getContentResolver(), toggleKey,
                        0, UserHandle.USER_CURRENT) == 1;
            }
            if (Settings.Secure.DISABLE_SECURE_WINDOWS.equals(toggleKey)) {
                return Settings.Secure.getIntForUser(activity.getContentResolver(), toggleKey,
                        0, UserHandle.USER_CURRENT) == 1;
            }
            if (Settings.Global.WINDOW_IGNORE_SECURE.equals(toggleKey)) {
                return Settings.Global.getInt(activity.getContentResolver(), toggleKey, 0) == 1;
            }
            return Settings.Secure.getIntForUser(activity.getContentResolver(), toggleKey,
                    0, UserHandle.USER_CURRENT) == 1;
        } catch (Exception e) {
            Log.e("SecurityPrivacyGridAdapter", "Error reading toggle state for " + toggleKey, e);
            return false;
        }
    }

    /**
     * Toggle a feature on/off using the correct Settings namespace for each key.
     * @return true when the write succeeded
     */
    private boolean toggleStatusbarFeature(String toggleKey) {
        try {
            boolean currentState = isToggleEnabled(toggleKey);
            int newState = currentState ? 0 : 1;

            boolean result;
            if (Settings.System.SECURE_LOCKSCREEN_QS_DISABLED.equals(toggleKey)) {
                result = Settings.System.putIntForUser(activity.getContentResolver(), toggleKey,
                        newState, UserHandle.USER_CURRENT);
                Log.d("SecurityPrivacyGridAdapter", "Toggled " + toggleKey + " to "
                        + newState + " (System, result: " + result + ")");
            } else if (Settings.Secure.DISABLE_SECURE_WINDOWS.equals(toggleKey)) {
                // WindowManager observes Secure.DISABLE_SECURE_WINDOWS and refreshes surfaces.
                result = Settings.Secure.putIntForUser(activity.getContentResolver(), toggleKey,
                        newState, UserHandle.USER_CURRENT);
                // Keep legacy Global key in sync for Window.setFlags client-side strip.
                Settings.Global.putInt(activity.getContentResolver(),
                        Settings.Global.WINDOW_IGNORE_SECURE, newState);
                Log.d("SecurityPrivacyGridAdapter", "Toggled " + toggleKey + " to "
                        + newState + " (Secure DISABLE_SECURE_WINDOWS, result: " + result + ")");
            } else if (Settings.Global.WINDOW_IGNORE_SECURE.equals(toggleKey)) {
                result = Settings.Global.putInt(activity.getContentResolver(), toggleKey, newState);
                Settings.Secure.putIntForUser(activity.getContentResolver(),
                        Settings.Secure.DISABLE_SECURE_WINDOWS, newState, UserHandle.USER_CURRENT);
                Log.d("SecurityPrivacyGridAdapter", "Toggled " + toggleKey + " to "
                        + newState + " (Global, result: " + result + ")");
            } else {
                result = Settings.Secure.putIntForUser(activity.getContentResolver(), toggleKey,
                        newState, UserHandle.USER_CURRENT);
                Log.d("SecurityPrivacyGridAdapter", "Toggled " + toggleKey + " to "
                        + newState + " (Secure, result: " + result + ")");
            }

            if (!result) {
                Log.e("SecurityPrivacyGridAdapter", "Failed to write toggle state! putInt returned false");
                Toast.makeText(activity, R.string.securitygrid_toggle_failed, Toast.LENGTH_SHORT).show();
                return false;
            }

            int verifyState;
            if (Settings.System.SECURE_LOCKSCREEN_QS_DISABLED.equals(toggleKey)) {
                verifyState = Settings.System.getIntForUser(activity.getContentResolver(), toggleKey,
                        -1, UserHandle.USER_CURRENT);
            } else if (Settings.Secure.DISABLE_SECURE_WINDOWS.equals(toggleKey)) {
                verifyState = Settings.Secure.getIntForUser(activity.getContentResolver(), toggleKey,
                        -1, UserHandle.USER_CURRENT);
            } else if (Settings.Global.WINDOW_IGNORE_SECURE.equals(toggleKey)) {
                verifyState = Settings.Global.getInt(activity.getContentResolver(), toggleKey, -1);
            } else {
                verifyState = Settings.Secure.getIntForUser(activity.getContentResolver(), toggleKey,
                        -1, UserHandle.USER_CURRENT);
            }
            if (verifyState != newState) {
                Log.e("SecurityPrivacyGridAdapter", "Failed to write toggle state! Expected "
                        + newState + " but got " + verifyState);
                Toast.makeText(activity, R.string.securitygrid_toggle_failed, Toast.LENGTH_SHORT).show();
                return false;
            }
            return true;
        } catch (Exception e) {
            Log.e("SecurityPrivacyGridAdapter", "Error toggling " + toggleKey, e);
            Toast.makeText(activity, R.string.securitygrid_toggle_failed, Toast.LENGTH_SHORT).show();
            return false;
        }
    }
}
