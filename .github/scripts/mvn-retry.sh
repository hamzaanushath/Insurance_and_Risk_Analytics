#!/usr/bin/env bash
# Maven Central answers 429 when several jobs resolve the same parent POM together.
# Retry only that response. A test or compile failure still stops the job.
set -uo pipefail

attempt=1
max=5
while true; do
  log=$(mktemp)
  if mvn "$@" >"$log" 2>&1; then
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
  wait_seconds=$((attempt * 20))
  echo "Maven Central returned 429. Waiting ${wait_seconds}s before attempt $((attempt + 1)) of ${max}."
  sleep "$wait_seconds"
  attempt=$((attempt + 1))
done
