# API Contract

Contrato entre **backend** y **frontend**: endpoints REST + esquema de eventos WebSocket. Este documento se actualiza con cada cambio de contrato — los cambios requieren approve explícito del Tech Lead.

> **Autoridad**: la spec viva y ejecutable es **Swagger / OpenAPI** servido por el backend en `/swagger-ui.html`. Este archivo es el esqueleto narrativo y la referencia para el equipo de frontend antes de que un endpoint exista.

---

## REST endpoints

Convenciones:

- Base path: `/api/v1`
- Auth (opcional bonus): Bearer JWT en `Authorization` header.
- Respuestas: JSON. Códigos HTTP estándar.
- Errores: shape consistente — `{ "code": "VALIDATION_ERROR", "message": "...", "details": {...} }`.

### Auth (opcional bonus)

| Método | Path | Body | Respuesta | Descripción |
|---|---|---|---|---|
| POST | `/auth/register` | `{ username, password }` | `201 { id, username }` | Crea un usuario |
| POST | `/auth/login` | `{ username, password }` | `200 { token }` | Devuelve JWT |
| POST | `/auth/logout` | — | `204` | Invalida token (opcional) |

### Cards

| Método | Path | Query | Respuesta | Descripción |
|---|---|---|---|---|
| GET | `/cards` | `?set=xy1&type=POKEMON_BASICO&page=1&size=20` | `200 { content: Card[], total, page, size }` | Lista cartas del caché local |
| GET | `/cards/{id}` | — | `200 Card` | Detalle de una carta |
| POST | `/cards/sync` | — | `202 { status }` | Refresca el caché desde pokemontcg.io (admin) |

### Decks

| Método | Path | Body | Respuesta | Descripción |
|---|---|---|---|---|
| GET | `/decks` | — | `200 Deck[]` | Mazos del usuario autenticado |
| GET | `/decks/{id}` | — | `200 Deck` | Detalle del mazo |
| POST | `/decks` | `{ name, cards: [{cardId, quantity}] }` | `201 Deck` | Crea mazo (valida 60 cartas, ≤4 copias, ≥1 Básico) |
| PUT | `/decks/{id}` | `{ name, cards: [...] }` | `200 Deck` | Edita mazo (re-valida) |
| DELETE | `/decks/{id}` | — | `204` | Elimina mazo |
| POST | `/decks/{id}/validate` | — | `200 { valid: bool, errors: [] }` | Valida sin guardar |

### Matches

| Método | Path | Body | Respuesta | Descripción |
|---|---|---|---|---|
| GET | `/matches/open` | — | `200 Match[]` | Listado de partidas en `WAITING` |
| POST | `/matches` | `{ deckId }` | `201 { matchId }` | Crea partida nueva (estado `WAITING`) |
| POST | `/matches/{id}/join` | `{ deckId }` | `200 { matchId }` | Se une como Player 2; arranca `SETUP` |
| GET | `/matches/{id}` | — | `200 MatchState` | Estado actual (filtrado al perspectivo del usuario — sin la mano del oponente) |
| POST | `/matches/{id}/surrender` | — | `200` | Abandono |
| GET | `/matches/{id}/log` | `?fromTurn=N` | `200 LogEntry[]` | Historial cronológico |

> Las **acciones de juego** (jugar carta, evolucionar, atacar, retirar, etc.) **NO van por REST**. Van por WebSocket — ver abajo.

---

## WebSocket — esquema STOMP

Endpoint: `ws://<host>:8080/ws` (con SockJS fallback en `/ws-sockjs`).

### Subscripciones (server → client)

| Destino | Quién recibe | Payload | Cuándo |
|---|---|---|---|
| `/topic/match/{id}/state` | Ambos jugadores | `MatchStateDTO` (con la mano del receptor visible, la del oponente solo count) | Después de cada acción válida + al reconectarse |
| `/topic/match/{id}/events` | Ambos jugadores | `MatchEvent` (ver tipos abajo) | Eventos discretos |
| `/user/queue/match/{id}/private` | Solo el receptor | `PrivateEvent` (mano privada, errores específicos) | Cuando aplique |
| `/topic/lobby` | Todos los conectados al lobby | `LobbyEvent` (nueva partida abierta, partida cerrada, etc.) | Cambios en `/matches/open` |

### Envíos (client → server)

| Destino | Payload | Descripción |
|---|---|---|
| `/app/match/{id}/action` | `PlayerAction` (ver tipos abajo) | Cualquier acción del jugador. El backend valida y, si es válida, broadcastea el nuevo estado. Si es inválida, manda error a `/user/queue/match/{id}/private`. |
| `/app/match/{id}/reconnect` | `{}` | Hint para que el server reenvíe el snapshot actual al reconectarse |

### Tipos de `MatchEvent`

