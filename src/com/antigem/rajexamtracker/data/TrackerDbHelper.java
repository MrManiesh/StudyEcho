package com.antigem.rajexamtracker.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.antigem.rajexamtracker.logic.RevisionScheduler;
import com.antigem.rajexamtracker.logic.StudyMethod;

/**
 * SQLite database schema (multi-method spaced repetition) and v1->v2->v3 migrations.
 */
public class TrackerDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "raj_exam_tracker.db";
    public static final int DB_VERSION = 3;

    public static final String T_BOOKS = "books";
    public static final String T_SESSIONS = "study_sessions";
    public static final String T_SESSION_REVISIONS = "session_revisions";

    public TrackerDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_BOOKS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "category TEXT NOT NULL,"
                + "daily_goal_minutes INTEGER NOT NULL DEFAULT 60,"
                + "color_hex TEXT NOT NULL,"
                + "archived INTEGER NOT NULL DEFAULT 0,"
                + "created_at INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE " + T_SESSIONS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "book_id INTEGER NOT NULL REFERENCES " + T_BOOKS + "(id) ON DELETE CASCADE,"
                + "topic TEXT NOT NULL,"
                + "study_date TEXT NOT NULL,"
                + "duration_minutes INTEGER NOT NULL,"
                + "notes TEXT,"
                + "method_id TEXT NOT NULL DEFAULT '" + StudyMethod.ID_EXPANDED + "',"
                + "confidence INTEGER NOT NULL DEFAULT 0,"
                + "created_at INTEGER NOT NULL"
                + ")");

        createSessionRevisionsTable(db, true);

        db.execSQL("CREATE INDEX idx_sessions_date ON " + T_SESSIONS + "(study_date)");
        db.execSQL("CREATE INDEX idx_sessions_book ON " + T_SESSIONS + "(book_id)");

        long now = System.currentTimeMillis();
        seedBook(db, "General Studies", "General Studies", 120, "#D97706", now);
        seedBook(db, "Computer & IT", "Computer / IT", 60, "#2563EB", now + 1);
        seedBook(db, "Core Subject", "Core Subject", 120, "#059669", now + 2);
    }

    private static void createSessionRevisionsTable(SQLiteDatabase db, boolean includeStageLabel) {
        db.execSQL("CREATE TABLE " + T_SESSION_REVISIONS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "session_id INTEGER NOT NULL REFERENCES " + T_SESSIONS + "(id) ON DELETE CASCADE,"
                + "book_id INTEGER NOT NULL REFERENCES " + T_BOOKS + "(id) ON DELETE CASCADE,"
                + "stage INTEGER NOT NULL,"
                + "interval_days INTEGER NOT NULL,"
                + (includeStageLabel ? "stage_label TEXT NOT NULL DEFAULT ''," : "")
                + "due_date TEXT NOT NULL,"
                + "done INTEGER NOT NULL DEFAULT 0,"
                + "done_date TEXT,"
                + "duration_minutes INTEGER NOT NULL DEFAULT 0,"
                + "created_at INTEGER NOT NULL,"
                + "UNIQUE(session_id, stage)"
                + ")");
        db.execSQL("CREATE INDEX idx_srev_due ON " + T_SESSION_REVISIONS + "(due_date, done)");
        db.execSQL("CREATE INDEX idx_srev_done ON " + T_SESSION_REVISIONS + "(done_date, done)");
        db.execSQL("CREATE INDEX idx_srev_book ON " + T_SESSION_REVISIONS + "(book_id)");
    }

    private static void seedBook(SQLiteDatabase db, String name, String category,
                                 int goalMinutes, String colorHex, long createdAt) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("category", category);
        cv.put("daily_goal_minutes", goalMinutes);
        cv.put("color_hex", colorHex);
        cv.put("archived", 0);
        cv.put("created_at", createdAt);
        db.insert(T_BOOKS, null, cv);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            migrateV1ToV2(db);
        }
        if (oldVersion < 3) {
            migrateV2ToV3(db);
        }
    }

    private void migrateV1ToV2(SQLiteDatabase db) {
        db.execSQL("PRAGMA foreign_keys=OFF");
        db.beginTransaction();
        try {
            db.execSQL("CREATE TABLE study_sessions_v2 ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "book_id INTEGER NOT NULL REFERENCES " + T_BOOKS + "(id) ON DELETE CASCADE,"
                    + "topic TEXT NOT NULL,"
                    + "study_date TEXT NOT NULL,"
                    + "duration_minutes INTEGER NOT NULL,"
                    + "notes TEXT,"
                    + "created_at INTEGER NOT NULL"
                    + ")");

            createSessionRevisionsTable(db, false);

            try (Cursor c = db.rawQuery("SELECT id, book_id, topic, study_date, duration_minutes, notes, "
                    + "rev1_done, rev1_done_date, rev1_minutes, "
                    + "rev2_done, rev2_done_date, rev2_minutes, created_at FROM " + T_SESSIONS, null)) {
                while (c.moveToNext()) {
                    long sessionId = c.getLong(0);
                    long bookId = c.getLong(1);
                    String topic = c.getString(2);
                    String studyDate = c.getString(3);
                    int durMin = c.getInt(4);
                    String notes = c.getString(5);
                    boolean r1Done = c.getInt(6) == 1;
                    String r1DoneDate = c.getString(7);
                    int r1Min = c.getInt(8);
                    boolean r2Done = c.getInt(9) == 1;
                    String r2DoneDate = c.getString(10);
                    int r2Min = c.getInt(11);
                    long createdAt = c.getLong(12);

                    ContentValues scv = new ContentValues();
                    scv.put("id", sessionId);
                    scv.put("book_id", bookId);
                    scv.put("topic", topic);
                    scv.put("study_date", studyDate);
                    scv.put("duration_minutes", durMin);
                    scv.put("notes", notes != null ? notes : "");
                    scv.put("created_at", createdAt);
                    db.insertOrThrow("study_sessions_v2", null, scv);

                    for (int stage = 1; stage <= RevisionScheduler.stageCount(); stage++) {
                        ContentValues rcv = new ContentValues();
                        rcv.put("session_id", sessionId);
                        rcv.put("book_id", bookId);
                        rcv.put("stage", stage);
                        rcv.put("interval_days", RevisionScheduler.getIntervalDays(stage));
                        rcv.put("due_date", RevisionScheduler.computeDueDate(studyDate, stage));
                        if (stage == 1 && r1Done) {
                            rcv.put("done", 1);
                            rcv.put("done_date", r1DoneDate);
                            rcv.put("duration_minutes", r1Min);
                        } else if (stage == 2 && r2Done) {
                            rcv.put("done", 1);
                            rcv.put("done_date", r2DoneDate);
                            rcv.put("duration_minutes", r2Min);
                        } else {
                            rcv.put("done", 0);
                            rcv.putNull("done_date");
                            rcv.put("duration_minutes", 0);
                        }
                        rcv.put("created_at", createdAt);
                        db.insertOrThrow(T_SESSION_REVISIONS, null, rcv);
                    }
                }
            }

            db.execSQL("DROP TABLE IF EXISTS revision_logs");
            db.execSQL("DROP TABLE " + T_SESSIONS);
            db.execSQL("ALTER TABLE study_sessions_v2 RENAME TO " + T_SESSIONS);
            db.execSQL("CREATE INDEX idx_sessions_date ON " + T_SESSIONS + "(study_date)");
            db.execSQL("CREATE INDEX idx_sessions_book ON " + T_SESSIONS + "(book_id)");

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
            db.execSQL("PRAGMA foreign_keys=ON");
        }
    }

    private void migrateV2ToV3(SQLiteDatabase db) {
        db.beginTransaction();
        try {
            db.execSQL("ALTER TABLE " + T_SESSIONS + " ADD COLUMN method_id TEXT NOT NULL DEFAULT '"
                    + StudyMethod.ID_EXPANDED + "'");
            db.execSQL("ALTER TABLE " + T_SESSIONS + " ADD COLUMN confidence INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE " + T_SESSION_REVISIONS + " ADD COLUMN stage_label TEXT NOT NULL DEFAULT ''");
            db.execSQL("UPDATE " + T_SESSION_REVISIONS + " SET stage_label = 'Day ' || interval_days WHERE stage_label = ''");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
