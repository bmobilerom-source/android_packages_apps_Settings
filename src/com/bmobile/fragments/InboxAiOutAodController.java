/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

public class InboxAiOutAodController extends InboxAiSystemToggleController {

    public InboxAiOutAodController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSettings.KEY_OUT_AOD, 0);
    }
}
