package com.antigem.rajexamtracker.logic;

import com.antigem.rajexamtracker.model.StudySession;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Catalog of spaced-repetition study methods ("Best used for" presets) and study techniques.
 */
public final class StudyMethod {

    public static final String ID_EXPANDED = "1-3-7-21-45";
    public static final String ID_SPRINT_147 = "1-4-7";
    public static final String ID_INTENSIVE_124714 = "1-2-4-7-14";
    public static final String ID_MONTHLY_1371430 = "1-3-7-14-30";
    public static final String ID_MINIMAL_171635 = "1-7-16-35";
    public static final String ID_COUNTDOWN_2357 = "2-3-5-7";
    public static final String ID_ADAPTIVE = "adaptive";

    public static final class PlannedCheckpoint {
        public final int stage;
        public final int intervalDays;
        public final String label;
        public final String dueDate;

        public PlannedCheckpoint(int stage, int intervalDays, String label, String dueDate) {
            this.stage = stage;
            this.intervalDays = intervalDays;
            this.label = label;
            this.dueDate = dueDate;
        }
    }

    public static final class Preset {
        public final String id;
        public final String title;
        public final String scheduleBadge;
        public final String bestUsedFor;
        public final boolean recommended;
        public final int[] fixedIntervals;
        public final boolean countdown;
        public final boolean adaptive;

        private Preset(String id, String title, String scheduleBadge, String bestUsedFor,
                       boolean recommended, int[] fixedIntervals, boolean countdown, boolean adaptive) {
            this.id = id;
            this.title = title;
            this.scheduleBadge = scheduleBadge;
            this.bestUsedFor = bestUsedFor;
            this.recommended = recommended;
            this.fixedIntervals = fixedIntervals;
            this.countdown = countdown;
            this.adaptive = adaptive;
        }

