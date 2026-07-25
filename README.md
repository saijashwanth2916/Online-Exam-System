# Online Exam System
### Java 17 + MySQL | Multi-threaded Backend

---

## 🏗️ Project Structure

```
OnlineExamSystem/
├── sql/
│   └── schema.sql                  ← Run this FIRST in MySQL
├── lib/
│   └── mysql-connector.jar         ← Download & place here
├── src/com/exam/
│   ├── main/
│   │   └── ExamServer.java         ← ENTRY POINT
│   ├── model/
│   │   ├── Student.java
│   │   ├── Coordinator.java
│   │   ├── Exam.java
│   │   ├── Question.java
│   │   ├── ExamSession.java
│   │   └── Result.java
│   ├── dao/
│   │   ├── DBConnection.java       ← Edit your DB password here
│   │   ├── StudentDAO.java
│   │   ├── CoordinatorDAO.java
│   │   ├── ExamDAO.java
│   │   └── SessionDAO.java
│   ├── service/
│   │   ├── AuthService.java
│   │   ├── CoordinatorService.java
│   │   ├── StudentExamService.java
│   │   ├── ResultService.java      ← BlockingQueue (async grading)
│   │   └── SessionMonitor.java     ← ConcurrentHashMap (live tracking)
│   ├── thread/
│   │   ├── StudentSession.java     ← Core Runnable per student
│   │   ├── TimerThread.java        ← Server-side countdown
│   │   └── ResultProcessor.java   ← Background worker (daemon)
│   └── util/
│       ├── ConsoleUtil.java
│       └── PasswordUtil.java       ← SHA-256 hashing
├── run.sh                          ← Linux/Mac build + run
├── run.bat                         ← Windows build + run
└── README.md
```

---

## ⚙️ Setup Steps

### Step 1 — Prerequisites
- Java 17+ installed (`java -version`)
- MySQL 8+ running locally
- MySQL Workbench (optional, for GUI)

### Step 2 — MySQL Setup
Open MySQL Workbench or terminal and run:
```sql
SOURCE /path/to/OnlineExamSystem/sql/schema.sql;
```
This creates the `exam_db` database, all tables, and seed data including:
- 2 colleges, 3 branches
- 2 coordinators (login below)
- 1 sample exam with 10 questions

### Step 3 — JDBC Driver
Download: https://dev.mysql.com/downloads/connector/j/

Choose "Platform Independent" → download the `.zip` → extract → copy the `.jar` to:
```
OnlineExamSystem/lib/mysql-connector.jar
```

### Step 4 — Configure DB Password
Edit `src/com/exam/dao/DBConnection.java`:
```java
private static final String PASSWORD = "your_mysql_password";
```

### Step 5 — Compile & Run

**Linux/Mac:**
```bash
chmod +x run.sh
./run.sh
```

**Windows:**
```
run.bat
```

**Manual (any OS):**
```bash
# Linux/Mac
find src -name "*.java" > sources.txt
javac -cp ".:lib/mysql-connector.jar" -d out @sources.txt
java -cp ".:lib/mysql-connector.jar:out" com.exam.main.ExamServer

# Windows
dir /s /b src\*.java > sources.txt
javac -cp ".;lib\mysql-connector.jar" -d out @sources.txt
java -cp ".;lib\mysql-connector.jar;out" com.exam.main.ExamServer
```

---

## 🎮 How to Use

### Full Workflow:

#### 1. Coordinator Login
```
Email    : ramesh.cse@svu.ac.in
Password : admin123
```

#### 2. Register a Student (from Main Menu → Option 1)
```
Name       : Ravi Kumar
Email      : ravi@student.com
Roll No    : 22CSE001
Branch ID  : 1
Password   : ravi123
```

#### 3. Coordinator Verifies Student
- Coordinator menu → Option 1 (Verify Pending Students)
- Enter the student's ID

#### 4. Student Logs In & Takes Exam
- Main Menu → Option 2
- Student Panel → Option 2 (Start Exam)
- Answer questions (A/B/C/D), or type `submit` to submit early
- Timer runs server-side; auto-submits when time expires

#### 5. View Results
- Student Panel → Option 3 (My Results)
- Coordinator Panel → Option 7 (View Exam Results)

---

## 🧵 Concurrency Architecture

```
Main Thread (ExamServer)
    │
    ├── ExecutorService (FixedThreadPool 20)
    │       └── StudentSession (Runnable) × N
    │               └── TimerThread (per session, daemon)
    │
    └── ResultProcessor (daemon thread)
            └── ResultService (BlockingQueue<Integer>)
                    ↑
               StudentSession.manualSubmit()
               StudentSession.autoSubmit()
```

### Thread Safety Mechanisms Used:
| Mechanism | Where Used |
|---|---|
| `synchronized` | `StudentSession.manualSubmit()` / `autoSubmit()` |
| `volatile boolean` | `StudentSession.submitted` flag |
| `BlockingQueue` | `ResultService` — producer/consumer |
| `ConcurrentHashMap` | `SessionMonitor` — live session tracking |
| `ExecutorService` | Thread pool management |
| `AtomicInteger` | Completed session counter |

---

## 🔑 Seed Credentials

| Role | Email | Password |
|---|---|---|
| Coordinator (CSE) | ramesh.cse@svu.ac.in | admin123 |
| Coordinator (ECE) | lakshmi.ece@svu.ac.in | admin123 |

Branch IDs: `1 = CSE`, `2 = ECE`, `3 = MECH`

---

## ✅ MVP Feature Checklist

| Feature | Status |
|---|---|
| Student Registration (email + roll no) | ✅ |
| SHA-256 Password Hashing | ✅ |
| Coordinator Verification Gate | ✅ |
| Student Login with verified check | ✅ |
| Multi-threaded exam sessions | ✅ |
| Thread pool (ExecutorService) | ✅ |
| Server-side timer (TimerThread) | ✅ |
| Auto-submit on timer expiry | ✅ |
| Manual submit (early exit) | ✅ |
| JDBC question fetch (randomised) | ✅ |
| Per-answer DB persistence | ✅ |
| Async answer grading (BlockingQueue) | ✅ |
| Score + Grade calculation | ✅ |
| synchronized submit guard | ✅ |
| Live session monitor (ConcurrentHashMap) | ✅ |
| Coordinator exam creation | ✅ |
| Coordinator question management | ✅ |
| Coordinator result dashboard | ✅ |
| Student result history | ✅ |
| Re-attempt prevention | ✅ |
