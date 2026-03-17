package com.quantum.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public class RouteResponse {

    @JsonProperty("success")             private boolean success;
    @JsonProperty("orderedRoute")        private List<Location> orderedRoute;
    @JsonProperty("totalDistanceKm")     private double totalDistanceKm;
    @JsonProperty("exactDistanceKm")     private Double exactDistanceKm;
    @JsonProperty("optimalityGapPercent")private Double optimalityGapPercent;
    @JsonProperty("segments")           private List<Segment> segments;
    @JsonProperty("algorithm")          private AlgorithmInfo algorithm;
    @JsonProperty("quantumInfo")        private QuantumInfo quantumInfo;
    @JsonProperty("evolutionLog")       private List<EvolutionPoint> evolutionLog;
    @JsonProperty("notFoundPlaces")     private List<String> notFoundPlaces;
    @JsonProperty("error")              private String error;

    // ── Segment ──────────────────────────────────────────────────
    public static class Segment {
        @JsonProperty("from")       public String  from;
        @JsonProperty("to")         public String  to;
        @JsonProperty("distanceKm") public double  distanceKm;
        @JsonProperty("isRoadDist") public boolean isRoadDist;
        public Segment(String from, String to, double distanceKm, boolean isRoadDist) {
            this.from=from; this.to=to; this.distanceKm=distanceKm; this.isRoadDist=isRoadDist;
        }
    }

    // ── AlgorithmInfo ────────────────────────────────────────────
    public static class AlgorithmInfo {
        @JsonProperty("name")          public String name;
        @JsonProperty("trotterSlices") public int    trotterSlices;
        @JsonProperty("steps")         public int    steps;
        @JsonProperty("timeMs")        public long   timeMs;
        @JsonProperty("distanceType")  public String distanceType;
        public AlgorithmInfo(String name, int trotterSlices, int steps, long timeMs, String distanceType) {
            this.name=name; this.trotterSlices=trotterSlices; this.steps=steps;
            this.timeMs=timeMs; this.distanceType=distanceType;
        }
    }

    // ── QuantumInfo — NEW: real quantum circuit metadata ─────────
    public static class QuantumInfo {
        @JsonProperty("usedQuantum")    public boolean usedQuantum;
        @JsonProperty("nQubits")        public int     nQubits;
        @JsonProperty("circuitDepth")   public int     circuitDepth;
        @JsonProperty("pLayers")        public int     pLayers;
        @JsonProperty("gateCounts")     public Map<String,Integer> gateCounts;
        @JsonProperty("backend")        public String  backend;
        @JsonProperty("algorithmType")  public String  algorithmType;
        public QuantumInfo(boolean usedQuantum, int nQubits, int circuitDepth,
                           int pLayers, Map<String,Integer> gateCounts,
                           String backend, String algorithmType) {
            this.usedQuantum=usedQuantum; this.nQubits=nQubits; this.circuitDepth=circuitDepth;
            this.pLayers=pLayers; this.gateCounts=gateCounts;
            this.backend=backend; this.algorithmType=algorithmType;
        }
    }

    // ── EvolutionPoint ───────────────────────────────────────────
    public static class EvolutionPoint {
        @JsonProperty("step")              public int    step;
        @JsonProperty("bestCost")          public double bestCost;
        @JsonProperty("avgCost")           public double avgCost;
        @JsonProperty("temperature")       public double temperature;
        @JsonProperty("quantumField")      public double quantumField;
        @JsonProperty("tunnelingStrength") public double tunnelingStrength;
        public EvolutionPoint(int step, double bestCost, double avgCost,
                              double temperature, double quantumField, double tunnelingStrength) {
            this.step=step; this.bestCost=bestCost; this.avgCost=avgCost;
            this.temperature=temperature; this.quantumField=quantumField;
            this.tunnelingStrength=tunnelingStrength;
        }
    }

    // ── Getters & Setters ─────────────────────────────────────────
    public boolean isSuccess()                               { return success; }
    public void    setSuccess(boolean s)                     { this.success=s; }
    public List<Location> getOrderedRoute()                  { return orderedRoute; }
    public void           setOrderedRoute(List<Location> r)  { this.orderedRoute=r; }
    public double getTotalDistanceKm()                       { return totalDistanceKm; }
    public void   setTotalDistanceKm(double d)               { this.totalDistanceKm=d; }
    public Double getExactDistanceKm()                       { return exactDistanceKm; }
    public void   setExactDistanceKm(Double d)               { this.exactDistanceKm=d; }
    public Double getOptimalityGapPercent()                  { return optimalityGapPercent; }
    public void   setOptimalityGapPercent(Double g)          { this.optimalityGapPercent=g; }
    public List<Segment> getSegments()                       { return segments; }
    public void          setSegments(List<Segment> s)        { this.segments=s; }
    public AlgorithmInfo getAlgorithm()                      { return algorithm; }
    public void          setAlgorithm(AlgorithmInfo a)       { this.algorithm=a; }
    public QuantumInfo   getQuantumInfo()                    { return quantumInfo; }
    public void          setQuantumInfo(QuantumInfo q)       { this.quantumInfo=q; }
    public List<EvolutionPoint> getEvolutionLog()            { return evolutionLog; }
    public void setEvolutionLog(List<EvolutionPoint> l)      { this.evolutionLog=l; }
    public List<String> getNotFoundPlaces()                  { return notFoundPlaces; }
    public void         setNotFoundPlaces(List<String> l)    { this.notFoundPlaces=l; }
    public String getError()                                  { return error; }
    public void   setError(String e)                          { this.error=e; }
}
