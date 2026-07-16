#!/usr/bin/env bash
# Starts the service on http://localhost:8080. Run build.sh first.
set -euo pipefail
cd "$(dirname "$0")"

JAR=target/ancestry-service.jar
if [ ! -f "$JAR" ]; then
  echo "$JAR not found, run ./build.sh first" >&2
  exit 1
fi

exec java -jar "$JAR" "$@"