#!/usr/bin/env bash
# Downloads go through the Google mirror of Maven Central. A 429 is retried.
# A test or compile failure still stops the job.
set -uo pipefail

settings="$(cd "$(dirname "$0")/.." && pwd)/maven-settings.xml"
attempt=1
max=6
while true; do
  log=$(mktemp)
  if mvn -s "$settings" "$@" >"$log" 2>&1; then
    cat "$log"
    rm -f "$log"
    exit 0
  fi
  cat "$log"
  if ! grep -q "status code: 429" "$log" || [ "$attempt" -ge "$max" ]; then
    rm -f "$log"
    exit 1
  fi
  rm -f "$log"
  wait_seconds=$((attempt * 30))
  echo "Dependency download was rate limited. Waiting ${wait_seconds}s before attempt $((attempt + 1)) of ${max}."
  sleep "$wait_seconds"
  attempt=$((attempt + 1))
done
