# Product — Pokémon TCG

Glosario del dominio, naming, scope y tono del producto. Cualquier ambigüedad sobre cómo se llaman las cosas en código se resuelve acá.

---

## Qué es el producto

Un juego web multiplayer en tiempo real basado en el **Pokémon Trading Card Game (set XY Unlimited, código `xy1`, 146 cartas)**. Dos jugadores se enfrentan con mazos de 60 cartas construidos a partir del set, siguiendo las reglas oficiales del XY1 Rulebook.

**Flujo del usuario** (happy path):

1. Entra al lobby.
2. Construye un mazo con el Deck Builder (o elige uno guardado).
3. Crea una partida nueva o se une a una existente.
4. Espera que un segundo jugador se una (estado `WAITING`).
5. Setup automático (mulligan, colocación inicial, Premios) — estado `SETUP`.
6. Juega turnos hasta una condición de victoria — estado `ACTIVE`.
7. Ve el resultado — estado `FINISHED`.

---

## Glosario del dominio

> Estos nombres son **canónicos**. Usarlos tal cual en código (con sus variantes Java/TypeScript: `camelCase` para variables, `PascalCase` para clases).

### Cartas y mazo

- **Carta** (`Card`): definición inmutable de una carta. Viene de pokemontcg.io. Incluye id, nombre, tipo, HP, ataques, debilidad, resistencia, costo de retirada.
- **CartaEnJuego** (`CardInPlay`): instancia de una carta dentro de una partida, con estado runtime (HP actual, energías unidas, condiciones, herramienta equipada).
- **Mazo** (`Deck`): conjunto persistente de 60 cartas que arma un jugador. Es propiedad del Usuario.
- **PilaDeMazo** (`DeckPile`): runtime — el mazo "barajado" dentro de una partida, con orden definido y oculto.
- **Mano** (`Hand`): cartas en la mano del jugador. Oculta al oponente (solo se envía el count).
- **PilaDeDescarte** (`DiscardPile`): visible para ambos jugadores.
- **CartaDePremio** (`PrizeCard`): 6 cartas boca abajo al inicio. Se revelan al ganarlas.

### Pokémon en juego

- **PokémonActivo** (`ActivePokemon`): el Pokémon que está en combate.
- **Banca** (`Bench`): hasta 5 Pokémon Básicos esperando.
- **CampoCompartido** (`SharedField`): zona donde vive el Estadio activo (uno por partida, no por jugador).

### Tipos de carta canónicos

Usar estos enums tal cual (`CardType`):

| Enum | Descripción |
|---|---|
| `POKEMON_BASICO` | Pokémon Básico — se coloca directo del mazo |
| `POKEMON_FASE_1` | Evoluciona de un Básico |
| `POKEMON_FASE_2` | Evoluciona de un Fase 1 |
| `POKEMON_EX` | Básico con HP alto; otorga 2 Premios al rival si queda KO |
| `ENERGIA_BASICA` | Sin límite de copias en el mazo |
| `ENERGIA_ESPECIAL` | Máximo 4 copias |
| `ENTRENADOR_OBJETO` | Ilimitadas por turno |
| `ENTRENADOR_AS_TACTICO` | *No existe en xy1.* Máximo 1 en todo el mazo **solo si se agrega opcionalmente un set con cartas ACE SPEC** |
| `ENTRENADOR_PARTIDARIO` | 1 por turno |
| `ENTRENADOR_ESTADIO` | 1 por turno; queda en juego compartido |
| `ENTRENADOR_HERRAMIENTA` | Se une a un Pokémon; máximo 1 por Pokémon |
| `POKEMON_MEGAEVOLUCION` | **(Opcional)** Evolución de un Pokémon-EX |

### Condiciones especiales

Usar estos enums (`StatusCondition`):

- `DORMIDO` — no puede atacar ni retirarse; cara/cruz entre turnos para despertar.
- `QUEMADO` — entre turnos, cruz → 2 contadores de daño.
- `CONFUNDIDO` — al atacar, cruz → ataque falla, atacante recibe 3 contadores de daño.
- `PARALIZADO` — no puede atacar ni retirarse; se cura solo al final del turno en que fue paralizado.
- `ENVENENADO` — entre turnos coloca automáticamente 1 contador de daño.

Reglas de compatibilidad:

