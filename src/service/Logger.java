package service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.locks.ReentrantLock;

public class Logger {
    private static final ReentrantLock lock = new ReentrantLock();
    private static final DateTimeFormatter formatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static boolean debugEnabled = true;

    private Logger() {
        // Utility class
    }

    public static void log(String message) {
        if (!debugEnabled) return;

        lock.lock();
        try {
            String timestamp = LocalDateTime.now().format(formatter);
            System.out.printf("[%s] %s%n", timestamp, message);
        } finally {
            lock.unlock();
        }
    }

    public static void error(String message, Throwable throwable) {
        lock.lock();
        try {
            String timestamp = LocalDateTime.now().format(formatter);
            System.err.printf("[%s] ERROR: %s%n", timestamp, message);
            if (throwable != null) {
                throwable.printStackTrace();
            }
        } finally {
            lock.unlock();
        }
    }

    public static void setDebugEnabled(boolean enabled) {
        debugEnabled = enabled;
    }
}