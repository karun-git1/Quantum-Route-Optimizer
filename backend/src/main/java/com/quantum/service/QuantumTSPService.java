package com.quantum.service;

import com.quantum.model.Location;
import com.quantum.model.RouteResponse.EvolutionPoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.IntStream;

/**
 * \u2554\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2557
 *  QUANTUM-INSPIRED TSP SOLVER
 *  Algorithm : Simulated Quantum Annealing (SQA)
 *              Suzuki-Trotter Decomposition
 * \u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550
 *
 *  Why quantum-inspired?
 *  \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
 *  Classical Simulated Annealing (SA) can only escape energy
 *  barriers by going OVER them (thermal fluctuations).
 *
 *  SQA adds a TRANSVERSE FIELD \u0393 which simulates quantum
 *  tunneling \u2014 the ability to pass THROUGH barriers.
 *  This is the same physical principle used in D-Wave machines.
 *
 *  Suzuki-Trotter decomposition:
 *  \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
 *  We simulate the quantum system using N_TROTTER parallel
 *  "replicas" (Trotter slices). Each replica is a classical
 *  copy of the route. The replicas interact via a quantum
 *  coupling term J_perp, sharing information like entangled
 *  quantum states.
 *
 *  Annealing schedule:
 *  \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
 *  T  : 100 \u2192 0.01  (classical temperature, controls thermal noise)
 *  \u0393  : 3.0 \u2192 0.01  (quantum transverse field, controls tunneling)
 *
 *  Both decay exponentially. As \u0393 \u2192 0, quantum tunneling stops
 *  and all replicas converge to the optimal solution.
 *
 *  Move operators:
 *  \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
 *  2-opt  : reverse a segment of the route (60% probability)
 *  Or-opt : relocate a single city (40% probability)
 *  2-opt full : greedy post-processing refinement
 * \u255a\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u2550\u255d
 */
@Service
public class QuantumTSPService {

    private static final Logger log = LoggerFactory.getLogger(QuantumTSPService.class);
    private final Random rnd = new Random();

    // \u2500\u2500 Result container \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500
    public static class SQAResult {
        public final int[]               bestRoute;
        public final double              bestCost;
        public final List<EvolutionPoint> evolutionLog;
        public final int                 trotterSlices;
        public final int                 steps;

        public SQAResult(int[] bestRoute, double bestCost,
                         List<EvolutionPoint> evolutionLog,
                         int trotterSlices, int steps) {
            this.bestRoute     = bestRoute;
            this.bestCost      = bestCost;
            this.evolutionLog  = evolutionLog;
            this.trotterSlices = trotterSlices;
            this.steps         = steps;
        }
    }

    // \u2500\u2500 Entry point \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500

    public SQAResult solve(Location[] locations, double[][] dist) {
        int n        = locations.length;
        int trotter  = Math.min(16, Math.max(4, n * 2));   // 4\u201316 replicas
        int steps    = Math.max(3000, n * 500);            // scale with problem size

        log.info("SQA starting: n={} locations, {} Trotter slices, {} steps", n, trotter, steps);
        return runSQA(dist, n, trotter, steps);
    }

    // \u2500\u2500 Core SQA Algorithm \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500

    private SQAResult runSQA(double[][] dist, int n, int P, int maxSteps) {

        // \u2500\u2500 Step 1: Initialize P Trotter replicas \u2500\u2500
        int[][] replicas    = new int[P][n];
        double[] repCosts   = new double[P];

        for (int k = 0; k < P; k++) {
            replicas[k]  = randomRoute(n);
            repCosts[k]  = routeCost(replicas[k], dist);
        }

        // \u2500\u2500 Step 2: Track global best \u2500\u2500
        int    bestIdx   = argMin(repCosts);
        int[]  bestRoute = replicas[bestIdx].clone();
        double bestCost  = repCosts[bestIdx];

        // \u2500\u2500 Step 3: Annealing parameters \u2500\u2500
        final double T_START = 100.0,  T_END = 0.01;  // classical temperature
        final double G_START = 3.0,    G_END = 0.01;  // quantum transverse field \u0393

        List<EvolutionPoint> log_ev = new ArrayList<>();
        int logInterval = maxSteps / 25;

        // \u2500\u2500 Step 4: Main SQA loop \u2500\u2500
        for (int step = 0; step < maxSteps; step++) {

            double progress = (double) step / maxSteps;

            // Exponential annealing schedules
            double T = T_START * Math.pow(T_END / T_START, progress);
            double G = G_START * Math.pow(G_END / G_START, progress);

            // Quantum coupling between adjacent Trotter slices
            // J_perp = -(T/2) * ln( tanh( \u0393 / (P*T) ) )
            double ratio  = G / (P * T + 1e-12);
            double jPerp  = 0.0;
            if (ratio > 1e-10 && ratio < 500) {
                double th = Math.tanh(ratio);
                if (th > 1e-10) jPerp = -(T / 2.0) * Math.log(th);
            }

            // Update each replica
            for (int k = 0; k < P; k++) {

                // Propose a neighbor move
                int[] candidate = (rnd.nextDouble() < 0.6)
                        ? twoOptMove(replicas[k], n)
                        : orOptMove(replicas[k], n);

                double newCost    = routeCost(candidate, dist);
                double deltaClass = newCost - repCosts[k];

                // Quantum coupling energy with neighboring replicas (ring topology)
                int kPrev = (k - 1 + P) % P;
                int kNext = (k + 1) % P;
                double overlapPrev = overlap(replicas[k], replicas[kPrev], n);
                double overlapNext = overlap(replicas[k], replicas[kNext], n);
                double deltaQ = jPerp * (overlapPrev + overlapNext - 2.0);

                double deltaTotal = deltaClass + deltaQ;

                // Quantum-enhanced Metropolis acceptance
                boolean accept = (deltaTotal < 0)
                        || (rnd.nextDouble() < Math.exp(-deltaTotal / (T + 1e-12)));

                if (accept) {
                    replicas[k] = candidate;
                    repCosts[k] = newCost;
                    if (newCost < bestCost) {
                        bestCost  = newCost;
                        bestRoute = replicas[k].clone();
                    }
                }
            }

            // Log quantum evolution for frontend chart
            if (step % logInterval == 0) {
                double avgCost = Arrays.stream(repCosts).average().orElse(0);
                log_ev.add(new EvolutionPoint(
                        step,
                        round2(bestCost),
                        round2(avgCost),
                        round4(T),
                        round4(G),
                        round4(Math.abs(jPerp))
                ));
            }
        }

        // \u2500\u2500 Step 5: Post-process with full 2-opt \u2500\u2500
        bestRoute = twoOptFull(bestRoute, dist);
        bestCost  = routeCost(bestRoute, dist);

        log.info("SQA complete. Best cost = {:.2f} km", bestCost);
        return new SQAResult(bestRoute, bestCost, log_ev, P, maxSteps);
    }

