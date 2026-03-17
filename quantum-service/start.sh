#!/bin/bash
# QuantumNav — Start QAOA Quantum Microservice
# Run this FIRST before starting Spring Boot

echo "============================================"
echo "  QuantumNav QAOA Quantum Microservice"
echo "  Installing dependencies..."
echo "============================================"

cd "$(dirname "$0")"

# Install Python deps
pip install -r requirements.txt

echo ""
echo "============================================"
echo "  Starting QAOA service on port 5001..."
echo "  Real Quantum Circuits — Qiskit Aer"
echo "============================================"

python qaoa_service.py
