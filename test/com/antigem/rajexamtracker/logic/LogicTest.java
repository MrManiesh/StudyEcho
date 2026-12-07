package com.antigem.rajexamtracker.logic;

import com.antigem.rajexamtracker.model.Book;
import com.antigem.rajexamtracker.model.SessionRevision;
import com.antigem.rajexamtracker.model.StudySession;

import java.util.Arrays;
import java.util.Collections;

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

        // RevisionScheduler tests (1-3-7-21-45)
        assertEquals(4, RevisionScheduler.stageCount(), "4 revision stages after Day 1");
        assertEquals("2026-12-10", RevisionScheduler.computeDueDate("2026-12-07", 1), "Day 3 due");
        assertEquals("2026-12-14", RevisionScheduler.computeDueDate("2026-12-07", 2), "Day 7 due");
        assertEquals("2026-12-28", RevisionScheduler.computeDueDate("2026-12-07", 3), "Day 21 due");
        assertEquals("2027-01-21", RevisionScheduler.computeDueDate("2026-12-07", 4), "Day 45 due");
        assertEquals("Day 3", RevisionScheduler.getStageLabel(1), "stage 1 label");
        assertEquals("Day 7", RevisionScheduler.getStageLabel(2), "stage 2 label");
        assertEquals("Day 21", RevisionScheduler.getStageLabel(3), "stage 3 label");
        assertEquals("Day 45", RevisionScheduler.getStageLabel(4), "stage 4 label");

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

        // JSON Backup & Restore v2 roundtrip (1-3-7-21-45)
        BackupJsonCodec.BackupPayload payload = new BackupJsonCodec.BackupPayload();
        payload.exportedAt = "2026-12-07";
        payload.books.add(new Book(1L, "Rajasthan GK", "Rajasthan GK", 120, "#D97706", false, 1000L));
        payload.books.add(new Book(2L, "Computer \"Basic\" & IT", "Computer", 60, "#2563EB", true, 2000L));

        StudySession sess = new StudySession();
        sess.id = 10L;
        sess.bookId = 1L;
        sess.topic = "Geography Topic 1 — राजस्थान";
        sess.studyDate = "2026-12-04";
        sess.durationMinutes = 120;
        sess.notes = "Line 1\nLine 2 \"quoted\"";
        sess.createdAt = 3000L;
        payload.sessions.add(sess);

        for (int stage = 1; stage <= RevisionScheduler.stageCount(); stage++) {
            SessionRevision sr = new SessionRevision();
            sr.id = stage;
            sr.sessionId = 10L;
            sr.bookId = 1L;
            sr.stage = stage;
            sr.intervalDays = RevisionScheduler.getIntervalDays(stage);
            sr.dueDate = RevisionScheduler.computeDueDate("2026-12-04", stage);
            sr.done = (stage == 1);
            sr.doneDate = (stage == 1) ? "2026-12-07" : null;
            sr.durationMinutes = (stage == 1) ? 30 : 0;
            sr.createdAt = 3000L;
            payload.sessionRevisions.add(sr);
        }

        String json = BackupJsonCodec.encode(payload);
        BackupJsonCodec.BackupPayload decoded = BackupJsonCodec.decode(json);
        assertEquals("2026-12-07", decoded.exportedAt, "backup exportedAt");
        assertEquals(2, decoded.books.size(), "backup books size");
        assertEquals("Computer \"Basic\" & IT", decoded.books.get(1).name, "backup escaped book name");
        assertEquals(true, decoded.books.get(1).archived, "backup archived flag");
        assertEquals(1, decoded.sessions.size(), "backup sessions size");
        assertEquals("Geography Topic 1 — राजस्थान", decoded.sessions.get(0).topic, "backup unicode topic");
        assertEquals("Line 1\nLine 2 \"quoted\"", decoded.sessions.get(0).notes, "backup escaped notes");
        assertEquals(4, decoded.sessionRevisions.size(), "backup 4 revision stages");
        assertEquals(true, decoded.sessionRevisions.get(0).done, "stage 1 done");
        assertEquals(30, decoded.sessionRevisions.get(0).durationMinutes, "stage 1 minutes");
        assertEquals(45, decoded.sessionRevisions.get(3).intervalDays, "stage 4 is 45d");
        assertEquals(null, decoded.sessionRevisions.get(3).doneDate, "stage 4 doneDate null");

        // Legacy v1 JSON backup auto-upgrade test
        String v1Json = "{\"app\":\"com.antigem.rajexamtracker\",\"schema_version\":1,\"exported_at\":\"2026-12-07\","
                + "\"books\":[{\"id\":1,\"name\":\"Rajasthan GK\",\"category\":\"Rajasthan GK\",\"daily_goal_minutes\":120,\"color_hex\":\"#D97706\",\"archived\":false}],"
                + "\"study_sessions\":[{\"id\":5,\"book_id\":1,\"topic\":\"History Ch 1\",\"study_date\":\"2026-12-01\",\"duration_minutes\":90,"
                + "\"rev1_done\":true,\"rev1_done_date\":\"2026-12-04\",\"rev1_minutes\":25,\"rev2_done\":false}],"
                + "\"revision_logs\":[]}";
        BackupJsonCodec.BackupPayload upgraded = BackupJsonCodec.decode(v1Json);
        assertEquals(4, upgraded.sessionRevisions.size(), "v1 upgrades to 4 checkpoints");
        assertEquals(true, upgraded.sessionRevisions.get(0).done, "v1 rev1 preserved");
        assertEquals(25, upgraded.sessionRevisions.get(0).durationMinutes, "v1 rev1 minutes preserved");
        assertEquals("2026-12-22", upgraded.sessionRevisions.get(2).dueDate, "v1 upgrades Day 21 due date");

        // Validation failure cases
        assertDecodeFails("{bad json", "malformed json");
        assertDecodeFails("{\"schema_version\": 99, \"books\":[], \"study_sessions\":[], \"session_revisions\":[]}",
                "unsupported schema version");
        assertDecodeFails("{\"app\":\"com.antigem.rajexamtracker\",\"schema_version\":2,\"books\":[],"
                + "\"study_sessions\":[{\"id\":1,\"book_id\":999,\"topic\":\"T\",\"study_date\":\"2026-12-07\",\"duration_minutes\":30}],"
                + "\"session_revisions\":[]}", "dangling book_id");

        assertTrue(failed == 0, "all tests pass");
        System.out.println("LogicTest: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
