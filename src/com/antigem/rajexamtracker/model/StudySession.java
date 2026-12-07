package com.antigem.rajexamtracker.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A logged study session (Day 1) with 1-3-7-21-45 spaced-repetition checkpoints.
 */
public class StudySession {
    public long id;
    public long bookId;
    public String bookName;
    public String bookColorHex;
    public String topic;
    public String studyDate;
    public int durationMinutes;
    public String notes;
    public long createdAt;

    public List<SessionRevision> revisions = new ArrayList<>();
}