    // \u2500\u2500 Exact Solver (brute-force for n \u2264 8) \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500

    /**
     * Exact TSP via permutation enumeration.
     * Only feasible for n \u2264 8 (40320 permutations max).
     * Used to validate quantum algorithm quality.
     */
    public Double exactTSPCost(double[][] dist, int n) {
        if (n > 8) return null;
        Integer[] rest = IntStream.rangeClosed(1, n - 1)
                .boxed().toArray(Integer[]::new);
        double[] best = { Double.MAX_VALUE };
        permute(rest, 0, perm -> {
            int[] route = new int[n];
            route[0] = 0;
            for (int i = 0; i < perm.length; i++) route[i + 1] = perm[i];
            double cost = routeCost(route, dist);
            if (cost < best[0]) best[0] = cost;
        });
        return best[0];
    }

    // \u2500\u2500 Move Operators \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500

    /** 2-opt: reverse segment [i..j] */
    private int[] twoOptMove(int[] route, int n) {
        int[] r = route.clone();
        int i = 1 + rnd.nextInt(n - 2);
        int j = i + 1 + rnd.nextInt(n - i - 1);
        while (i < j) { int t = r[i]; r[i] = r[j]; r[j] = t; i++; j--; }
        return r;
    }

    /** Or-opt: move one city to a random new position */
    private int[] orOptMove(int[] route, int n) {
        List<Integer> list = new ArrayList<>();
        for (int x : route) list.add(x);
        int i    = 1 + rnd.nextInt(n - 1);   // keep origin at 0
        int city = list.remove(i);
        int pos  = 1 + rnd.nextInt(n - 1);
        list.add(pos, city);
        int[] r = new int[n];
        for (int k = 0; k < n; k++) r[k] = list.get(k);
        return r;
    }

    /** Full greedy 2-opt: keep improving until no gain */
    private int[] twoOptFull(int[] route, double[][] dist) {
        int n    = route.length;
        int[] best = route.clone();
        double bestC = routeCost(best, dist);
        boolean improved = true;
        while (improved) {
            improved = false;
            for (int i = 1; i < n - 1; i++) {
                for (int j = i + 1; j < n; j++) {
                    int[] r = best.clone();
                    int a = i, b = j;
                    while (a < b) { int t = r[a]; r[a] = r[b]; r[b] = t; a++; b--; }
                    double c = routeCost(r, dist);
                    if (c < bestC - 1e-6) { best = r; bestC = c; improved = true; }
                }
            }
        }
        return best;
    }

    // \u2500\u2500 Utilities \u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500

    private int[] randomRoute(int n) {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(i);
        Collections.shuffle(list);
        return list.stream().mapToInt(Integer::intValue).toArray();
    }

    private double routeCost(int[] route, double[][] dist) {
        double sum = 0;
        int n = route.length;
        for (int i = 0; i < n; i++)
            sum += dist[route[i]][route[(i + 1) % n]];
        return sum;
    }

    private double overlap(int[] a, int[] b, int n) {
        int same = 0;
        for (int i = 0; i < n; i++) if (a[i] == b[i]) same++;
        return (double) same / n;
    }

    private int argMin(double[] arr) {
        int best = 0;
        for (int i = 1; i < arr.length; i++) if (arr[i] < arr[best]) best = i;
        return best;
    }

    private double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private double round4(double v) { return Math.round(v * 10000.0) / 10000.0; }

    @FunctionalInterface
    interface PermConsumer { void accept(int[] perm); }

    private void permute(Integer[] arr, int start, PermConsumer consumer) {
        if (start == arr.length) {
            consumer.accept(Arrays.stream(arr).mapToInt(Integer::intValue).toArray());
            return;
        }
        for (int i = start; i < arr.length; i++) {
            Integer tmp = arr[start]; arr[start] = arr[i]; arr[i] = tmp;
            permute(arr, start + 1, consumer);
            tmp = arr[start]; arr[start] = arr[i]; arr[i] = tmp;
        }
    }
}
