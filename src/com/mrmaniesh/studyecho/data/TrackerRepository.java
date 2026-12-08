package com.mrmaniesh.studyecho.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.mrmaniesh.studyecho.logic.BackupJsonCodec;
import com.mrmaniesh.studyecho.logic.DateUtil;
import com.mrmaniesh.studyecho.logic.RevisionScheduler;
import com.mrmaniesh.studyecho.logic.StudyMethod;
import com.mrmaniesh.studyecho.model.Book;
import com.mrmaniesh.studyecho.model.BookDailySummary;
import com.mrmaniesh.studyecho.model.DayTotal;
import com.mrmaniesh.studyecho.model.OverallStats;
import com.mrmaniesh.studyecho.model.RevisionLog;
import com.mrmaniesh.studyecho.model.RevisionTask;
import com.mrmaniesh.studyecho.model.SessionRevision;
import com.mrmaniesh.studyecho.model.StudySession;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Single data-access repository backed by SQLite for books, study sessions, and spaced-repetition checkpoints.
 */
public class TrackerRepository {

    private final TrackerDbHelper dbHelper;

    public TrackerRepository(Context context) {
        this.dbHelper = new TrackerDbHelper(context.getApplicationContext());
    }

    // --- Books ---

    public List<Book> getBooks(boolean includeArchived) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String where = includeArchived ? null : "archived = 0";
        List<Book> out = new ArrayList<>();
        try (Cursor c = db.query(TrackerDbHelper.T_BOOKS, null, where, null, null, null, "archived ASC, created_at ASC")) {
            while (c.moveToNext()) {
                out.add(readBook(c));
            }
        }
        return out;
    }

    public long insertBook(String name, String category, int dailyGoalMinutes, String colorHex) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("category", category);
        cv.put("daily_goal_minutes", Math.max(10, dailyGoalMinutes));
        cv.put("color_hex", colorHex);
        cv.put("archived", 0);
        cv.put("created_at", System.currentTimeMillis());
        return db.insert(TrackerDbHelper.T_BOOKS, null, cv);
    }

    public void updateBook(long bookId, String name, String category, int dailyGoalMinutes, String colorHex, boolean archived) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("category", category);
        cv.put("daily_goal_minutes", Math.max(10, dailyGoalMinutes));
        cv.put("color_hex", colorHex);
        cv.put("archived", archived ? 1 : 0);
        db.update(TrackerDbHelper.T_BOOKS, cv, "id = ?", new String[] {String.valueOf(bookId)});
    }

    public void deleteBook(long bookId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(TrackerDbHelper.T_BOOKS, "id = ?", new String[] {String.valueOf(bookId)});
    }

    // --- Study Sessions (Day 1 -> schedules checkpoints according to StudyMethod) ---

    public long insertSession(long bookId, String topic, String studyDateIso, int durationMinutes,
                              String notes, String methodId, String examDateIso, int confidence) {
        StudyMethod.Preset preset = StudyMethod.findById(methodId);
        List<StudyMethod.PlannedCheckpoint> plan = preset.planCheckpoints(studyDateIso, examDateIso);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("book_id", bookId);
            cv.put("topic", topic.trim());
            cv.put("study_date", studyDateIso);
            cv.put("duration_minutes", Math.max(1, durationMinutes));
            cv.put("notes", notes == null ? "" : notes.trim());
            cv.put("method_id", preset.id);
            cv.put("confidence", confidence);
            cv.put("created_at", now);
            long sessionId = db.insertOrThrow(TrackerDbHelper.T_SESSIONS, null, cv);

            for (StudyMethod.PlannedCheckpoint cp : plan) {
                ContentValues rcv = new ContentValues();
                rcv.put("session_id", sessionId);
                rcv.put("book_id", bookId);
                rcv.put("stage", cp.stage);
                rcv.put("interval_days", cp.intervalDays);
                rcv.put("stage_label", cp.label);
                rcv.put("due_date", cp.dueDate);
                rcv.put("done", 0);
                rcv.putNull("done_date");
                rcv.put("duration_minutes", 0);
                rcv.put("created_at", now);
                db.insertOrThrow(TrackerDbHelper.T_SESSION_REVISIONS, null, rcv);
            }

            db.setTransactionSuccessful();
            return sessionId;
        } finally {
            db.endTransaction();
        }
    }

    public void updateSession(long sessionId, long bookId, String topic, String studyDateIso,
                              int durationMinutes, String notes, String methodId, String examDateIso, int confidence) {
        StudyMethod.Preset preset = StudyMethod.findById(methodId);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            String prevDate = null;
            String prevMethod = null;
            try (Cursor c = db.rawQuery("SELECT study_date, method_id FROM " + TrackerDbHelper.T_SESSIONS + " WHERE id = ?",
                    new String[] {String.valueOf(sessionId)})) {
                if (c.moveToFirst()) {
                    prevDate = c.getString(0);
                    prevMethod = c.getString(1);
                }
            }

            ContentValues cv = new ContentValues();
            cv.put("book_id", bookId);
            cv.put("topic", topic.trim());
            cv.put("study_date", studyDateIso);
            cv.put("duration_minutes", Math.max(1, durationMinutes));
            cv.put("notes", notes == null ? "" : notes.trim());
            cv.put("method_id", preset.id);
            cv.put("confidence", confidence);
            db.update(TrackerDbHelper.T_SESSIONS, cv, "id = ?", new String[] {String.valueOf(sessionId)});

            boolean scheduleChanged = !studyDateIso.equals(prevDate) || !preset.id.equals(prevMethod);
            if (!scheduleChanged) {
                ContentValues rcv = new ContentValues();
                rcv.put("book_id", bookId);
                db.update(TrackerDbHelper.T_SESSION_REVISIONS, rcv,
                        "session_id = ?", new String[] {String.valueOf(sessionId)});
            } else {
                rebuildSessionRevisionsInTx(db, sessionId, bookId, studyDateIso, preset, examDateIso);
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Re-applies the chosen study method to existing sessions while preserving completed revision checkmarks.
     */
    public void reapplyMethodToAllSessions(String methodId, String examDateIso) {
        StudyMethod.Preset preset = StudyMethod.findById(methodId);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            List<long[]> ids = new ArrayList<>();
            List<String> dates = new ArrayList<>();
            try (Cursor c = db.rawQuery(
                    "SELECT id, book_id, study_date FROM " + TrackerDbHelper.T_SESSIONS, null)) {
                while (c.moveToNext()) {
                    ids.add(new long[] {c.getLong(0), c.getLong(1)});
                    dates.add(c.getString(2));
                }
            }
            for (int i = 0; i < ids.size(); i++) {
                long sessionId = ids.get(i)[0];
                long bookId = ids.get(i)[1];
                String studyDateIso = dates.get(i);
                ContentValues scv = new ContentValues();
                scv.put("method_id", preset.id);
                db.update(TrackerDbHelper.T_SESSIONS, scv, "id = ?", new String[] {String.valueOf(sessionId)});
                rebuildSessionRevisionsInTx(db, sessionId, bookId, studyDateIso, preset, examDateIso);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void rebuildSessionRevisionsInTx(SQLiteDatabase db,
                                             long sessionId,
                                             long bookId,
                                             String studyDateIso,
                                             StudyMethod.Preset preset,
                                             String examDateIso) {
        Map<Integer, SessionRevision> oldByStage = new HashMap<>();
        try (Cursor c = db.rawQuery("SELECT * FROM " + TrackerDbHelper.T_SESSION_REVISIONS + " WHERE session_id = ?",
                new String[] {String.valueOf(sessionId)})) {
            while (c.moveToNext()) {
                SessionRevision old = readSessionRevision(c);
                oldByStage.put(old.stage, old);
            }
        }
        db.delete(TrackerDbHelper.T_SESSION_REVISIONS, "session_id = ?", new String[] {String.valueOf(sessionId)});
        List<StudyMethod.PlannedCheckpoint> plan = preset.planCheckpoints(studyDateIso, examDateIso);
        long now = System.currentTimeMillis();
        for (StudyMethod.PlannedCheckpoint cp : plan) {
            SessionRevision old = oldByStage.get(cp.stage);
            ContentValues rcv = new ContentValues();
            rcv.put("session_id", sessionId);
            rcv.put("book_id", bookId);
            rcv.put("stage", cp.stage);
            rcv.put("interval_days", cp.intervalDays);
            rcv.put("stage_label", cp.label);
            rcv.put("due_date", cp.dueDate);
            if (old != null && old.done) {
                rcv.put("done", 1);
                rcv.put("done_date", old.doneDate);
                rcv.put("duration_minutes", old.durationMinutes);
            } else {
                rcv.put("done", 0);
                rcv.putNull("done_date");
                rcv.put("duration_minutes", 0);
            }
            rcv.put("created_at", now);
            db.insertOrThrow(TrackerDbHelper.T_SESSION_REVISIONS, null, rcv);
        }
    }

    public void deleteSession(long sessionId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(TrackerDbHelper.T_SESSIONS, "id = ?", new String[] {String.valueOf(sessionId)});
    }

    public List<StudySession> getSessionsForDate(String dateIso) {
        String sql = "SELECT s.*, b.name AS book_name, b.color_hex AS book_color "
                + "FROM " + TrackerDbHelper.T_SESSIONS + " s "
                + "JOIN " + TrackerDbHelper.T_BOOKS + " b ON s.book_id = b.id "
                + "WHERE s.study_date = ? "
                + "ORDER BY s.created_at DESC";
        List<StudySession> sessions = querySessions(sql, new String[] {dateIso});
        attachRevisions(sessions);
        return sessions;
    }

    public List<StudySession> getSessionsForBook(long bookId) {
        String sql = "SELECT s.*, b.name AS book_name, b.color_hex AS book_color "
                + "FROM " + TrackerDbHelper.T_SESSIONS + " s "
                + "JOIN " + TrackerDbHelper.T_BOOKS + " b ON s.book_id = b.id "
                + "WHERE s.book_id = ? "
                + "ORDER BY s.study_date DESC, s.created_at DESC";
        List<StudySession> sessions = querySessions(sql, new String[] {String.valueOf(bookId)});
        attachRevisions(sessions);
        return sessions;
    }

    public List<String> getRecentTopicsForBook(long bookId, int limit) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<String> out = new ArrayList<>();
        String sql = "SELECT topic, MAX(created_at) AS latest FROM " + TrackerDbHelper.T_SESSIONS
                + " WHERE book_id = ? AND LENGTH(TRIM(topic)) > 0 "
                + "GROUP BY topic ORDER BY latest DESC LIMIT ?";
        try (Cursor c = db.rawQuery(sql, new String[] {String.valueOf(bookId), String.valueOf(limit)})) {
            while (c.moveToNext()) {
                out.add(c.getString(0));
            }
        }
        return out;
    }

    // --- Revisions ---

    public void completeRevision(long sessionId, int stage, String revDateIso, int durationMinutes, int confidence) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("done", 1);
            cv.put("done_date", revDateIso);
            cv.put("duration_minutes", Math.max(0, durationMinutes));
            db.update(TrackerDbHelper.T_SESSION_REVISIONS, cv,
                    "session_id = ? AND stage = ?",
                    new String[] {String.valueOf(sessionId), String.valueOf(stage)});

            if (confidence > 0) {
                ContentValues scv = new ContentValues();
                scv.put("confidence", confidence);
                db.update(TrackerDbHelper.T_SESSIONS, scv, "id = ?", new String[] {String.valueOf(sessionId)});

                String methodId = null;
                try (Cursor c = db.rawQuery("SELECT method_id FROM " + TrackerDbHelper.T_SESSIONS + " WHERE id = ?",
                        new String[] {String.valueOf(sessionId)})) {
                    if (c.moveToFirst()) {
                        methodId = c.getString(0);
                    }
                }
                if (StudyMethod.ID_ADAPTIVE.equals(methodId)) {
                    int nextDays = StudyMethod.getAdaptiveRescheduleDays(confidence);
                    String nextDue = DateUtil.addDays(revDateIso, nextDays);
                    ContentValues ncv = new ContentValues();
                    ncv.put("due_date", nextDue);
                    ncv.put("interval_days", nextDays);
                    db.update(TrackerDbHelper.T_SESSION_REVISIONS, ncv,
                            "session_id = ? AND stage = ? AND done = 0",
                            new String[] {String.valueOf(sessionId), String.valueOf(stage + 1)});
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void uncompleteRevision(long sessionId, int stage) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("done", 0);
        cv.putNull("done_date");
        cv.put("duration_minutes", 0);
        db.update(TrackerDbHelper.T_SESSION_REVISIONS, cv,
                "session_id = ? AND stage = ?",
                new String[] {String.valueOf(sessionId), String.valueOf(stage)});
    }

    public List<RevisionLog> getRevisionLogsForDate(String dateIso) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<RevisionLog> out = new ArrayList<>();
        String sql = "SELECT sr.*, b.name AS book_name, b.color_hex AS book_color, s.topic AS topic "
                + "FROM " + TrackerDbHelper.T_SESSION_REVISIONS + " sr "
                + "JOIN " + TrackerDbHelper.T_BOOKS + " b ON sr.book_id = b.id "
                + "JOIN " + TrackerDbHelper.T_SESSIONS + " s ON sr.session_id = s.id "
                + "WHERE sr.done = 1 AND sr.done_date = ? "
                + "ORDER BY sr.stage ASC, sr.id DESC";
        try (Cursor c = db.rawQuery(sql, new String[] {dateIso})) {
            while (c.moveToNext()) {
                RevisionLog log = new RevisionLog();
                log.id = c.getLong(c.getColumnIndexOrThrow("id"));
                log.sessionId = c.getLong(c.getColumnIndexOrThrow("session_id"));
                log.bookId = c.getLong(c.getColumnIndexOrThrow("book_id"));
                log.stage = c.getInt(c.getColumnIndexOrThrow("stage"));
                log.intervalDays = c.getInt(c.getColumnIndexOrThrow("interval_days"));
                log.stageLabel = c.getString(c.getColumnIndexOrThrow("stage_label"));
                log.revDate = c.getString(c.getColumnIndexOrThrow("done_date"));
                log.durationMinutes = c.getInt(c.getColumnIndexOrThrow("duration_minutes"));
                log.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
                log.bookName = c.getString(c.getColumnIndexOrThrow("book_name"));
                log.bookColorHex = c.getString(c.getColumnIndexOrThrow("book_color"));
                log.topic = c.getString(c.getColumnIndexOrThrow("topic"));
                out.add(log);
            }
        }
        return out;
    }

    public List<RevisionTask> getAllRevisionTasks(String todayIso, long bookIdFilter) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT sr.id AS sr_id, sr.session_id AS sr_session_id, sr.book_id AS sr_book_id, ")
                .append("sr.stage AS sr_stage, sr.interval_days AS sr_interval_days, sr.stage_label AS sr_stage_label, ")
                .append("sr.due_date AS sr_due_date, sr.done AS sr_done, sr.done_date AS sr_done_date, ")
                .append("sr.duration_minutes AS sr_duration_minutes, sr.created_at AS sr_created_at, ")
                .append("s.topic AS s_topic, s.study_date AS s_study_date, s.duration_minutes AS s_duration_minutes, ")
                .append("s.notes AS s_notes, s.method_id AS s_method_id, s.confidence AS s_confidence, s.created_at AS s_created_at, ")
                .append("b.name AS book_name, b.color_hex AS book_color ")
                .append("FROM ").append(TrackerDbHelper.T_SESSION_REVISIONS).append(" sr ")
                .append("JOIN ").append(TrackerDbHelper.T_SESSIONS).append(" s ON sr.session_id = s.id ")
                .append("JOIN ").append(TrackerDbHelper.T_BOOKS).append(" b ON sr.book_id = b.id ")
                .append("WHERE b.archived = 0 ");
        String[] args = null;
        if (bookIdFilter > 0) {
            sql.append("AND sr.book_id = ? ");
            args = new String[] {String.valueOf(bookIdFilter)};
        }

        List<RevisionTask> tasks = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql.toString(), args)) {
            while (c.moveToNext()) {
                StudySession s = new StudySession();
                s.id = c.getLong(c.getColumnIndexOrThrow("sr_session_id"));
                s.bookId = c.getLong(c.getColumnIndexOrThrow("sr_book_id"));
                s.bookName = c.getString(c.getColumnIndexOrThrow("book_name"));
                s.bookColorHex = c.getString(c.getColumnIndexOrThrow("book_color"));
                s.topic = c.getString(c.getColumnIndexOrThrow("s_topic"));
                s.studyDate = c.getString(c.getColumnIndexOrThrow("s_study_date"));
                s.durationMinutes = c.getInt(c.getColumnIndexOrThrow("s_duration_minutes"));
                s.notes = c.getString(c.getColumnIndexOrThrow("s_notes"));
                s.methodId = c.getString(c.getColumnIndexOrThrow("s_method_id"));
                s.confidence = c.getInt(c.getColumnIndexOrThrow("s_confidence"));
                s.createdAt = c.getLong(c.getColumnIndexOrThrow("s_created_at"));

                SessionRevision sr = new SessionRevision();
                sr.id = c.getLong(c.getColumnIndexOrThrow("sr_id"));
                sr.sessionId = s.id;
                sr.bookId = s.bookId;
                sr.stage = c.getInt(c.getColumnIndexOrThrow("sr_stage"));
                sr.intervalDays = c.getInt(c.getColumnIndexOrThrow("sr_interval_days"));
                sr.stageLabel = c.getString(c.getColumnIndexOrThrow("sr_stage_label"));
                sr.dueDate = c.getString(c.getColumnIndexOrThrow("sr_due_date"));
                sr.done = c.getInt(c.getColumnIndexOrThrow("sr_done")) == 1;
                sr.doneDate = c.getString(c.getColumnIndexOrThrow("sr_done_date"));
                sr.durationMinutes = c.getInt(c.getColumnIndexOrThrow("sr_duration_minutes"));
                sr.createdAt = c.getLong(c.getColumnIndexOrThrow("sr_created_at"));

                RevisionTask t = new RevisionTask();
                t.session = s;
                t.revision = sr;
                t.status = RevisionScheduler.classify(sr.dueDate, sr.done, todayIso);
                tasks.add(t);
            }
        }

        Collections.sort(tasks, new Comparator<RevisionTask>() {
            @Override
            public int compare(RevisionTask a, RevisionTask b) {
                int rankA = statusOrder(a.status);
                int rankB = statusOrder(b.status);
                if (rankA != rankB) {
                    return Integer.compare(rankA, rankB);
                }
                if (a.status == RevisionScheduler.DueStatus.DONE) {
                    String da = a.revision.doneDate != null ? a.revision.doneDate : a.revision.dueDate;
                    String dbDate = b.revision.doneDate != null ? b.revision.doneDate : b.revision.dueDate;
                    return dbDate.compareTo(da);
                }
                int cmp = a.revision.dueDate.compareTo(b.revision.dueDate);
                if (cmp != 0) {
                    return cmp;
                }
                return Integer.compare(a.revision.stage, b.revision.stage);
            }
        });
        return tasks;
    }

    public List<RevisionTask> getDueOrOverdueTasks(String todayIso) {
        List<RevisionTask> all = getAllRevisionTasks(todayIso, -1L);
        List<RevisionTask> due = new ArrayList<>();
        for (RevisionTask t : all) {
            if (t.status == RevisionScheduler.DueStatus.OVERDUE
                    || t.status == RevisionScheduler.DueStatus.DUE_TODAY) {
                due.add(t);
            }
        }
        return due;
    }

    public int getDueOrOverdueCount(String todayIso) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + TrackerDbHelper.T_SESSION_REVISIONS + " sr "
                + "JOIN " + TrackerDbHelper.T_BOOKS + " b ON sr.book_id = b.id "
                + "WHERE b.archived = 0 AND sr.done = 0 AND sr.due_date <= ?";
        try (Cursor c = db.rawQuery(sql, new String[] {todayIso})) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    // --- Summaries & Stats ---

    public List<BookDailySummary> getBookSummaries(String dateIso, boolean includeArchived) {
        List<Book> books = getBooks(includeArchived);
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Map<Long, int[]> dayStudyMap = new HashMap<>();
        try (Cursor c = db.rawQuery(
                "SELECT book_id, COALESCE(SUM(duration_minutes), 0), COUNT(*) FROM "
                        + TrackerDbHelper.T_SESSIONS + " WHERE study_date = ? GROUP BY book_id",
                new String[] {dateIso})) {
            while (c.moveToNext()) {
                dayStudyMap.put(c.getLong(0), new int[] {c.getInt(1), c.getInt(2)});
            }
        }

        Map<Long, Integer> dayRevMap = new HashMap<>();
        try (Cursor c = db.rawQuery(
                "SELECT book_id, COALESCE(SUM(duration_minutes), 0) FROM "
                        + TrackerDbHelper.T_SESSION_REVISIONS
                        + " WHERE done = 1 AND done_date = ? GROUP BY book_id",
                new String[] {dateIso})) {
            while (c.moveToNext()) {
                dayRevMap.put(c.getLong(0), c.getInt(1));
            }
        }

        Map<Long, int[]> allTimeStudyMap = new HashMap<>();
        try (Cursor c = db.rawQuery(
                "SELECT book_id, COALESCE(SUM(duration_minutes), 0), COUNT(*) FROM "
                        + TrackerDbHelper.T_SESSIONS + " GROUP BY book_id",
                null)) {
            while (c.moveToNext()) {
                allTimeStudyMap.put(c.getLong(0), new int[] {c.getInt(1), c.getInt(2)});
            }
        }

        Map<Long, int[]> allRevMap = new HashMap<>();
        try (Cursor c = db.rawQuery(
                "SELECT book_id, COALESCE(SUM(CASE WHEN done = 1 THEN duration_minutes ELSE 0 END), 0), "
                        + "COALESCE(SUM(CASE WHEN done = 0 THEN 1 ELSE 0 END), 0) "
                        + "FROM " + TrackerDbHelper.T_SESSION_REVISIONS + " GROUP BY book_id",
                null)) {
            while (c.moveToNext()) {
                allRevMap.put(c.getLong(0), new int[] {c.getInt(1), c.getInt(2)});
            }
        }

        Map<Long, Integer> fullyRevisedMap = new HashMap<>();
        String fullSql = "SELECT s.book_id, COUNT(*) FROM " + TrackerDbHelper.T_SESSIONS + " s "
                + "WHERE NOT EXISTS (SELECT 1 FROM " + TrackerDbHelper.T_SESSION_REVISIONS
                + " sr WHERE sr.session_id = s.id AND sr.done = 0) "
                + "GROUP BY s.book_id";
        try (Cursor c = db.rawQuery(fullSql, null)) {
            while (c.moveToNext()) {
                fullyRevisedMap.put(c.getLong(0), c.getInt(1));
            }
        }

        List<BookDailySummary> out = new ArrayList<>(books.size());
        for (Book b : books) {
            BookDailySummary s = new BookDailySummary();
            s.book = b;
            int[] ds = dayStudyMap.get(b.id);
            if (ds != null) {
                s.studyMinutes = ds[0];
                s.sessionCount = ds[1];
            }
            Integer dr = dayRevMap.get(b.id);
            s.revisionMinutes = dr != null ? dr : 0;

            int[] at = allTimeStudyMap.get(b.id);
            if (at != null) {
                s.totalAllTimeStudyMinutes = at[0];
                s.totalSessionsCount = at[1];
            }
            int[] ar = allRevMap.get(b.id);
            if (ar != null) {
                s.totalAllTimeRevisionMinutes = ar[0];
                s.pendingRevisionsCount = ar[1];
            }
            Integer fr = fullyRevisedMap.get(b.id);
            s.fullyRevisedSessionsCount = fr != null ? fr : 0;
            out.add(s);
        }
        return out;
    }

    public List<DayTotal> getLastNDaysTotals(String endDateIso, int days) {
        String startDateIso = DateUtil.addDays(endDateIso, -(days - 1));
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Map<String, Integer> studyByDay = new HashMap<>();
        try (Cursor c = db.rawQuery(
                "SELECT study_date, COALESCE(SUM(duration_minutes), 0) FROM "
                        + TrackerDbHelper.T_SESSIONS + " WHERE study_date >= ? AND study_date <= ? GROUP BY study_date",
                new String[] {startDateIso, endDateIso})) {
            while (c.moveToNext()) {
                studyByDay.put(c.getString(0), c.getInt(1));
            }
        }

        Map<String, Integer> revByDay = new HashMap<>();
        try (Cursor c = db.rawQuery(
                "SELECT done_date, COALESCE(SUM(duration_minutes), 0) FROM "
                        + TrackerDbHelper.T_SESSION_REVISIONS
                        + " WHERE done = 1 AND done_date >= ? AND done_date <= ? GROUP BY done_date",
                new String[] {startDateIso, endDateIso})) {
            while (c.moveToNext()) {
                revByDay.put(c.getString(0), c.getInt(1));
            }
        }

        List<DayTotal> out = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            String d = DateUtil.addDays(startDateIso, i);
            int sm = studyByDay.containsKey(d) ? studyByDay.get(d) : 0;
            int rm = revByDay.containsKey(d) ? revByDay.get(d) : 0;
            out.add(new DayTotal(d, sm, rm));
        }
        return out;
    }

    public OverallStats getOverallStats(String todayIso) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        OverallStats stats = new OverallStats();
        try (Cursor c = db.rawQuery(
                "SELECT COALESCE(SUM(duration_minutes), 0), COUNT(*) FROM " + TrackerDbHelper.T_SESSIONS,
                null)) {
            if (c.moveToFirst()) {
                stats.totalStudyMinutes = c.getInt(0);
                stats.totalSessions = c.getInt(1);
            }
        }
        try (Cursor c = db.rawQuery(
                "SELECT COALESCE(SUM(CASE WHEN done = 1 THEN duration_minutes ELSE 0 END), 0), "
                        + "COALESCE(SUM(done), 0), COUNT(*) FROM " + TrackerDbHelper.T_SESSION_REVISIONS,
                null)) {
            if (c.moveToFirst()) {
                stats.totalRevisionMinutes = c.getInt(0);
                stats.completedCheckmarks = c.getInt(1);
                stats.totalCheckmarks = c.getInt(2);
            }
        }
        String weekStart = DateUtil.addDays(todayIso, -6);
        try (Cursor c = db.rawQuery(
                "SELECT COALESCE(SUM(duration_minutes), 0) FROM " + TrackerDbHelper.T_SESSIONS
                        + " WHERE study_date >= ? AND study_date <= ?",
                new String[] {weekStart, todayIso})) {
            if (c.moveToFirst()) {
                stats.last7DaysStudyMinutes = c.getInt(0);
            }
        }
        try (Cursor c = db.rawQuery(
                "SELECT COALESCE(SUM(duration_minutes), 0) FROM " + TrackerDbHelper.T_SESSION_REVISIONS
                        + " WHERE done = 1 AND done_date >= ? AND done_date <= ?",
                new String[] {weekStart, todayIso})) {
            if (c.moveToFirst()) {
                stats.last7DaysRevisionMinutes = c.getInt(0);
            }
        }
        stats.dueOrOverdueCount = getDueOrOverdueCount(todayIso);
        return stats;
    }

    public int getCurrentStreak(String todayIso) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<String> datesDesc = new ArrayList<>();
        String sql = "SELECT d FROM ("
                + "SELECT study_date AS d FROM " + TrackerDbHelper.T_SESSIONS
                + " UNION "
                + "SELECT done_date AS d FROM " + TrackerDbHelper.T_SESSION_REVISIONS
                + " WHERE done = 1 AND done_date IS NOT NULL"
                + ") ORDER BY d DESC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                datesDesc.add(c.getString(0));
            }
        }
        return RevisionScheduler.computeStreak(datesDesc, todayIso);
    }

    // --- Backup & Restore (JSON v3 + v1/v2 migration) ---

    public BackupJsonCodec.BackupPayload exportBackupPayload(String exportedAt, String defaultMethodId, String examDate) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        BackupJsonCodec.BackupPayload payload = new BackupJsonCodec.BackupPayload();
        payload.exportedAt = exportedAt;
        payload.defaultMethodId = defaultMethodId;
        payload.examDate = examDate;

        try (Cursor c = db.query(TrackerDbHelper.T_BOOKS, null, null, null, null, null, "id ASC")) {
            while (c.moveToNext()) {
                payload.books.add(readBook(c));
            }
        }

        String sessionSql = "SELECT s.*, b.name AS book_name, b.color_hex AS book_color "
                + "FROM " + TrackerDbHelper.T_SESSIONS + " s "
                + "JOIN " + TrackerDbHelper.T_BOOKS + " b ON s.book_id = b.id "
                + "ORDER BY s.id ASC";
        try (Cursor c = db.rawQuery(sessionSql, null)) {
            while (c.moveToNext()) {
                payload.sessions.add(readSession(c));
            }
        }

        try (Cursor c = db.query(TrackerDbHelper.T_SESSION_REVISIONS, null, null, null, null, null, "session_id ASC, stage ASC")) {
            while (c.moveToNext()) {
                payload.sessionRevisions.add(readSessionRevision(c));
            }
        }
        return payload;
    }

    public void restoreFromBackup(BackupJsonCodec.BackupPayload payload) {
        if (payload == null) {
            throw new IllegalArgumentException("Backup payload is null");
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TrackerDbHelper.T_SESSION_REVISIONS, null, null);
            db.delete(TrackerDbHelper.T_SESSIONS, null, null);
            db.delete(TrackerDbHelper.T_BOOKS, null, null);

            for (Book b : payload.books) {
                ContentValues cv = new ContentValues();
                cv.put("id", b.id);
                cv.put("name", b.name);
                cv.put("category", b.category);
                cv.put("daily_goal_minutes", b.dailyGoalMinutes);
                cv.put("color_hex", b.colorHex);
                cv.put("archived", b.archived ? 1 : 0);
                cv.put("created_at", b.createdAt);
                db.insertOrThrow(TrackerDbHelper.T_BOOKS, null, cv);
            }

            for (StudySession s : payload.sessions) {
                ContentValues cv = new ContentValues();
                cv.put("id", s.id);
                cv.put("book_id", s.bookId);
                cv.put("topic", s.topic);
                cv.put("study_date", s.studyDate);
                cv.put("duration_minutes", s.durationMinutes);
                cv.put("notes", s.notes != null ? s.notes : "");
                cv.put("method_id", s.methodId != null ? s.methodId : StudyMethod.ID_EXPANDED);
                cv.put("confidence", s.confidence);
                cv.put("created_at", s.createdAt);
                db.insertOrThrow(TrackerDbHelper.T_SESSIONS, null, cv);
            }

            for (SessionRevision r : payload.sessionRevisions) {
                ContentValues cv = revisionContentValues(r, r.sessionId, r.bookId, r.id > 0);
                db.insertOrThrow(TrackerDbHelper.T_SESSION_REVISIONS, null, cv);
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public static final class MergeResult {
        public int booksAdded;
        public int sessionsAdded;
        public int sessionsSkipped;
    }

    /**
     * Merges books, sessions, and revisions from backup without deleting existing data or duplicating sessions.
     */
    public MergeResult mergeFromBackup(BackupJsonCodec.BackupPayload payload) {
        if (payload == null) {
            throw new IllegalArgumentException("Backup payload is null");
        }
        MergeResult result = new MergeResult();
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Map<String, Long> existingBooksByName = new HashMap<>();
            try (Cursor c = db.rawQuery("SELECT id, name FROM " + TrackerDbHelper.T_BOOKS, null)) {
                while (c.moveToNext()) {
                    String key = c.getString(1).trim().toLowerCase(Locale.US);
                    if (!existingBooksByName.containsKey(key)) {
                        existingBooksByName.put(key, c.getLong(0));
                    }
                }
            }

            Map<Long, Long> bookIdMap = new HashMap<>();
            for (Book b : payload.books) {
                String key = b.name.trim().toLowerCase(Locale.US);
                Long localId = existingBooksByName.get(key);
                if (localId == null) {
                    ContentValues cv = new ContentValues();
                    cv.put("name", b.name.trim());
                    cv.put("category", b.category);
                    cv.put("daily_goal_minutes", Math.max(10, b.dailyGoalMinutes));
                    cv.put("color_hex", b.colorHex);
                    cv.put("archived", b.archived ? 1 : 0);
                    cv.put("created_at", b.createdAt);
                    long insertedId = db.insertOrThrow(TrackerDbHelper.T_BOOKS, null, cv);
                    existingBooksByName.put(key, insertedId);
                    bookIdMap.put(b.id, insertedId);
                    result.booksAdded++;
                } else {
                    bookIdMap.put(b.id, localId);
                }
            }

            Set<String> existingSignatures = new HashSet<>();
            try (Cursor c = db.rawQuery(
                    "SELECT book_id, topic, study_date, duration_minutes FROM " + TrackerDbHelper.T_SESSIONS, null)) {
                while (c.moveToNext()) {
                    existingSignatures.add(sessionSignature(
                            c.getLong(0), c.getString(1), c.getString(2), c.getInt(3)));
                }
            }

            Map<Long, List<SessionRevision>> revsBySession = new HashMap<>();
            for (SessionRevision r : payload.sessionRevisions) {
                List<SessionRevision> list = revsBySession.get(r.sessionId);
                if (list == null) {
                    list = new ArrayList<>();
                    revsBySession.put(r.sessionId, list);
                }
                list.add(r);
            }

            for (StudySession s : payload.sessions) {
                Long targetBookIdObj = bookIdMap.get(s.bookId);
                if (targetBookIdObj == null) {
                    continue;
                }
                long targetBookId = targetBookIdObj;
                String sig = sessionSignature(targetBookId, s.topic, s.studyDate, s.durationMinutes);
                if (!existingSignatures.add(sig)) {
                    result.sessionsSkipped++;
                    continue;
                }

                ContentValues cv = new ContentValues();
                cv.put("book_id", targetBookId);
                cv.put("topic", s.topic.trim());
                cv.put("study_date", s.studyDate);
                cv.put("duration_minutes", Math.max(1, s.durationMinutes));
                cv.put("notes", s.notes != null ? s.notes : "");
                cv.put("method_id", s.methodId != null ? s.methodId : StudyMethod.ID_EXPANDED);
                cv.put("confidence", s.confidence);
                cv.put("created_at", s.createdAt);
                long newSessionId = db.insertOrThrow(TrackerDbHelper.T_SESSIONS, null, cv);
                result.sessionsAdded++;

                List<SessionRevision> revs = revsBySession.get(s.id);
                if (revs != null) {
                    for (SessionRevision r : revs) {
                        ContentValues rcv = revisionContentValues(r, newSessionId, targetBookId, false);
                        db.insertOrThrow(TrackerDbHelper.T_SESSION_REVISIONS, null, rcv);
                    }
                }
            }

            db.setTransactionSuccessful();
            return result;
        } finally {
            db.endTransaction();
        }
    }

    private static String sessionSignature(long bookId, String topic, String studyDate, int durationMinutes) {
        String cleanTopic = topic == null ? "" : topic.trim().toLowerCase(Locale.US);
        return bookId + "|" + cleanTopic + "|" + studyDate + "|" + durationMinutes;
    }

    private static ContentValues revisionContentValues(SessionRevision r, long sessionId, long bookId, boolean includeId) {
        ContentValues cv = new ContentValues();
        if (includeId && r.id > 0) {
            cv.put("id", r.id);
        }
        cv.put("session_id", sessionId);
        cv.put("book_id", bookId);
        cv.put("stage", r.stage);
        cv.put("interval_days", r.intervalDays);
        cv.put("stage_label", r.stageLabel != null ? r.stageLabel : ("Day " + r.intervalDays));
        cv.put("due_date", r.dueDate);
        cv.put("done", r.done ? 1 : 0);
        if (r.done && r.doneDate != null) {
            cv.put("done_date", r.doneDate);
        } else {
            cv.putNull("done_date");
        }
        cv.put("duration_minutes", r.durationMinutes);
        cv.put("created_at", r.createdAt);
        return cv;
    }

    // --- Helpers ---

    private List<StudySession> querySessions(String sql, String[] args) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<StudySession> out = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, args)) {
            while (c.moveToNext()) {
                out.add(readSession(c));
            }
        }
        return out;
    }

    private void attachRevisions(List<StudySession> sessions) {
        if (sessions.isEmpty()) {
            return;
        }
        Map<Long, StudySession> byId = new HashMap<>(sessions.size());
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < sessions.size(); i++) {
            StudySession s = sessions.get(i);
            s.revisions.clear();
            byId.put(s.id, s);
            if (i > 0) {
                in.append(',');
            }
            in.append(s.id);
        }
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT * FROM " + TrackerDbHelper.T_SESSION_REVISIONS
                + " WHERE session_id IN (" + in.toString() + ") ORDER BY stage ASC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                SessionRevision sr = readSessionRevision(c);
                StudySession parent = byId.get(sr.sessionId);
                if (parent != null) {
                    parent.revisions.add(sr);
                }
            }
        }
    }

    private static Book readBook(Cursor c) {
        return new Book(
                c.getLong(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("name")),
                c.getString(c.getColumnIndexOrThrow("category")),
                c.getInt(c.getColumnIndexOrThrow("daily_goal_minutes")),
                c.getString(c.getColumnIndexOrThrow("color_hex")),
                c.getInt(c.getColumnIndexOrThrow("archived")) == 1,
                c.getLong(c.getColumnIndexOrThrow("created_at")));
    }

    private static StudySession readSession(Cursor c) {
        StudySession s = new StudySession();
        s.id = c.getLong(c.getColumnIndexOrThrow("id"));
        s.bookId = c.getLong(c.getColumnIndexOrThrow("book_id"));
        s.bookName = c.getString(c.getColumnIndexOrThrow("book_name"));
        s.bookColorHex = c.getString(c.getColumnIndexOrThrow("book_color"));
        s.topic = c.getString(c.getColumnIndexOrThrow("topic"));
        s.studyDate = c.getString(c.getColumnIndexOrThrow("study_date"));
        s.durationMinutes = c.getInt(c.getColumnIndexOrThrow("duration_minutes"));
        s.notes = c.getString(c.getColumnIndexOrThrow("notes"));
        s.methodId = c.getString(c.getColumnIndexOrThrow("method_id"));
        s.confidence = c.getInt(c.getColumnIndexOrThrow("confidence"));
        s.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        return s;
    }

    private static SessionRevision readSessionRevision(Cursor c) {
        SessionRevision sr = new SessionRevision();
        sr.id = c.getLong(c.getColumnIndexOrThrow("id"));
        sr.sessionId = c.getLong(c.getColumnIndexOrThrow("session_id"));
        sr.bookId = c.getLong(c.getColumnIndexOrThrow("book_id"));
        sr.stage = c.getInt(c.getColumnIndexOrThrow("stage"));
        sr.intervalDays = c.getInt(c.getColumnIndexOrThrow("interval_days"));
        sr.stageLabel = c.getString(c.getColumnIndexOrThrow("stage_label"));
        sr.dueDate = c.getString(c.getColumnIndexOrThrow("due_date"));
        sr.done = c.getInt(c.getColumnIndexOrThrow("done")) == 1;
        sr.doneDate = c.getString(c.getColumnIndexOrThrow("done_date"));
        sr.durationMinutes = c.getInt(c.getColumnIndexOrThrow("duration_minutes"));
        sr.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        return sr;
    }

    private static int statusOrder(RevisionScheduler.DueStatus status) {
        switch (status) {
            case OVERDUE:
                return 0;
            case DUE_TODAY:
                return 1;
            case UPCOMING:
                return 2;
            case DONE:
            default:
                return 3;
        }
    }
}
