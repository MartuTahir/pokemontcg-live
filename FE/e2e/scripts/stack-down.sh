#!/usr/bin/env bash
#
# Tears down whatever stack-up.sh started for the E2E run (#73). Safe anytime:
# it only stops the API process this tooling launched (recorded PID) and the
# project's Postgres container, so a stack the developer started by other means
# is left for them to manage.
set -uo pipefail

CONTAINER="pokemon-tcg-db"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
RUNTIME_DIR="$SCRIPT_DIR/../.runtime"

log() { echo "[e2e:stack-down] $*"; }

# API: only kill the process we started (PID file written by stack-up.sh).
if [ -f "$RUNTIME_DIR/be.pid" ]; then
  PID="$(cat "$RUNTIME_DIR/be.pid")"
  if kill -0 "$PID" 2>/dev/null; then
    log "Deteniendo API (PID $PID)…"
    # Started with setsid → its own process group; kill the whole group.
    kill -- "-$PID" 2>/dev/null || kill "$PID" 2>/dev/null || true
  fi
  rm -f "$RUNTIME_DIR/be.pid"
else
  log "No levantamos la API nosotros (sin PID registrado): no la toco."
fi

# Postgres container.
ENGINE=""
command -v podman >/dev/null 2>&1 && ENGINE=podman
[ -z "$ENGINE" ] && command -v docker >/dev/null 2>&1 && ENGINE=docker
if [ -n "$ENGINE" ] && "$ENGINE" ps --format '{{.Names}}' | grep -qx "$CONTAINER"; then
  log "Deteniendo Postgres ($CONTAINER)…"
  "$ENGINE" stop "$CONTAINER" >/dev/null 2>&1 || true
fi

log "Listo."
