package com.exam.thread;

/**
 * Server-controlled countdown timer.
 * When time expires, it calls session.autoSubmit().
 */
public class TimerThread implements Runnable {

    private final int durationSeconds;
    private final StudentSession session;
    private volatile boolean cancelled = false;

    public TimerThread(int durationSeconds, StudentSession session) {
        this.durationSeconds = durationSeconds;
        this.session = session;
    }

    public void cancel() {
        this.cancelled = true;
    }

    @Override
    public void run() {
        try {
            int remaining = durationSeconds;
            while (remaining > 0 && !cancelled) {
                // Warn at 60s and 30s marks
                if (remaining == 60 || remaining == 30 || remaining == 10) {
                    System.out.printf("  [Timer] Student %d -> %d seconds remaining!%n",
                            session.getStudentId(), remaining);
                }
                Thread.sleep(1000);
                remaining--;
            }
            if (!cancelled) {
                System.out.printf("%n  ⏰ TIME UP for Student %d! Auto-submitting...%n",
                        session.getStudentId());
                session.autoSubmit();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
