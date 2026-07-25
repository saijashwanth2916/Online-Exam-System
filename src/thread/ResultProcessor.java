package com.exam.thread;

import com.exam.dao.DBConnection;
import com.exam.dao.ExamDAO;
import com.exam.dao.SessionDAO;
import com.exam.model.Exam;
import com.exam.model.Result;
import com.exam.service.ResultService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * Background daemon thread — consumes sessionIds from ResultService queue,
 * grades answers, calculates scores, and stores results.
 * Implements the Producer-Consumer pattern (BlockingQueue).
 */
public class ResultProcessor implements Runnable {

    private final SessionDAO sessionDAO = new SessionDAO();
    private final ExamDAO    examDAO    = new ExamDAO();

    @Override
    public void run() {
        System.out.println("  [ResultProcessor] Started. Waiting for submissions...");
        while (true) {
            try {
                // BLOCKS here until a session is enqueued
                int sessionId = ResultService.dequeue();
                System.out.printf("%n  [ResultProcessor] Grading session %d...%n", sessionId);

                // Step 1: Mark each answer correct/incorrect
                sessionDAO.gradeAnswers(sessionId);

                // Step 2: Sum up the score
                int score = sessionDAO.calculateScore(sessionId);

                // Step 3: Build result object
                Result result = buildResult(sessionId, score);

                // Step 4: Persist result
                sessionDAO.saveResult(result);

                System.out.printf("  [ResultProcessor] ✅ Session %d → Score: %d/%d (%.1f%%) Grade: %s%n",
                        sessionId,
                        result.getScore(),
                        result.getTotalMarks(),
                        result.getPercentage(),
                        result.getGrade());

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("  [ResultProcessor] Interrupted. Stopping.");
                break;
            } catch (Exception e) {
                System.out.println("  [ResultProcessor] Error: " + e.getMessage());
            }
        }
    }

    private Result buildResult(int sessionId, int score) throws Exception {
        String sql = "SELECT student_id, exam_id FROM exam_sessions WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int studentId = rs.getInt("student_id");
                    int examId    = rs.getInt("exam_id");
                    Exam exam     = examDAO.findById(examId);
                    int total     = (exam != null) ? exam.getTotalMarks() : score;
                    return new Result(sessionId, studentId, examId, score, total);
                }
            }
        }
        return new Result(sessionId, 0, 0, score, score);
    }
}
