package com.antigem.rajexamtracker.model;

/**
 * A single spaced-repetition checkpoint (Day 3, Day 7, Day 21, or Day 45) for a StudySession.
 */
public class SessionRevision {
    public long id;
    public long sessionId;
    public long bookId;
    public int stage; // 1..4
    public int intervalDays; // 3, 7, 21, 45
    public String dueDate;
    public boolean done;
    public String doneDate;
    public int durationMinutes;
    public long createdAt;
}
