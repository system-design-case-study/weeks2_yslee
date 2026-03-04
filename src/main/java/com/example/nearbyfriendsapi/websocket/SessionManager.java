package com.example.nearbyfriendsapi.websocket;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class SessionManager {

    private final ConcurrentHashMap<String, Long> sessionToUser = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, String> userToSession = new ConcurrentHashMap<>();

    public void register(String sessionId, Long userId) {
        sessionToUser.put(sessionId, userId);
        userToSession.put(userId, sessionId);
    }

    public void remove(String sessionId) {
        Long userId = sessionToUser.remove(sessionId);
        if (userId != null) {
            userToSession.remove(userId);
        }
    }

    public Long getUserId(String sessionId) {
        return sessionToUser.get(sessionId);
    }

    public String getSessionId(Long userId) {
        return userToSession.get(userId);
    }

    public boolean isOnline(Long userId) {
        return userToSession.containsKey(userId);
    }
}
