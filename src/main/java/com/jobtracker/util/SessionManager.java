package com.jobtracker.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    private static final Map<String, Integer> sessions = new ConcurrentHashMap<>();
    private static SessionManager instance;

    public static SessionManager getInstance() {
        if (instance == null) instance = new SessionManager();
        return instance;
    }

    public String createSession(int userId) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, userId);
        return token;
    }

    public Integer getUserId(String token) {
        if (token == null) return null;
        return sessions.get(token.replace("Bearer ", "").trim());
    }

    public void invalidate(String token) {
        if (token != null) sessions.remove(token.replace("Bearer ", "").trim());
    }
}
