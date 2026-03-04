package com.example.nearbyfriendsapi.websocket.dto;

public class NearbyFriendMessage {

    private Long userId;
    private String username;
    private double lat;
    private double lng;
    private long timestamp;
    private double distance;

    public NearbyFriendMessage() {}

    public NearbyFriendMessage(Long userId, String username, double lat, double lng, long timestamp, double distance) {
        this.userId = userId;
        this.username = username;
        this.lat = lat;
        this.lng = lng;
        this.timestamp = timestamp;
        this.distance = distance;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public double getDistance() { return distance; }
    public void setDistance(double distance) { this.distance = distance; }
}
