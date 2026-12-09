package com.mrmaniesh.studyecho.logic;

import com.mrmaniesh.studyecho.model.Book;
import com.mrmaniesh.studyecho.model.SessionRevision;
import com.mrmaniesh.studyecho.model.StudySession;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure-Java JSON encoder/decoder and validator for full backup & restore.
 * Supports exporting schema v4 and importing schema v1, v2, v3, and v4 backups.
 */
public final class BackupJsonCodec {

    public static final String APP_ID = "com.mrmaniesh.studyecho";
    public static final String LEGACY_APP_ID = "com.antigem.rajexamtracker";
    public static final int SCHEMA_VERSION = 4;

    public static final class BackupPayload {
        public int schemaVersion = SCHEMA_VERSION;
        public String exportedAt;
        public String defaultMethodId = StudyMethod.ID_EXPANDED;
        public String examDate;
        public String themeMode;
        public String accentPalette;
        public Boolean dynamicColors;
        public String logoChoice;
        public List<Book> books = new ArrayList<>();
        public List<StudySession> sessions = new ArrayList<>();
        public List<SessionRevision> sessionRevisions = new ArrayList<>();
    }

    private BackupJsonCodec() {}

    public static String encode(BackupPayload payload) {
        if (payload == null) {
            throw new IllegalArgumentException("Backup payload is null");
        }
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("app", APP_ID);
        root.put("schema_version", SCHEMA_VERSION);
        root.put("default_method_id", payload.defaultMethodId != null ? payload.defaultMethodId : StudyMethod.ID_EXPANDED);
        root.put("exam_date", payload.examDate);
        root.put("exported_at", payload.exportedAt != null ? payload.exportedAt : DateUtil.todayIso());
        if (payload.themeMode != null) {
            root.put("theme_mode", payload.themeMode);
        }
        if (payload.accentPalette != null) {
            root.put("accent_palette", payload.accentPalette);
        }
        if (payload.dynamicColors != null) {
            root.put("dynamic_colors", payload.dynamicColors);
        }
        if (payload.logoChoice != null) {
            root.put("logo_choice", payload.logoChoice);
        }

        List<Object> bookList = new ArrayList<>(payload.books.size());
        for (Book b : payload.books) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.id);
            m.put("name", b.name);
            m.put("category", b.category);
            m.put("daily_goal_minutes", b.dailyGoalMinutes);
            m.put("color_hex", b.colorHex);
            m.put("archived", b.archived);
            m.put("created_at", b.createdAt);
            bookList.add(m);
        }
        root.put("books", bookList);

        List<Object> sessionList = new ArrayList<>(payload.sessions.size());
        for (StudySession s : payload.sessions) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.id);
            m.put("book_id", s.bookId);
            m.put("topic", s.topic);
            m.put("study_date", s.studyDate);
            m.put("duration_minutes", s.durationMinutes);
            m.put("notes", s.notes != null ? s.notes : "");
            m.put("method_id", s.methodId != null ? s.methodId : StudyMethod.ID_EXPANDED);
            m.put("confidence", s.confidence);
            m.put("created_at", s.createdAt);
            sessionList.add(m);
        }
        root.put("study_sessions", sessionList);

        List<Object> revList = new ArrayList<>(payload.sessionRevisions.size());
        for (SessionRevision r : payload.sessionRevisions) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.id);
            m.put("session_id", r.sessionId);
            m.put("book_id", r.bookId);
            m.put("stage", r.stage);
            m.put("interval_days", r.intervalDays);
            m.put("stage_label", r.stageLabel != null ? r.stageLabel : ("Day " + r.intervalDays));
            m.put("due_date", r.dueDate);
            m.put("done", r.done);
            m.put("done_date", r.doneDate);
            m.put("duration_minutes", r.durationMinutes);
            m.put("created_at", r.createdAt);
            revList.add(m);
        }
        root.put("session_revisions", revList);

        return SimpleJson.stringify(root);
    }

    public static BackupPayload decode(String jsonText) {
        Map<String, Object> root = SimpleJson.parseObject(jsonText);

        Object appObj = root.get("app");
        if (appObj == null) {
            throw new IllegalArgumentException("Unrecognized backup file (missing app identifier)");
        }
        String appStr = appObj.toString();
        if (!APP_ID.equals(appStr) && !LEGACY_APP_ID.equals(appStr)) {
            throw new IllegalArgumentException("Unrecognized backup app: " + appObj);
        }
        int version = reqInt(root, "schema_version");
        if (version < 1 || version > SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported backup version: " + version);
        }

        BackupPayload payload = new BackupPayload();
        payload.schemaVersion = SCHEMA_VERSION;
        payload.exportedAt = optString(root, "exported_at", "");
        payload.defaultMethodId = StudyMethod.findById(optString(root, "default_method_id", StudyMethod.ID_EXPANDED)).id;
        payload.examDate = optIsoDateOrNull(root, "exam_date");
        payload.themeMode = optAllowedThemeMode(root.get("theme_mode"));
        payload.accentPalette = optAllowedAccent(root.get("accent_palette"));
        Object dynObj = root.get("dynamic_colors");
        if (dynObj instanceof Boolean) {
            payload.dynamicColors = (Boolean) dynObj;
        }
        payload.logoChoice = optAllowedLogoChoice(root.get("logo_choice"));

        List<Object> rawBooks = reqList(root, "books");
        Set<Long> bookIds = new HashSet<>();
        for (Object item : rawBooks) {
            Map<String, Object> m = asObject(item, "book");
            Book b = new Book();
            b.id = reqLong(m, "id");
            if (b.id <= 0 || !bookIds.add(b.id)) {
                throw new IllegalArgumentException("Invalid or duplicate book id: " + b.id);
            }
            b.name = reqNonEmptyString(m, "name").trim();
            b.category = optString(m, "category", "Other");
            b.dailyGoalMinutes = Math.max(10, optInt(m, "daily_goal_minutes", 60));
            b.colorHex = optString(m, "color_hex", "#2563EB");
            b.archived = optBool(m, "archived", false);
            b.createdAt = optLong(m, "created_at", System.currentTimeMillis());
            payload.books.add(b);
        }

        List<Object> rawSessions = reqList(root, "study_sessions");
        Map<Long, StudySession> sessionMap = new HashMap<>();
        for (Object item : rawSessions) {
            Map<String, Object> m = asObject(item, "study_session");
            StudySession s = new StudySession();
            s.id = reqLong(m, "id");
            if (s.id <= 0 || sessionMap.containsKey(s.id)) {
                throw new IllegalArgumentException("Invalid or duplicate session id: " + s.id);
            }
            s.bookId = reqLong(m, "book_id");
            if (!bookIds.contains(s.bookId)) {
                throw new IllegalArgumentException("Session " + s.id + " references unknown book_id: " + s.bookId);
            }
            s.topic = reqNonEmptyString(m, "topic").trim();
            s.studyDate = reqIsoDate(m, "study_date");
            s.durationMinutes = reqInt(m, "duration_minutes");
            if (s.durationMinutes <= 0) {
                throw new IllegalArgumentException("Session " + s.id + " has invalid duration: " + s.durationMinutes);
            }
            s.notes = optString(m, "notes", "");
            s.methodId = StudyMethod.findById(optString(m, "method_id", StudyMethod.ID_EXPANDED)).id;
            s.confidence = Math.max(0, Math.min(3, optInt(m, "confidence", 0)));
            s.createdAt = optLong(m, "created_at", System.currentTimeMillis());
            payload.sessions.add(s);
            sessionMap.put(s.id, s);

            if (version == 1) {
                for (int stage = 1; stage <= RevisionScheduler.stageCount(); stage++) {
                    SessionRevision sr = new SessionRevision();
                    sr.sessionId = s.id;
                    sr.bookId = s.bookId;
                    sr.stage = stage;
                    sr.intervalDays = RevisionScheduler.getIntervalDays(stage);
                    sr.stageLabel = RevisionScheduler.getStageLabel(stage);
                    sr.dueDate = RevisionScheduler.computeDueDate(s.studyDate, stage);
                    sr.createdAt = s.createdAt;
                    if (stage == 1) {
                        sr.done = optBool(m, "rev1_done", false);
                        sr.doneDate = optIsoDateOrNull(m, "rev1_done_date");
                        sr.durationMinutes = Math.max(0, optInt(m, "rev1_minutes", 0));
                    } else if (stage == 2) {
                        sr.done = optBool(m, "rev2_done", false);
                        sr.doneDate = optIsoDateOrNull(m, "rev2_done_date");
                        sr.durationMinutes = Math.max(0, optInt(m, "rev2_minutes", 0));
                    }
                    payload.sessionRevisions.add(sr);
                }
            }
        }

        if (version >= 2) {
            List<Object> rawRevs = reqList(root, "session_revisions");
            Set<String> seenSessionStages = new HashSet<>();
            Set<Long> seenRevisionIds = new HashSet<>();
            for (Object item : rawRevs) {
                Map<String, Object> m = asObject(item, "session_revision");
                SessionRevision sr = new SessionRevision();
                sr.id = optLong(m, "id", 0L);
                if (sr.id > 0 && !seenRevisionIds.add(sr.id)) {
                    throw new IllegalArgumentException("Duplicate revision id: " + sr.id);
                }
                sr.sessionId = reqLong(m, "session_id");
                StudySession parent = sessionMap.get(sr.sessionId);
                if (parent == null) {
                    throw new IllegalArgumentException("Revision references unknown session_id: " + sr.sessionId);
                }
                sr.bookId = optLong(m, "book_id", parent.bookId);
                if (!bookIds.contains(sr.bookId)) {
                    throw new IllegalArgumentException("Revision references unknown book_id: " + sr.bookId);
                }
                if (sr.bookId != parent.bookId) {
                    throw new IllegalArgumentException("Revision book_id mismatch for session " + sr.sessionId);
                }
                sr.stage = reqInt(m, "stage");
                if (sr.stage < 1 || sr.stage > 100) {
                    throw new IllegalArgumentException("Invalid revision stage: " + sr.stage);
                }
                String key = sr.sessionId + ":" + sr.stage;
                if (!seenSessionStages.add(key)) {
                    throw new IllegalArgumentException("Duplicate revision stage for session: " + key);
                }
                int fallbackDays = sr.stage <= RevisionScheduler.stageCount()
                        ? RevisionScheduler.getIntervalDays(sr.stage) : sr.stage * 7;
                sr.intervalDays = optInt(m, "interval_days", fallbackDays);
                sr.stageLabel = optString(m, "stage_label", "Day " + sr.intervalDays);
                String due = optString(m, "due_date", null);
                sr.dueDate = (due != null && !due.isEmpty())
                        ? validateIsoDate(due, "due_date")
                        : DateUtil.addDays(parent.studyDate, sr.intervalDays);
                sr.done = optBool(m, "done", false);
                sr.doneDate = optIsoDateOrNull(m, "done_date");
                sr.durationMinutes = Math.max(0, optInt(m, "duration_minutes", 0));
                sr.createdAt = optLong(m, "created_at", parent.createdAt);
                payload.sessionRevisions.add(sr);
            }
        }

        return payload;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asObject(Object obj, String label) {
        if (!(obj instanceof Map)) {
            throw new IllegalArgumentException("Expected object for " + label);
        }
        return (Map<String, Object>) obj;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> reqList(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (!(val instanceof List)) {
            throw new IllegalArgumentException("Missing or invalid array: " + key);
        }
        return (List<Object>) val;
    }

    private static long reqLong(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (!(val instanceof Number)) {
            throw new IllegalArgumentException("Missing or invalid integer: " + key);
        }
        return ((Number) val).longValue();
    }

    private static long optLong(Map<String, Object> map, String key, long fallback) {
        Object val = map.get(key);
        return (val instanceof Number) ? ((Number) val).longValue() : fallback;
    }

    private static int reqInt(Map<String, Object> map, String key) {
        return (int) reqLong(map, key);
    }

    private static int optInt(Map<String, Object> map, String key, int fallback) {
        Object val = map.get(key);
        return (val instanceof Number) ? ((Number) val).intValue() : fallback;
    }

    private static boolean optBool(Map<String, Object> map, String key, boolean fallback) {
        Object val = map.get(key);
        return (val instanceof Boolean) ? (Boolean) val : fallback;
    }

    private static String reqNonEmptyString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null || val.toString().trim().isEmpty()) {
            throw new IllegalArgumentException("Missing or empty string: " + key);
        }
        return val.toString();
    }

    private static String optString(Map<String, Object> map, String key, String fallback) {
        Object val = map.get(key);
        return val == null ? fallback : val.toString();
    }

    private static String reqIsoDate(Map<String, Object> map, String key) {
        String s = reqNonEmptyString(map, key);
        return validateIsoDate(s, key);
    }

    private static String optIsoDateOrNull(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) {
            return null;
        }
        String s = val.toString().trim();
        if (s.isEmpty()) {
            return null;
        }
        return validateIsoDate(s, key);
    }

    private static String validateIsoDate(String raw, String field) {
        try {
            DateUtil.parseIso(raw);
            return raw;
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Invalid ISO date in " + field + ": " + raw);
        }
    }

    private static String optAllowedThemeMode(Object val) {
        if (val == null) {
            return null;
        }
        String s = val.toString();
        if ("system".equals(s) || "light".equals(s) || "dark".equals(s)) {
            return s;
        }
        return null;
    }

    private static String optAllowedAccent(Object val) {
        if (val == null) {
            return null;
        }
        String s = val.toString();
        if ("forest".equals(s) || "indigo".equals(s) || "ocean".equals(s) || "terracotta".equals(s)) {
            return s;
        }
        return null;
    }

    private static String optAllowedLogoChoice(Object val) {
        if (val == null) {
            return null;
        }
        String s = val.toString();
        if ("auto".equals(s) || "forest".equals(s) || "indigo".equals(s)
                || "ocean".equals(s) || "terracotta".equals(s)
                || "midnight".equals(s) || "classic".equals(s)) {
            return s;
        }
        return null;
    }
}
