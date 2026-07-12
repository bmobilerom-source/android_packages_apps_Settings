/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

/** Shared Settings.System keys for BMobile Study Helper / Tutor. */
public final class StudyHelperSettings {

    public static final String PACKAGE_NAME = "com.bmobile.tutor";

    public static final String KEY_ENABLED = "bmobile_tutor_enabled";
    public static final String KEY_LAUNCHER_STYLE = "bmobile_tutor_launcher_style";
    public static final String KEY_STUDY_MODE = "bmobile_tutor_study_mode";
    public static final String KEY_AUTO_PROFILE = "bmobile_tutor_auto_profile";
    /** Which catalog model Auto mode uses when study mode is Auto (mode id 0–7). */
    public static final String KEY_AUTO_LLM_MODE = "bmobile_tutor_auto_llm_mode";
    /** 1 = Auto study mode available; 0 = pick individual model tiers only. */
    public static final String KEY_AUTO_MODE_ENABLED = "bmobile_tutor_auto_mode_enabled";
    public static final String KEY_LAST_MANUAL_STUDY_MODE = "bmobile_tutor_last_manual_study_mode";
    public static final String KEY_MODEL_INSTALLED_MODE = "bmobile_tutor_model_installed_mode";
    public static final String KEY_CHAT_ENTER_SEND = "bmobile_tutor_chat_enter_send";
    public static final String KEY_TOPIC_SHORTCUTS = "bmobile_tutor_topic_shortcuts";
    public static final String KEY_READ_ALOUD = "bmobile_tutor_read_aloud";
    public static final String KEY_SOCRATIC_MODE = "bmobile_tutor_socratic_mode";
    public static final String KEY_QUIZ_MODE = "bmobile_tutor_quiz_mode";
    public static final String KEY_STREAMING = "bmobile_tutor_streaming";
    /** Parent-editable system-prompt suffix (capped in Tutor). */
    public static final String KEY_PARENT_PROMPT = "bmobile_tutor_parent_prompt";
    /** Shared with Inbox AI — blocks new model downloads when 1. */
    public static final String KEY_HARD_OFFLINE = "bmobile_ai_hard_offline";

    /** BM25 mini-RAG (default on). */
    public static final String KEY_MINI_RAG = "bmobile_tutor_mini_rag";
    /** MiniLM semantic RAG (default off — needs download + ONNX). */
    public static final String KEY_SEMANTIC_RAG = "bmobile_tutor_semantic_rag";
    /** Homework OCR (default off — model pin pending). */
    public static final String KEY_HOMEWORK_OCR = "bmobile_tutor_homework_ocr";
    /** Whisper STT (default off — needs download + JNI). */
    public static final String KEY_WHISPER_STT = "bmobile_tutor_whisper_stt";

    public static final int PARENT_PROMPT_MAX_CHARS = 120;

    public static final int STYLE_FAB = 0;
    public static final int STYLE_PILL = 1;

    public static final int MODE_NONE = -1;
    public static final int MODE_QUICK = 0;
    public static final int MODE_SMART = 1;
    /** Retired — bitmask compat only. */
    public static final int MODE_BETTER = 2;
    /** Retired — bitmask compat only. */
    public static final int MODE_LOGIC = 3;
    public static final int MODE_SCHOLAR = 4;
    public static final int MODE_ULTIMATE = 5;
    public static final int MODE_HISTORIAN = 6;
    /** Retired — bitmask compat only. */
    public static final int MODE_FACTS = 7;
    /** SmolLM2-135M — ultra-fast. */
    public static final int MODE_TINY = 9;
    /** Gemma-3-270M — ultra-fast. */
    public static final int MODE_FLASH = 10;
    /** Gemma-2-2B — same GGUF as Ultimate; AI answers before offline lookup. */
    public static final int MODE_SUPER = 11;
    /** Parent-imported GGUF. */
    public static final int MODE_CUSTOM = 12;
    /** Virtual mode — offline + Smart, optional second pass. */
    public static final int MODE_AUTO = 8;
    public static final int MODE_MAX = MODE_AUTO;
    public static final int MODE_HIGHEST_CATALOG = MODE_CUSTOM;

