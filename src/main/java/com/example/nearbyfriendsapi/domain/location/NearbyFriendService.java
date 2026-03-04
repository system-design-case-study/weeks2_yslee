package com.example.nearbyfriendsapi.domain.location;

import com.example.nearbyfriendsapi.domain.friendship.FriendshipService;
import com.example.nearbyfriendsapi.domain.user.UserRepository;
import com.example.nearbyfriendsapi.geohash.GeohashUtils;
import com.example.nearbyfriendsapi.websocket.dto.NearbyFriendMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class NearbyFriendService {

    private final FriendshipService friendshipService;
    private final LocationCacheService locationCacheService;
    private final UserRepository userRepository;
    private final GeohashUtils geohashUtils;
    private final double radiusMeters;

    public NearbyFriendService(FriendshipService friendshipService,
                               LocationCacheService locationCacheService,
                               UserRepository userRepository,
                               GeohashUtils geohashUtils,
                               @Value("${app.nearby.radius-meters}") double radiusMeters) {
        this.friendshipService = friendshipService;
        this.locationCacheService = locationCacheService;
        this.userRepository = userRepository;
        this.geohashUtils = geohashUtils;
        this.radiusMeters = radiusMeters;
    }

    public List<NearbyFriendMessage> findNearbyFriends(Long userId, double lat, double lng) {
        List<Long> friendIds = friendshipService.getFriendIds(userId);
        List<NearbyFriendMessage> nearbyFriends = new ArrayList<>();

        for (Long friendId : friendIds) {
            Map<Object, Object> location = locationCacheService.getLocation(friendId);
            if (location.isEmpty()) continue;

            double friendLat = Double.parseDouble((String) location.get("lat"));
            double friendLng = Double.parseDouble((String) location.get("lng"));
            long friendTimestamp = Long.parseLong((String) location.get("timestamp"));

            double distance = geohashUtils.distance(lat, lng, friendLat, friendLng);
            if (distance > radiusMeters) continue;

            String username = userRepository.findById(friendId)
                    .map(u -> u.getUsername())
                    .orElse("unknown");

            nearbyFriends.add(new NearbyFriendMessage(
                    friendId, username, friendLat, friendLng, friendTimestamp, Math.round(distance * 10.0) / 10.0
            ));
        }
        return nearbyFriends;
    }

    public boolean isWithinRadius(double lat1, double lng1, double lat2, double lng2) {
        return geohashUtils.distance(lat1, lng1, lat2, lng2) <= radiusMeters;
    }
}
