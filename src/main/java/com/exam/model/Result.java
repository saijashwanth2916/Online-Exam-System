package com.exam.model;

public class Result {
    private int sessionId;
    private int studentId;
    private int examId;
    private int score;
    private int totalMarks;
    private double percentage;
    private String grade;

    public Result() {}

    public Result(int sessionId, int studentId, int examId, int score, int totalMarks) {
        this.sessionId  = sessionId;
        this.studentId  = studentId;
        this.examId     = examId;
        this.score      = score;
        this.totalMarks = totalMarks;
        this.percentage = totalMarks > 0 ? (score * 100.0 / totalMarks) : 0;
        this.grade      = computeGrade(this.percentage);
    }

    private String computeGrade(double pct) {
        if (pct >= 90) return "A+";
        if (pct >= 80) return "A";
        if (pct >= 70) return "B";
        if (pct >= 60) return "C";
        if (pct >= 50) return "D";
        return "F";
    }

    public int getSessionId() { return sessionId; }
    public void setSessionId(int sessionId) { this.sessionId = sessionId; }
    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }
    public int getExamId() { return examId; }
    public void setExamId(int examId) { this.examId = examId; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getTotalMarks() { return totalMarks; }
    public void setTotalMarks(int totalMarks) { this.totalMarks = totalMarks; }
    public double getPercentage() { return percentage; }
    public void setPercentage(double percentage) { this.percentage = percentage; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
}
