package com.antigem.rajexamtracker.model;

import com.antigem.rajexamtracker.logic.RevisionScheduler;

/**
 * Flattened revision task (Day 3, Day 7, Day 21, or Day 45) for Today's Must-Follow & Revisions queue.
 */
public class RevisionTask {
    public StudySession session;
    public SessionRevision revision;
    public RevisionScheduler.DueStatus status;
}
