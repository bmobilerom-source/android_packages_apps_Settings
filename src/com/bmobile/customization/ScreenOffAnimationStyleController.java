/*
 * Copyright (C) 2026 The LineageOS Project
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

package com.bmobile.customization;

import android.content.Context;

public class ScreenOffAnimationStyleController extends AbstractIntListPreferenceController {

    private static final String KEY = "screen_off_animation_style";

    public ScreenOffAnimationStyleController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    protected int getDefaultValue() {
        return 0;
    }

    @Override
    protected String getSettingKey() {
        return KEY;
    }

    @Override
    protected boolean isSecure() {
        return false;
    }
}
