/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

public class InboxAiOutFeedController extends InboxAiSystemToggleController {

    public InboxAiOutFeedController(Context context, String preferenceKey) {
        super(context, preferenceKey, InboxAiSettings.KEY_OUT_FEED, 1);
    }
}
