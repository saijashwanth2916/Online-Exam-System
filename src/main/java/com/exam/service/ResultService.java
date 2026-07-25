package com.exam.service;

import org.springframework.stereotype.Service;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Producer-Consumer queue.
 * StudentSession PRODUCES session IDs -> ResultProcessor CONSUMES them.
 */
@Service
public class ResultService {

    private final BlockingQueue<Integer> queue = new LinkedBlockingQueue<>();

    /** Called by StudentSession after submission. */
    public void enqueue(int sessionId) {
        queue.add(sessionId);
        System.out.printf("  [Queue] Session %d queued for grading.%n", sessionId);
    }

    /** Blocking call - ResultProcessor waits here when queue is empty. */
    public int dequeue() throws InterruptedException {
        return queue.take();
    }

    public int pending() {
        return queue.size();
    }
}
