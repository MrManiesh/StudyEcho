package com.antigem.rajexamtracker.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A logged study session (Day 1) with spaced-repetition checkpoints.
 */
public class StudySession {
    public static final int CONFIDENCE_NONE = 0;
    public static final int CONFIDENCE_RED = 1;
    public static final int CONFIDENCE_AMBER = 2;
    public static final int CONFIDENCE_GREEN = 3;

    public long id;
    public long bookId;
    public String bookName;
    public String bookColorHex;
    public String topic;
    public String studyDate;
    public int durationMinutes;
    public String notes;
    public String methodId = "1-3-7-21-45";
    public int confidence = CONFIDENCE_NONE;
    public long createdAt;

    public List<SessionRevision> revisions = new ArrayList<>();
}
