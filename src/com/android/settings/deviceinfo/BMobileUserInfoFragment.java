/*
 * bMobile variant of UserInfoFragement to keep resources isolated.
 */
package com.android.settings.deviceinfo;

import static android.app.Activity.RESULT_OK;

import com.android.internal.logging.nano.MetricsProto;

import android.view.View;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import android.app.AlertDialog;
import android.accounts.Account;
import android.accounts.AccountManager;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.UserHandle;
import android.os.UserManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import com.android.settings.R;
import com.android.settings.Utils;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.widget.EntityHeaderController;
import com.android.settingslib.widget.LayoutPreference;
import com.android.settings.homepage.DashboardStyleHelper;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import java.io.FileNotFoundException;

public class BMobileUserInfoFragment extends SettingsPreferenceFragment {

    private ImageView iv;
    private Context context;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(getPrefXmlResId());
        updateUserHubVisibility();
        hideQuickAccessExtras();
        context = getActivity();
    }

    /** Private Space stays off. */
    private void hideQuickAccessExtras() {
        Preference privateSpace = findPreference("private_space_access");
        if (privateSpace != null) {
            privateSpace.setVisible(false);
        }
    }

    private boolean isEmergencyInfoInstalled() {
        try {
            requireContext().getPackageManager().getPackageInfo("com.android.emergency", 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        onUserCard();
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.CUSTOM_SETTINGS;
    }

    protected String getEmail(Context context) {
        AccountManager accountManager = AccountManager.get(context);
        Account account = getAccount(accountManager);
        return account != null ? account.name : null;
    }

    protected Account getAccount(AccountManager accountManager) {
        // Prefer Google, then Outlook, Yahoo, Proton, else first available.
        Account[] google = accountManager.getAccountsByType("com.google");
        if (google != null && google.length > 0) return google[0];

        Account[] outlook = accountManager.getAccountsByType("com.microsoft.office.outlook");
        if (outlook != null && outlook.length > 0) return outlook[0];

        Account[] yahoo = accountManager.getAccountsByType("com.yahoo.mobile.client.android.mail.acct");
        if (yahoo != null && yahoo.length > 0) return yahoo[0];

        Account[] proton = accountManager.getAccountsByType("ch.protonmail.android");
        if (proton != null && proton.length > 0) return proton[0];

        Account[] any = accountManager.getAccounts();
        return (any != null && any.length > 0) ? any[0] : null;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null && data.getData() != null && requestCode == 100) {
            String path = data.getData().toString();
            try {
                iv.setImageBitmap(BitmapFactory.decodeStream(
                        getContentResolver().openInputStream(Uri.parse(path))));
            } catch (FileNotFoundException e) {
                iv.setImageResource(R.drawable.user_png);
            }
            context.getSharedPreferences(getImagePrefName(), Context.MODE_PRIVATE)
                    .edit().putString(getImagePrefKey(), path).commit();
        }
    }

    /** Parent hub (Atomichub2) is only reachable from the Parent (style 0) dashboard. */
    private void updateUserHubVisibility() {
        Preference hub = findPreference("bmobile_action_hub");
        if (hub == null) {
            return;
        }
        Context ctx = getContext();
        if (ctx == null) {
            hub.setVisible(false);
            return;
        }
        hub.setVisible(DashboardStyleHelper.usesUserInfoActionHub(
                DashboardStyleHelper.getDashboardStyle(ctx)));
    }

    private void onUserCard() {
        final LayoutPreference headerPreference =
                (LayoutPreference) getPreferenceScreen().findPreference(getUserCardKey());
        final View userCard = headerPreference.findViewById(R.id.entity_header);
        final TextView useremail = headerPreference.findViewById(R.id.email);
        String email = getEmail(getContext());
        useremail.setText(email != null ? email : "Add a Google account to show email");
        iv = headerPreference.findViewById(R.id.image_holder);
        Intent chooser = new Intent(Intent.ACTION_GET_CONTENT);
        chooser.setType("image/*");
        iv.setOnClickListener(v -> startActivityForResult(chooser, 100));

        final Activity activity = getActivity();
        final Bundle bundle = getArguments();

        Drawable chosenDrawable = null;
        String path = activity.getSharedPreferences(getImagePrefName(), Context.MODE_PRIVATE)
                .getString(getImagePrefKey(), "");
        if (!path.isEmpty()) {
            try {
                Bitmap bmp = BitmapFactory.decodeStream(
                        getContentResolver().openInputStream(Uri.parse(path)));
                if (bmp != null) {
                    iv.setImageBitmap(bmp);
                    chosenDrawable = new BitmapDrawable(getResources(), bmp);
                }
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            }
        } else {
            iv.setImageResource(R.drawable.user_png);
        }

        final EntityHeaderController controller = EntityHeaderController
                .newInstance(activity, this, userCard)
                .setButtonActions(EntityHeaderController.ActionType.ACTION_NONE,
                        EntityHeaderController.ActionType.ACTION_NONE);

        // Use chosen avatar if available, else fallback to default.
        if (chosenDrawable != null) {
            controller.setIcon(chosenDrawable);
        } else {
            controller.setIcon(activity.getDrawable(R.drawable.user_png));
        }

        final UserManager userManager = (UserManager) getActivity().getSystemService(
                Context.USER_SERVICE);
        String systemName = Utils.getExistingUser(userManager,
                android.os.Process.myUserHandle()).name;
        final String label = UserDisplayNameHelper.getHomepageProfileLabel(activity, systemName);
        controller.setLabel(label);

        controller.done(true);

        // Tap name to rename — same store as YR/KidsSafe User Hub.
        final TextView titleView = headerPreference.findViewById(R.id.entity_header_title);
        if (titleView != null) {
            titleView.setText(label);
            titleView.setOnClickListener(v -> showRenameDialog(titleView, systemName));
        }
    }

    private void showRenameDialog(TextView titleView, String systemName) {
        final Activity activity = getActivity();
        if (activity == null) {
            return;
        }
        final EditText input = new EditText(activity);
        input.setHint(R.string.kidssafe_owner_name_dialog_hint);
        input.setText(UserDisplayNameHelper.getDisplayName(activity));
        input.setSingleLine(true);
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(activity)
                .setTitle(R.string.kidssafe_owner_name_dialog_title)
                .setView(input)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    final String name = input.getText() != null
                            ? input.getText().toString().trim() : "";
                    UserDisplayNameHelper.setDisplayName(activity, name);
                    final String shown = UserDisplayNameHelper.getHomepageProfileLabel(
                            activity, systemName);
                    titleView.setText(shown);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    protected String getUserCardKey() {
        return "bmobile_user_header";
    }

    protected int getPrefXmlResId() {
        return R.xml.bmobile_userinfo_pref;
    }

    protected String getImagePrefName() {
        return "shared_user_image_path";
    }

    protected String getImagePrefKey() {
        return "image_path";
    }

    @Override
    public boolean onPreferenceTreeClick(androidx.preference.Preference preference) {
        String key = preference.getKey();
        android.util.Log.d("BMobileUserInfoFragment", "onPreferenceTreeClick called for key: " + key);

        // Private Space is hidden from Quick Access — keep handler for deep links only.
        if ("private_space_access".equals(key) || "private_space_security".equals(key)) {
            try {
                Intent intent = new Intent();
                intent.setClassName("com.android.settings",
                        "com.android.settings.privatespace.PrivateSpaceSetupActivity");
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getActivity().startActivity(intent);
                return true;
            } catch (Exception e) {
                android.util.Log.e("BMobileUserInfoFragment",
                        "Failed to launch Private Space Setup Activity", e);
                android.widget.Toast.makeText(getContext(), "Unable to open Private Space",
                        android.widget.Toast.LENGTH_SHORT).show();
                return false;
            }
        }

        if (com.bmobile.fragments.SafeAlertTestPreferenceController.KEY_SOS_MODE.equals(key)) {
            return openSosMode();
        }

        if ("bmobile_kidsafety".equals(key) || "yr_kidsafety".equals(key)) {
            return openKidsafetyGuides();
        }

        return super.onPreferenceTreeClick(preference);
    }

    private boolean openSosMode() {
        final Context ctx = getContext();
        if (ctx == null) {
            return true;
        }
        if (!isEmergencyInfoInstalled()) {
            android.widget.Toast.makeText(ctx, R.string.bmobile_safealert_not_installed,
                    android.widget.Toast.LENGTH_LONG).show();
            return true;
        }
        try {
            Intent intent = new Intent("com.bmobile.safealert.OPEN_SETTINGS");
            intent.setClassName("com.android.emergency",
                    "com.bmobile.safealert.ui.SafeAlertSettingsActivity");
            intent.putExtra("com.bmobile.safealert.extra.INITIAL_SCREEN", "sos_mode");
            startActivity(intent);
        } catch (Exception e) {
            android.util.Log.e("BMobileUserInfoFragment", "Failed to open SOS mode", e);
            android.widget.Toast.makeText(ctx, R.string.bmobile_safealert_open_failed,
                    android.widget.Toast.LENGTH_LONG).show();
        }
        return true;
    }

    private boolean openKidsafetyGuides() {
        final Context ctx = getContext();
        if (ctx == null) {
            return true;
        }
        if (!isEmergencyInfoInstalled()) {
            android.widget.Toast.makeText(ctx, R.string.bmobile_kidsafety_guides_unavailable,
                    android.widget.Toast.LENGTH_LONG).show();
            return true;
        }
        try {
            Intent intent = new Intent("com.bmobile.safealert.OPEN_KIDSAFETY");
            intent.setClassName("com.android.emergency",
                    "com.bmobile.safealert.ui.SafeAlertKidsafetyActivity");
            startActivity(intent);
        } catch (Exception e) {
            android.util.Log.e("BMobileUserInfoFragment", "Failed to open Kids Safety Guides", e);
            android.widget.Toast.makeText(ctx, R.string.bmobile_kidsafety_guides_unavailable,
                    android.widget.Toast.LENGTH_LONG).show();
        }
        return true;
    }
}