```typescript
type MatchEvent =
  | { type: "MATCH_STARTED"; firstPlayer: 1 | 2 }
  | { type: "TURN_STARTED"; player: 1 | 2; turnNumber: number }
  | { type: "CARD_DRAWN"; player: 1 | 2 }                  // sin revelar qué carta
  | { type: "POKEMON_PLACED"; player: 1 | 2; zone: "ACTIVE" | "BENCH"; cardId: string }
  | { type: "EVOLVED"; player: 1 | 2; fromCardId: string; toCardId: string }
  | { type: "ENERGY_ATTACHED"; player: 1 | 2; targetCardId: string; energyCardId: string }
  | { type: "TRAINER_PLAYED"; player: 1 | 2; cardId: string }
  | { type: "RETREAT"; player: 1 | 2; newActiveCardId: string }
  | { type: "ATTACK_DECLARED"; player: 1 | 2; attackName: string; targetCardId: string }
  | { type: "DAMAGE_APPLIED"; targetCardId: string; counters: number }
  | { type: "STATUS_APPLIED"; targetCardId: string; status: StatusCondition }
  | { type: "KNOCKOUT"; cardId: string; ownerPlayer: 1 | 2 }
  | { type: "PRIZE_TAKEN"; player: 1 | 2; remainingPrizes: number }
  | { type: "TURN_ENDED"; player: 1 | 2 }
  | { type: "MATCH_FINISHED"; winner: 1 | 2 | "TIE"; reason: VictoryReason };
```

### Tipos de `PlayerAction`

```typescript
type PlayerAction =
  | { type: "PLACE_BASIC"; cardId: string; zone: "ACTIVE" | "BENCH" }
  | { type: "EVOLVE"; fromCardId: string; toCardId: string }
  | { type: "ATTACH_ENERGY"; targetCardId: string; energyCardId: string }
  | { type: "PLAY_TRAINER"; cardId: string; targets?: string[] }
  | { type: "USE_ABILITY"; cardId: string; abilityName: string; targets?: string[] }
  | { type: "RETREAT"; newActiveCardId: string }
  | { type: "ATTACK"; attackName: string; targets?: string[] }
  | { type: "END_TURN" };
```

### Validación

Toda `PlayerAction` pasa por `RuleValidator` antes de ejecutarse. Si falla:

- Server envía a `/user/queue/match/{id}/private`: `{ type: "ACTION_REJECTED", reason: "...", originalAction: {...} }`.
- El estado NO cambia.
- El frontend muestra el mensaje al jugador con feedback visual.

---

## `MatchStateDTO` — shape filtrado por jugador

El backend envía a cada jugador una versión filtrada del estado:

```typescript
interface MatchStateDTO {
  matchId: string;
  state: "WAITING" | "SETUP" | "ACTIVE" | "FINISHED";
  youSlot: 1 | 2;         // ← slot propio del solicitante; `currentTurn.player === youSlot` ⇒ es tu turno
  currentTurn: { player: 1 | 2; phase: "DRAW" | "MAIN" | "ATTACK" | "BETWEEN_TURNS"; turnNumber: number };
  you: PlayerView;        // ← con la mano completa visible
  opponent: OpponentView; // ← solo count de mano, descarte visible
  sharedStadium: CardInPlay | null;
  log: LogEntry[];
  winner: 1 | 2 | "TIE" | null;
  endReason: "PRIZES" | "KNOCKOUT" | "DECK_OUT" | "SURRENDER" | null; // ← por qué terminó; null mientras sigue en juego
}

interface PlayerView {
  active: CardInPlay | null;
  bench: CardInPlay[];
  hand: Card[];              // contenido completo
  deckCount: number;
  discardPile: Card[];
  prizes: { taken: number; remaining: number };
}

interface OpponentView {
  active: CardInPlay | null;
  bench: CardInPlay[];
  handCount: number;         // ← solo count, NUNCA el contenido
  deckCount: number;
  discardPile: Card[];
  prizes: { taken: number; remaining: number };
}

interface CardInPlay {
  card: Card;
  damageCounters: number;
  attachedEnergies: Card[];
  attachedTool: Card | null;
  conditions: StatusCondition[];
  enteredPlayThisTurn: boolean;
}

interface Card {
  id: string;
  name: string;
  type: string;
  elementType: string | null;
  hp: number | null;
  weaknessType: string | null;
  resistanceType: string | null;
  retreatCost: number | null;
  evolvesFrom: string | null;
  imageUrl: string;
  attacks: Attack[];
}

interface Attack {
  name: string;
  baseDamage: number | null;
  energyCost: string[];
  effectText: string | null;
}
```

---

## Versionado

- Base path lleva versión (`/api/v1`). Cualquier cambio breaking → `/api/v2`.
- WebSocket: si cambian payloads de forma breaking, agregar campo `protocolVersion` al primer mensaje y validar.

---

## Errores comunes

| Código | HTTP | Mensaje |
|---|---|---|
| `VALIDATION_ERROR` | 400 | Datos de entrada inválidos |
| `DECK_INVALID` | 400 | El mazo no cumple las reglas (60 cartas, ≤4 copias, etc.) |
| `MATCH_NOT_FOUND` | 404 | La partida no existe |
| `MATCH_FULL` | 409 | La partida ya tiene 2 jugadores |
| `NOT_YOUR_TURN` | 403 | No es tu turno |
| `ACTION_REJECTED` | 422 | La acción viola una regla |
| `UNAUTHORIZED` | 401 | Token inválido o ausente |
| `INTERNAL_ERROR` | 500 | Bug del servidor (NO mostrar stacktrace al cliente) |
