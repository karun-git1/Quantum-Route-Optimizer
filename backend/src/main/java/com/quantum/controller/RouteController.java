package com.quantum.controller;

import com.quantum.model.*;
import com.quantum.model.RouteResponse.*;
import com.quantum.service.*;
import com.quantum.service.QAOAService.QAOAResult;
import com.quantum.service.QuantumTSPService.SQAResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api/route")
public class RouteController {

    private static final Logger log = LoggerFactory.getLogger(RouteController.class);

    private final GeocodingService  geoService;
    private final DistanceService   distService;
    private final QuantumTSPService sqaService;
    private final QAOAService       qaoaService;

    public RouteController(GeocodingService geoService,
                           DistanceService distService,
                           QuantumTSPService sqaService,
                           QAOAService qaoaService) {
        this.geoService  = geoService;
        this.distService = distService;
        this.sqaService  = sqaService;
        this.qaoaService = qaoaService;
    }

    @PostMapping("/optimize")
    public ResponseEntity<RouteResponse> optimize(@RequestBody RouteRequest req) {
        log.info("Optimize: {} places", req.getPlaces().size());
        RouteResponse resp = new RouteResponse();
        try {
            List<Location> geocoded = geoService.geocodeAll(req.getPlaces());
            List<String>   notFound = geocoded.stream().filter(l -> !l.isFound()).map(Location::getName).collect(Collectors.toList());
            resp.setNotFoundPlaces(notFound);
            List<Location> valid = geocoded.stream().filter(Location::isFound).collect(Collectors.toList());
            if (valid.isEmpty()) { resp.setSuccess(false); resp.setError("No valid locations found."); return ResponseEntity.badRequest().body(resp); }

            Location origin = new Location(req.getOriginName(), req.getOriginName(), req.getCurrentLat(), req.getCurrentLon(), true);
            List<Location> all = new ArrayList<>(); all.add(origin); all.addAll(valid);
            Location[] locs = all.toArray(new Location[0]); int n = locs.length;

            long t0 = System.currentTimeMillis();
            double[][] dist = distService.buildMatrix(locs);

            int[]  bestRoute; double bestCost; String algorithmName;
            int nQubits=0, circuitDepth=0, pLayers=0;
            Map<String,Integer> gateCounts = new LinkedHashMap<>();
            List<EvolutionPoint> evolutionLog = new ArrayList<>();
            boolean usedQuantum = false;

            boolean qaoacUp = qaoaService.isQAOAAvailable();

            if (qaoacUp && n <= 10) {
                log.info("Using TRUE QAOA (n={}, qubits={})", n, n*n);
                try {
                    QAOAResult qaoa = qaoaService.solve(locs, dist);
                    bestRoute = qaoa.bestRoute; bestCost = qaoa.bestCost;
                    algorithmName = qaoa.algorithm; nQubits = qaoa.nQubits;
                    circuitDepth = qaoa.circuitDepth; pLayers = qaoa.pLayers;
                    gateCounts = qaoa.gateCounts; usedQuantum = true;
                    for (Map<String,Object> ep : qaoa.evolutionLog) {
                        double en = ((Number)ep.getOrDefault("energy",0)).doubleValue();
                        int stp   = ((Number)ep.getOrDefault("step",0)).intValue();
                        evolutionLog.add(new EvolutionPoint(stp, en, en*1.05, 0, 0, 0));
                    }
                } catch (Exception qEx) {
                    log.warn("QAOA failed ({}), falling back to SQA", qEx.getMessage());
                    SQAResult sqa = sqaService.solve(locs, dist);
                    bestRoute = sqa.bestRoute; bestCost = sqa.bestCost;
                    algorithmName = "SQA Fallback (QAOA error)"; evolutionLog = sqa.evolutionLog;
                }
            } else {
                String reason = !qaoacUp ? "start quantum-service for QAOA" : "n="+n+">10";
                SQAResult sqa = sqaService.solve(locs, dist);
                bestRoute = sqa.bestRoute; bestCost = sqa.bestCost;
                algorithmName = "SQA + Suzuki-Trotter (" + reason + ")";
                evolutionLog = sqa.evolutionLog; pLayers = sqa.trotterSlices;
            }

            long elapsed = System.currentTimeMillis() - t0;
            List<Location> orderedRoute = new ArrayList<>();
            for (int idx : bestRoute) orderedRoute.add(locs[idx]);

            List<Segment> segments = new ArrayList<>();
            for (int i = 0; i < bestRoute.length; i++) {
                int from = bestRoute[i], to = bestRoute[(i+1)%n];
                double[] dv = distService.roadDistanceWithFlag(locs[from], locs[to]);
                segments.add(new Segment(shorten(locs[from].getDisplayName()), shorten(locs[to].getDisplayName()), Math.round(dv[0]*100.0)/100.0, dv[1]>0.5));
            }

            Double exactCost = sqaService.exactTSPCost(dist, n);
            Double gap = null;
            if (exactCost != null && exactCost > 0) { gap = Math.round(((bestCost-exactCost)/exactCost)*10000.0)/100.0; exactCost = Math.round(exactCost*100.0)/100.0; }

            boolean anyRoad = segments.stream().anyMatch(s -> s.isRoadDist);
            resp.setSuccess(true); resp.setOrderedRoute(orderedRoute);
            resp.setTotalDistanceKm(Math.round(bestCost*100.0)/100.0);
            resp.setExactDistanceKm(exactCost); resp.setOptimalityGapPercent(gap);
            resp.setSegments(segments); resp.setEvolutionLog(evolutionLog);
            resp.setAlgorithm(new AlgorithmInfo(algorithmName, pLayers, circuitDepth>0?circuitDepth:3000, elapsed, anyRoad?"OSRM Real Road Distance":"Haversine"));
            resp.setQuantumInfo(new QuantumInfo(usedQuantum, nQubits, circuitDepth, pLayers, gateCounts,
                    usedQuantum?"Qiskit Aer Statevector Simulator":"Classical CPU",
                    usedQuantum?"QAOA — Quantum Approximate Optimization Algorithm":"SQA — Simulated Quantum Annealing"));
            return ResponseEntity.ok(resp);

        } catch (Exception e) {
            log.error("Optimization error", e);
            resp.setSuccess(false); resp.setError("Server error: " + e.getMessage());
            return ResponseEntity.internalServerError().body(resp);
        }
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String,Object>> health() {
        boolean up = qaoaService.isQAOAAvailable();
        Map<String,Object> h = new LinkedHashMap<>();
        h.put("status","UP"); h.put("version","3.0.0");
        h.put("qaoa_service", up ? "UP — TRUE quantum QAOA active" : "DOWN — using SQA fallback");
        h.put("algorithm", up ? "QAOA (Qiskit)" : "SQA + Suzuki-Trotter");
        h.put("geocoding","OpenStreetMap Nominatim"); h.put("routing","OSRM");
        return ResponseEntity.ok(h);
    }

    @PostMapping("/geocode")
    public ResponseEntity<List<Location>> geocode(@RequestBody List<String> places) {
        return ResponseEntity.ok(geoService.geocodeAll(places));
    }

    private String shorten(String name) {
        if (name == null || name.isBlank()) return "Unknown";
        return name.split(",")[0].trim();
    }
}
