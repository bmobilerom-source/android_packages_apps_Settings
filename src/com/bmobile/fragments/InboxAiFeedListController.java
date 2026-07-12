/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import java.text.DateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Builds one expandable preference row per stored summary on the feed page. */
public class InboxAiFeedListController extends BasePreferenceController {

    private static final String ITEM_PREFIX = "inbox_ai_feed_item_";
    private static final String EMPTY_KEY = "inbox_ai_feed_empty_row";
    private static final int FEED_LIMIT = 50;
    private static final Uri FEED_URI =
            Uri.parse("content://com.bmobile.inboxai.feed/messages?limit="
                    + FEED_LIMIT + "&include_raw=1");

    private Uri buildFeedUri() {
        boolean savedOnly = Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_FEED_SAVED_ONLY, 0) == 1;
        String view = Settings.System.getString(mContext.getContentResolver(),
                InboxAiSettings.KEY_FEED_VIEW);
        if (view == null) {
            view = "all";
        }
        StringBuilder uri = new StringBuilder(
                "content://com.bmobile.inboxai.feed/messages?limit="
                        + FEED_LIMIT + "&include_raw=1");
        if (savedOnly) {
            uri.append("&saved=1");
        }
        switch (view) {
            case "urgent":
                uri.append("&urgency_min=2");
                break;
            case "week":
                uri.append("&week=1");
                break;
            case "grouped":
                uri.append("&group=1");
                break;
            default:
                break;
        }
        return Uri.parse(uri.toString());
    }

    private PreferenceScreen mScreen;
    private final Set<Long> mExpandedIds = new HashSet<>();
    private final Map<Long, FeedRow> mRows = new HashMap<>();

    public InboxAiFeedListController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mScreen = screen;
        rebuildFeed(screen);
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (mScreen != null) {
            rebuildFeed(mScreen);
        }
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (preference.getKey() == null || !preference.getKey().startsWith(ITEM_PREFIX)) {
            return super.handlePreferenceTreeClick(preference);
        }
        long id;
        try {
            id = Long.parseLong(preference.getKey().substring(ITEM_PREFIX.length()));
        } catch (NumberFormatException e) {
            return super.handlePreferenceTreeClick(preference);
        }
        if (mExpandedIds.contains(id)) {
            showFeedActions(preference, id);
            return true;
        }
        mExpandedIds.add(id);
        FeedRow row = mRows.get(id);
        if (row != null) {
            applyRow(preference, row, true);
        }
        return true;
    }

    private void showFeedActions(Preference preference, long id) {
        final CharSequence[] items = new CharSequence[] {
                mContext.getString(R.string.inbox_ai_feed_action_open),
                mContext.getString(R.string.inbox_ai_feed_action_remind),
                mContext.getString(R.string.inbox_ai_feed_action_done),
                mContext.getString(R.string.inbox_ai_feed_action_save),
                mContext.getString(R.string.inbox_ai_feed_action_show),
                mContext.getString(R.string.inbox_ai_feed_action_collapse),
        };
        new android.app.AlertDialog.Builder(mContext)
                .setTitle(R.string.inbox_ai_feed_actions_title)
                .setItems(items, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            callFeedAction(id, "open");
                            break;
                        case 1:
                            callFeedAction(id, "remind");
                            break;
                        case 2:
                            callFeedAction(id, "done");
                            if (mScreen != null) {
                                rebuildFeed(mScreen);
                            }
                            break;
                        case 3:
                            callFeedAction(id, "save");
                            if (mScreen != null) {
                                rebuildFeed(mScreen);
                            }
                            break;
                        case 4:
                            callFeedAction(id, "show");
                            break;
                        case 5:
                            mExpandedIds.remove(id);
                            FeedRow row = mRows.get(id);
                            if (row != null) {
                                applyRow(preference, row, false);
                            }
                            break;
                        default:
                            break;
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void callFeedAction(long id, String action) {
        android.os.Bundle extras = new android.os.Bundle();
        extras.putLong("id", id);
        extras.putString("action", action);
        try {
            mContext.getContentResolver().call(
                    Uri.parse("content://com.bmobile.inboxai.feed/messages"),
                    "message_action", null, extras);
        } catch (Exception ignored) {
        }
    }

    public void rebuildFeed(PreferenceScreen screen) {
        if (screen == null) {
            return;
        }
        PreferenceCategory category = screen.findPreference(getPreferenceKey());
        if (category == null) {
            return;
        }
        clearDynamicItems(category);
        mRows.clear();

        if (Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_ENABLED, 0) != 1) {
            addEmptyRow(category, mContext.getString(R.string.inbox_ai_status_disabled));
            return;
        }

        boolean savedOnly = Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_FEED_SAVED_ONLY, 0) == 1;
        Uri feedUri = buildFeedUri();

        int order = 0;
        DateFormat timeFmt = DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault());
        try (Cursor c = mContext.getContentResolver().query(feedUri, null, null, null, null)) {
            if (c != null) {
                while (c.moveToNext()) {
                    FeedRow row = FeedRow.fromCursor(c, timeFmt);
                    mRows.put(row.id, row);

                    Preference pref = new Preference(mContext);
                    pref.setKey(ITEM_PREFIX + row.id);
                    pref.setSelectable(true);
                    pref.setSingleLineTitle(false);
                    pref.setOrder(order++);
                    pref.setLayoutResource(R.layout.adaptive_preference_card);
                    applyRow(pref, row, mExpandedIds.contains(row.id));
                    category.addPreference(pref);
                }
            }
        } catch (Exception ignored) {
        }

        if (order == 0) {
            mExpandedIds.clear();
            addEmptyRow(category, savedOnly
                    ? mContext.getString(R.string.inbox_ai_feed_saved_empty)
                    : mContext.getString(R.string.inbox_ai_feed_empty));
        }
    }

    private void applyRow(Preference pref, FeedRow row, boolean expanded) {
        pref.setTitle(buildTitle(row, expanded));
        pref.setSummary(buildSummary(row, expanded));
    }

    private static String buildTitle(FeedRow row, boolean expanded) {
        String chevron = expanded ? "▲ " : "▼ ";
        String line = row.titleLine;
        if (row.threadCount > 1) {
            line = row.who + " · " + row.threadCount + " messages · " + row.timeLabel;
        }
        return chevron + line;
    }

    private String buildSummary(FeedRow row, boolean expanded) {
        if (!expanded && row.threadCount > 1) {
            return row.summary;
        }
        if (!expanded) {
            return row.summary;
        }
        StringBuilder sb = new StringBuilder(row.summary);
        if (!TextUtils.isEmpty(row.rawBody)) {
            sb.append("\n\n").append(mContext.getString(R.string.inbox_ai_feed_original))
                    .append(' ').append(row.rawBody);
        }
        sb.append("\n\n").append(mContext.getString(R.string.inbox_ai_feed_tap_actions_hint));
        return sb.toString();
    }

    private static void clearDynamicItems(PreferenceCategory category) {
        for (int i = category.getPreferenceCount() - 1; i >= 0; i--) {
            Preference pref = category.getPreference(i);
            String key = pref.getKey();
            if (key != null && (key.startsWith(ITEM_PREFIX) || EMPTY_KEY.equals(key))) {
                category.removePreference(pref);
            }
        }
    }

    private static void addEmptyRow(PreferenceCategory category, CharSequence summary) {
        Preference empty = new Preference(category.getContext());
        empty.setKey(EMPTY_KEY);
        empty.setTitle(summary);
        empty.setSelectable(false);
        empty.setOrder(0);
        empty.setLayoutResource(R.layout.adaptive_preference_card);
        category.addPreference(empty);
    }

    private static final class FeedRow {
        final long id;
        final String summary;
        final String rawBody;
        final String titleLine;
        final String who;
        final String timeLabel;
        final int threadCount;

        FeedRow(long id, String summary, String rawBody, String titleLine, String who,
                String timeLabel, int threadCount) {
            this.id = id;
            this.summary = summary != null ? summary : "";
            this.rawBody = rawBody != null ? rawBody : "";
            this.titleLine = titleLine;
            this.who = who;
            this.timeLabel = timeLabel;
            this.threadCount = threadCount;
        }

        static FeedRow fromCursor(Cursor c, DateFormat timeFmt) {
            long id = c.getLong(c.getColumnIndexOrThrow("id"));
            String source = c.getString(c.getColumnIndexOrThrow("source_type"));
            String sender = c.getString(c.getColumnIndexOrThrow("sender"));
            String title = c.getString(c.getColumnIndexOrThrow("title"));
            String summary = c.getString(c.getColumnIndexOrThrow("summary"));
            String rawBody = null;
            int rawIdx = c.getColumnIndex("raw_body");
            if (rawIdx >= 0) {
                rawBody = c.getString(rawIdx);
            }
            long timestamp = c.getLong(c.getColumnIndexOrThrow("timestamp"));
            boolean saved = c.getInt(c.getColumnIndexOrThrow("saved")) == 1;
            String who = !TextUtils.isEmpty(sender) ? sender
                    : !TextUtils.isEmpty(title) ? title : "Unknown";
            String time = timeFmt.format(new Date(timestamp));
            int threadCount = 1;
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("(.+) \\((\\d+)\\): ").matcher(summary != null ? summary : "");
            if (m.find()) {
                try {
                    threadCount = Integer.parseInt(m.group(2));
                    who = m.group(1);
                } catch (NumberFormatException ignored) {
                }
            }
            String prefix = saved ? "★ " : "";
            String titleLine = TextUtils.isEmpty(source)
                    ? prefix + who + " · " + time
                    : prefix + who + " · " + source + " · " + time;
            return new FeedRow(id, summary, rawBody, titleLine, who, time, threadCount);
        }
    }
}
