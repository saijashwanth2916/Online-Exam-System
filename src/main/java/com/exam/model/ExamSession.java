package com.exam.model;

import java.time.LocalDateTime;

public class ExamSession {
    public enum Status { IN_PROGRESS, SUBMITTED, AUTO_SUBMITTED, EXPIRED }

    private int id;
    private int studentId;
    private int examId;
    private LocalDateTime startedAt;
    private LocalDateTime submittedAt;
    private Status status;
    private String savedState;
    private Integer remainingTime;

    public ExamSession() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }
    public int getExamId() { return examId; }
    public void setExamId(int examId) { this.examId = examId; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getSavedState() { return savedState; }
    public void setSavedState(String savedState) { this.savedState = savedState; }
    public Integer getRemainingTime() { return remainingTime; }
    public void setRemainingTime(Integer remainingTime) { this.remainingTime = remainingTime; }
}
