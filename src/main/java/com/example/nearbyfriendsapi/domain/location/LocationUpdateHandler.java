package com.example.nearbyfriendsapi.domain.location;

import com.example.nearbyfriendsapi.geohash.GeohashUtils;
import com.example.nearbyfriendsapi.pubsub.RedisPublisher;
import com.example.nearbyfriendsapi.pubsub.RedisSubscriber;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LocationUpdateHandler {

    private final LocationCacheService locationCacheService;
    private final GeohashUtils geohashUtils;
    private final RedisPublisher redisPublisher;
    private final RedisSubscriber redisSubscriber;

    public LocationUpdateHandler(LocationCacheService locationCacheService,
                                 GeohashUtils geohashUtils,
                                 RedisPublisher redisPublisher,
                                 RedisSubscriber redisSubscriber) {
        this.locationCacheService = locationCacheService;
        this.geohashUtils = geohashUtils;
        this.redisPublisher = redisPublisher;
        this.redisSubscriber = redisSubscriber;
    }

    public String handleUpdate(Long userId, double lat, double lng, long timestamp) {
        String newGeohash = geohashUtils.encode(lat, lng);
        String oldGeohash = locationCacheService.getGeohash(userId);

        locationCacheService.saveLocation(userId, lat, lng, newGeohash, timestamp);

        if (oldGeohash == null || !oldGeohash.equals(newGeohash)) {
            List<String> neighbors = geohashUtils.getNeighbors(newGeohash);
            redisSubscriber.subscribe(userId, neighbors);
        }

        redisPublisher.publish(newGeohash, userId, lat, lng, timestamp);

        return newGeohash;
    }
}
