#!/usr/bin/env bash
# Compiles the service and runs every test. Produces target/ancestry-service.jar.
set -euo pipefail
cd "$(dirname "$0")"

MVN=./mvnw
[ -x "$MVN" ] || MVN=mvn

"$MVN" clean verify