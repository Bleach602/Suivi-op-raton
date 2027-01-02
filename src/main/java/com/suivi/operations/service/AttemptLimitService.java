package com.suivi.operations.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AttemptLimitService {

    private final Map<String, AttemptState> attempts = new ConcurrentHashMap<>();

    public Duration remaining(String scope, String identity) {
        AttemptState state = attempts.get(key(scope, identity));
        if (state == null) return Duration.ZERO;

        Instant now = Instant.now();
        if (state.blockedUntil == null || !state.blockedUntil.isAfter(now)) {
            state.blockedUntil = null;
            return Duration.ZERO;
        }
        return Duration.between(now, state.blockedUntil);
    }

    public Duration registerFailure(String scope, String identity, Duration[] delays) {
        AttemptState state = attempts.compute(key(scope, identity), (key, current) ->
                current == null ? new AttemptState() : current);
        synchronized (state) {
            state.failures++;
            int index = Math.min(state.failures - 1, delays.length - 1);
            Duration delay = delays[index];
            if (!delay.isZero() && !delay.isNegative()) {
                state.blockedUntil = Instant.now().plus(delay);
            }
            return delay;
        }
    }

    public void registerSuccess(String scope, String identity) {
        attempts.remove(key(scope, identity));
    }

    private String key(String scope, String identity) {
        return scope + ":" + identity;
    }

    private static final class AttemptState {
        private int failures;
        private Instant blockedUntil;
    }
}
