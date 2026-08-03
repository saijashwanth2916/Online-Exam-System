package com.exam.dao;

import com.exam.model.Exam;
import com.exam.model.Question;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ExamDAO {

    /** Find exams available to a branch right now. */
    public List<Exam> findActiveExamsForBranch(int branchId) throws SQLException {
        String sql = "SELECT * FROM exams " +
                     "WHERE branch_id = ? AND is_active = TRUE " +
                     "  AND start_time <= NOW() AND end_time >= NOW()";
        List<Exam> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, branchId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapExam(rs));
            }
        }
        return list;
    }

    public Exam findById(int examId) throws SQLException {
        String sql = "SELECT * FROM exams WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapExam(rs) : null;
            }
        }
    }

    /** All questions for an exam, randomised. */
    public List<Question> findQuestions(int examId) throws SQLException {
        int limit = 0;
        Exam exam = findById(examId);
        if (exam != null) limit = exam.getQuestionsToServe();

        String sql = "SELECT * FROM questions WHERE exam_id = ? ORDER BY RAND()";
        if (limit > 0) sql += " LIMIT ?";

        List<Question> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, examId);
            if (limit > 0) ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapQuestion(rs));
            }
        }
        return list;
    }

    public List<Exam> findByBranch(int branchId) throws SQLException {
        String sql = "SELECT * FROM exams WHERE branch_id = ? ORDER BY start_time DESC";
        List<Exam> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, branchId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapExam(rs));
            }
        }
        return list;
    }

    public int saveExam(Exam e) throws SQLException {
        String sql = "INSERT INTO exams (title, branch_id, duration_mins, total_marks, start_time, end_time, is_active, questions_to_serve, passcode) " +
                     "VALUES (?,?,?,?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, e.getTitle());
            ps.setInt(2, e.getBranchId());
            ps.setInt(3, e.getDurationMins());
            ps.setInt(4, e.getTotalMarks());
            ps.setTimestamp(5, Timestamp.valueOf(e.getStartTime()));
            ps.setTimestamp(6, Timestamp.valueOf(e.getEndTime()));
            ps.setBoolean(7, e.isActive());
            ps.setInt(8, e.getQuestionsToServe());
            ps.setString(9, e.getPasscode());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return -1;
    }

    public void saveQuestion(Question q) throws SQLException {
        String sql = "INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_answer, marks, topic) " +
                     "VALUES (?,?,?,?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, q.getExamId());
            ps.setString(2, q.getQuestionText());
            ps.setString(3, q.getOptionA());
            ps.setString(4, q.getOptionB());
            ps.setString(5, q.getOptionC());
            ps.setString(6, q.getOptionD());
            ps.setString(7, String.valueOf(q.getCorrectAnswer()));
            ps.setInt(8, q.getMarks());
            ps.setString(9, q.getTopic() != null ? q.getTopic() : "General");
            ps.executeUpdate();
        }
    }

    // ── mappers ──────────────────────────────────────────────────────────
    private Exam mapExam(ResultSet rs) throws SQLException {
        Exam e = new Exam();
        e.setId(rs.getInt("id"));
        e.setTitle(rs.getString("title"));
        e.setBranchId(rs.getInt("branch_id"));
        e.setDurationMins(rs.getInt("duration_mins"));
        e.setTotalMarks(rs.getInt("total_marks"));
        e.setStartTime(rs.getTimestamp("start_time").toLocalDateTime());
        e.setEndTime(rs.getTimestamp("end_time").toLocalDateTime());
        e.setActive(rs.getBoolean("is_active"));
        e.setQuestionsToServe(rs.getInt("questions_to_serve"));
        e.setPasscode(rs.getString("passcode"));
        return e;
    }

    private Question mapQuestion(ResultSet rs) throws SQLException {
        Question q = new Question();
        q.setId(rs.getInt("id"));
        q.setExamId(rs.getInt("exam_id"));
        q.setQuestionText(rs.getString("question_text"));
        q.setOptionA(rs.getString("option_a"));
        q.setOptionB(rs.getString("option_b"));
        q.setOptionC(rs.getString("option_c"));
        q.setOptionD(rs.getString("option_d"));
        q.setCorrectAnswer(rs.getString("correct_answer").charAt(0));
        q.setMarks(rs.getInt("marks"));
        q.setTopic(rs.getString("topic"));
        return q;
    }

    public int getDurationMins(int examId) throws SQLException {
        String sql = "SELECT duration_mins FROM exams WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
