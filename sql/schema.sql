-- ============================================================
-- ONLINE EXAM SYSTEM - Complete Database Schema
-- ============================================================

CREATE DATABASE IF NOT EXISTS exam_db;
USE exam_db;

-- ─────────────────────────────────────────
-- 1. COLLEGES / BRANCHES
-- ─────────────────────────────────────────
CREATE TABLE colleges (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    code        VARCHAR(20)  NOT NULL UNIQUE,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE branches (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    college_id  INT NOT NULL,
    name        VARCHAR(100) NOT NULL,  -- e.g. CSE, ECE, MECH
    code        VARCHAR(20)  NOT NULL,
    FOREIGN KEY (college_id) REFERENCES colleges(id)
);

-- ─────────────────────────────────────────
-- 2. EXAM COORDINATORS (Branch Officials)
-- ─────────────────────────────────────────
CREATE TABLE coordinators (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(64) NOT NULL,   -- SHA-256 hex
    branch_id   INT NOT NULL,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (branch_id) REFERENCES branches(id)
);

-- ─────────────────────────────────────────
-- 3. STUDENTS
-- ─────────────────────────────────────────
CREATE TABLE students (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL UNIQUE,
    roll_no       VARCHAR(30)  NOT NULL UNIQUE,
    password_hash VARCHAR(64)  NOT NULL,
    branch_id     INT          NOT NULL,
    verified      BOOLEAN      DEFAULT FALSE,  -- set by coordinator
    created_at    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (branch_id) REFERENCES branches(id)
);

-- ─────────────────────────────────────────
-- 4. EXAMS
-- ─────────────────────────────────────────
CREATE TABLE exams (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    title         VARCHAR(200) NOT NULL,
    branch_id     INT          NOT NULL,
    duration_mins INT          NOT NULL DEFAULT 30,
    total_marks   INT          NOT NULL DEFAULT 0,
    start_time    DATETIME     NOT NULL,
    end_time      DATETIME     NOT NULL,
    created_by    INT          NOT NULL,  -- coordinator id
    is_active     BOOLEAN      DEFAULT TRUE,
    created_at    TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (branch_id)   REFERENCES branches(id),
    FOREIGN KEY (created_by)  REFERENCES coordinators(id)
);

-- ─────────────────────────────────────────
-- 5. QUESTIONS
-- ─────────────────────────────────────────
CREATE TABLE questions (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    exam_id        INT          NOT NULL,
    question_text  TEXT         NOT NULL,
    option_a       VARCHAR(255) NOT NULL,
    option_b       VARCHAR(255) NOT NULL,
    option_c       VARCHAR(255) NOT NULL,
    option_d       VARCHAR(255) NOT NULL,
    correct_answer CHAR(1)      NOT NULL,  -- A/B/C/D
    marks          INT          NOT NULL DEFAULT 1,
    FOREIGN KEY (exam_id) REFERENCES exams(id)
);

-- ─────────────────────────────────────────
-- 6. EXAM SESSIONS  (one per student per exam)
-- ─────────────────────────────────────────
CREATE TABLE exam_sessions (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    student_id   INT       NOT NULL,
    exam_id      INT       NOT NULL,
    started_at   DATETIME  NOT NULL,
    submitted_at DATETIME  DEFAULT NULL,
    status       ENUM('IN_PROGRESS','SUBMITTED','AUTO_SUBMITTED','EXPIRED') DEFAULT 'IN_PROGRESS',
    UNIQUE KEY uq_student_exam (student_id, exam_id),
    FOREIGN KEY (student_id) REFERENCES students(id),
    FOREIGN KEY (exam_id)    REFERENCES exams(id)
);

-- ─────────────────────────────────────────
-- 7. ANSWERS
-- ─────────────────────────────────────────
CREATE TABLE answers (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    session_id      INT    NOT NULL,
    question_id     INT    NOT NULL,
    selected_option CHAR(1) NOT NULL,
    is_correct      BOOLEAN DEFAULT FALSE,
    UNIQUE KEY uq_session_question (session_id, question_id),
    FOREIGN KEY (session_id)  REFERENCES exam_sessions(id),
    FOREIGN KEY (question_id) REFERENCES questions(id)
);

-- ─────────────────────────────────────────
-- 8. RESULTS
-- ─────────────────────────────────────────
CREATE TABLE results (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    session_id   INT NOT NULL UNIQUE,
    student_id   INT NOT NULL,
    exam_id      INT NOT NULL,
    score        INT NOT NULL DEFAULT 0,
    total_marks  INT NOT NULL DEFAULT 0,
    percentage   DECIMAL(5,2) DEFAULT 0.00,
    grade        VARCHAR(5) DEFAULT 'F',
    calculated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (session_id)  REFERENCES exam_sessions(id),
    FOREIGN KEY (student_id)  REFERENCES students(id),
    FOREIGN KEY (exam_id)     REFERENCES exams(id)
);

-- ─────────────────────────────────────────
-- SEED DATA
-- ─────────────────────────────────────────
INSERT INTO colleges (name, code) VALUES
  ('Sri Venkateswara University', 'SVU'),
  ('Osmania University', 'OU');

INSERT INTO branches (college_id, name, code) VALUES
  (1, 'Computer Science & Engineering', 'CSE'),
  (1, 'Electronics & Communication',   'ECE'),
  (2, 'Mechanical Engineering',         'MECH');

-- Coordinator password: "admin123" → SHA-256
INSERT INTO coordinators (name, email, password_hash, branch_id) VALUES
  ('Dr. Ramesh Kumar', 'ramesh.cse@svu.ac.in',
   'eec2a1db97e3eb65ef32c13f10c2f37ae03b58a81d2cd39e6c5f3ca527e74d1e', 1),
  ('Prof. Lakshmi Devi', 'lakshmi.ece@svu.ac.in',
   'eec2a1db97e3eb65ef32c13f10c2f37ae03b58a81d2cd39e6c5f3ca527e74d1e', 2);

-- Sample exam (starts now, ends in 2 hours — adjust as needed)
INSERT INTO exams (title, branch_id, duration_mins, total_marks, start_time, end_time, created_by) VALUES
  ('Java Programming Mid-Term', 1, 30, 10,
   NOW(), DATE_ADD(NOW(), INTERVAL 2 HOUR), 1);

-- 10 questions for exam 1
INSERT INTO questions (exam_id, question_text, option_a, option_b, option_c, option_d, correct_answer, marks) VALUES
(1,'Which keyword is used to create a thread-safe block in Java?','synchronized','volatile','transient','static','A',1),
(1,'What does JVM stand for?','Java Virtual Machine','Java Variable Method','Java Verified Module','Java Vendor Machine','A',1),
(1,'Which collection is thread-safe by default?','ArrayList','LinkedList','Vector','HashSet','C',1),
(1,'ExecutorService is part of which package?','java.util','java.concurrent','java.util.concurrent','java.thread','C',1),
(1,'Which method starts a thread?','run()','start()','init()','execute()','B',1),
(1,'What is the default value of a boolean in Java?','true','false','null','0','B',1),
(1,'Which interface must be implemented for lambda-based threads?','Runnable','Thread','Callable','Executor','A',1),
(1,'BlockingQueue.take() does what when queue is empty?','Returns null','Throws exception','Blocks until item available','Returns -1','C',1),
(1,'What does volatile ensure in Java?','Atomicity','Visibility','Both','Neither','B',1),
(1,'Which is NOT a valid thread state?','NEW','RUNNING','BLOCKED','WAITING','B',1);
