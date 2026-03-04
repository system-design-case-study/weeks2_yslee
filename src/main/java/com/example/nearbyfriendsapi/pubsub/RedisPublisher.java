package com.example.nearbyfriendsapi.pubsub;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class RedisPublisher {

    private static final String CHANNEL_PREFIX = "geohash:";

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisPublisher(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
    }

    public void publish(String geohash, Long userId, double lat, double lng, long timestamp) {
        try {
            String message = objectMapper.writeValueAsString(Map.of(
                    "userId", userId,
                    "lat", lat,
                    "lng", lng,
                    "timestamp", timestamp
            ));
            redisTemplate.convertAndSend(CHANNEL_PREFIX + geohash, message);
        } catch (Exception e) {
            throw new RuntimeException("Failed to publish location update", e);
        }
    }
}
