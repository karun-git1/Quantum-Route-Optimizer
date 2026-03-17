# QuantumNav v3.0 — TRUE Quantum Route Optimizer
## QAOA + Qiskit + Spring Boot + OpenStreetMap

---

## What makes this a TRUE Quantum Project

| Component | Technology | What it does |
|---|---|---|
| **QAOA** | Qiskit + Qiskit-Aer | Real quantum circuit with H, RZZ, RX gates |
| **Superposition** | Hadamard gates | Explores ALL possible routes simultaneously |
| **Entanglement** | CNOT + RZZ gates | Quantum correlations between route choices |
| **Optimization** | COBYLA optimizer | Tunes quantum circuit parameters γ and β |
| **Simulator** | Qiskit Aer Statevector | Exact quantum state simulation on CPU |

---

## Project Structure

```
QuantumNav-v3/
├── quantum-service/          ← Python QAOA Quantum Microservice
│   ├── qaoa_service.py       ← REAL quantum circuit (Qiskit)
│   ├── requirements.txt
│   └── start.sh
│
├── backend/                  ← Java Spring Boot REST API
│   ├── pom.xml
│   └── src/main/java/com/quantum/
│       ├── controller/RouteController.java   ← Calls QAOA or SQA fallback
│       ├── service/
│       │   ├── QAOAService.java              ← Bridge to Python service
│       │   ├── QuantumTSPService.java        ← SQA classical fallback
│       │   ├── GeocodingService.java         ← Nominatim geocoding
│       │   └── DistanceService.java          ← OSRM real road distances
│       └── model/
│           └── RouteResponse.java            ← Includes QuantumInfo
│
└── frontend/
    └── index.html            ← OSM tile map + navigation UI
```

---

## How QAOA Works (The Actual Quantum Algorithm)

### Step 1 — Encode TSP as QUBO
```
N cities → N² binary variables x[i][j]
x[i][j] = 1 if city i is visited at position j

Cost: minimize Σ dist[i][k] * x[i][j] * x[k][j+1]
Constraints: each city visited once, each position filled once
```

### Step 2 — Build Quantum Circuit
```
For 3 cities = 9 qubits:

|0⟩─[H]─[Rz(γ)]─[CNOT]─[Rz(γ)]─[CNOT]─[Rx(β)]─ M
|0⟩─[H]─[Rz(γ)]─[CNOT]─[Rz(γ)]─[CNOT]─[Rx(β)]─ M
...×9 qubits

H    = superposition (explore all routes at once)
RZZ  = entanglement (quantum distance cost)
Rx   = mixer (quantum tunneling between solutions)
```

### Step 3 — Classical-Quantum Loop
```
Classical optimizer (COBYLA) tunes γ, β parameters
→ Run quantum circuit
→ Measure energy ⟨ψ|H|ψ⟩
→ Adjust parameters
→ Repeat ~60 iterations
→ Final run with 2048 shots
→ Decode best valid route from measurement
```

---

## Setup & Run

### Step 1 — Start Quantum Service (Python)
```bash
cd quantum-service
pip install -r requirements.txt
python qaoa_service.py

# Output:
# QuantumNav QAOA Microservice
# Real Quantum Circuit — Qiskit Aer Simulator
# Listening on http://localhost:5001
```

### Step 2 — Start Spring Boot Backend
```bash
cd backend
mvn spring-boot:run

# Output:
# Quantum Route Optimizer v3.0
# QAOA service: UP — TRUE quantum QAOA active
# Listening on http://localhost:8080
```

### Step 3 — Start Frontend
```bash
cd frontend
python -m http.server 3000
# Open http://localhost:3000
```

---

## Algorithm Selection Logic

```
n ≤ 10 AND quantum-service running  →  QAOA (TRUE quantum, Qiskit)
n > 10  OR  quantum-service offline  →  SQA  (classical fallback)
```

The frontend shows a green "⚛ TRUE QUANTUM CIRCUIT RUNNING" badge
and displays: qubits used, circuit depth, gate counts (H/CX/Rz/Rx).

---

## Limitations (Honest)

- QAOA on a **simulator** (not real quantum hardware)
  - To use real IBM quantum hardware: get free account at quantum.ibm.com
    and replace AerSimulator with QiskitRuntimeService
- Reliable for **n ≤ 5** cities (full QAOA)
- **n = 6-10**: hybrid QAOA+greedy (QAOA solves 4-city core)
- **n > 10**: classical SQA fallback
- Quantum advantage over classical is NOT proven for TSP yet —
  this is exactly the algorithm researchers use to study that question

---

## API Reference

```
GET  http://localhost:5001/health          → QAOA service status
POST http://localhost:5001/qaoa/solve      → Run quantum circuit

POST http://localhost:8080/api/route/optimize  → Full pipeline
GET  http://localhost:8080/api/route/health    → System status
```
