package com.antigem.rajexamtracker.logic;

import java.util.List;

/**
 * Expanded Spaced Repetition (1-3-7-21-45) rules and streak calculation.
 * Day 1 = initial study session; revisions scheduled at Day 3, Day 7, Day 21, and Day 45.
 */
public final class RevisionScheduler {

    public static final int[] STAGE_INTERVALS = {3, 7, 21, 45};
    public static final String[] STAGE_SHORT_LABELS = {"Day 3", "Day 7", "Day 21", "Day 45"};
    public static final String[] STAGE_DESCRIPTIONS = {
        "First quick review (catches steepest drop)",
        "Second review",
        "Third review (monthly memory)",
        "Final check before mocks or exams"
    };

    public enum DueStatus {
        OVERDUE,
        DUE_TODAY,
        UPCOMING,
        DONE
    }

    private RevisionScheduler() {}

    public static int stageCount() {
        return STAGE_INTERVALS.length;
    }

    public static int getIntervalDays(int stage) {
        if (stage < 1 || stage > STAGE_INTERVALS.length) {
            throw new IllegalArgumentException("Invalid revision stage: " + stage);
        }
        return STAGE_INTERVALS[stage - 1];
    }

    public static String getStageLabel(int stage) {
        if (stage < 1 || stage > STAGE_SHORT_LABELS.length) {
            return "Rev " + stage;
        }
        return STAGE_SHORT_LABELS[stage - 1];
    }

    public static String getStageDescription(int stage) {
        if (stage < 1 || stage > STAGE_DESCRIPTIONS.length) {
            return "";
        }
        return STAGE_DESCRIPTIONS[stage - 1];
    }

    public static String computeDueDate(String studyDateIso, int stage) {
        return DateUtil.addDays(studyDateIso, getIntervalDays(stage));
    }

    public static DueStatus classify(String dueDateIso, boolean isDone, String todayIso) {
        if (isDone) {
            return DueStatus.DONE;
        }
        int delta = DateUtil.daysBetween(todayIso, dueDateIso);
        if (delta < 0) {
            return DueStatus.OVERDUE;
        }
        if (delta == 0) {
            return DueStatus.DUE_TODAY;
        }
        return DueStatus.UPCOMING;
    }

    public static String formatDueLabel(String dueDateIso, boolean isDone, String doneDateIso, String todayIso) {
        if (isDone) {
            if (doneDateIso != null && !doneDateIso.isEmpty()) {
                return "Done " + DateUtil.formatShortDate(doneDateIso);
            }
            return "Done";
        }
        int delta = DateUtil.daysBetween(todayIso, dueDateIso);
        if (delta < 0) {
            int overdue = -delta;
            return overdue == 1 ? "1 day overdue" : overdue + " days overdue";
        }
        if (delta == 0) {
            return "Due Today";
        }
        if (delta == 1) {
            return "Due Tomorrow";
        }
        return "In " + delta + "d (" + DateUtil.formatShortDate(dueDateIso) + ")";
    }

    /**
     * Computes consecutive active days ending on todayIso (or yesterday if today has no log yet).
     * @param sortedUniqueDatesDesc unique ISO dates sorted descending (newest first).
     */
    public static int computeStreak(List<String> sortedUniqueDatesDesc, String todayIso) {
        if (sortedUniqueDatesDesc == null || sortedUniqueDatesDesc.isEmpty()) {
            return 0;
        }
        long todayEpoch = DateUtil.toEpochDay(todayIso);
        long expected = -1;
        int streak = 0;
        for (String dateIso : sortedUniqueDatesDesc) {
            long e = DateUtil.toEpochDay(dateIso);
            if (e > todayEpoch) {
                continue;
            }
            if (streak == 0) {
                if (e < todayEpoch - 1) {
                    return 0;
                }
                expected = e;
            }
            if (e == expected) {
                streak++;
                expected--;
            } else if (e < expected) {
                break;
            }
        }
        return streak;
    }
}
