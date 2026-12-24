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
// a cap per email per hour, and a cap per visitor IP per hour.
// The counts are kept in memory: a restart resets them, and each server instance counts on its own.
@Component
public class OtpRateLimiter {
    @Value("${app.otp.min-seconds-between-requests}") private int minSeconds;
    @Value("${app.otp.max-requests-per-hour}") private int maxPerEmail;
    @Value("${app.otp.max-requests-per-ip-per-hour}") private int maxPerIp;

    private static final long HOUR_MS = 60L * 60 * 1000;
    // request times (ms) per key: "email:<address>" or "ip:<address>"
    private final Map<String, Deque<Long>> requests = new HashMap<>();

    public synchronized void check(String email, String ip) {
        long now = System.currentTimeMillis();
        Deque<Long> byEmail = recent("email:" + email.trim().toLowerCase(), now);
        Deque<Long> byIp = recent("ip:" + ip, now);

        if (!byEmail.isEmpty() && now - byEmail.peekLast() < minSeconds * 1000L) {
            throw tooMany("Please wait " + minSeconds + " seconds before asking for another OTP");
        }
        if (byEmail.size() >= maxPerEmail || byIp.size() >= maxPerIp) {
            throw tooMany("Too many OTP requests. Please try again later");
        }
        byEmail.addLast(now);          // only counted when the request is allowed
        byIp.addLast(now);

        if (requests.size() > 10_000) {   // clean old keys so memory stays small
            requests.values().removeIf(d -> d.isEmpty() || now - d.peekLast() >= HOUR_MS);
        }
    }

    // this key's request times from the last hour (older ones are dropped)
    private Deque<Long> recent(String key, long now) {
        Deque<Long> times = requests.computeIfAbsent(key, k -> new ArrayDeque<>());
        while (!times.isEmpty() && now - times.peekFirst() >= HOUR_MS) times.pollFirst();
        return times;
    }

    private static ResponseStatusException tooMany(String message) {
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, message);
    }
}
