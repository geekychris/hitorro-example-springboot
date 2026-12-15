#!/usr/bin/env bash
# Runs the HiTorro runtime locally with the DMS REST API on, an H2 database in ./data, and the `local` profile:
# the first start creates a DMS admin user, a default file store in ./data/files and an API token in
# ~/.hitorro/dms-local-token (mode 600).
#
#   ./run-local.sh [--build] [extra Spring Boot args, e.g. --server.port=8091]
#
#   HT_BIN   a hitorro-all checkout (its config/ and data/); default: the parent directory, as run.sh assumes
#   HT_HOME  runtime home (logs, caches); default: ./hthome
#
# Then:  TOKEN=$(cat ~/.hitorro/dms-local-token)
#        curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/objects
#        OpenAPI: http://localhost:8080/api-docs/dms-v1  (public, no token needed)
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HT_BIN="${HT_BIN:-$(cd "$DIR/.." && pwd)}"
HT_HOME="${HT_HOME:-$DIR/hthome}"
[ -d "$HT_BIN/config" ] || { echo "HT_BIN=$HT_BIN has no config/; point HT_BIN at a hitorro-all checkout" >&2; exit 1; }
mkdir -p "$HT_HOME"
JAR=$(ls "$DIR"/target/hitorro-example-springboot-*.jar 2>/dev/null | grep -v sources | head -1 || true)
if [ -z "$JAR" ] || [ "${1:-}" = "--build" ]; then
    [ "${1:-}" = "--build" ] && shift
    (cd "$DIR" && mvn -B -q -s settings.xml -DskipTests package)
    JAR=$(ls "$DIR"/target/hitorro-example-springboot-*.jar | grep -v sources | head -1)
fi
cd "$DIR"
exec java -server -DHT_BIN="$HT_BIN" -DHT_HOME="$HT_HOME" -Xmx2g --add-opens java.base/java.lang=ALL-UNNAMED \
    -jar "$JAR" --spring.profiles.active=local --hitorro.ht-bin="$HT_BIN" --hitorro.ht-home="$HT_HOME" "$@"
