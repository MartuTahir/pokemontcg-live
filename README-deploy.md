# Pokémon TCG — overlay de deploy a Render

Este branch (`deploy/main`) es un **mirror del repo académico
`2026-P3-BE/tpi-pokemon-2w2-04`** con archivos extra de hosting. Vive solo en
un repo personal y nunca se pushea a `origin` (la fuente de corrección).

## URLs vivas

- **BE (Web Service)**: https://pokemontcg-live.onrender.com
- **FE (Static Site)**: https://pokemontcg-live-murc.onrender.com

Stack en Render (tier gratis, modo demo):

- **PostgreSQL** managed (expira a 90 días).
- **Web Service** del BE: runtime Docker → `BE/Dockerfile`. Hiberna tras 15 min
  idle (cold-start ~30 s).
- **Static Site** del FE: build de `ng build --configuration production`.

WebSockets STOMP/SockJS sobre `wss://` funcionan nativo. TLS lo provee Render.

## Setup local de los remotes

```bash
git remote add deploy <url-del-repo-personal>
git config branch.deploy/main.pushRemote deploy
# A partir de acá, `git push` desde deploy/main siempre va al repo personal.
```

Verificar siempre que `git remote -v` muestre los dos remotes y que el branch
`deploy/main` apunte a `deploy`, NO a `origin`.

## Paso 1 — Postgres en Render

1. New → PostgreSQL → plan Free.
2. Una vez aprovisionado, anotar `Internal Database URL`:
   `postgresql://<user>:<password>@<host>/<dbname>`.
3. Descomponerla para usar en el BE:
   - `DB_HOST` = `<host>`
   - `DB_PORT` = `5432`
   - `DB_NAME` = `<dbname>`
   - `DB_USER` = `<user>`
   - `DB_PASSWORD` = `<password>`

## Paso 2 — Web Service del BE

1. New → Web Service → conectar el repo personal → branch `main`.
2. Runtime: **Docker**. Dockerfile path: `BE/Dockerfile`. Docker context: `.`
   (la raíz del repo, no `BE/`, porque el Dockerfile usa rutas `BE/...`).
3. Region: la misma que la DB para mantener latencia baja.
4. Environment variables:
   - `SPRING_PROFILES_ACTIVE` = `prod`
   - `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` (paso 1)
   - `JWT_SECRET` — generar con `openssl rand -hex 32`
   - `JWT_EXP_MINUTES` = `1440` (opcional, default)
   - `CORS_ALLOWED_ORIGINS` = URL del Static Site del FE (paso 3)
5. Health Check Path: `/actuator/health`.

El primer arranque corre Flyway V1→V10 contra la Postgres vacía. Verificar en
los logs que termina sin error.

## Paso 3 — Static Site del FE

1. Editar `FE/src/environments/environment.prod.ts` reemplazando `REPLACE_ME-be`
   por el subdominio real del Web Service del BE (ej.
   `https://pokemon-tcg-be.onrender.com`). Commit y push a `deploy`.
2. New → Static Site → mismo repo personal → branch `main`.
3. Build command: `cd FE && npm ci && npm run build -- --configuration production`
4. Publish directory: `FE/dist/FE/browser`.
5. Una vez deployado, copiar la URL pública (ej.
   `https://pokemon-tcg-fe.onrender.com`) al env var
   `CORS_ALLOWED_ORIGINS` del Web Service del BE y forzar redeploy del BE.

## Sync con el repo académico

Cada vez que upstream avanza:

```bash
git fetch origin
git checkout deploy/main
git rebase origin/main
git push -f deploy deploy/main:main
```

El force-push es seguro porque ese branch sólo vive en el repo personal.
Render auto-redeploya al recibir el push.

## Verificación end-to-end

1. **REST**: `curl https://<be>.onrender.com/actuator/health` → `{"status":"UP"}`.
2. **WS**: abrir el FE en dos pestañas con usuarios distintos, crear partida,
   unirse, jugar un turno. En DevTools la conexión debe ser `wss://` y los
   frames STOMP deben llegar a ambas pestañas.
3. **CORS**: el FE no debe loggear errores de CORS en consola.
4. **Cold-start**: dejar 20 min idle, refrescar; el primer response puede
   tardar ~30–60 s — esperado en tier free.

## Gotchas

- Cold-start tras hibernación: el primer request puede tardar hasta 60 s.
- Primera conexión WS tras hibernación a veces falla — el FE reconecta solo.
- La DB free expira a los 90 días; renovar creando otra instancia y reapuntando
  los env vars.
- `application-prod.yml` no tiene fallbacks. Si falta una env var el contenedor
  no arranca — leer los logs de Render para saber cuál.
