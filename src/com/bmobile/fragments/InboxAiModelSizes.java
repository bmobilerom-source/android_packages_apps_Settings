/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

/** Approximate on-disk sizes from inboxai model_catalog.json (for RAM warnings in Settings). */
public final class InboxAiModelSizes {

    /** mmap headroom factor aligned with InboxDeviceProfile. */
    private static final double LOAD_SIZE_FACTOR = 1.25d;
    private static final long LOAD_HEADROOM_BYTES = 256L * 1024L * 1024L;

    private InboxAiModelSizes() {}

    public static long catalogSizeBytes(int mode) {
        switch (mode) {
            case InboxAiSettings.MODE_TINY:
                return 105_454_432L;
            case InboxAiSettings.MODE_FLASH:
                return 253_000_000L;
            case InboxAiSettings.MODE_QUICK:
                return 270_590_880L;
            case InboxAiSettings.MODE_SMART:
                return 491_400_032L;
            case InboxAiSettings.MODE_BETTER:
                return 986_045_824L;
            case InboxAiSettings.MODE_LOGIC:
                return 770_000_000L;
            case InboxAiSettings.MODE_SCHOLAR:
                return 2_104_932_768L;
            case InboxAiSettings.MODE_ULTIMATE:
            case InboxAiSettings.MODE_SUPER:
                return 1_708_582_752L;
            case InboxAiSettings.MODE_HISTORIAN:
                return 2_019_377_696L;
            case InboxAiSettings.MODE_FACTS:
                return 1_055_609_824L;
            default:
                return 0L;
        }
    }

    /** Estimated RAM needed to load (file × 1.25 + 256 MB), in MB. */
    public static long estimateLoadRamMb(int mode) {
        long sizeBytes = catalogSizeBytes(mode);
        if (sizeBytes <= 0L) {
            return 0L;
        }
        long need = (long) (sizeBytes * LOAD_SIZE_FACTOR) + LOAD_HEADROOM_BYTES;
        return need / (1024L * 1024L);
    }

    public static boolean exceedsAvailableRam(long availMemBytes, int mode) {
        long sizeBytes = catalogSizeBytes(mode);
        if (sizeBytes <= 0L || availMemBytes <= 0L) {
            return false;
        }
        long need = (long) (sizeBytes * LOAD_SIZE_FACTOR) + LOAD_HEADROOM_BYTES;
        return availMemBytes < need;
    }
}
