/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.sound;

import android.content.Context;
import android.media.AudioManager;
import android.provider.Settings;
import android.util.Log;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/**
 * Allows multiple apps to hold audio focus simultaneously (no ducking).
 * Updates live state via {@link AudioManager#setMultiAudioFocusEnabled(boolean)}
 * and mirrors {@link Settings.System#MULTI_AUDIO_FOCUS_ENABLED}.
 */
public class MultiAudioFocusPreferenceController extends TogglePreferenceController {

    private static final String TAG = "MultiAudioFocusPref";

    private final AudioManager mAudioManager;

    public MultiAudioFocusPreferenceController(Context context, String key) {
        super(context, key);
        mAudioManager = context.getSystemService(AudioManager.class);
    }

    @Override
    public int getAvailabilityStatus() {
        return mAudioManager != null ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return Settings.System.getInt(
                mContext.getContentResolver(),
                Settings.System.MULTI_AUDIO_FOCUS_ENABLED,
                0) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        // Persist first so cold starts of AudioService pick up the value.
        Settings.System.putInt(
                mContext.getContentResolver(),
                Settings.System.MULTI_AUDIO_FOCUS_ENABLED,
                isChecked ? 1 : 0);
        if (mAudioManager == null) {
            return true;
        }
        try {
            mAudioManager.setMultiAudioFocusEnabled(isChecked);
        } catch (SecurityException e) {
            // Setting is persisted; live path needs MODIFY_AUDIO_ROUTING.
            Log.w(TAG, "setMultiAudioFocusEnabled denied; value persisted only", e);
        }
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_sound;
    }
}