        public List<PlannedCheckpoint> planCheckpoints(String studyDateIso, String examDateIso) {
            List<PlannedCheckpoint> out = new ArrayList<>();
            if (countdown && examDateIso != null && !examDateIso.trim().isEmpty()) {
                int daysToExam = DateUtil.daysBetween(studyDateIso, examDateIso.trim());
                if (daysToExam >= 8) {
                    int[] offsetsBeforeExam = {7, 5, 3, 2};
                    for (int i = 0; i < offsetsBeforeExam.length; i++) {
                        int off = offsetsBeforeExam[i];
                        String due = DateUtil.addDays(examDateIso.trim(), -off);
                        int intervalFromStudy = DateUtil.daysBetween(studyDateIso, due);
                        out.add(new PlannedCheckpoint(i + 1, intervalFromStudy, "T-" + off + "d", due));
                    }
                    return out;
                }
            }
            for (int i = 0; i < fixedIntervals.length; i++) {
                int days = fixedIntervals[i];
                String label = adaptive ? ("Check " + (i + 1)) : ("Day " + days);
                String due = DateUtil.addDays(studyDateIso, days);
                out.add(new PlannedCheckpoint(i + 1, days, label, due));
            }
            return out;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    public static final class Technique {
        public final String title;
        public final String bestUsedFor;
        public final String howTo;

        public Technique(String title, String bestUsedFor, String howTo) {
            this.title = title;
            this.bestUsedFor = bestUsedFor;
            this.howTo = howTo;
        }
    }

    private static final List<Preset> PRESETS;
    private static final List<Technique> TECHNIQUES;

    static {
        List<Preset> list = new ArrayList<>();
        list.add(new Preset(
                ID_EXPANDED,
                "Expanded Long-Term (1-3-7-21-45)",
                "Day 1 • 3 • 7 • 21 • 45",
                "Long-term exams where you must retain facts, formulas, or history months after studying.",
                true,
                new int[] {3, 7, 21, 45},
                false,
                false));

        list.add(new Preset(
                ID_SPRINT_147,
                "7-Day Sprint (1-4-7)",
                "Day 1 • 4 • 7",
                "Short-term sprints, weekly mock prep, and smaller topics.",
                false,
                new int[] {4, 7},
                false,
                false));

        list.add(new Preset(
                ID_INTENSIVE_124714,
                "Two-Week Intensive (1-2-4-7-14)",
                "Day 1 • 2 • 4 • 7 • 14",
                "Dense facts (articles, dates, vocabulary, shortcuts) where a Day 2 check stops rapid forgetting.",
                false,
                new int[] {2, 4, 7, 14},
                false,
                false));

        list.add(new Preset(
                ID_MONTHLY_1371430,
                "Classic Monthly Cycle (1-3-7-14-30)",
                "Day 1 • 3 • 7 • 14 • 30",
                "Classic 1-month exam cycle; slightly tighter intervals than 1-3-7-21-45.",
                false,
                new int[] {3, 7, 14, 30},
                false,
                false));

        list.add(new Preset(
                ID_MINIMAL_171635,
                "Minimalist 5-Week (1-7-16-35)",
                "Day 1 • 7 • 16 • 35",
                "Minimalist long-term schedule—only 3 revisions after Day 1 across ~5 weeks.",
                false,
                new int[] {7, 16, 35},
                false,
                false));

        list.add(new Preset(
                ID_COUNTDOWN_2357,
                "2-3-5-7 Exam Countdown",
                "T-7 • T-5 • T-3 • T-2 (or +2,+3,+5,+7)",
                "Final-month exam countdown—revising a topic 7, 5, 3, and 2 days before exam day.",
                false,
                new int[] {2, 3, 5, 7},
                true,
                false));

        list.add(new Preset(
                ID_ADAPTIVE,
                "Adaptive Confidence (Leitner / SM-2)",
                "Dynamic: Hard (+2d) • Good (+7d) • Easy (+15d)",
                "Dynamic intervals—hard topics return sooner (2 days) while easy ones jump out further.",
                false,
                new int[] {2, 6, 14, 30},
                false,
                true));
        PRESETS = Collections.unmodifiableList(list);

        List<Technique> tech = new ArrayList<>();
        tech.add(new Technique(
                "Active Recall & Blurting",
                "Best for Day 3 & Day 7 quick reviews",
                "Close your book and write or speak everything you remember on a blank sheet, then check only the gaps you missed."));
        tech.add(new Technique(
                "Feynman Technique",
                "Best for deep conceptual clarity",
                "Explain the concept in plain, simple language as if teaching a beginner; re-study wherever your explanation gets stuck."));
        tech.add(new Technique(
                "Interleaving",
                "Best for multi-subject exam days",
                "Mix 2–3 subjects in a single day instead of cramming one book all day—trains your brain for exam-day context switching."));
        tech.add(new Technique(
                "Pomodoro / 50-10 Blocks",
                "Best for daily focus & stamina",
                "Study in timed sprints: 25m focus / 5m break for momentum, or 50m / 10m for heavy problem solving."));
        tech.add(new Technique(
                "SQ3R Reading Flow",
                "Best for Day 1 textbook chapters",
                "Survey headings first, turn them into Questions, Read to answer, Recite from memory, then Review."));
        tech.add(new Technique(
                "Traffic-Light Tagging (Red / Amber / Green)",
                "Best for prioritizing weak topics",
                "Tag every session Weak (Red), Okay (Amber), or Strong (Green) so extra revision time goes straight to Red topics."));
        TECHNIQUES = Collections.unmodifiableList(tech);
    }

    private StudyMethod() {}

    public static List<Preset> getAllPresets() {
        return PRESETS;
    }

    public static List<Technique> getAllTechniques() {
        return TECHNIQUES;
    }

    public static Preset findById(String id) {
        if (id != null) {
            for (Preset p : PRESETS) {
                if (p.id.equals(id)) {
                    return p;
                }
            }
        }
        return PRESETS.get(0); // Default: 1-3-7-21-45
    }

    public static int getAdaptiveRescheduleDays(int confidence) {
        if (confidence == StudySession.CONFIDENCE_RED) {
            return 2;
        }
        if (confidence == StudySession.CONFIDENCE_GREEN) {
            return 15;
        }
        return 7; // CONFIDENCE_AMBER / Good
    }
}
