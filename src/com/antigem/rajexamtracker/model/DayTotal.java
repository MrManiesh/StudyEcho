package com.antigem.rajexamtracker.model;

/**
 * Study and revision totals for a single date, used by the 7-day bar chart.
 */
public class DayTotal {
    public String dateIso;
    public int studyMinutes;
    public int revisionMinutes;

    public DayTotal(String dateIso, int studyMinutes, int revisionMinutes) {
        this.dateIso = dateIso;
        this.studyMinutes = studyMinutes;
        this.revisionMinutes = revisionMinutes;
    }
}
