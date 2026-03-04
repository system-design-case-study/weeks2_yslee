package com.example.nearbyfriendsapi.websocket.dto;

public class LocationUpdateMessage {

    private double lat;
    private double lng;
    private long timestamp;

    public LocationUpdateMessage() {}

    public LocationUpdateMessage(double lat, double lng, long timestamp) {
        this.lat = lat;
        this.lng = lng;
        this.timestamp = timestamp;
    }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
