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
    private int questionsToServe;
    private String passcode;

    public Exam() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getBranchId() { return branchId; }
    public void setBranchId(int branchId) { this.branchId = branchId; }
    public int getDurationMins() { return durationMins; }
    public void setDurationMins(int durationMins) { this.durationMins = durationMins; }
    public int getTotalMarks() { return totalMarks; }
    public void setTotalMarks(int totalMarks) { this.totalMarks = totalMarks; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getQuestionsToServe() { return questionsToServe; }
    public void setQuestionsToServe(int questionsToServe) { this.questionsToServe = questionsToServe; }
    public String getPasscode() { return passcode; }
    public void setPasscode(String passcode) { this.passcode = passcode; }

    @Override
    public String toString() {
        return String.format("Exam[%d] \"%s\" | %d mins | %d marks", id, title, durationMins, totalMarks);
    }
}
