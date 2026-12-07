package com.antigem.rajexamtracker.model;

/**
 * Represents a book or subject being tracked for Rajasthan competitive exams.
 */
public class Book {
    public long id;
    public String name;
    public String category;
    public int dailyGoalMinutes;
    public String colorHex;
    public boolean archived;
    public long createdAt;

    public Book() {}

    public Book(long id, String name, String category, int dailyGoalMinutes, String colorHex, boolean archived, long createdAt) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.dailyGoalMinutes = dailyGoalMinutes;
        this.colorHex = colorHex;
        this.archived = archived;
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return name;
    }
}
