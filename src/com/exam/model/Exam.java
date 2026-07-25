package com.exam.model;

import java.time.LocalDateTime;

public class Exam {
    private int id;
    private String title;
    private int branchId;
    private int durationMins;
    private int totalMarks;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private boolean active;

    public Exam() {}

    // ── getters / setters ──────────────────────────────────────────────
    public int           getId()           { return id; }
    public String        getTitle()        { return title; }
    public int           getBranchId()     { return branchId; }
    public int           getDurationMins() { return durationMins; }
    public int           getTotalMarks()   { return totalMarks; }
    public LocalDateTime getStartTime()    { return startTime; }
    public LocalDateTime getEndTime()      { return endTime; }
    public boolean       isActive()        { return active; }

    public void setId(int id)                         { this.id = id; }
    public void setTitle(String title)                { this.title = title; }
    public void setBranchId(int branchId)             { this.branchId = branchId; }
    public void setDurationMins(int d)                { this.durationMins = d; }
    public void setTotalMarks(int t)                  { this.totalMarks = t; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public void setEndTime(LocalDateTime endTime)     { this.endTime = endTime; }
    public void setActive(boolean active)             { this.active = active; }

    @Override
    public String toString() {
        return String.format("Exam[%d] \"%s\" | %d mins | %d marks", id, title, durationMins, totalMarks);
    }
}
