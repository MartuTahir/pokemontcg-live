#!/usr/bin/env bash
#
# Brings up the backend stack the deck-builder E2E (#73) needs:
#   PostgreSQL (container) + Spring Boot API (:8080) + the xy1 card catalog.
#
# Idempotent: anything already running is reused, so a developer who already has
# the stack up pays nothing. Invoked by Playwright's globalSetup; also runnable
# by hand via `npm run e2e:stack:up`.
set -euo pipefail

API="http://localhost:8080"
CONTAINER="pokemon-tcg-db"
DB_NAME="pokemon_tcg"
DB_USER="pokemon"
DB_PASS="pokemon"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../../.." && pwd)"
BE_DIR="$REPO_ROOT/BE"
RUNTIME_DIR="$SCRIPT_DIR/../.runtime"
mkdir -p "$RUNTIME_DIR"

log() { echo "[e2e:stack-up] $*"; }

# Prefer podman (works rootless); fall back to docker.
ENGINE=""
command -v podman >/dev/null 2>&1 && ENGINE=podman
[ -z "$ENGINE" ] && command -v docker >/dev/null 2>&1 && ENGINE=docker

# 1) PostgreSQL -------------------------------------------------------------
if [ -n "$ENGINE" ]; then
  if "$ENGINE" ps --format '{{.Names}}' | grep -qx "$CONTAINER"; then
    log "Postgres ya está corriendo ($CONTAINER)."
  elif "$ENGINE" ps -a --format '{{.Names}}' | grep -qx "$CONTAINER"; then
    log "Reanudando container Postgres existente."
    "$ENGINE" start "$CONTAINER" >/dev/null
  else
    log "Creando container Postgres ($CONTAINER)."
    "$ENGINE" run -d --name "$CONTAINER" \
      -e POSTGRES_DB="$DB_NAME" -e POSTGRES_USER="$DB_USER" -e POSTGRES_PASSWORD="$DB_PASS" \
      -p 5432:5432 docker.io/library/postgres:16-alpine >/dev/null
  fi
  log "Esperando readiness de Postgres…"
  for _ in $(seq 1 30); do
    "$ENGINE" exec "$CONTAINER" pg_isready -U "$DB_USER" -d "$DB_NAME" >/dev/null 2>&1 && break
    sleep 1
  done
else
  log "Sin podman/docker en PATH: asumo un Postgres externo en localhost:5432."
fi

# 2) Spring Boot API --------------------------------------------------------
if curl -sf "$API/actuator/health" >/dev/null 2>&1; then
  log "API ya responde en $API (reuso)."
else
  log "Arrancando Spring Boot (mvnw spring-boot:run) — puede tardar ~1 min…"
  ( cd "$BE_DIR" && setsid sh mvnw spring-boot:run >"$RUNTIME_DIR/be.log" 2>&1 </dev/null & echo $! >"$RUNTIME_DIR/be.pid" )
  for _ in $(seq 1 90); do
    curl -sf "$API/actuator/health" >/dev/null 2>&1 && break
    sleep 2
  done
  if ! curl -sf "$API/actuator/health" >/dev/null 2>&1; then
    log "ERROR: la API no levantó a tiempo. Log: $RUNTIME_DIR/be.log"
    exit 1
  fi
  log "API arriba."
fi

# 3) Seed the xy1 catalog (idempotent: re-import just skips existing cards) --
seed_token() {
  curl -s -X POST "$API/api/v1/auth/$1" -H 'Content-Type: application/json' \
    -d '{"username":"e2e-seed","password":"e2e-seed-pass-123"}' \
    | sed -n 's/.*"token":"\([^"]*\)".*/\1/p'
}
TOKEN="$(seed_token register)"
[ -z "$TOKEN" ] && TOKEN="$(seed_token login)"

if [ -n "$TOKEN" ]; then
  log "Importando catálogo xy1 (idempotente)…"
  curl -s -X POST "$API/api/v1/admin/cards/import?set=xy1" \
    -H "Authorization: Bearer $TOKEN" >/dev/null 2>&1 || true

  # La importación es ASÍNCRONA: el POST vuelve enseguida pero el catálogo sigue
  # poblándose en background. Sin esperar acá, los tests que arrancan apenas
  # levanta el stack (p. ej. matchmaking, que crea un mazo por API con Pokémon
  # Básicos del catálogo) le ganan la carrera a la importación y ven 0 cartas.
  # Polleamos hasta tener ≥20 Pokémon Básicos (lo que necesita createDeckViaApi)
  # o agotar el timeout. En reuso del stack el catálogo ya está → pasa al toque.
  log "Esperando a que el catálogo xy1 termine de importarse…"
  CATALOG_READY=0
  for _ in $(seq 1 90); do
    TOTAL="$(curl -s "$API/api/v1/cards?set=xy1&type=POKEMON_BASICO&page=1&size=1" \
      -H "Authorization: Bearer $TOKEN" \
      | sed -n 's/.*"total":\([0-9]\{1,\}\).*/\1/p')"
    if [ -n "$TOTAL" ] && [ "$TOTAL" -ge 20 ] 2>/dev/null; then
      CATALOG_READY=1
      break
    fi
    sleep 2
  done
  if [ "$CATALOG_READY" -eq 1 ]; then
    log "Catálogo xy1 listo (${TOTAL} Pokémon Básicos)."
  else
    log "ADVERTENCIA: el catálogo no llegó a ≥20 Pokémon Básicos a tiempo; los tests pueden fallar."
  fi
else
  log "ADVERTENCIA: no obtuve token para sembrar el catálogo (¿auth caído?)."
fi

log "Stack listo."