- `DORMIDO`, `CONFUNDIDO`, `PARALIZADO` son **mutuamente excluyentes** (la más reciente reemplaza a la anterior).
- `QUEMADO` y `ENVENENADO` son **independientes** y pueden coexistir con cualquiera.
- Un Pokémon **puede** estar Quemado + Envenenado + Paralizado a la vez.
- **Orden de procesamiento entre turnos** (fijo): (1) `ENVENENADO` → (2) `QUEMADO` → (3) `DORMIDO` → (4) `PARALIZADO`. Después chequear KO.
- **Se eliminan TODAS** cuando el Pokémon se retira a la Banca o evoluciona.

### Estados de la partida

`MatchState`:

| Estado | Significado |
|---|---|
| `WAITING` | Creada por un jugador, esperando que entre el segundo |
| `SETUP` | Ambos conectados: mulligan, colocación inicial, repartir Premios |
| `ACTIVE` | Partida en curso. Sub-fases del turno: `DRAW` → `MAIN` → `ATTACK` → `BETWEEN_TURNS` |
| `FINISHED` | Hay ganador determinado |

### Actores

- **Usuario** (`User`): persona con cuenta en el sistema. Tiene mazos guardados.
- **Jugador** (`Player`): la participación de un Usuario en una Partida específica. Puede ser `Player.ONE` o `Player.TWO`.
- **Oponente** (`Opponent`): perspectiva — el otro jugador desde el punto de vista del que está mirando.

---

## Naming en código

| Convención | Aplicación |
|---|---|
| Inglés en código | Clases, métodos, variables, archivos. Ejemplo: `DamageCalculator`, no `CalculadorDeDanio` |
| Español en docs y UI | Reglas del juego, mensajes de usuario, glosario, comentarios de negocio |
| Enums en SCREAMING_SNAKE_CASE | `POKEMON_BASICO`, `STATUS_QUEMADO`, `MATCH_ACTIVE` |
| IDs RF en specs | RF-01 hasta RF-07 (del TPI). Citar como `RF-01c` para sub-secciones |
| Paquetes Java | `com.utn.pokemontcg.<capa>` (`engine`, `match`, `deck`, `card`, `infra`, `web`) |
| Módulos Angular | feature folder pattern: `lobby/`, `deck-builder/`, `game-board/`, `shared/` |

**Anti-patrones de naming** (NO hacer):

- Mezclar idiomas en una clase (`PokemonAtacante` vs `AttackingPokemon` — elegir uno).
- Llamar `Game` a la clase principal (es ambiguo). Usar `Match`.
- Llamar `Player` a la persona — `Player` es la participación en una partida. La persona es `User`.

---

## Scope

### Dentro

- Reglas RF-01 a RF-07 del TPI (obligatorias).
- Set `xy1` (146 cartas) integrado vía pokemontcg.io con caché.
- 2 jugadores simultáneos en tiempo real.
- Matchmaking simple (crear/unirse).
- Deck Builder con validación completa del mazo.
- Persistencia del estado de partida (reconstrucción ante desconexión).
- Tablero interactivo con drag & drop.
- Log completo de acciones.

### Opcionales (bonus de evaluación)

- Megaevoluciones (POKEMON_MEGAEVOLUCION).
- Otras expansiones además de `xy1`.
- Mazo temático funcional como seed data.
- Animaciones de ataques / evoluciones / knockouts.
- Sistema de ranking o historial de partidas.
- Chat entre jugadores durante la partida.
- Autenticación JWT.

### Fuera (NO implementar)

- Single-player vs IA.
- Modo offline.
- Trading / intercambio de cartas.
- Compras / monetización.
- Login social (Google/Facebook).
- Perfiles públicos, amistades, clanes.
- Torneos.

Si el usuario o un compañero propone algo "fuera", **frená y confirmá** antes de implementar.

---

## Tono del producto

- **Funcional y respetuoso del juego original**. No reinventamos las reglas — implementamos las oficiales.
- Mensajes de error claros y accionables (RNF-06): NO `"Error de validación"` — SÍ `"No puedes atacar: te falta 1 Energía de Fuego para usar este ataque."`.
- Feedback visual inmediato a cada acción (botón habilitado/deshabilitado, highlight de targets válidos, animación o flash).
- Sin gamificación adicional fuera de las reglas del TCG (no XP, no logros, no levels).
