package com.quantum;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * ============================================================
 *  Quantum-Inspired Multi-Location Route Optimization System
 *  Algorithm : Simulated Quantum Annealing (SQA)
 *              Suzuki-Trotter Decomposition
 *  Distance  : OSRM real road routing (free)
 *  Geocoding : OpenStreetMap Nominatim (free)
 *  Map       : Leaflet + CartoDB Dark (free)
 * ============================================================
 */
@SpringBootApplication
public class QuantumRouteApplication {

    public static void main(String[] args) {
        System.out.println("[QAOA] Quantum Route Optimizer starting...");
        SpringApplication.run(QuantumRouteApplication.class, args);
        System.out.println("[OK] Server ready at http://localhost:8081");
        System.out.println("[WEB] Open frontend/index.html in your browser");
    }
}
