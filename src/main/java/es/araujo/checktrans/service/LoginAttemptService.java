package es.araujo.checktrans.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class LoginAttemptService {

    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK_TIME = Duration.ofMinutes(15);
    private static final int MAX_TRACKED = 10_000;

    private final Clock clock;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    public LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public void failed(String username) {
        if (attempts.size() >= MAX_TRACKED) {
            attempts.values().removeIf(entry -> !entry.lockedAt(clock.instant()));
        }
        attempts.compute(key(username), (key, previous) -> next(previous));
    }

    public void reset(String username) {
        attempts.remove(key(username));
    }

    public boolean isLocked(String username) {
        Attempts entry = attempts.get(key(username));
        return entry != null && entry.lockedAt(clock.instant());
    }

    private Attempts next(Attempts previous) {
        Instant now = clock.instant();
        boolean lockOver = previous != null && previous.lockedUntil() != null && !previous.lockedAt(now);
        int failures = previous == null || lockOver ? 1 : previous.failures() + 1;
        return new Attempts(failures, failures >= MAX_FAILURES ? now.plus(LOCK_TIME) : null);
    }

    private String key(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private record Attempts(int failures, Instant lockedUntil) {

        private boolean lockedAt(Instant now) {
            return lockedUntil != null && now.isBefore(lockedUntil);
        }
    }
}
