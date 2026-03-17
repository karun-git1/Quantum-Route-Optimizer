package com.quantum.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Represents a real-world geographic location.
 */
public class Location {

    @JsonProperty("name")
    private String name;

    @JsonProperty("displayName")
    private String displayName;

    @JsonProperty("lat")
    private double lat;

    @JsonProperty("lon")
    private double lon;

    @JsonProperty("found")
    private boolean found = true;

    // \u2500\u2500 Constructors \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
    public Location() {}

    public Location(String name, double lat, double lon) {
        this.name        = name;
        this.displayName = name;
        this.lat         = lat;
        this.lon         = lon;
        this.found       = true;
    }

    public Location(String name, String displayName, double lat, double lon, boolean found) {
        this.name        = name;
        this.displayName = displayName;
        this.lat         = lat;
        this.lon         = lon;
        this.found       = found;
    }

    // \u2500\u2500 Getters & Setters \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
    public String getName()                  { return name; }
    public void   setName(String name)       { this.name = name; }

    public String getDisplayName()                    { return displayName; }
    public void   setDisplayName(String displayName)  { this.displayName = displayName; }

    public double getLat()               { return lat; }
    public void   setLat(double lat)     { this.lat = lat; }

    public double getLon()               { return lon; }
    public void   setLon(double lon)     { this.lon = lon; }

    public boolean isFound()             { return found; }
    public void    setFound(boolean f)   { this.found = f; }

    @Override
    public String toString() {
        return String.format("Location{name='%s', lat=%.4f, lon=%.4f}", name, lat, lon);
    }
}
