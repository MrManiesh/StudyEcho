package com.mrmaniesh.studyecho.logic;

import com.mrmaniesh.studyecho.model.Book;
import com.mrmaniesh.studyecho.model.SessionRevision;
import com.mrmaniesh.studyecho.model.StudySession;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class LogicTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void assertEquals(Object expected, Object actual, String label) {
        if (expected == null ? actual == null : expected.equals(actual)) {
            passed++;
        } else {
            failed++;
            System.err.println("FAIL [" + label + "]: expected '" + expected + "' got '" + actual + "'");
        }
    }

    private static void assertTrue(boolean cond, String label) {
        if (cond) {
            passed++;
        } else {
            failed++;
            System.err.println("FAIL [" + label + "]: expected true");
        }
    }

    private static void assertDecodeFails(String json, String label) {
        try {
            BackupJsonCodec.decode(json);
            failed++;
            System.err.println("FAIL [" + label + "]: expected exception");
        } catch (RuntimeException expected) {
            passed++;
        }
    }

    public static void main(String[] args) {
        // DateUtil epoch & roundtrip tests
        assertEquals(0L, DateUtil.toEpochDay("1970-01-01"), "epoch 1970-01-01");
        assertEquals("1970-01-01", DateUtil.fromEpochDay(0L), "fromEpochDay 0");
        assertEquals("2026-12-10", DateUtil.addDays("2026-12-07", 3), "addDays +3");
        assertEquals("2026-12-14", DateUtil.addDays("2026-12-07", 7), "addDays +7");
        assertEquals("2026-12-28", DateUtil.addDays("2026-12-07", 21), "addDays +21");
        assertEquals("2027-01-21", DateUtil.addDays("2026-12-07", 45), "addDays +45");
        assertEquals("2024-03-01", DateUtil.addDays("2024-02-28", 2), "leap year Feb 29");
        assertEquals("2025-03-01", DateUtil.addDays("2025-02-28", 1), "non-leap year");
        assertEquals("2027-01-02", DateUtil.addDays("2026-12-30", 3), "year boundary +3");
        assertEquals(9, DateUtil.daysBetween("2026-12-07", "2026-12-16"), "daysBetween +9");
        assertEquals(-2, DateUtil.daysBetween("2026-12-07", "2026-12-05"), "daysBetween -2");
        assertEquals("Mon", DateUtil.getDayOfWeekShort("2026-12-07"), "2026-12-07 is Mon");
        assertEquals("Thu", DateUtil.getDayOfWeekShort("1970-01-01"), "1970-01-01 is Thu");
        assertEquals("Today • Dec 7", DateUtil.formatFriendlyDate("2026-12-07", "2026-12-07"), "friendly today");
        assertEquals("Yesterday • Dec 6", DateUtil.formatFriendlyDate("2026-12-06", "2026-12-07"), "friendly yesterday");
        assertEquals("Fri, Dec 4", DateUtil.formatFriendlyDate("2026-12-04", "2026-12-07"), "friendly older");

        // StudyMethod presets tests (all 7 methods)
        assertEquals(7, StudyMethod.getAllPresets().size(), "7 study methods");
        assertEquals(6, StudyMethod.getAllTechniques().size(), "6 study techniques");

        List<StudyMethod.PlannedCheckpoint> p1372145 = StudyMethod.findById(StudyMethod.ID_EXPANDED)
                .planCheckpoints("2026-12-07", null);
        assertEquals(4, p1372145.size(), "1-3-7-21-45 count");
        assertEquals("2026-12-10", p1372145.get(0).dueDate, "1-3-7-21-45 Day 3");
        assertEquals("2027-01-21", p1372145.get(3).dueDate, "1-3-7-21-45 Day 45");

        List<StudyMethod.PlannedCheckpoint> p147 = StudyMethod.findById(StudyMethod.ID_SPRINT_147)
                .planCheckpoints("2026-12-07", null);
        assertEquals(2, p147.size(), "1-4-7 count");
        assertEquals("2026-12-11", p147.get(0).dueDate, "1-4-7 Day 4");
        assertEquals("2026-12-14", p147.get(1).dueDate, "1-4-7 Day 7");

        List<StudyMethod.PlannedCheckpoint> p124714 = StudyMethod.findById(StudyMethod.ID_INTENSIVE_124714)
                .planCheckpoints("2026-12-07", null);
        assertEquals(4, p124714.size(), "1-2-4-7-14 count");
        assertEquals("2026-12-09", p124714.get(0).dueDate, "1-2-4-7-14 Day 2");
        assertEquals("2026-12-21", p124714.get(3).dueDate, "1-2-4-7-14 Day 14");

        List<StudyMethod.PlannedCheckpoint> p1371430 = StudyMethod.findById(StudyMethod.ID_MONTHLY_1371430)
                .planCheckpoints("2026-12-07", null);
        assertEquals(4, p1371430.size(), "1-3-7-14-30 count");
        assertEquals("2027-01-06", p1371430.get(3).dueDate, "1-3-7-14-30 Day 30");

        List<StudyMethod.PlannedCheckpoint> p171635 = StudyMethod.findById(StudyMethod.ID_MINIMAL_171635)
                .planCheckpoints("2026-12-07", null);
        assertEquals(3, p171635.size(), "1-7-16-35 count");
        assertEquals("2026-12-23", p171635.get(1).dueDate, "1-7-16-35 Day 16");
        assertEquals("2027-01-11", p171635.get(2).dueDate, "1-7-16-35 Day 35");

        // 2-3-5-7 Countdown with exam date vs fallback
        List<StudyMethod.PlannedCheckpoint> pCountdown = StudyMethod.findById(StudyMethod.ID_COUNTDOWN_2357)
                .planCheckpoints("2026-12-07", "2026-12-27");
        assertEquals(4, pCountdown.size(), "2-3-5-7 countdown count");
        assertEquals("T-7d", pCountdown.get(0).label, "2-3-5-7 T-7d label");
        assertEquals("2026-12-20", pCountdown.get(0).dueDate, "2-3-5-7 T-7d date");
        assertEquals("2026-12-25", pCountdown.get(3).dueDate, "2-3-5-7 T-2d date");

        List<StudyMethod.PlannedCheckpoint> pCountdownFallback = StudyMethod.findById(StudyMethod.ID_COUNTDOWN_2357)
                .planCheckpoints("2026-12-07", null);
        assertEquals("2026-12-09", pCountdownFallback.get(0).dueDate, "2-3-5-7 fallback Day 2");
        assertEquals("2026-12-14", pCountdownFallback.get(3).dueDate, "2-3-5-7 fallback Day 7");

        // Adaptive intervals
        assertEquals(2, StudyMethod.getAdaptiveRescheduleDays(StudySession.CONFIDENCE_RED), "adaptive hard 2d");
        assertEquals(7, StudyMethod.getAdaptiveRescheduleDays(StudySession.CONFIDENCE_AMBER), "adaptive good 7d");
        assertEquals(15, StudyMethod.getAdaptiveRescheduleDays(StudySession.CONFIDENCE_GREEN), "adaptive easy 15d");

        // RevisionScheduler tests
        assertEquals(RevisionScheduler.DueStatus.OVERDUE,
                RevisionScheduler.classify("2026-12-05", false, "2026-12-07"), "overdue status");
        assertEquals(RevisionScheduler.DueStatus.DUE_TODAY,
                RevisionScheduler.classify("2026-12-07", false, "2026-12-07"), "due today status");
        assertEquals(RevisionScheduler.DueStatus.UPCOMING,
                RevisionScheduler.classify("2026-12-10", false, "2026-12-07"), "upcoming status");
        assertEquals(RevisionScheduler.DueStatus.DONE,
                RevisionScheduler.classify("2026-12-05", true, "2026-12-07"), "done overrides overdue");

        assertEquals("2 days overdue",
                RevisionScheduler.formatDueLabel("2026-12-05", false, null, "2026-12-07"), "overdue label");
        assertEquals("Due Today",
                RevisionScheduler.formatDueLabel("2026-12-07", false, null, "2026-12-07"), "due today label");
        assertEquals("Done Dec 7",
                RevisionScheduler.formatDueLabel("2026-12-05", true, "2026-12-07", "2026-12-07"), "done label");

        // Streak tests
        assertEquals(0, RevisionScheduler.computeStreak(Collections.emptyList(), "2026-12-07"), "empty streak");
        assertEquals(3, RevisionScheduler.computeStreak(
                Arrays.asList("2026-12-07", "2026-12-06", "2026-12-05", "2026-12-03"), "2026-12-07"), "3d streak today");
        assertEquals(2, RevisionScheduler.computeStreak(
                Arrays.asList("2026-12-06", "2026-12-05", "2026-12-02"), "2026-12-07"), "2d streak ending yesterday");
        assertEquals(0, RevisionScheduler.computeStreak(
                Arrays.asList("2026-12-05", "2026-12-04"), "2026-12-07"), "broken streak");
        assertEquals(2, RevisionScheduler.computeStreak(
                Arrays.asList("2026-12-10", "2026-12-07", "2026-12-06"), "2026-12-07"), "streak skips future dates");

        // FormatUtil tests
        assertEquals("0m", FormatUtil.formatMinutes(0), "format 0m");
        assertEquals("45m", FormatUtil.formatMinutes(45), "format 45m");
        assertEquals("2h", FormatUtil.formatMinutes(120), "format 2h");
        assertEquals("1h 30m", FormatUtil.formatMinutes(90), "format 1h 30m");
        assertEquals("1.5h", FormatUtil.formatHoursCompact(90), "compact 1.5h");
        assertEquals("2h", FormatUtil.formatHoursCompact(120), "compact 2h");
        assertEquals(75, FormatUtil.clampPercentage(90, 120), "pct 75");
        assertEquals(100, FormatUtil.clampPercentage(150, 120), "pct clamp 100");
        assertEquals(0, FormatUtil.clampPercentage(10, 0), "pct zero total");

        // JSON Backup & Restore v3 roundtrip
        BackupJsonCodec.BackupPayload payload = new BackupJsonCodec.BackupPayload();
        payload.exportedAt = "2026-12-07";
        payload.defaultMethodId = StudyMethod.ID_SPRINT_147;
        payload.examDate = "2026-12-30";
        payload.books.add(new Book(1L, "General Studies", "General Studies", 120, "#D97706", false, 1000L));
        payload.books.add(new Book(2L, "Computer \"Basic\" & IT", "Computer / IT", 60, "#2563EB", true, 2000L));

        StudySession sess = new StudySession();
        sess.id = 10L;
        sess.bookId = 1L;
        sess.topic = "Geography Topic 1 — राजस्थान";
        sess.studyDate = "2026-12-04";
        sess.durationMinutes = 120;
        sess.notes = "Line 1\nLine 2 \"quoted\"";
        sess.methodId = StudyMethod.ID_SPRINT_147;
        sess.confidence = StudySession.CONFIDENCE_AMBER;
        sess.createdAt = 3000L;
        payload.sessions.add(sess);

        SessionRevision sr1 = new SessionRevision();
        sr1.id = 1L;
        sr1.sessionId = 10L;
        sr1.bookId = 1L;
        sr1.stage = 1;
        sr1.intervalDays = 4;
        sr1.stageLabel = "Day 4";
        sr1.dueDate = "2026-12-08";
        sr1.done = true;
        sr1.doneDate = "2026-12-07";
        sr1.durationMinutes = 25;
        sr1.createdAt = 3000L;
        payload.sessionRevisions.add(sr1);

        payload.themeMode = "dark";
        payload.accentPalette = "ocean";
        payload.dynamicColors = Boolean.TRUE;
        payload.logoChoice = "midnight";

        String json = BackupJsonCodec.encode(payload);
        // Also test UTF-8 BOM stripping
        BackupJsonCodec.BackupPayload decoded = BackupJsonCodec.decode("\uFEFF" + json);
        assertEquals("2026-12-07", decoded.exportedAt, "backup exportedAt");
        assertEquals(StudyMethod.ID_SPRINT_147, decoded.defaultMethodId, "backup defaultMethodId");
        assertEquals("2026-12-30", decoded.examDate, "backup examDate");
        assertEquals("dark", decoded.themeMode, "backup themeMode");
        assertEquals("ocean", decoded.accentPalette, "backup accentPalette");
        assertEquals(Boolean.TRUE, decoded.dynamicColors, "backup dynamicColors");
        assertEquals("midnight", decoded.logoChoice, "backup logoChoice");
        assertEquals(2, decoded.books.size(), "backup books size");
        assertEquals("Computer \"Basic\" & IT", decoded.books.get(1).name, "backup escaped book name");
        assertEquals(1, decoded.sessions.size(), "backup sessions size");
        assertEquals(StudyMethod.ID_SPRINT_147, decoded.sessions.get(0).methodId, "backup session methodId");
        assertEquals(StudySession.CONFIDENCE_AMBER, decoded.sessions.get(0).confidence, "backup session confidence");
        assertEquals("Day 4", decoded.sessionRevisions.get(0).stageLabel, "backup stageLabel");

        // Stage > 10 supported cleanly in v4
        SessionRevision srHigh = new SessionRevision();
        srHigh.id = 2L;
        srHigh.sessionId = 10L;
        srHigh.bookId = 1L;
        srHigh.stage = 12;
        srHigh.intervalDays = 15;
        srHigh.stageLabel = "Review 12";
        srHigh.dueDate = "2027-01-15";
        payload.sessionRevisions.add(srHigh);
        BackupJsonCodec.BackupPayload decodedHigh = BackupJsonCodec.decode(BackupJsonCodec.encode(payload));
        assertEquals(2, decodedHigh.sessionRevisions.size(), "stage 12 revision decoded");

        // Legacy v1 JSON backup auto-upgrade test
        String v1Json = "{\"app\":\"com.antigem.rajexamtracker\",\"schema_version\":1,\"exported_at\":\"2026-12-07\","
                + "\"books\":[{\"id\":1,\"name\":\"General Studies\",\"category\":\"General Studies\",\"daily_goal_minutes\":120,\"color_hex\":\"#D97706\",\"archived\":false}],"
                + "\"study_sessions\":[{\"id\":5,\"book_id\":1,\"topic\":\"History Ch 1\",\"study_date\":\"2026-12-01\",\"duration_minutes\":90,"
                + "\"rev1_done\":true,\"rev1_done_date\":\"2026-12-04\",\"rev1_minutes\":25,\"rev2_done\":false}],"
                + "\"revision_logs\":[]}";
        BackupJsonCodec.BackupPayload upgraded = BackupJsonCodec.decode(v1Json);
        assertEquals(4, upgraded.sessionRevisions.size(), "v1 upgrades to 4 checkpoints");
        assertEquals(true, upgraded.sessionRevisions.get(0).done, "v1 rev1 preserved");
        assertEquals("Day 3", upgraded.sessionRevisions.get(0).stageLabel, "v1 stageLabel");

        // Validation failure cases
        assertDecodeFails("{bad json", "malformed json");
        assertDecodeFails("{\"schema_version\": 3, \"books\":[], \"study_sessions\":[], \"session_revisions\":[]}",
                "missing app identifier");
        assertDecodeFails("{\"app\":\"com.mrmaniesh.studyecho\",\"schema_version\": 99, \"books\":[], \"study_sessions\":[], \"session_revisions\":[]}",
                "unsupported schema version");
        assertDecodeFails("{\"app\":\"com.antigem.rajexamtracker\",\"schema_version\":3,\"books\":[],"
                + "\"study_sessions\":[{\"id\":1,\"book_id\":999,\"topic\":\"T\",\"study_date\":\"2026-12-07\",\"duration_minutes\":30}],"
                + "\"session_revisions\":[]}", "dangling book_id");
        assertDecodeFails("{\"app\":\"com.mrmaniesh.studyecho\",\"schema_version\":4,"
                + "\"books\":[{\"id\":1,\"name\":\"A\"},{\"id\":2,\"name\":\"B\"}],"
                + "\"study_sessions\":[{\"id\":1,\"book_id\":1,\"topic\":\"T\",\"study_date\":\"2026-12-07\",\"duration_minutes\":30}],"
                + "\"session_revisions\":[{\"id\":1,\"session_id\":1,\"book_id\":2,\"stage\":1,\"interval_days\":3,\"due_date\":\"2026-12-10\"}]}",
                "mismatched revision book_id");
        assertDecodeFails("{\"app\":\"com.mrmaniesh.studyecho\",\"schema_version\":4,"
                + "\"books\":[{\"id\":1,\"name\":\"A\"}],"
                + "\"study_sessions\":[{\"id\":1,\"book_id\":1,\"topic\":\"T\",\"study_date\":\"2026-12-07\",\"duration_minutes\":30}],"
                + "\"session_revisions\":["
                + "{\"id\":7,\"session_id\":1,\"book_id\":1,\"stage\":1,\"interval_days\":3,\"due_date\":\"2026-12-10\"},"
                + "{\"id\":7,\"session_id\":1,\"book_id\":1,\"stage\":2,\"interval_days\":7,\"due_date\":\"2026-12-14\"}"
                + "]}",
                "duplicate revision id");

        assertTrue(failed == 0, "all tests pass");
        System.out.println("LogicTest: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
