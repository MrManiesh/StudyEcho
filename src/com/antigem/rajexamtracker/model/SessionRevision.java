package com.antigem.rajexamtracker.model;

/**
 * A single spaced-repetition checkpoint scheduled for a StudySession.
 */
public class SessionRevision {
    public long id;
    public long sessionId;
    public long bookId;
    public int stage; // 1..N
    public int intervalDays;
    public String stageLabel;
    public String dueDate;
    public boolean done;
    public String doneDate;
    public int durationMinutes;
    public long createdAt;
}
