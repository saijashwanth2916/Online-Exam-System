package com.exam.config;

import com.exam.dao.DBConnection;
import com.exam.util.PasswordUtil;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.sql.*;

@Component
public class DatabaseSeeder implements CommandLineRunner {

    @Override
    public void run(String... args) throws Exception {
        System.out.println("  [SEEDER] Running development data initialization...");
        
        try (Connection con = DBConnection.getConnection()) {
            
            // Try to add registration_note column to students if it doesn't exist
            try (Statement st = con.createStatement()) {
                st.execute("ALTER TABLE students ADD COLUMN registration_note VARCHAR(500)");
                System.out.println("  [SEEDER] Added registration_note column to students table.");
            } catch (SQLException e) {
                // Column likely already exists
            }

            // 1. College
            int collegeId = ensureCollege(con, "Sri Venkateswara University", "SVU");
            
            // 2. Branch
            int branchId = ensureBranch(con, collegeId, "Computer Science & Engineering", "CSE");
            
            // 3. Coordinator
            int coordId = ensureCoordinator(con, "Dr. Ramesh Kumar", "admin@exam.com", "admin123", branchId);
            
            // 4. Student
            ensureStudent(con, "Test Student", "test@student.com", "CSE2024001", "123456", branchId);
            
            // 5. Exam
            int examId = ensureExam(con, "Java Programming Mid-Term", branchId, 30, 10, coordId);
            
            // 6. Questions
            ensureQuestions(con, examId);
            
            System.out.println("  [SEEDER] Initialization complete.");
        } catch (Exception e) {
            System.err.println("  [SEEDER] Warning: Seeding failed (this is normal if DB already has fixed data): " + e.getMessage());
        }
    }

    private int ensureCollege(Connection con, String name, String code) throws SQLException {
        String check = "SELECT id FROM colleges WHERE code = ?";
        try (PreparedStatement ps = con.prepareStatement(check)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        String ins = "INSERT INTO colleges (name, code) VALUES (?,?)";
        try (PreparedStatement ps = con.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, code);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    private int ensureBranch(Connection con, int collegeId, String name, String code) throws SQLException {
        String check = "SELECT id FROM branches WHERE college_id = ? AND code = ?";
        try (PreparedStatement ps = con.prepareStatement(check)) {
            ps.setInt(1, collegeId);
            ps.setString(2, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        String ins = "INSERT INTO branches (college_id, name, code) VALUES (?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, collegeId);
            ps.setString(2, name);
            ps.setString(3, code);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    private int ensureCoordinator(Connection con, String name, String email, String pass, int branchId) throws SQLException {
        String check = "SELECT id FROM coordinators WHERE email = ?";
        try (PreparedStatement ps = con.prepareStatement(check)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        String ins = "INSERT INTO coordinators (name, email, password_hash, branch_id) VALUES (?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, PasswordUtil.hash(pass));
            ps.setInt(4, branchId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    private void ensureStudent(Connection con, String name, String email, String roll, String pass, int branchId) throws SQLException {
        String check = "SELECT id FROM students WHERE email = ?";
        try (PreparedStatement ps = con.prepareStatement(check)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return;
            }
        }
        String ins = "INSERT INTO students (name, email, roll_no, password_hash, branch_id, verified) VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(ins)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, roll);
            ps.setString(4, PasswordUtil.hash(pass));
            ps.setInt(5, branchId);
            ps.setBoolean(6, true);
            ps.executeUpdate();
        }
    }

    private int ensureExam(Connection con, String title, int branchId, int duration, int marks, int coordId) throws SQLException {
        String check = "SELECT id FROM exams WHERE title = ? AND branch_id = ?";
        try (PreparedStatement ps = con.prepareStatement(check)) {
            ps.setString(1, title);
            ps.setInt(2, branchId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        String ins = "INSERT INTO exams (title, branch_id, duration_mins, total_marks, start_time, end_time, created_by) VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, title);
            ps.setInt(2, branchId);
            ps.setInt(3, duration);
            ps.setInt(4, marks);
            ps.setTimestamp(5, new Timestamp(System.currentTimeMillis()));
            ps.setTimestamp(6, new Timestamp(System.currentTimeMillis() + 86400000)); // 24h
            ps.setInt(7, coordId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    private void ensureQuestions(Connection con, int examId) throws SQLException {
        String check = "SELECT COUNT(*) FROM questions WHERE exam_id = ?";
        try (PreparedStatement ps = con.prepareStatement(check)) {
            ps.setInt(1, examId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) return;
            }
        }
        String ins = "INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_answer, marks) VALUES (?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(ins)) {
            String[][] qs = {
                {"Which keyword creates a thread in Java?", "new", "start", "run", "Thread", "D", "2"},
                {"Which interface is used for functional threads?", "Runnable", "Callable", "Cloneable", "Serializable", "A", "2"},
                {"JVM stands for?", "Java Virtual Machine", "Java Vending Machine", "Java Version Manager", "None", "A", "2"},
                {"Which is thread-safe?", "ArrayList", "Vector", "HashSet", "HashMap", "B", "2"},
                {"Keyword for exclusive lock?", "lock", "synchronized", "volatile", "static", "B", "2"}
            };
            for (String[] q : qs) {
                ps.setInt(1, examId);
                ps.setString(2, q[0]);
                ps.setString(3, q[1]);
                ps.setString(4, q[2]);
                ps.setString(5, q[3]);
                ps.setString(6, q[4]);
                ps.setString(7, q[5]);
                ps.setInt(8, Integer.parseInt(q[6]));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
