package com.quantum.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Incoming request payload for route optimization.
 */
public class RouteRequest {

    @JsonProperty("places")
    private List<String> places;

    @JsonProperty("currentLat")
    private double currentLat;

    @JsonProperty("currentLon")
    private double currentLon;

    @JsonProperty("originName")
    private String originName = "Your Location";

    // \u2500\u2500 Getters & Setters \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
    public List<String> getPlaces()               { return places; }
    public void         setPlaces(List<String> p) { this.places = p; }

    public double getCurrentLat()                  { return currentLat; }
    public void   setCurrentLat(double lat)        { this.currentLat = lat; }

    public double getCurrentLon()                  { return currentLon; }
    public void   setCurrentLon(double lon)        { this.currentLon = lon; }

    public String getOriginName()                  { return originName; }
    public void   setOriginName(String n)          { this.originName = n; }
}
