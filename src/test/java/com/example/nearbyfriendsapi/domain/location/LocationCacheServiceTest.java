package com.example.nearbyfriendsapi.domain.location;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LocationCacheServiceTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    private LocationCacheService locationCacheService;

    @BeforeEach
    void setUp() {
        lenient().when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        locationCacheService = new LocationCacheService(redisTemplate, 600);
    }

    @Test
    void saveLocation_storesFieldsAndSetsTTL() {
        locationCacheService.saveLocation(1L, 37.5665, 126.9780, "wydm6d", System.currentTimeMillis());

        verify(hashOperations).putAll(eq("location:1"), any(Map.class));
        verify(redisTemplate).expire("location:1", 600, TimeUnit.SECONDS);
    }

    @Test
    void saveLocation_storesCorrectFields() {
        long ts = 1709510400000L;
        locationCacheService.saveLocation(1L, 37.5665, 126.9780, "wydm6d", ts);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, String>> captor = ArgumentCaptor.forClass(Map.class);
        verify(hashOperations).putAll(eq("location:1"), captor.capture());

        Map<String, String> saved = captor.getValue();
        assertThat(saved.get("lat")).isEqualTo("37.5665");
        assertThat(saved.get("lng")).isEqualTo("126.978");
        assertThat(saved.get("geohash")).isEqualTo("wydm6d");
        assertThat(saved.get("timestamp")).isEqualTo(String.valueOf(ts));
    }

    @Test
    void getLocation_returnsStoredFields() {
        Map<Object, Object> expected = new HashMap<>();
        expected.put("lat", "37.5665");
        expected.put("lng", "126.978");
        when(hashOperations.entries("location:1")).thenReturn(expected);

        Map<Object, Object> result = locationCacheService.getLocation(1L);
        assertThat(result).isEqualTo(expected);
    }

    @Test
    void getLocation_returnsEmptyMapWhenNotFound() {
        when(hashOperations.entries("location:99")).thenReturn(new HashMap<>());

        Map<Object, Object> result = locationCacheService.getLocation(99L);
        assertThat(result).isEmpty();
    }

    @Test
    void getGeohash_returnsStoredGeohash() {
        when(hashOperations.get("location:1", "geohash")).thenReturn("wydm6d");

        String geohash = locationCacheService.getGeohash(1L);
        assertThat(geohash).isEqualTo("wydm6d");
    }

    @Test
    void getGeohash_returnsNullWhenNotFound() {
        when(hashOperations.get("location:99", "geohash")).thenReturn(null);

        String geohash = locationCacheService.getGeohash(99L);
        assertThat(geohash).isNull();
    }

    @Test
    void removeLocation_deletesKey() {
        locationCacheService.removeLocation(1L);
        verify(redisTemplate).delete("location:1");
    }
}
