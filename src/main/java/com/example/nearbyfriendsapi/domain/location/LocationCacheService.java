package com.example.nearbyfriendsapi.domain.location;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class LocationCacheService {

    private static final String KEY_PREFIX = "location:";

    private final RedisTemplate<String, String> redisTemplate;
    private final long ttlSeconds;

    public LocationCacheService(RedisTemplate<String, String> redisTemplate,
                                @Value("${app.nearby.default-ttl-seconds}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.ttlSeconds = ttlSeconds;
    }

    public void saveLocation(Long userId, double lat, double lng, String geohash, long timestamp) {
        String key = KEY_PREFIX + userId;
        Map<String, String> fields = Map.of(
                "lat", String.valueOf(lat),
                "lng", String.valueOf(lng),
                "geohash", geohash,
                "timestamp", String.valueOf(timestamp)
        );
        redisTemplate.opsForHash().putAll(key, fields);
        redisTemplate.expire(key, ttlSeconds, TimeUnit.SECONDS);
    }

    public Map<Object, Object> getLocation(Long userId) {
        String key = KEY_PREFIX + userId;
        return redisTemplate.opsForHash().entries(key);
    }

    public String getGeohash(Long userId) {
        String key = KEY_PREFIX + userId;
        Object value = redisTemplate.opsForHash().get(key, "geohash");
        return value != null ? value.toString() : null;
    }

    public void removeLocation(Long userId) {
        redisTemplate.delete(KEY_PREFIX + userId);
    }
}
