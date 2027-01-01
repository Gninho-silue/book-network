package com.example.book_network.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Counts recent failed attempts per key. Kept in memory: each instance of the API has its own counters. */
@Component
public class AttemptLimiter {

    static final int MAX_FAILURES = 10;
    static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int CLEANUP_THRESHOLD = 10_000;

    private record Window(Instant start, int attempts) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    public AttemptLimiter() {
        this(Clock.systemUTC());
    }

    AttemptLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Counts the attempt before it runs, so that parallel requests cannot exceed the limit. */
    public boolean tryAcquire(String key) {
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.values().removeIf(this::isOver);
        }
        Window window = windows.compute(key, (k, current) -> current == null || isOver(current)
                ? new Window(clock.instant(), 1)
                : new Window(current.start(), Math.min(current.attempts(), MAX_FAILURES) + 1));
        return window.attempts() <= MAX_FAILURES;
    }

    /** Takes back an attempt that turned out to be legitimate. */
    public void release(String key) {
        windows.computeIfPresent(key, (k, current) -> current.attempts() <= 1
                ? null
                : new Window(current.start(), current.attempts() - 1));
    }

    private boolean isOver(Window window) {
        return !clock.instant().isBefore(window.start().plus(WINDOW));
    }
}
