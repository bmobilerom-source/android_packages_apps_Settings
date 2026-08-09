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
import android.provider.Settings;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/**
 * Shows album artwork as the lockscreen scrim while media is playing.
 * Consumed by SystemUI {@code MediaArtUtils} via Settings.System key
 * {@link #LS_MEDIA_ART_ENABLED}.
 */
public class LockscreenMediaArtPreferenceController extends TogglePreferenceController {

    /** Must match SystemUI MediaArtUtils.LS_MEDIA_ART_ENABLED. */
    public static final String LS_MEDIA_ART_ENABLED = "ls_media_art_enabled";

    public LockscreenMediaArtPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return Settings.System.getInt(mContext.getContentResolver(), LS_MEDIA_ART_ENABLED, 0) == 1
                || Settings.Secure.getInt(mContext.getContentResolver(), LS_MEDIA_ART_ENABLED, 0)
                        == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        final int val = isChecked ? 1 : 0;
        // System: Axion 22.2 MediaArtUtils. Secure: Axion 23.2 MediaArtSettingsRepository.
        final boolean sys = Settings.System.putInt(
                mContext.getContentResolver(), LS_MEDIA_ART_ENABLED, val);
        final boolean sec = Settings.Secure.putInt(
                mContext.getContentResolver(), LS_MEDIA_ART_ENABLED, val);
        return sys || sec;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_sound;
    }
}
