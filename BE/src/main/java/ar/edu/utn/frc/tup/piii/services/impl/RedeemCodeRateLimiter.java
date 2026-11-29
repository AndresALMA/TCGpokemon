package ar.edu.utn.frc.tup.piii.services.impl;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * In-memory rate limiter for {@code POST /players/{id}/pets/redeem}: at most {@link #MAX_ATTEMPTS}
 * attempts per player within a sliding {@link #WINDOW_SECONDS}-second window, to slow down brute-force
 * guessing of redeem codes. No external rate-limiting library exists in this codebase; a dedicated
 * per-endpoint counter keyed by playerId is enough here since the caller is always authenticated.
 */
@Component
public class RedeemCodeRateLimiter {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_SECONDS = 60;

    private final ConcurrentHashMap<Long, Deque<Instant>> attemptsByPlayer = new ConcurrentHashMap<>();

    /** Records an attempt for the given player and returns true if it is allowed, false if rate-limited. */
    public boolean tryAcquire(Long playerId) {
        Deque<Instant> attempts = attemptsByPlayer.computeIfAbsent(playerId, id -> new ConcurrentLinkedDeque<>());
        Instant cutoff = Instant.now().minusSeconds(WINDOW_SECONDS);

        while (true) {
            Instant oldest = attempts.peekFirst();
            if (oldest == null || oldest.isAfter(cutoff)) {
                break;
            }
            attempts.pollFirst();
        }

        if (attempts.size() >= MAX_ATTEMPTS) {
            return false;
        }
        attempts.addLast(Instant.now());
        return true;
    }
}
