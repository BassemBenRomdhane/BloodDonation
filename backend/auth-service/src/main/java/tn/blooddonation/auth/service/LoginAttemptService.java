package tn.blooddonation.auth.service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.blooddonation.common.exception.ApiException;

/**
 * Brute-force protection: after N failed logins for the same email + IP, further attempts are
 * refused (HTTP 429) until the lock expires. In memory (resets on restart), which is enough for one server.
 */
@Service
public class LoginAttemptService {
    private record State(int failures, Instant lockedUntil, Instant last) {}

    private static final int PRUNE_THRESHOLD = 10_000;
    private final ConcurrentHashMap<String, State> attempts = new ConcurrentHashMap<>();
    private final int maxAttempts;
    private final Duration window;

    public LoginAttemptService(@Value("${app.security.max-login-attempts:5}") int maxAttempts,
                               @Value("${app.security.lock-minutes:15}") long lockMinutes) {
        this.maxAttempts = maxAttempts;
        this.window = Duration.ofMinutes(lockMinutes);
    }

    public static String key(String email, String ip) { return email.trim().toLowerCase() + "|" + ip; }

    /** Throws 429 while the key is locked. */
    public void checkAllowed(String key) {
        State s = attempts.get(key);
        if (s == null || s.lockedUntil() == null) return;
        Instant now = Instant.now();
        if (now.isBefore(s.lockedUntil())) {
            long minutes = Math.max(1, Duration.between(now, s.lockedUntil()).toMinutes() + 1);
            throw ApiException.tooManyRequests("Too many failed login attempts. Try again in " + minutes + " minute(s).");
        }
        attempts.remove(key, s);
    }

    /** Returns true when this failure triggered the lock. */
    public boolean recordFailure(String key) {
        Instant now = Instant.now();
        if (attempts.size() > PRUNE_THRESHOLD) attempts.values().removeIf(s -> s.last().isBefore(now.minus(window)));
        State s = attempts.compute(key, (k, old) -> {
            boolean fresh = old == null || old.last().isBefore(now.minus(window));
            int n = fresh ? 1 : old.failures() + 1;
            return new State(n, n >= maxAttempts ? now.plus(window) : null, now);
        });
        return s.lockedUntil() != null;
    }

    public void recordSuccess(String key) { attempts.remove(key); }
}
