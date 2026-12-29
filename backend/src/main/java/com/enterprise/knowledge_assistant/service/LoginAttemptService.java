package com.enterprise.knowledge_assistant.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory login throttle: 5 failures within 10 minutes locks that key for 10 minutes. */
@Service
public class LoginAttemptService {

    private static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(10);
    private static final Duration LOCKOUT = Duration.ofMinutes(10);
    private static final int MAX_TRACKED_KEYS = 10_000;

    private record Attempts(int failures, Instant windowStart, Instant lockedUntil) {
    }

    private final ConcurrentHashMap<String, Attempts> attempts = new ConcurrentHashMap<>();

    /** Seconds the caller must still wait, or 0 if the login may be attempted. */
    public long retryAfterSeconds(String key) {
        Attempts a = attempts.get(key);
        if (a == null || a.lockedUntil() == null) {
            return 0;
        }
        long seconds = Duration.between(Instant.now(), a.lockedUntil()).getSeconds();
        return Math.max(seconds, 0);
    }

    public void recordFailure(String key) {
        Instant now = Instant.now();
        attempts.compute(key, (k, a) -> {
            if (a == null) {
                return new Attempts(1, now, null);
            }
            if (a.lockedUntil() != null) {
                // Still locked: leave as is. Lock over: start a fresh count.
                return now.isBefore(a.lockedUntil()) ? a : new Attempts(1, now, null);
            }
            if (now.isAfter(a.windowStart().plus(WINDOW))) {
                return new Attempts(1, now, null);
            }
            int failures = a.failures() + 1;
            Instant lockedUntil = failures >= MAX_FAILURES ? now.plus(LOCKOUT) : null;
            return new Attempts(failures, a.windowStart(), lockedUntil);
        });

        if (attempts.size() > MAX_TRACKED_KEYS) {
            purgeExpired();
        }
    }

    public void recordSuccess(String key) {
        attempts.remove(key);
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        attempts.entrySet().removeIf(en -> {
            Attempts a = en.getValue();
            return a.lockedUntil() != null
                    ? now.isAfter(a.lockedUntil())
                    : now.isAfter(a.windowStart().plus(WINDOW));
        });
    }
}