package com.example.nearbyfriendsapi.domain.location;

import com.example.nearbyfriendsapi.domain.friendship.FriendshipService;
import com.example.nearbyfriendsapi.domain.user.User;
import com.example.nearbyfriendsapi.domain.user.UserRepository;
import com.example.nearbyfriendsapi.geohash.GeohashUtils;
import com.example.nearbyfriendsapi.websocket.dto.NearbyFriendMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NearbyFriendServiceTest {

    @Mock private FriendshipService friendshipService;
    @Mock private LocationCacheService locationCacheService;
    @Mock private UserRepository userRepository;

    private NearbyFriendService nearbyFriendService;
    private GeohashUtils geohashUtils;

    @BeforeEach
    void setUp() {
        geohashUtils = new GeohashUtils(6);
        nearbyFriendService = new NearbyFriendService(
                friendshipService, locationCacheService, userRepository, geohashUtils, 8000
        );
    }

    @Test
    void findNearbyFriends_returnsOnlyFriendsWithinRadius() {
        Long userId = 1L;
        double userLat = 37.5665, userLng = 126.9780;

        when(friendshipService.getFriendIds(userId)).thenReturn(List.of(2L, 3L));

        // friend 2: nearby (~800m)
        when(locationCacheService.getLocation(2L)).thenReturn(Map.of(
                "lat", "37.5729", "lng", "126.9768", "geohash", "wydm6d", "timestamp", "1709510400000"
        ));
        when(userRepository.findById(2L)).thenReturn(Optional.of(new User("alice")));

        // friend 3: far away (~325km, Busan)
        when(locationCacheService.getLocation(3L)).thenReturn(Map.of(
                "lat", "35.1796", "lng", "129.0756", "geohash", "wy7d2q", "timestamp", "1709510400000"
        ));

        List<NearbyFriendMessage> result = nearbyFriendService.findNearbyFriends(userId, userLat, userLng);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUserId()).isEqualTo(2L);
        assertThat(result.get(0).getUsername()).isEqualTo("alice");
    }

    @Test
    void findNearbyFriends_excludesFriendsWithNoLocation() {
        Long userId = 1L;
        when(friendshipService.getFriendIds(userId)).thenReturn(List.of(2L));
        when(locationCacheService.getLocation(2L)).thenReturn(Map.of());

        List<NearbyFriendMessage> result = nearbyFriendService.findNearbyFriends(userId, 37.5665, 126.9780);

        assertThat(result).isEmpty();
    }

    @Test
    void findNearbyFriends_returnsEmptyWhenNoFriends() {
        when(friendshipService.getFriendIds(1L)).thenReturn(List.of());

        List<NearbyFriendMessage> result = nearbyFriendService.findNearbyFriends(1L, 37.5665, 126.9780);

        assertThat(result).isEmpty();
    }

    @Test
    void isWithinRadius_returnsTrueForNearbyPoints() {
        assertThat(nearbyFriendService.isWithinRadius(37.5665, 126.9780, 37.5729, 126.9768)).isTrue();
    }

    @Test
    void isWithinRadius_returnsFalseForFarPoints() {
        assertThat(nearbyFriendService.isWithinRadius(37.5665, 126.9780, 35.1796, 129.0756)).isFalse();
    }
}
