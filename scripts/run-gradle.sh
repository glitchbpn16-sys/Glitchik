#!/usr/bin/env bash
# Run gradle with retries on transient dependency-resolution/network failures.
# Usage: run-gradle.sh <logfile> <gradle-args...>
# On real failure, emits GitHub error annotations via scripts/ci-failures.py.
set -u
log="$1"
shift
attempt=1
while :; do
  if gradle --no-daemon --stacktrace "$@" > "$log" 2>&1; then
    tail -5 "$log"
    exit 0
  fi
  if [ "$attempt" -lt 3 ] && grep -qE "was not found in any of the following|Could not resolve|Could not GET|Could not HEAD|Connection reset|Bad Gateway|Service Unavailable|Read timed out|Connect timed out|Received status code" "$log"; then
    attempt=$((attempt + 1))
    echo "transient resolution/network failure; retrying (attempt $attempt)..."
    sleep 20
    continue
  fi
  grep -E "^(e: |.*FAILED|.*error:|FAILURE)" "$log" | head -30 || true
  python3 scripts/ci-failures.py "$log" || true
  tail -40 "$log" || true
  exit 1
done
