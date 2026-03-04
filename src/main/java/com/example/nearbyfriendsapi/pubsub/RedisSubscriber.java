package com.example.nearbyfriendsapi.pubsub;

import com.example.nearbyfriendsapi.domain.friendship.FriendshipService;
import com.example.nearbyfriendsapi.domain.location.LocationCacheService;
import com.example.nearbyfriendsapi.domain.user.UserRepository;
import com.example.nearbyfriendsapi.geohash.GeohashUtils;
import com.example.nearbyfriendsapi.websocket.SessionManager;
import com.example.nearbyfriendsapi.websocket.dto.NearbyFriendMessage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RedisSubscriber {

    private static final Logger log = LoggerFactory.getLogger(RedisSubscriber.class);

    private final RedisMessageListenerContainer listenerContainer;
    private final FriendshipService friendshipService;
    private final LocationCacheService locationCacheService;
    private final UserRepository userRepository;
    private final SessionManager sessionManager;
    private final SimpMessagingTemplate messagingTemplate;
    private final GeohashUtils geohashUtils;
    private final ObjectMapper objectMapper;
    private final double radiusMeters;

    private final ConcurrentHashMap<Long, List<ChannelTopic>> userSubscriptions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, MessageListener> userListeners = new ConcurrentHashMap<>();

    public RedisSubscriber(RedisMessageListenerContainer listenerContainer,
                           FriendshipService friendshipService,
                           LocationCacheService locationCacheService,
                           UserRepository userRepository,
                           SessionManager sessionManager,
                           SimpMessagingTemplate messagingTemplate,
                           GeohashUtils geohashUtils,
                           @Value("${app.nearby.radius-meters}") double radiusMeters) {
        this.listenerContainer = listenerContainer;
        this.friendshipService = friendshipService;
        this.locationCacheService = locationCacheService;
        this.userRepository = userRepository;
        this.sessionManager = sessionManager;
        this.messagingTemplate = messagingTemplate;
        this.geohashUtils = geohashUtils;
        this.objectMapper = new ObjectMapper();
        this.radiusMeters = radiusMeters;
    }

    public void subscribe(Long userId, List<String> geohashes) {
        unsubscribe(userId);

        MessageListener listener = (Message message, byte[] pattern) -> {
            handleMessage(userId, message);
        };

        List<ChannelTopic> topics = geohashes.stream()
                .map(g -> new ChannelTopic("geohash:" + g))
                .toList();

        for (ChannelTopic topic : topics) {
            listenerContainer.addMessageListener(listener, topic);
        }

        userSubscriptions.put(userId, topics);
        userListeners.put(userId, listener);
    }

    public void unsubscribe(Long userId) {
        MessageListener listener = userListeners.remove(userId);
        List<ChannelTopic> topics = userSubscriptions.remove(userId);
        if (listener != null && topics != null) {
            for (ChannelTopic topic : topics) {
                listenerContainer.removeMessageListener(listener, topic);
            }
        }
    }

    private void handleMessage(Long subscriberUserId, Message message) {
        try {
            JsonNode node = objectMapper.readTree(message.getBody());
            long publisherUserId = node.get("userId").asLong();

            if (publisherUserId == subscriberUserId) return;

            List<Long> friendIds = friendshipService.getFriendIds(subscriberUserId);
            if (!friendIds.contains(publisherUserId)) return;

            double publisherLat = node.get("lat").asDouble();
            double publisherLng = node.get("lng").asDouble();
            long publisherTimestamp = node.get("timestamp").asLong();

            Map<Object, Object> subscriberLocation = locationCacheService.getLocation(subscriberUserId);
            if (subscriberLocation.isEmpty()) return;

            double subscriberLat = Double.parseDouble((String) subscriberLocation.get("lat"));
            double subscriberLng = Double.parseDouble((String) subscriberLocation.get("lng"));

            double distance = geohashUtils.distance(subscriberLat, subscriberLng, publisherLat, publisherLng);
            if (distance > radiusMeters) return;

            String username = userRepository.findById(publisherUserId)
                    .map(u -> u.getUsername())
                    .orElse("unknown");

            if (!sessionManager.isOnline(subscriberUserId)) return;

            NearbyFriendMessage update = new NearbyFriendMessage(
                    publisherUserId, username, publisherLat, publisherLng,
                    publisherTimestamp, Math.round(distance * 10.0) / 10.0
            );

            messagingTemplate.convertAndSendToUser(
                    String.valueOf(subscriberUserId), "/queue/nearby-friends.update", update
            );
        } catch (Exception e) {
            log.error("Failed to handle Pub/Sub message for user {}", subscriberUserId, e);
        }
    }
}
