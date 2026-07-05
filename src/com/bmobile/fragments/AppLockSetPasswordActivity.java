/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Toast;

import com.android.settings.R;
import com.bmobile.applock.ui.AppLockPinUiCallback;
import com.bmobile.applock.ui.AppLockPinUiFactory;
import com.bmobile.applock.ui.AppLockPinUiHost;
import com.bmobile.applock.ui.AppLockPinUiMode;

/** Secure activity to set or change the app lock master password. */
public class AppLockSetPasswordActivity extends Activity {
    public static final String EXTRA_CHANGE_MODE = "extra_change_mode";

    private static final int STEP_VERIFY_CURRENT = 0;
    private static final int STEP_SET_NEW = 1;

    private boolean mChangeMode;
    private int mStep;
    private AppLockPinUiHost mPinHost;
    private ViewGroup mContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.app_lock_set_password);

        mChangeMode = getIntent().getBooleanExtra(EXTRA_CHANGE_MODE, false);
        mStep = mChangeMode ? STEP_VERIFY_CURRENT : STEP_SET_NEW;
        mContainer = findViewById(R.id.app_lock_pin_host_container);
        showPinHost();
    }

    private void showPinHost() {
        mContainer.removeAllViews();
        AppLockHelper helper = AppLockHelper.get(this);
        if (helper == null) {
            Toast.makeText(this, R.string.app_lock_service_unavailable, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        String style = helper.getPinUiStyle();
        if (mStep == STEP_VERIFY_CURRENT) {
            mPinHost = AppLockPinUiFactory.createVerifier(this, style,
                    helper::verifyPassword,
                    new AppLockPinUiCallback() {
                        @Override
                        public void onPinEntered(String pin) {
                            mStep = STEP_SET_NEW;
                            showPinHost();
                        }

                        @Override
                        public void onPinRejected() {
                            if (mPinHost != null) {
                                mPinHost.showWrongPin();
                            }
                        }
                    });
        } else {
            mPinHost = AppLockPinUiFactory.create(this, style, AppLockPinUiMode.SET_NEW,
                    new AppLockPinUiCallback() {
                        @Override
                        public void onPinEntered(String pin) {
                            helper.setPassword(pin);
                            helper.ensureMandatoryPagesLocked();
                            setResult(RESULT_OK);
                            finish();
                        }

                        @Override
                        public void onPinMismatch() {
                            Toast.makeText(AppLockSetPasswordActivity.this,
                                    R.string.app_lock_password_mismatch, Toast.LENGTH_SHORT)
                                    .show();
                        }
                    });
        }
        mContainer.addView(mPinHost.getView(),
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
    }
}
