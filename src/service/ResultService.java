package com.exam.service;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Producer-Consumer queue.
 * StudentSession PRODUCES session IDs → ResultProcessor CONSUMES them.
 */
public class ResultService {

    private static final BlockingQueue<Integer> queue = new LinkedBlockingQueue<>();

    private ResultService() {}

    /** Called by StudentSession after submission. */
    public static void enqueue(int sessionId) {
        queue.add(sessionId);
        System.out.printf("  [Queue] Session %d queued for grading.%n", sessionId);
    }

    /** Blocking call — ResultProcessor waits here when queue is empty. */
    public static int dequeue() throws InterruptedException {
        return queue.take();
    }

    public static int pending() {
        return queue.size();
    }
}
