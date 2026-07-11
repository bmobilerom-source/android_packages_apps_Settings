/*
 * Copyright (C) 2026 BashaMobile
 * Debug-session logger (session 8b14fa). Remove after verification.
 */
package com.bmobile.fragments;

import android.util.Log;

import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** @hide debug only */
final class AgentDebugLog {
    private static final String TAG = "AgentDebug8b14fa";
    private static final String SESSION = "8b14fa";
    private static final String INGEST =
            "http://127.0.0.1:7712/ingest/1ff4face-9ceb-4a1e-8b5e-66f5bbb11830";
    private static final String DEVICE_PATH =
            "/data/data/com.android.settings/cache/debug-8b14fa.log";
    private static final String HOST_PATH =
            "/media/linuxmain/lineageos/android/lineage/.cursor/debug-8b14fa.log";

    private AgentDebugLog() {}

    static void log(String hypothesisId, String location, String message, JSONObject data) {
        // #region agent log
        try {
            JSONObject o = new JSONObject();
            o.put("sessionId", SESSION);
            o.put("runId", "device-tweaks-test");
            o.put("hypothesisId", hypothesisId);
            o.put("location", location);
            o.put("message", message);
            o.put("data", data != null ? data : new JSONObject());
            o.put("timestamp", System.currentTimeMillis());
            final String line = o.toString();
            Log.i(TAG, line);
            appendFile(DEVICE_PATH, line);
            appendFile(HOST_PATH, line);
            postIngest(line);
        } catch (Throwable t) {
            Log.w(TAG, "debug log failed: " + message, t);
        }
        // #endregion
    }

    private static void appendFile(String path, String line) {
        try (FileOutputStream fos = new FileOutputStream(path, true)) {
            fos.write((line + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (Throwable ignored) {
        }
    }

    private static void postIngest(String line) {
        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                URL url = new URL(INGEST);
                c = (HttpURLConnection) url.openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(1500);
                c.setReadTimeout(1500);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.setRequestProperty("X-Debug-Session-Id", SESSION);
                byte[] body = line.getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = c.getOutputStream()) {
                    os.write(body);
                }
                c.getResponseCode();
            } catch (Throwable ignored) {
            } finally {
                if (c != null) {
                    c.disconnect();
                }
            }
        }, "agent-debug-log").start();
    }
}
