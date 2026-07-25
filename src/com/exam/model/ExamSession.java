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

    public ExamSession() {}

    public int           getId()          { return id; }
    public int           getStudentId()   { return studentId; }
    public int           getExamId()      { return examId; }
    public LocalDateTime getStartedAt()   { return startedAt; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public Status        getStatus()      { return status; }

    public void setId(int id)                           { this.id = id; }
    public void setStudentId(int sid)                   { this.studentId = sid; }
    public void setExamId(int eid)                      { this.examId = eid; }
    public void setStartedAt(LocalDateTime t)           { this.startedAt = t; }
    public void setSubmittedAt(LocalDateTime t)         { this.submittedAt = t; }
    public void setStatus(Status status)                { this.status = status; }
}
