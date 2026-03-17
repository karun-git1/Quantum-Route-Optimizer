package com.quantum.service;

import com.quantum.model.Location;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;

/**
 * Distance computation service.
 *
 * Primary   : OSRM (Open Source Routing Machine) \u2014 real road distance in km.
 *             Uses the free public OSRM server (no API key).
 * Fallback  : Haversine formula \u2014 straight-line great-circle distance.
 *             Used when OSRM is unavailable or returns an error.
 *
 * OSRM gives REAL driving distances (accounts for roads, highways, etc.)
 * which is far more accurate than straight-line distance for routing.
 */
@Service
public class DistanceService {

    private static final Logger log = LoggerFactory.getLogger(DistanceService.class);
    private static final double EARTH_R = 6371.0; // km

    @Value("${osrm.base-url:http://router.project-osrm.org}")
    private String osrmBase;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    // Track if OSRM is reachable (avoid spam if down)
    private boolean osrmAvailable = true;

    // \u2500\u2500 Public API \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500

    /**
     * Get road distance in km between two locations.
     * Tries OSRM first, falls back to Haversine.
     *
     * @return [distanceKm, isRoadDist]
     */
    public double[] roadDistanceWithFlag(Location a, Location b) {
        if (osrmAvailable) {
            try {
                double d = osrmDistance(a, b);
                return new double[]{ d, 1.0 };  // 1 = road distance
            } catch (Exception e) {
                log.warn("OSRM failed, switching to Haversine: {}", e.getMessage());
                osrmAvailable = false;
            }
        }
        return new double[]{ haversine(a, b), 0.0 };  // 0 = haversine
    }

    public double roadDistance(Location a, Location b) {
        return roadDistanceWithFlag(a, b)[0];
    }

    /**
     * Build full NxN distance matrix.
     * Returns double[n][n] where [i][j] = km from location i to j.
     */
    public double[][] buildMatrix(Location[] locs) {
        int n = locs.length;
        double[][] dist = new double[n][n];

        // Try OSRM table API first (batch \u2014 much faster than n\u00b2 individual calls)
        if (osrmAvailable && n <= 25) {
            try {
                return osrmTableMatrix(locs);
            } catch (Exception e) {
                log.warn("OSRM table API failed, computing pairwise: {}", e.getMessage());
            }
        }

        // Fallback: pairwise
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i != j) dist[i][j] = roadDistance(locs[i], locs[j]);
            }
        }
        return dist;
    }

    /**
     * Total distance of a circular route.
     */
    public double routeCost(int[] route, double[][] dist) {
        double total = 0;
        int n = route.length;
        for (int i = 0; i < n; i++)
            total += dist[route[i]][route[(i + 1) % n]];
        return total;
    }

    // \u2500\u2500 OSRM \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500

    /**
     * Single OSRM route call: returns driving distance in km.
     */
    private double osrmDistance(Location a, Location b) throws Exception {
        String coords = a.getLon() + "," + a.getLat() + ";" + b.getLon() + "," + b.getLat();
        String url    = osrmBase + "/route/v1/driving/" + coords + "?overview=false";

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", "QuantumRouteOptimizer/2.0")
                .GET().build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        JSONObject json = new JSONObject(resp.body());

        if (!"Ok".equals(json.optString("code")))
            throw new RuntimeException("OSRM error: " + json.optString("code"));

        return json.getJSONArray("routes")
                   .getJSONObject(0)
                   .getDouble("distance") / 1000.0;
    }

    /**
     * OSRM Table API: get full distance matrix in one HTTP call.
     * Much faster than n\u00b2 individual calls.
     */
    private double[][] osrmTableMatrix(Location[] locs) throws Exception {
        int n = locs.length;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append(";");
            sb.append(locs[i].getLon()).append(",").append(locs[i].getLat());
        }
        String url = osrmBase + "/table/v1/driving/" + sb + "?annotations=distance";

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", "QuantumRouteOptimizer/2.0")
                .GET().build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        JSONObject json = new JSONObject(resp.body());

        if (!"Ok".equals(json.optString("code")))
            throw new RuntimeException("OSRM table error: " + json.optString("code"));

        JSONArray table = json.getJSONArray("distances");
        double[][] dist = new double[n][n];

        for (int i = 0; i < n; i++) {
            JSONArray row = table.getJSONArray(i);
            for (int j = 0; j < n; j++) {
                dist[i][j] = row.isNull(j) ? haversine(locs[i], locs[j])
                             : row.getDouble(j) / 1000.0;  // meters \u2192 km
            }
        }

        log.info("OSRM table matrix computed for {} locations", n);
        osrmAvailable = true;
        return dist;
    }

    // \u2500\u2500 Haversine \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500

    public double haversine(Location a, Location b) {
        return haversine(a.getLat(), a.getLon(), b.getLat(), b.getLon());
    }

    public double haversine(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1))
                 * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
