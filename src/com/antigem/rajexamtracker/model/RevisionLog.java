package com.antigem.rajexamtracker.model;

/**
 * A completed revision entry for display in daily completed revisions.
 */
public class RevisionLog {
    public long id;
    public long sessionId;
    public long bookId;
    public String bookName;
    public String bookColorHex;
    public String topic;
    public int stage;
    public int intervalDays;
    public String stageLabel;
    public String revDate;
    public int durationMinutes;
    public long createdAt;
}
