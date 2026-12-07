package com.antigem.rajexamtracker.logic;

/**
 * Formatting helpers for durations and counts.
 */
public final class FormatUtil {

    private FormatUtil() {}

    public static String formatMinutes(int totalMinutes) {
        if (totalMinutes <= 0) {
            return "0m";
        }
        int hours = totalMinutes / 60;
        int mins = totalMinutes % 60;
        if (hours == 0) {
            return mins + "m";
        }
        if (mins == 0) {
            return hours + "h";
        }
        return hours + "h " + mins + "m";
    }

    public static String formatHoursCompact(int totalMinutes) {
        if (totalMinutes <= 0) {
            return "0h";
        }
        if (totalMinutes < 60) {
            return totalMinutes + "m";
        }
        int tenths = Math.round((totalMinutes * 10f) / 60f);
        if (tenths % 10 == 0) {
            return (tenths / 10) + "h";
        }
        return (tenths / 10) + "." + (tenths % 10) + "h";
    }

    public static int clampPercentage(int value, int total) {
        if (total <= 0 || value <= 0) {
            return 0;
        }
        int pct = Math.round((value * 100f) / total);
        return Math.min(100, Math.max(0, pct));
    }

    public static int safeParseNonNegInt(String raw, int fallback) {
        if (raw == null) {
            return fallback;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return fallback;
        }
        try {
            int v = Integer.parseInt(trimmed);
            return Math.max(0, v);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
