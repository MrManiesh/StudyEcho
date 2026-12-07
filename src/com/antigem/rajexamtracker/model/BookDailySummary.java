package com.antigem.rajexamtracker.model;

/**
 * Daily study and revision minutes aggregated per book, plus total stats for Books tab.
 */
public class BookDailySummary {
    public Book book;
    public int studyMinutes;
    public int revisionMinutes;
    public int sessionCount;
    public int totalAllTimeStudyMinutes;
    public int totalAllTimeRevisionMinutes;
    public int pendingRevisionsCount;
    public int fullyRevisedSessionsCount;
    public int totalSessionsCount;
}
