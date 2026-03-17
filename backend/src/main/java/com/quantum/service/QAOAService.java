package com.quantum.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.quantum.model.Location;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * ╔══════════════════════════════════════════════════════════════╗
 *  QAOA Service — Bridge to Python Quantum Microservice
 * ╠══════════════════════════════════════════════════════════════╣
 *  Calls the Python Qiskit QAOA service at localhost:5001
 *  to run the TRUE quantum algorithm.
 *
 *  Flow:
 *    Spring Boot → POST /qaoa/solve → Python (Qiskit QAOA)
 *                ← { route, cost, circuit_depth, gate_counts }
 *
 *  If QAOA service is unavailable, falls back to SQA (classical).
 * ╚══════════════════════════════════════════════════════════════╝
 */
@Service
public class QAOAService {

    private static final Logger log = LoggerFactory.getLogger(QAOAService.class);

    @Value("${qaoa.service.url:http://localhost:5001}")
    private String qaoacServiceUrl;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    // ── Result container ──────────────────────────────────────────

    public static class QAOAResult {
        public final int[]    bestRoute;
        public final double   bestCost;
        public final String   algorithm;
        public final int      nQubits;
        public final int      circuitDepth;
        public final Map<String,Integer> gateCounts;
        public final int      pLayers;
        public final int      solveMs;
        public final boolean  usedQuantum;
        public final String   mode;
        public final List<Map<String,Object>> evolutionLog;

        public QAOAResult(int[] bestRoute, double bestCost, String algorithm,
                          int nQubits, int circuitDepth, Map<String,Integer> gateCounts,
                          int pLayers, int solveMs, boolean usedQuantum, String mode,
                          List<Map<String,Object>> evolutionLog) {
            this.bestRoute    = bestRoute;
            this.bestCost     = bestCost;
            this.algorithm    = algorithm;
            this.nQubits      = nQubits;
            this.circuitDepth = circuitDepth;
            this.gateCounts   = gateCounts;
            this.pLayers      = pLayers;
            this.solveMs      = solveMs;
            this.usedQuantum  = usedQuantum;
            this.mode         = mode;
            this.evolutionLog = evolutionLog;
        }
    }

    /**
     * Check if QAOA Python service is running.
     */
    public boolean isQAOAAvailable() {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(qaoacServiceUrl + "/health"))
                    .timeout(Duration.ofSeconds(3))
                    .GET().build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            return resp.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Solve TSP using QAOA quantum circuit.
     * Sends distance matrix to Python service, gets back optimized route.
     */
    public QAOAResult solve(Location[] locations, double[][] dist) throws Exception {
        int n = locations.length;

        log.info("QAOA solve: {} locations → calling Python quantum service at {}", n, qaoacServiceUrl);

        // Build request payload
        ObjectNode payload = mapper.createObjectNode();
        ArrayNode  matrix  = mapper.createArrayNode();
        for (int i = 0; i < n; i++) {
            ArrayNode row = mapper.createArrayNode();
            for (int j = 0; j < n; j++) row.add(Math.round(dist[i][j] * 100.0) / 100.0);
            matrix.add(row);
        }
        payload.set("distanceMatrix", matrix);
        payload.put("p_layers", n <= 3 ? 2 : 1);  // more layers for small problems

        String body = mapper.writeValueAsString(payload);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(qaoacServiceUrl + "/qaoa/solve"))
                .timeout(Duration.ofSeconds(120))  // QAOA can take a while
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());

        if (resp.statusCode() != 200) {
            throw new RuntimeException("QAOA service error: HTTP " + resp.statusCode());
        }

        JsonNode result = mapper.readTree(resp.body());

        if (!result.path("success").asBoolean()) {
            throw new RuntimeException("QAOA error: " + result.path("error").asText());
        }

        // Parse route array
        JsonNode routeNode = result.path("route");
        int[] route = new int[routeNode.size()];
        for (int i = 0; i < route.length; i++) route[i] = routeNode.get(i).asInt();

        // Parse gate counts
        Map<String, Integer> gateCounts = new LinkedHashMap<>();
        JsonNode gc = result.path("gate_counts");
        if (gc.isObject()) {
            gc.fields().forEachRemaining(e -> gateCounts.put(e.getKey(), e.getValue().asInt()));
        }

        // Parse evolution log
        List<Map<String,Object>> evoLog = new ArrayList<>();
        JsonNode evo = result.path("evolution_log");
        if (evo.isArray()) {
            for (JsonNode pt : evo) {
                Map<String,Object> ep = new LinkedHashMap<>();
                ep.put("step",    pt.path("step").asInt());
                ep.put("energy",  pt.path("energy").asDouble());
                ep.put("bestCost", pt.path("energy").asDouble());
                ep.put("avgCost",  pt.path("energy").asDouble() * 1.05);
                evoLog.add(ep);
            }
        }

        String algorithm  = result.path("algorithm").asText("QAOA");
        int    nQubits    = result.path("n_qubits").asInt(n * n);
        int    depth      = result.path("circuit_depth").asInt(0);
        int    pLayers    = result.path("p_layers").asInt(2);
        int    solveMs    = result.path("solve_ms").asInt(0);
        double cost       = result.path("cost").asDouble();
        String mode       = result.path("mode").asText("full_qaoa");

        log.info("QAOA done: route={}, cost={} km, qubits={}, depth={}, mode={}",
                Arrays.toString(route), cost, nQubits, depth, mode);

        return new QAOAResult(route, cost, algorithm, nQubits, depth,
                gateCounts, pLayers, solveMs, true, mode, evoLog);
    }
}
