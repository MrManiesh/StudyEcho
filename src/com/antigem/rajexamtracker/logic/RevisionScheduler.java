package com.antigem.rajexamtracker.logic;

import com.antigem.rajexamtracker.model.SessionRevision;

import java.util.List;

/**
 * Spaced-repetition classification, stage labels, and study streak computation.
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

    public static String getStageLabel(SessionRevision sr) {
        if (sr == null) {
            return "";
        }
        if (sr.stageLabel != null && !sr.stageLabel.trim().isEmpty()) {
            return sr.stageLabel;
        }
        if (sr.intervalDays > 0) {
            return "Day " + sr.intervalDays;
        }
        return getStageLabel(sr.stage);
    }

    public static String getStageDescription(String methodId, int stage, int intervalDays) {
        StudyMethod.Preset preset = StudyMethod.findById(methodId);
        if (preset.countdown && intervalDays > 0) {
            return "Countdown review (" + preset.title + ")";
        }
        if (preset.adaptive) {
            return "Adaptive review (rate Hard / Good / Easy)";
        }
        if (StudyMethod.ID_EXPANDED.equals(preset.id) && stage >= 1 && stage <= STAGE_DESCRIPTIONS.length) {
            return STAGE_DESCRIPTIONS[stage - 1];
        }
        return preset.title + " • Review " + stage;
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
