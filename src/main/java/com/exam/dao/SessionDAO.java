package com.exam.dao;

import com.exam.model.ExamSession;
import com.exam.model.Result;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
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

    public List<String[]> getStudentResults(int studentId) throws SQLException {
        String sql = "SELECT e.title, r.score, r.total_marks, r.percentage, r.grade, r.calculated_at, r.session_id, r.exam_id " +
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
                        rs.getString("calculated_at"),
                        rs.getString("session_id"),
                        rs.getString("exam_id")
                    });
                }
            }
        }
        return rows;
    }

    public Result getResultModel(int sessionId, int score) throws SQLException {
        String sql = "SELECT student_id, exam_id FROM exam_sessions WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int studentId = rs.getInt("student_id");
                    int examId    = rs.getInt("exam_id");
                    return new Result(sessionId, studentId, examId, score, 0); 
                }
            }
        }
        return null;
    }

    public int countSessionsByStatus(ExamSession.Status status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM exam_sessions WHERE status = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countAttemptedStudents() throws SQLException {
        String sql = "SELECT COUNT(DISTINCT student_id) FROM exam_sessions WHERE status IN ('SUBMITTED', 'AUTO_SUBMITTED', 'GRADED')";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public List<java.util.Map<String, Object>> getTopScorer() throws SQLException {
        String sql = "SELECT s.name, r.score, e.title " +
                     "FROM results r " +
                     "JOIN students s ON r.student_id = s.id " +
                     "JOIN exams e ON r.exam_id = e.id " +
                     "ORDER BY r.score DESC LIMIT 1";
        List<java.util.Map<String, Object>> result = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("name", rs.getString("name"));
                map.put("score", rs.getInt("score"));
                map.put("exam", rs.getString("title"));
                result.add(map);
            }
        }
        return result;
    }

    public List<java.util.Map<String, Object>> getAllResults() throws SQLException {
        String sql = "SELECT s.name AS studentName, e.title AS examTitle, r.score, r.total_marks, r.percentage, r.grade " +
                     "FROM results r " +
                     "JOIN students s ON r.student_id = s.id " +
                     "JOIN exams e ON r.exam_id = e.id " +
                     "ORDER BY r.calculated_at DESC";
        List<java.util.Map<String, Object>> result = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("studentName", rs.getString("studentName"));
                map.put("examTitle", rs.getString("examTitle"));
                map.put("score", rs.getInt("score"));
                map.put("totalMarks", rs.getInt("total_marks"));
                map.put("percentage", rs.getDouble("percentage"));
                map.put("grade", rs.getString("grade"));
                result.add(map);
            }
        }
        return result;
    }

    public ExamSession getSessionBySessionId(int sessionId) throws SQLException {
        String sql = "SELECT * FROM exam_sessions WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ExamSession es = new ExamSession();
                    es.setId(rs.getInt("id"));
                    es.setStudentId(rs.getInt("student_id"));
                    es.setExamId(rs.getInt("exam_id"));
                    es.setStartedAt(rs.getTimestamp("started_at").toLocalDateTime());
                    Timestamp sub = rs.getTimestamp("submitted_at");
                    if (sub != null) es.setSubmittedAt(sub.toLocalDateTime());
                    es.setStatus(ExamSession.Status.valueOf(rs.getString("status")));
                    es.setSavedState(rs.getString("saved_state"));
                    int rt = rs.getInt("remaining_time");
                    if (!rs.wasNull()) {
                        es.setRemainingTime(rt);
                    }
                    return es;
                }
            }
        }
        return null;
    }

    public ExamSession getActiveSession(int studentId, int examId) throws SQLException {
        String sql = "SELECT * FROM exam_sessions WHERE student_id = ? AND exam_id = ? AND status = 'IN_PROGRESS' ORDER BY id DESC LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ExamSession es = new ExamSession();
                    es.setId(rs.getInt("id"));
                    es.setStudentId(rs.getInt("student_id"));
                    es.setExamId(rs.getInt("exam_id"));
                    es.setStartedAt(rs.getTimestamp("started_at").toLocalDateTime());
                    es.setStatus(ExamSession.Status.IN_PROGRESS);
                    es.setSavedState(rs.getString("saved_state"));
                    int rt = rs.getInt("remaining_time");
                    if (!rs.wasNull()) {
                        es.setRemainingTime(rt);
                    }
                    return es;
                }
            }
        }
        return null;
    }

    public List<java.util.Map<String, Object>> getQuestionStats() throws SQLException {
        String sql = "SELECT q.id, q.question_text, e.title as exam_title, " +
                     "SUM(CASE WHEN a.is_correct = TRUE THEN 1 ELSE 0 END) as correct_count, " +
                     "SUM(CASE WHEN a.is_correct = FALSE THEN 1 ELSE 0 END) as incorrect_count " +
                     "FROM questions q " +
                     "JOIN exams e ON q.exam_id = e.id " +
                     "LEFT JOIN answers a ON q.id = a.question_id " +
                     "GROUP BY q.id, q.question_text, e.title " +
                     "ORDER BY incorrect_count DESC LIMIT 20";
        List<java.util.Map<String, Object>> result = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("questionId", rs.getInt("id"));
                map.put("text", rs.getString("question_text"));
                map.put("examTitle", rs.getString("exam_title"));
                map.put("correct", rs.getInt("correct_count"));
                map.put("incorrect", rs.getInt("incorrect_count"));
                result.add(map);
            }
        }
        return result;
    }

    public List<java.util.Map<String, Object>> getStudentHistory(int studentId) throws SQLException {
        String sql = "SELECT e.title, r.score, r.total_marks, r.percentage, r.grade, r.calculated_at " +
                     "FROM results r JOIN exams e ON r.exam_id = e.id " +
                     "WHERE r.student_id = ? ORDER BY r.calculated_at DESC";
        List<java.util.Map<String, Object>> result = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.util.Map<String, Object> map = new java.util.HashMap<>();
                    map.put("examTitle", rs.getString("title"));
                    map.put("score", rs.getInt("score"));
                    map.put("totalMarks", rs.getInt("total_marks"));
                    map.put("percentage", rs.getDouble("percentage"));
                    map.put("grade", rs.getString("grade"));
                    map.put("calculatedAt", rs.getString("calculated_at"));
                    result.add(map);
                }
            }
        }
        return result;
    }

    public double getPercentile(int examId, int score) throws SQLException {
        String sql = "SELECT " +
                     "(SELECT COUNT(*) FROM results WHERE exam_id = ? AND score < ?) * 100.0 / " +
                     "NULLIF((SELECT COUNT(*) FROM results WHERE exam_id = ?), 0) AS percentile";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, examId);
            ps.setInt(2, score);
            ps.setInt(3, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    double p = rs.getDouble("percentile");
                    return rs.wasNull() ? 100.0 : p;
                }
            }
        }
        return 100.0;
    }

    public List<java.util.Map<String, Object>> getTopicBreakdown(int sessionId) throws SQLException {
        String sql = "SELECT q.topic, " +
                     "COUNT(q.id) AS total_questions, " +
                     "SUM(CASE WHEN a.is_correct = TRUE THEN 1 ELSE 0 END) AS correct_answers " +
                     "FROM questions q " +
                     "JOIN answers a ON q.id = a.question_id " +
                     "WHERE a.session_id = ? " +
                     "GROUP BY q.topic";
        List<java.util.Map<String, Object>> result = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.util.Map<String, Object> map = new java.util.HashMap<>();
                    map.put("topic", rs.getString("topic"));
                    map.put("total", rs.getInt("total_questions"));
                    map.put("correct", rs.getInt("correct_answers"));
                    int total = rs.getInt("total_questions");
                    double percent = total > 0 ? (rs.getInt("correct_answers") * 100.0 / total) : 0;
                    map.put("percentage", percent);
                    result.add(map);
                }
            }
        }
        return result;
    }

    public void logActivity(int sessionId, String action) throws SQLException {
        String sql = "INSERT INTO session_logs (session_id, log_time, action) VALUES (?, NOW(), ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            ps.setString(2, action);
            ps.executeUpdate();
        }
    }

    public List<java.util.Map<String, Object>> getLogs(int sessionId) throws SQLException {
        String sql = "SELECT log_time, action FROM session_logs WHERE session_id = ? ORDER BY log_time ASC";
        List<java.util.Map<String, Object>> logs = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.util.Map<String, Object> map = new java.util.HashMap<>();
                    map.put("time", rs.getString("log_time"));
                    map.put("action", rs.getString("action"));
                    logs.add(map);
                }
            }
        }
        return logs;
    }

    public void saveState(int sessionId, String savedState, int remainingTime) throws SQLException {
        String sql = "UPDATE exam_sessions SET saved_state = ?, remaining_time = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, savedState);
            ps.setInt(2, remainingTime);
            ps.setInt(3, sessionId);
            ps.executeUpdate();
        }
    }
}