    public static final int AUTO_PROFILE_SPEED = 0;
    public static final int AUTO_PROFILE_ACCURACY = 1;

    public static final String KEY_ANSWER_PROFILE = "bmobile_tutor_answer_profile";
    public static final int ANSWER_PROFILE_BALANCED = 0;
    public static final int ANSWER_PROFILE_FAST = 1;
    public static final int ANSWER_PROFILE_QUALITY = 2;

    /** When Auto is off, default direct model tier — Tiny-first for 4 GB phones. */
    public static final int DEFAULT_MANUAL_STUDY_MODE = MODE_TINY;

    /** Default study mode for new installs. */
    public static final int DEFAULT_STUDY_MODE = MODE_TINY;

    /** Default Auto AI model — Tiny on shared low-RAM path. */
    public static final int DEFAULT_AUTO_LLM_MODE = MODE_TINY;

    /** Bitmask in {@link #KEY_MODEL_INSTALLED_MODE}: bit N set = mode N downloaded. */
    public static int modeToBit(int mode) {
        if (mode < MODE_QUICK || mode > MODE_HIGHEST_CATALOG) {
            return 0;
        }
        return 1 << mode;
    }

    public static boolean isModeBitSet(int mask, int mode) {
        return (mask & modeToBit(mode)) != 0;
    }

    /** Human-readable list of downloaded model labels from a bitmask. */
    public static String installedLabels(int mask) {
        StringBuilder sb = new StringBuilder();
        appendLabel(sb, mask, MODE_QUICK, StudyHelperModeLabels.label(MODE_QUICK));
        appendLabel(sb, mask, MODE_SMART, StudyHelperModeLabels.label(MODE_SMART));
        appendLabel(sb, mask, MODE_BETTER, StudyHelperModeLabels.label(MODE_BETTER));
        appendLabel(sb, mask, MODE_LOGIC, StudyHelperModeLabels.label(MODE_LOGIC));
        appendLabel(sb, mask, MODE_FACTS, StudyHelperModeLabels.label(MODE_FACTS));
        appendLabel(sb, mask, MODE_TINY, StudyHelperModeLabels.label(MODE_TINY));
        appendLabel(sb, mask, MODE_FLASH, StudyHelperModeLabels.label(MODE_FLASH));
        appendLabel(sb, mask, MODE_SCHOLAR, StudyHelperModeLabels.label(MODE_SCHOLAR));
        appendLabel(sb, mask, MODE_ULTIMATE, StudyHelperModeLabels.label(MODE_ULTIMATE));
        appendLabel(sb, mask, MODE_SUPER, StudyHelperModeLabels.label(MODE_SUPER));
        appendLabel(sb, mask, MODE_HISTORIAN, StudyHelperModeLabels.label(MODE_HISTORIAN));
        appendLabel(sb, mask, MODE_CUSTOM, StudyHelperModeLabels.label(MODE_CUSTOM));
        return sb.toString();
    }

    private static void appendLabel(StringBuilder sb, int mask, int mode, String label) {
        if (!isModeBitSet(mask, mode)) {
            return;
        }
        if (sb.length() > 0) {
            sb.append(", ");
        }
        sb.append(label);
    }

    public static final String ACTION_SETTINGS_CHANGED =
            "com.bmobile.tutor.action.SETTINGS_CHANGED";
    public static final String ACTION_DOWNLOAD_MODEL =
            "com.bmobile.tutor.action.DOWNLOAD_MODEL";
    public static final String ACTION_MODEL_DOWNLOAD_COMPLETE =
            "com.bmobile.tutor.action.MODEL_DOWNLOAD_COMPLETE";
    public static final String ACTION_ERASE_ALL_DATA =
            "com.bmobile.tutor.action.ERASE_ALL_DATA";
    public static final String ACTION_START_OVERLAY =
            "com.bmobile.tutor.action.START_OVERLAY";

    private StudyHelperSettings() {}
}
