package com.example.nearbyfriendsapi.geohash;

import ch.hsr.geohash.GeoHash;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class GeohashUtils {

    private final int precision;

    public GeohashUtils(@Value("${app.geohash.precision}") int precision) {
        this.precision = precision;
    }

    public String encode(double lat, double lng) {
        return GeoHash.geoHashStringWithCharacterPrecision(lat, lng, precision);
    }

    public List<String> getNeighbors(String geohash) {
        GeoHash hash = GeoHash.fromGeohashString(geohash);
        GeoHash[] adjacent = hash.getAdjacent();
        List<String> neighbors = new ArrayList<>();
        neighbors.add(geohash);
        for (GeoHash adj : adjacent) {
            neighbors.add(adj.toBase32());
        }
        return neighbors;
    }

    public double distance(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
