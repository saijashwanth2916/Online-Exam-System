package com.exam.main;

import com.exam.model.Coordinator;
import com.exam.model.Student;
import com.exam.service.AuthService;
import com.exam.service.CoordinatorService;
import com.exam.service.StudentExamService;
import com.exam.thread.ResultProcessor;
import com.exam.util.ConsoleUtil;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ╔══════════════════════════════════════════════════════╗
 * ║          ONLINE EXAM SYSTEM — ENTRY POINT            ║
 * ╚══════════════════════════════════════════════════════╝
 *
 * Compile (Linux/Mac):
 *   find src -name "*.java" > sources.txt
 *   javac -cp ".:lib/mysql-connector.jar" -d out @sources.txt
 *
 * Run (Linux/Mac):
 *   java -cp ".:lib/mysql-connector.jar:out" com.exam.main.ExamServer
 *
 * Compile (Windows):
 *   dir /s /b src\*.java > sources.txt
 *   javac -cp ".;lib/mysql-connector.jar" -d out @sources.txt
 *
 * Run (Windows):
 *   java -cp ".;lib/mysql-connector.jar;out" com.exam.main.ExamServer
 */
public class ExamServer {

    public static void main(String[] args) {

        printBanner();

        // ── Thread pool: up to 20 concurrent student exam sessions ──────
        ExecutorService executor = Executors.newFixedThreadPool(20);

        // ── Background daemon: picks results from queue and grades them ──
        Thread resultThread = new Thread(new ResultProcessor(), "ResultProcessor");
        resultThread.setDaemon(true);   // dies when JVM exits
        resultThread.start();

        // ── Services ────────────────────────────────────────────────────
        AuthService          authService    = new AuthService();
        CoordinatorService   coordService   = new CoordinatorService();
        StudentExamService   studentService = new StudentExamService(executor);

        // ── Shutdown hook ────────────────────────────────────────────────
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n  [Server] Shutdown requested. Stopping thread pool...");
            executor.shutdownNow();
            System.out.println("  [Server] Goodbye.");
        }));

        // ── Main loop ────────────────────────────────────────────────────
        while (true) {
            ConsoleUtil.header("ONLINE EXAM SYSTEM  —  MAIN MENU");
            System.out.println("  1.  Student  — Register");
            System.out.println("  2.  Student  — Login");
            System.out.println("  3.  Coordinator — Login");
            System.out.println("  4.  Exit");
            ConsoleUtil.separator();

            int choice = ConsoleUtil.promptInt("  Choose: ");
            System.out.println();

            switch (choice) {

                case 1 -> authService.studentRegister();

                case 2 -> {
                    Student student = authService.studentLogin();
                    if (student != null) {
                        studentService.menu(student);
                    }
                }

                case 3 -> {
                    Coordinator coord = authService.coordinatorLogin();
                    if (coord != null) {
                        coordService.menu(coord);
                    }
                }

                case 4 -> {
                    System.out.println("  Shutting down server...");
                    executor.shutdownNow();
                    System.exit(0);
                }

                default -> System.out.println("  ✗ Invalid option. Enter 1-4.");
            }
        }
    }

    private static void printBanner() {
        System.out.println();
        System.out.println("  ╔══════════════════════════════════════════════════════╗");
        System.out.println("  ║                                                      ║");
        System.out.println("  ║          ONLINE EXAM SYSTEM  v1.0                    ║");
        System.out.println("  ║          Powered by Java 17 + MySQL                  ║");
        System.out.println("  ║                                                      ║");
        System.out.println("  ║  Features:                                           ║");
        System.out.println("  ║  • Multi-threaded exam sessions (Thread Pool)        ║");
        System.out.println("  ║  • Server-side timer with auto-submit                ║");
        System.out.println("  ║  • Async result processing (BlockingQueue)           ║");
        System.out.println("  ║  • Coordinator student verification gate             ║");
        System.out.println("  ║  • JDBC answer persistence + auto-grading            ║");
        System.out.println("  ║                                                      ║");
        System.out.println("  ╚══════════════════════════════════════════════════════╝");
        System.out.println();
    }
}
