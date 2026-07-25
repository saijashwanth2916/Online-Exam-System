package com.exam.dao;

import com.exam.model.ExamSession;
import com.exam.model.Result;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SessionDAO {

    /** Create a new exam session. Returns generated id. */
    public int createSession(int studentId, int examId) throws SQLException {
        String sql = "INSERT INTO exam_sessions (student_id, exam_id, started_at, status) VALUES (?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, studentId);
            ps.setInt(2, examId);
            ps.setObject(3, LocalDateTime.now());
            ps.setString(4, ExamSession.Status.IN_PROGRESS.name());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    /** Check if student already attempted this exam. */
    public boolean hasAttempted(int studentId, int examId) throws SQLException {
        String sql = "SELECT id FROM exam_sessions WHERE student_id = ? AND exam_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, examId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Save or update a single answer. */
    public void saveAnswer(int sessionId, int questionId, char selectedOption) throws SQLException {
        // Upsert: update if exists, insert if not
        String sql = "INSERT INTO answers (session_id, question_id, selected_option) VALUES (?,?,?) " +
                     "ON DUPLICATE KEY UPDATE selected_option = VALUES(selected_option)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            ps.setInt(2, questionId);
            ps.setString(3, String.valueOf(Character.toUpperCase(selectedOption)));
            ps.executeUpdate();
        }
    }

    /** Mark answers as correct/incorrect comparing to questions table. */
    public void gradeAnswers(int sessionId) throws SQLException {
        String sql = "UPDATE answers a " +
                     "JOIN questions q ON a.question_id = q.id " +
                     "SET a.is_correct = (a.selected_option = q.correct_answer) " +
                     "WHERE a.session_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            ps.executeUpdate();
        }
    }

    /** Calculate score from graded answers. */
    public int calculateScore(int sessionId) throws SQLException {
        String sql = "SELECT SUM(q.marks) AS score " +
                     "FROM answers a JOIN questions q ON a.question_id = q.id " +
                     "WHERE a.session_id = ? AND a.is_correct = TRUE";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("score") : 0;
            }
        }
    }

    /** Save computed result. */
    public void saveResult(Result r) throws SQLException {
        String sql = "INSERT INTO results (session_id, student_id, exam_id, score, total_marks, percentage, grade) " +
                     "VALUES (?,?,?,?,?,?,?) " +
                     "ON DUPLICATE KEY UPDATE score=VALUES(score), total_marks=VALUES(total_marks)," +
                     " percentage=VALUES(percentage), grade=VALUES(grade)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, r.getSessionId());
            ps.setInt(2, r.getStudentId());
            ps.setInt(3, r.getExamId());
            ps.setInt(4, r.getScore());
            ps.setInt(5, r.getTotalMarks());
            ps.setDouble(6, r.getPercentage());
            ps.setString(7, r.getGrade());
            ps.executeUpdate();
        }
    }

    /** Update session status + submission time. */
    public void updateStatus(int sessionId, ExamSession.Status status) throws SQLException {
        String sql = "UPDATE exam_sessions SET status = ?, submitted_at = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setObject(2, LocalDateTime.now());
            ps.setInt(3, sessionId);
            ps.executeUpdate();
        }
    }

    /** Get result for a session. */
    public Result getResult(int sessionId) throws SQLException {
        String sql = "SELECT * FROM results WHERE session_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Result r = new Result(
                        rs.getInt("session_id"),
                        rs.getInt("student_id"),
                        rs.getInt("exam_id"),
                        rs.getInt("score"),
                        rs.getInt("total_marks")
                    );
                    return r;
                }
            }
        }
        return null;
    }

    /** All results for a branch's exam (coordinator view). */
    public List<String[]> getExamResults(int examId) throws SQLException {
        String sql = "SELECT s.name, s.roll_no, r.score, r.total_marks, r.percentage, r.grade " +
                     "FROM results r " +
                     "JOIN students s ON r.student_id = s.id " +
                     "WHERE r.exam_id = ? ORDER BY r.score DESC";
        List<String[]> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                        rs.getString("name"),
                        rs.getString("roll_no"),
                        rs.getString("score"),
                        rs.getString("total_marks"),
                        String.format("%.1f", rs.getDouble("percentage")),
                        rs.getString("grade")
                    });
                }
            }
        }
        return rows;
    }

    /** Student's own past results. */
    public List<String[]> getStudentResults(int studentId) throws SQLException {
        String sql = "SELECT e.title, r.score, r.total_marks, r.percentage, r.grade, r.calculated_at " +
                     "FROM results r JOIN exams e ON r.exam_id = e.id " +
                     "WHERE r.student_id = ? ORDER BY r.calculated_at DESC";
        List<String[]> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                        rs.getString("title"),
                        rs.getString("score"),
                        rs.getString("total_marks"),
                        String.format("%.1f", rs.getDouble("percentage")),
                        rs.getString("grade"),
                        rs.getString("calculated_at")
                    });
                }
            }
        }
        return rows;
    }
}
