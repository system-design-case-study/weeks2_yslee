package com.example.nearbyfriendsapi.geohash;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GeohashUtilsTest {

    private GeohashUtils geohashUtils;

    @BeforeEach
    void setUp() {
        geohashUtils = new GeohashUtils(6);
    }

    @Test
    void encode_returnsGeohashWithCorrectPrecision() {
        String geohash = geohashUtils.encode(37.5665, 126.9780);
        assertThat(geohash).hasSize(6);
    }

    @Test
    void encode_sameLocationReturnsSameGeohash() {
        String hash1 = geohashUtils.encode(37.5665, 126.9780);
        String hash2 = geohashUtils.encode(37.5665, 126.9780);
        assertThat(hash1).isEqualTo(hash2);
    }

    @Test
    void encode_nearbyLocationsSharePrefix() {
        String hash1 = geohashUtils.encode(37.5665, 126.9780);
        String hash2 = geohashUtils.encode(37.5666, 126.9781);
        assertThat(hash1.substring(0, 4)).isEqualTo(hash2.substring(0, 4));
    }

    @Test
    void getNeighbors_returns9Cells() {
        String geohash = geohashUtils.encode(37.5665, 126.9780);
        List<String> neighbors = geohashUtils.getNeighbors(geohash);
        assertThat(neighbors).hasSize(9);
        assertThat(neighbors).contains(geohash);
    }

    @Test
    void getNeighbors_allHaveSamePrecision() {
        String geohash = geohashUtils.encode(37.5665, 126.9780);
        List<String> neighbors = geohashUtils.getNeighbors(geohash);
        for (String neighbor : neighbors) {
            assertThat(neighbor).hasSize(6);
        }
    }

    @Test
    void distance_samePointReturnsZero() {
        double d = geohashUtils.distance(37.5665, 126.9780, 37.5665, 126.9780);
        assertThat(d).isEqualTo(0.0);
    }

    @Test
    void distance_knownDistanceIsApproximatelyCorrect() {
        // 서울시청 → 광화문 약 800m
        double d = geohashUtils.distance(37.5665, 126.9780, 37.5729, 126.9768);
        assertThat(d).isBetween(600.0, 1000.0);
    }

    @Test
    void distance_farPointsExceedRadius() {
        // 서울 → 부산 약 325km
        double d = geohashUtils.distance(37.5665, 126.9780, 35.1796, 129.0756);
        assertThat(d).isGreaterThan(300_000);
    }
}
