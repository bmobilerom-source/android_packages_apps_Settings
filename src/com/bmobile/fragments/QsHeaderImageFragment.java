package com.bmobile.fragments;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

public class QsHeaderImageFragment extends SettingsPreferenceFragment {

    private static final int REQUEST_IMAGE = 101;
    private SwitchPreferenceCompat mEnabled;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.bmobile_qs_header_image);

        ContentResolver resolver = requireContext().getContentResolver();
        mEnabled = findPreference("header_image_enabled");
        mEnabled.setChecked(Settings.System.getInt(resolver,
                Settings.System.STATUS_BAR_CUSTOM_HEADER, 0) == 1);
        mEnabled.setOnPreferenceChangeListener((preference, value) -> {
            boolean enabled = (Boolean) value;
            if (enabled && Settings.System.getString(resolver,
                    Settings.System.STATUS_BAR_FILE_HEADER_IMAGE) == null) {
                chooseImage();
                return false;
            }
            if (enabled) {
                Settings.System.putString(resolver,
                        Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER, "file");
            }
            return Settings.System.putInt(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER, enabled ? 1 : 0);
        });

        Preference choose = findPreference("header_image_choose");
        choose.setOnPreferenceClickListener(preference -> {
            chooseImage();
            return true;
        });
    }

    private void chooseImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_IMAGE);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_IMAGE || resultCode != Activity.RESULT_OK
                || data == null || data.getData() == null) {
            return;
        }

        Uri uri = data.getData();
        ContentResolver resolver = requireContext().getContentResolver();
        try {
            resolver.takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
            requireContext().grantUriPermission("com.android.systemui", uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                            | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            if (Settings.System.putString(resolver,
                    Settings.System.STATUS_BAR_FILE_HEADER_IMAGE, uri.toString())
                    && Settings.System.putString(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER, "file")
                    && Settings.System.putInt(resolver,
                    Settings.System.STATUS_BAR_CUSTOM_HEADER, 1)) {
                mEnabled.setChecked(true);
                return;
            }
        } catch (SecurityException | IllegalArgumentException e) {
            // Leave the previous selection in place if access was refused.
        }
        Toast.makeText(requireContext(), R.string.bmobile_header_image_error,
                Toast.LENGTH_SHORT).show();
    }

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.CUSTOM_SETTINGS;
    }
}
