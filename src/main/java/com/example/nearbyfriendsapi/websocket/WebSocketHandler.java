package com.example.nearbyfriendsapi.websocket;

import com.example.nearbyfriendsapi.domain.location.LocationUpdateHandler;
import com.example.nearbyfriendsapi.domain.location.NearbyFriendService;
import com.example.nearbyfriendsapi.pubsub.RedisSubscriber;
import com.example.nearbyfriendsapi.websocket.dto.LocationUpdateMessage;
import com.example.nearbyfriendsapi.websocket.dto.NearbyFriendMessage;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Controller
public class WebSocketHandler {

    private final LocationUpdateHandler locationUpdateHandler;
    private final NearbyFriendService nearbyFriendService;
    private final RedisSubscriber redisSubscriber;
    private final SessionManager sessionManager;
    private final SimpMessagingTemplate messagingTemplate;

    private final ConcurrentHashMap<Long, Boolean> initializedUsers = new ConcurrentHashMap<>();

    public WebSocketHandler(LocationUpdateHandler locationUpdateHandler,
                            NearbyFriendService nearbyFriendService,
                            RedisSubscriber redisSubscriber,
                            SessionManager sessionManager,
                            SimpMessagingTemplate messagingTemplate) {
        this.locationUpdateHandler = locationUpdateHandler;
        this.nearbyFriendService = nearbyFriendService;
        this.redisSubscriber = redisSubscriber;
        this.sessionManager = sessionManager;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/location.update")
    public void handleLocationUpdate(LocationUpdateMessage message, SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        Long userId = sessionManager.getUserId(sessionId);
        if (userId == null) return;

        locationUpdateHandler.handleUpdate(userId, message.getLat(), message.getLng(), message.getTimestamp());

        if (!initializedUsers.containsKey(userId)) {
            initializedUsers.put(userId, true);
            List<NearbyFriendMessage> nearbyFriends = nearbyFriendService.findNearbyFriends(userId, message.getLat(), message.getLng());
            messagingTemplate.convertAndSendToUser(
                    String.valueOf(userId), "/queue/nearby-friends.init", Map.of("friends", nearbyFriends)
            );
        }
    }

    @EventListener
    public void handleSessionDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        Long userId = sessionManager.getUserId(sessionId);
        if (userId != null) {
            redisSubscriber.unsubscribe(userId);
            initializedUsers.remove(userId);
            sessionManager.remove(sessionId);
        }
    }
}
