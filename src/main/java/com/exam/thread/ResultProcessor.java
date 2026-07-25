package com.exam.thread;

import com.exam.dao.ExamDAO;
import com.exam.dao.SessionDAO;
import com.exam.dao.StudentDAO;
import com.exam.model.Exam;
import com.exam.model.Result;
import com.exam.model.Student;
import com.exam.service.EmailService;
import com.exam.service.ResultService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.sql.SQLException;

@Component
public class ResultProcessor implements Runnable {

    @Autowired
    private SessionDAO sessionDAO;
    
    @Autowired
    private ExamDAO examDAO;
    
    @Autowired
    private ResultService resultService;

    @Autowired
    private StudentDAO studentDAO;

    @Autowired
    private EmailService emailService;

    private volatile boolean started = false;

    @PostConstruct
    public void init() {
        if (started) return;
        started = true;
        Thread t = new Thread(this, "ResultProcessor-Daemon");
        t.setDaemon(true);
        t.start();
        System.out.println("  [ResultProcessor] Background daemon started.");
    }

    @Override
    public void run() {
        while (true) {
            try {
                int sessionId = resultService.dequeue();
                System.out.printf("  [ResultProcessor] Grading session %d...%n", sessionId);

                sessionDAO.gradeAnswers(sessionId);
                int score = sessionDAO.calculateScore(sessionId);
                Result result = buildResult(sessionId, score);
                if (result != null) {
                    // Check for anti-cheat flag
                    boolean cheated = com.exam.controller.SessionController.cheatFlags.remove(sessionId) != null;
                    if (cheated) {
                        result.setGrade("F (CHEATING)");
                        result.setPercentage(0);
                        System.out.printf("  [ResultProcessor] 🚨 Session %d FLAGGED FOR CHEATING. Grade forced to F.%n", sessionId);
                    }

                    sessionDAO.saveResult(result);
                    System.out.printf("  [ResultProcessor] ✅ Session %d -> Score: %d/%d (%.1f%%) Grade: %s%n",
                            sessionId, score, result.getTotalMarks(), result.getPercentage(), result.getGrade());
                    // Send simulated results email
                    try {
                        Student student = studentDAO.findById(result.getStudentId());
                        Exam exam = examDAO.findById(result.getExamId());
                        if (student != null && exam != null) {
                            emailService.sendResultEmail(student, exam.getTitle(), 
                                result.getScore(), result.getTotalMarks(), 
                                result.getPercentage(), result.getGrade());
                        }
                    } catch (Exception emailErr) {
                        System.err.println("  [ResultProcessor] Email notification failed: " + emailErr.getMessage());
                    }
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                System.err.println("  [ResultProcessor] Error: " + e.getMessage());
            }
        }
    }

    private Result buildResult(int sessionId, int score) throws SQLException {
        Result partial = sessionDAO.getResultModel(sessionId, score);
        if (partial != null) {
            Exam exam = examDAO.findById(partial.getExamId());
            int total = (exam != null) ? exam.getTotalMarks() : score;
            return new Result(sessionId, partial.getStudentId(), partial.getExamId(), score, total);
        }
        return null;
    }
}
