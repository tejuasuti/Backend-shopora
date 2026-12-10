package com.shopora.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {

    private static class Window {
        int count;
        long windowStartMs;
    }

    private static final int MAX_KEYS = 10_000;
    private long lastSweep;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public synchronized boolean isAllowed(String key, int maxRequests, long windowMs) {
        long now = System.currentTimeMillis();
        if (now - lastSweep >= 60_000L) {
            windows.values().removeIf(window -> now > window.windowStartMs + windowMs);
            lastSweep = now;
        }
        Window w = windows.get(key);
        if (w == null && windows.size() >= MAX_KEYS) return false;
        if (w == null || now - w.windowStartMs > windowMs) {
            Window next = new Window();
            next.count = 1;
            next.windowStartMs = now;
            windows.put(key, next);
            return true;
        }
        if (w.count >= maxRequests) {
            return false;
        }
        w.count += 1;
        return true;
    }

    public synchronized long retryAfterSeconds(String key, long windowMs) {
        Window w = windows.get(key);
        if (w == null) return 0;
        long remainingMs = (w.windowStartMs + windowMs) - System.currentTimeMillis();
        return Math.max(1L, (remainingMs + 999L) / 1000L);
    }
}
