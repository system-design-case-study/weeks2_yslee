package com.example.nearbyfriendsapi.config;

import com.example.nearbyfriendsapi.websocket.SessionManager;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import java.security.Principal;

public class UserPrincipalChannelInterceptor implements ChannelInterceptor {

    private final SessionManager sessionManager;

    public UserPrincipalChannelInterceptor(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String userIdHeader = accessor.getFirstNativeHeader("X-User-Id");
            if (userIdHeader != null) {
                Long userId = Long.parseLong(userIdHeader);
                String sessionId = accessor.getSessionId();
                sessionManager.register(sessionId, userId);
                accessor.setUser(new UserPrincipal(userIdHeader));
            }
        }
        return message;
    }

    private static class UserPrincipal implements Principal {
        private final String name;

        UserPrincipal(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }
    }
}
