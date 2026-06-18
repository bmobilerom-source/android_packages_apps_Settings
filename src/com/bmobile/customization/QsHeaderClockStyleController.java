package com.bmobile.customization;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class QsHeaderClockStyleController extends BasePreferenceController {
    public static final String SETTING_KEY = "qs_header_clock_style";
    private static final String KEY = "qs_header_clock_style";

    public QsHeaderClockStyleController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    public static int getDefaultValue() {
        return 2;
    }

    public static int readClockStyle(Context context) {
        return Settings.System.getInt(context.getContentResolver(), SETTING_KEY,
                getDefaultValue());
    }

    public static String getLabelForStyle(Context context, int style) {
        String[] entries = context.getResources().getStringArray(
                R.array.qs_header_clock_style_entries);
        String[] values = context.getResources().getStringArray(
                R.array.qs_header_clock_style_values);
        String target = String.valueOf(style);
        for (int i = 0; i < values.length && i < entries.length; i++) {
            if (target.equals(values[i])) {
                return entries[i];
            }
        }
        return entries.length > getDefaultValue() ? entries[getDefaultValue()] : "";
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        preference.setSummary(getLabelForStyle(mContext, readClockStyle(mContext)));
    }
}
