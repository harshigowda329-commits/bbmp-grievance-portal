#!/bin/bash
# ============================================================================
# BBMP Digital Suggestion Box - Linux / macOS Launcher (Spring Boot Single Runtime)
# ============================================================================

echo "======================================================================="
echo "  DIGITAL SUGGESTION BOX - BBMP CIVIC GOVERNANCE PORTAL"
echo "  Single Application Runtime: Spring Boot (demo profile)"
echo "======================================================================="

# Check Java
if ! command -v java &> /dev/null; then
    echo "[ERROR] Java is not installed or not in PATH. Please install Java 17+."
    exit 1
fi

# Locate Maven
MVN_CMD="mvn"
if ! command -v mvn &> /dev/null; then
    if [ -f "/opt/homebrew/bin/mvn" ]; then
        MVN_CMD="/opt/homebrew/bin/mvn"
    elif [ -f "./backend/mvnw" ]; then
        MVN_CMD="./mvnw"
    else
        echo "[ERROR] Maven is not installed or not in PATH."
        exit 1
    fi
fi

echo "[1/2] Starting Spring Boot Backend on http://localhost:8080..."
echo "  - Citizen Portal:  http://localhost:8080/citizen-login.html"
echo "  - Official Portal: http://localhost:8080/official-login.html"
echo "======================================================================="

# Open browser if available
if command -v xdg-open &> /dev/null; then
    (sleep 4 && xdg-open "http://localhost:8080/citizen-login.html") &
elif command -v open &> /dev/null; then
    (sleep 4 && open "http://localhost:8080/citizen-login.html") &
fi

cd backend && $MVN_CMD spring-boot:run -Dspring-boot.run.profiles=demo
