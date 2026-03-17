package com.quantum.service;

import com.quantum.model.Location;
import org.json.JSONArray;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Free geocoding using OpenStreetMap Nominatim.
 * Works for ANY place: temple, street, city, market, landmark.
 * No API key required.
 *
 * Rate limit: 1 request/second (Nominatim policy).
 */
@Service
public class GeocodingService {

    private static final Logger log = LoggerFactory.getLogger(GeocodingService.class);
    private static final String NOMINATIM = "https://nominatim.openstreetmap.org/search";

    @Value("${geocoding.delay.ms:1000}")
    private long delayMs;

    @Value("${geocoding.user-agent:QuantumRouteOptimizer/2.0}")
    private String userAgent;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /**
     * Geocode a single place name \u2192 Location with lat/lon.
     */
    public Location geocode(String place) {
        String encoded = URLEncoder.encode(place, StandardCharsets.UTF_8);
        String url = NOMINATIM + "?q=" + encoded + "&format=json&limit=1&addressdetails=1";

        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", userAgent)
                    .header("Accept", "application/json")
                    .GET().build();

            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            String body = resp.body();

            if (body == null || body.trim().equals("[]")) {
                log.warn("Not found: {}", place);
                return notFound(place);
            }

            JSONArray arr = new JSONArray(body);
            if (arr.isEmpty()) return notFound(place);

            JSONObject obj = arr.getJSONObject(0);
            double lat         = obj.getDouble("lat");
            double lon         = obj.getDouble("lon");
            String displayName = obj.optString("display_name", place);

            log.info("Geocoded: {} \u2192 ({:.4f}, {:.4f})", place, lat, lon);
            return new Location(place, displayName, lat, lon, true);

        } catch (Exception e) {
            log.error("Geocoding error for '{}': {}", place, e.getMessage());
            return notFound(place);
        }
    }

    /**
     * Geocode a list of places with 1-second rate limiting.
     */
    public List<Location> geocodeAll(List<String> places) {
        List<Location> results = new ArrayList<>();
        for (int i = 0; i < places.size(); i++) {
            results.add(geocode(places.get(i)));
            if (i < places.size() - 1) {
                try { Thread.sleep(delayMs); } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
        return results;
    }

    private Location notFound(String name) {
        Location l = new Location();
        l.setName(name);
        l.setDisplayName(name);
        l.setFound(false);
        return l;
    }
}
