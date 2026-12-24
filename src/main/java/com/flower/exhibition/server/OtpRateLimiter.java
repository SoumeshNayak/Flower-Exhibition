package com.flower.exhibition.server;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

// Limits how often OTP emails can be requested: a wait between requests for the same email,
// a cap per email per hour, and a cap for the whole site per hour.
// There is no limit per visitor IP: many visitors share one address (venue Wi-Fi, mobile networks, CloudFront).
// The counts are kept in memory: a restart resets them, and each server instance counts on its own.
@Component
public class OtpRateLimiter {
    @Value("${app.otp.min-seconds-between-requests}") private int minSeconds;
    @Value("${app.otp.max-requests-per-hour}") private int maxPerEmail;
    @Value("${app.otp.max-total-requests-per-hour}") private int maxTotal;

    private static final long HOUR_MS = 60L * 60 * 1000;
    private final Map<String, Deque<Long>> byEmail = new HashMap<>();   // request times (ms) per email
    private final Deque<Long> all = new ArrayDeque<>();                 // every allowed request in the last hour

    public synchronized void check(String email) {
        long now = System.currentTimeMillis();
        String key = email.trim().toLowerCase();
        Deque<Long> mine = byEmail.getOrDefault(key, new ArrayDeque<>());
        dropOld(mine, now);
        dropOld(all, now);

        if (!mine.isEmpty() && now - mine.peekLast() < minSeconds * 1000L) {
            throw tooMany("Please wait " + minSeconds + " seconds before asking for another OTP");
        }
        if (mine.size() >= maxPerEmail || all.size() >= maxTotal) {
            throw tooMany("Too many OTP requests. Please try again later");
        }
        mine.addLast(now);                 // only allowed requests are counted
        byEmail.put(key, mine);
        all.addLast(now);

        if (byEmail.size() > 10_000) {     // clean old keys so memory stays small
            byEmail.values().removeIf(d -> { dropOld(d, now); return d.isEmpty(); });
        }
    }

    private static void dropOld(Deque<Long> times, long now) {
        while (!times.isEmpty() && now - times.peekFirst() >= HOUR_MS) times.pollFirst();
    }

    private static ResponseStatusException tooMany(String message) {
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, message);
    }
}
