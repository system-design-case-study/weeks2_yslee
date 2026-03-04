package com.example.nearbyfriendsapi.domain.location;

import com.example.nearbyfriendsapi.websocket.dto.NearbyFriendMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/friends")
public class NearbyFriendController {

    private final NearbyFriendService nearbyFriendService;
    private final LocationCacheService locationCacheService;

    public NearbyFriendController(NearbyFriendService nearbyFriendService,
                                  LocationCacheService locationCacheService) {
        this.nearbyFriendService = nearbyFriendService;
        this.locationCacheService = locationCacheService;
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<NearbyFriendMessage>> getNearbyFriends(@RequestHeader("X-User-Id") Long userId) {
        Map<Object, Object> location = locationCacheService.getLocation(userId);
        if (location.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }
        double lat = Double.parseDouble((String) location.get("lat"));
        double lng = Double.parseDouble((String) location.get("lng"));
        return ResponseEntity.ok(nearbyFriendService.findNearbyFriends(userId, lat, lng));
    }
}
