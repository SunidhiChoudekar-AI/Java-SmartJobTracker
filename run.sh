#!/bin/bash
# ─────────────────────────────────────────────
#  Smart Job Tracker — Build & Run Script
# ─────────────────────────────────────────────

echo ""
echo "================================================="
echo "  Smart Job Tracker — Build & Run"
echo "================================================="

# Check Java
if ! command -v java &> /dev/null; then
  echo "[ERROR] Java not found. Please install JDK 17+."
  exit 1
fi

JAVA_VER=$(java -version 2>&1 | head -1 | awk -F'"' '{print $2}' | cut -d'.' -f1)
echo "[INFO] Java version: $JAVA_VER"
if [ "$JAVA_VER" -lt 17 ]; then
  echo "[ERROR] Java 17+ required. Found Java $JAVA_VER."
  exit 1
fi

# Check Maven
if ! command -v mvn &> /dev/null; then
  echo "[ERROR] Maven not found. Please install Apache Maven."
  echo "  sudo apt install maven   (Ubuntu/Debian)"
  echo "  brew install maven       (macOS)"
  exit 1
fi

echo "[INFO] Building project..."
mvn clean package -q

if [ $? -ne 0 ]; then
  echo "[ERROR] Build failed. Check output above."
  exit 1
fi

echo "[INFO] Build successful!"
echo "[INFO] Starting server. Preferred URL: http://localhost:${PORT:-8080}"
echo ""

java -jar target/smart-job-tracker-1.0.jar
