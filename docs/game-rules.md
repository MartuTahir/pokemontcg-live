# Game Rules — Reglas oficiales destiladas

**Este documento es la single source of truth del Game Engine.** Es el espejo destilado del **XY1 Rulebook oficial** y de los RF-01 a RF-07 del TPI. Cualquier cambio en este archivo se considera un cambio de contrato y requiere aprobación explícita en la PR.

Cada regla tiene un ID estable (`RF-XXa`). Los tests del motor citan estos IDs en su nombre o descripción para trazabilidad.

---

## RF-01) Reglas del juego

Núcleo del motor. **Todo se valida y ejecuta en el backend, sin excepciones.**

### RF-01a) Preparación de la partida

El flujo de preparación ocurre en este orden estricto:

#### Paso 1 — Coin flip para definir el jugador inicial

1. El backend selecciona **aleatoriamente** a uno de los dos jugadores para que elija cara o cruz.
2. El jugador seleccionado tiene **15 segundos** para elegir `CARA` o `CRUZ`. Si no responde en tiempo, el backend elige por él aleatoriamente.
3. Se lanza la moneda.
4. Si la moneda cayó del **mismo lado que el jugador eligió** → ese jugador decide si **empieza él o el rival**.
5. Si la moneda cayó del **lado contrario** → el **otro jugador** decide quién empieza.
6. El jugador que decide tiene **15 segundos** para responder. Si no responde, el backend elige aleatoriamente.
7. Queda definido el **jugador inicial** para el turno 1.

#### Paso 2 — Reparto inicial

1. Ambos jugadores barajan sus mazos.
2. Cada jugador roba **7 cartas iniciales**.
3. Cada jugador recibe sus **6 cartas de Premio** (tomadas del tope del mazo, boca abajo).

#### Paso 3 — Mulligan

Si un jugador **no tiene ningún Pokémon Básico** en su mano de 7 cartas:
- El backend notifica a ambos jugadores que ese jugador declaró **mulligan**.
- El jugador sin Básico devuelve su mano al mazo, rebaraja y roba 7 cartas nuevas.
- Por cada mulligan declarado, el **oponente puede robar 1 carta adicional** (notificado vía WS).
- Se repite hasta que ambos jugadores tengan al menos un Pokémon Básico en mano.

#### Paso 4 — Colocación del Pokémon Activo

1. Ambos jugadores reciben sus manos y deben colocar **obligatoriamente** al menos un **Pokémon Básico** como Pokémon Activo.
2. Opcionalmente pueden colocar hasta **5 Pokémon Básicos en Banca**.
3. Los jugadores tienen **30 segundos** para realizar la colocación. Si un jugador no coloca un Activo en tiempo, el backend lo coloca automáticamente con el primer Básico disponible en su mano.
4. Cuando **ambos jugadores** tienen un Pokémon Activo colocado, la preparación finaliza.

#### Paso 5 — Inicio de la partida

- Comienza el turno 1 con el **jugador definido en el Paso 1**.
- Se aplica la regla: el jugador que empieza **no roba carta en su primer turno** (RF-01b).

### RF-01b) Estructura del turno

Cada turno tiene **3 fases** en orden estricto:

#### Fase 1 — Robo obligatorio (`DRAW`)

- El jugador roba **1 carta** del mazo.
- **Excepción**: el jugador que empieza **NO roba en su primer turno**.
- Si al intentar robar el mazo está vacío → ese jugador **pierde** (ver RF-01f).

#### Fase 2 — Acciones (`MAIN`)

Todas opcionales y en cualquier orden:

| Acción | Límite por turno |
|---|---|
| Colocar Pokémon Básicos en Banca | ilimitado (mientras haya espacio) |
| Evolucionar Pokémon | ilimitado, **PERO** no en el turno en que el Pokémon entró en juego, ni en el primer turno del jugador |
| Unir Energía a cualquier Pokémon propio | **1 carta de Energía por turno** |
| Jugar carta de Entrenador — Objeto | ilimitadas |
| Jugar carta de Entrenador — Partidario | **1 por turno** |
| Jugar carta de Entrenador — Estadio | **1 por turno** (reemplaza el anterior si lo hubiera) |
| Retirar el Pokémon Activo (pagando costo) | **1 vez por turno** |
| Usar Habilidades de Pokémon propios | según texto de cada Habilidad |

#### Fase 3 — Ataque (`ATTACK`)

- El jugador puede atacar con su Pokémon Activo.
- **NO disponible en el primer turno del jugador que empieza.**
- El ataque **finaliza el turno automáticamente**.

#### Entre turnos (`BETWEEN_TURNS`)

- Se procesan condiciones especiales en el orden fijo de RF-01e.
- Después se chequea KO (RF-01d).
- Después se chequean condiciones de victoria (RF-01f).
- Pasa el turno al siguiente jugador.

### RF-01c) Sistema de ataque — secuencia de resolución

**Pipeline de 7 pasos** (implementar con Chain of Responsibility):

1. **Validar Energía** — el Pokémon Activo debe tener la Energía requerida exacta indicada en el ataque.
2. **Chequear Confusión** — si el Pokémon Activo está `CONFUNDIDO`, lanzar moneda:
   - **Cruz** → el ataque falla, el atacante recibe **3 contadores de daño**, y el turno termina.
   - **Cara** → continuar al paso 3.
3. **Selecciones del atacante** — si el ataque exige elegir objetivo u otras opciones, el jugador las realiza.
4. **Requisitos previos** — ejecutar lanzamientos de moneda u otros pre-requisitos del texto del ataque.
5. **Modificadores que cancelan o cambian el ataque** — efectos del turno anterior del rival, etc.
6. **Cálculo y aplicación del daño**, en este orden:
   1. **Daño base** indicado en la carta.
   2. **Modificadores por efectos** de Entrenadores u otros efectos activos sobre el **atacante**.
   3. Aplicar **Debilidad** del defensor (**×2** al daño total).
   4. Aplicar **Resistencia** del defensor (**−20** al daño total, mínimo 0).
   5. **Modificadores por efectos** activos sobre el **defensor**.
   6. Colocar **1 contador de daño por cada 10 puntos** de daño resultantes.
7. **Efectos posteriores al daño** — condiciones especiales infligidas al defensor, descartes de Energía, daño a Pokémon en Banca, curaciones, etc.

**Implementación**: cada paso es un `AttackHandler` que recibe un `AttackContext` mutable. El `AttackPipeline` los encadena.

### RF-01d) Proceso de Knockout

- Un Pokémon queda **Fuera de Combate** cuando `contadoresDeDaño × 10 ≥ HP`.
- El Pokémon **y todas las cartas unidas** (Energías, Herramienta) se descartan.
- El **oponente toma**:
  - **1 carta de Premio** si era un Pokémon normal.
  - **2 cartas de Premio** si era un **Pokémon-EX**.
  - **2 cartas de Premio** si era una **Megaevolución** (cuando se implemente).
- El dueño del Pokémon KO **debe** reemplazar al Activo con uno de su Banca.
- Si **no tiene Pokémon en Banca**, pierde la partida (ver RF-01f).

### RF-01e) Condiciones especiales

Definición y efectos:

| Condición | Cuándo | Efecto |
|---|---|---|
| `DORMIDO` | Aplicada por ataque/efecto | No puede atacar ni retirarse. Entre turnos: moneda → cara = despierta, cruz = sigue dormido. |
| `QUEMADO` | Aplicada por ataque/efecto | Entre turnos: moneda → cruz = 2 contadores de daño sobre el quemado. |
| `CONFUNDIDO` | Aplicada por ataque/efecto | Al intentar atacar: moneda → cruz = ataque falla, atacante recibe 3 contadores de daño. |
| `PARALIZADO` | Aplicada por ataque/efecto | No puede atacar ni retirarse. Se cura **automáticamente** al final del turno en que fue paralizado. |
| `ENVENENADO` | Aplicada por ataque/efecto | Entre turnos: 1 contador de daño automático (sin moneda). |

**Reglas de compatibilidad**:

- `DORMIDO`, `CONFUNDIDO`, `PARALIZADO` son **mutuamente excluyentes**: la más reciente reemplaza a la anterior.
- `QUEMADO` y `ENVENENADO` son **independientes**: pueden coexistir entre sí y con cualquiera de las otras tres.
- Un Pokémon puede estar **Quemado + Envenenado + Paralizado** simultáneamente.

**Orden de procesamiento entre turnos** (fijo):

```
1. ENVENENADO  →  2. QUEMADO  →  3. DORMIDO  →  4. PARALIZADO
   ↓ después de los 4, verificar efectos de Habilidades y chequear KOs
```

**Eliminación**: **TODAS** las condiciones especiales se eliminan cuando el Pokémon **se retira a la Banca o evoluciona**.

### RF-01f) Condiciones de victoria y derrota

| Condición | Quién gana |
|---|---|
| **Victoria por Premios** | Toma su **última carta de Premio** |
| **Victoria por knockout total** | El oponente no tiene ningún Pokémon en el campo para reemplazar al que fue KO |
| **Derrota por mazo vacío** | Al intentar robar al inicio del turno, el mazo está vacío → ese jugador pierde |

**Muerte Súbita**: si ambas condiciones de victoria se cumplen **simultáneamente** (ej: el último Premio se toma derrotando al último Pokémon del rival), se inicia una nueva partida con **1 sola carta de Premio cada uno**. Se repite hasta que haya un único ganador.

---

## RF-02) Tipos de cartas

Cada tipo tiene comportamiento, restricciones y ciclo de vida propios. Reflejarlos como `EffectStrategy` (Strategy pattern).

| Tipo | HP | Restricciones | Ciclo |
|---|---|---|---|
| `POKEMON_BASICO` | Sí | Se coloca directo del mazo | Permanece hasta KO o retiro |
| `POKEMON_FASE_1` | Sí | Evoluciona de un Básico. NO en el turno que el Básico entró en juego. NO en el 1er turno del jugador. | Reemplaza al Básico, hereda daño y Energías |
| `POKEMON_FASE_2` | Sí | Evoluciona de un Fase 1. Mismas restricciones que Fase 1. | Idem |
| `POKEMON_EX` | Sí (alto) | Básico con mayor HP y ataques más poderosos. **Otorga 2 Premios al rival al ser KO.** | Permanece hasta KO o retiro |
| `ENERGIA_BASICA` | — | **Sin límite de copias** en el mazo | Se une a 1 Pokémon. Permanece hasta descarte o efecto. **1 Energía por turno** del jugador. |
| `ENERGIA_ESPECIAL` | — | Máximo **4 copias** en el mazo. Cuenta para el límite de 1 Energía por turno. | Idem |
| `ENTRENADOR_OBJETO` | — | **Ilimitadas por turno** | Efecto inmediato, se descarta |
| `ENTRENADOR_AS_TACTICO` *(opcional — no existe en xy1)* | — | Subtipo especial de Objeto. **El set obligatorio xy1 no contiene cartas ACE SPEC / AS TÁCTICO**, por lo que este tipo queda **fuera del alcance obligatorio**. Si se incorpora opcionalmente un set que sí las incluya, aplica "máximo 1 carta de AS TÁCTICO en todo el mazo" y deben contemplarse las reglas particulares de ese set. | Efecto inmediato, se descarta |
| `ENTRENADOR_PARTIDARIO` | — | **1 por turno** | Efecto inmediato, se descarta |
| `ENTRENADOR_ESTADIO` | — | **1 por turno**. Reemplaza al Estadio anterior si lo hubiera. | Permanece en zona compartida hasta ser reemplazado o descartado |
| `ENTRENADOR_HERRAMIENTA` | — | **Máximo 1 por Pokémon** | Permanece unida al Pokémon hasta que sea descartado |
| `POKEMON_MEGAEVOLUCION` *(opcional)* | Sí (muy alto) | Evolución de un Pokémon-EX. **El turno termina al hacer la Megaevolución.** Otorga 2 Premios al ser KO. | Permanece hasta KO o retiro |

---

## RF-03) Gestión del juego

- Ciclo completo: creación → matchmaking entre dos jugadores → gestión de turnos y orden → detección de finalización.
- **Estados del juego**: ver enum `MatchState` en [product.md](./product.md).
- El **backend es la única fuente de verdad**. El frontend solo presenta.
- **Log completo e inmutable** de todos los eventos: cada entrada indica `turno · jugador · tipo de acción · resultado`.
- **Persistencia automática** del estado completo del juego luego de cada acción relevante (reconstrucción ante desconexión).
- Los datos de cartas se obtienen del **caché local en DB** (poblado por el Deck Builder vía pokemontcg.io). **El motor NO debe llamar a la API externa durante una partida.**

---

## RF-04) Construcción de mazos

- **Set obligatorio**: `xy1` (XY Unlimited, 146 cartas).
- Otras expansiones = mejora opcional (bonus).
- **Validación del mazo** (obligatoria al guardar y al iniciar partida):
  - Exactamente **60 cartas**.
  - Máximo **4 copias** del mismo nombre (excepto `ENERGIA_BASICA`, sin límite).
  - Al menos **1 Pokémon Básico**.
- **Nota — regla AS TÁCTICO (criterio de cátedra, Discord 2026-06-04):** el set xy1 **no contiene cartas con subtipo ACE SPEC / AS TÁCTICO**, por lo que la validación "máximo 1 AS TÁCTICO por mazo" **no aplica** y no forma parte del checklist obligatorio. Esta validación solo aplica si se incorporan sets que contengan cartas con subtipo ACE SPEC; en ese caso, deberán contemplarse las reglas particulares del set agregado.
- Persistencia: crear, editar, eliminar y listar mazos por jugador.
- Mensajes de error claros y accionables al fallar la validación (ver RNF-06).

---

## RF-05) Guardado y persistencia del estado

El estado persistido **después de cada acción relevante** debe incluir como mínimo:

- **Estado del tablero**: Pokémon Activo y Banca de cada jugador con sus Energías unidas y Herramientas equipadas.
- **Manos** de ambos jugadores (el backend las conoce; al frontend solo se envía la propia + count de la del oponente).
- **Mazos** (orden incluido, oculto al frontend).
- **Pilas de descarte** (visibles).
- **Cartas de Premio** (boca abajo; contenido oculto hasta que se ganan).
- **Contadores de daño** sobre cada Pokémon.
- **Condiciones especiales activas** por Pokémon.
- **Flags del turno**: fase actual, acciones ya realizadas (si ya unió Energía, si ya retiró, si ya jugó Partidario, si ya jugó Estadio).

**Registro de acciones (log)**: completo e inmutable. Cada entrada con `turno · jugador · tipo · resultado`. Fuente para auditoría, revisión y **reconexión de jugadores desconectados**.

---

## RF-06) Comunicación en tiempo real

- **WebSockets bidireccionales obligatorios** entre cliente y servidor.
- Tema NO dictado en clase → **investigación del equipo** (parte del espíritu del TPI).
- **Sincronizar el estado** del juego entre ambos jugadores después de cada acción válida.
- **Notificar eventos** relevantes a ambos clientes: inicio de turno, knockout, toma de carta de Premio, condición aplicada, fin de partida.
- **Manejo robusto de reconexiones**: si un cliente se desconecta, al volver debe recibir el estado actualizado completo.
- **Backend es la única fuente de verdad**. El frontend no toma decisiones de juego ni modifica el estado localmente.

→ Esquema de eventos en [api-contract.md](./api-contract.md).

---

## RF-07) Interfaz de usuario

- **Lobby**: crear partidas nuevas y unirse a partidas disponibles.
- **Tablero interactivo** dividido en zonas:
  - Zona del oponente (Pokémon Activo, Banca, mazo, cartas de Premio, descarte).
  - Zona del jugador (ídem).
  - **Zona compartida** para el Estadio activo.
  - **Mano del jugador**.
- **Drag & drop** para:
  - Colocar Pokémon Básicos en Banca.
  - Unir Energías a un Pokémon específico.
  - Equipar Herramientas.
  - Jugar cartas de Entrenador (con selección de target cuando la carta lo requiera).
- **Visualización en tiempo real**:
  - HP actual vs HP máximo.
  - Contadores de daño.
  - Energías unidas (visibles).
  - Herramienta equipada.
  - Condición especial activa (rotación de carta para `DORMIDO`/`CONFUNDIDO`/`PARALIZADO`; marcador para `QUEMADO` y `ENVENENADO`).
  - Cartas de Premio restantes de cada jugador.
  - **Cantidad de cartas en la mano del oponente** (sin revelar contenido).
- **Panel de acciones** con botones habilitados/deshabilitados según fase actual y acciones ya realizadas: `Evolucionar`, `Unir Energía`, `Jugar Entrenador`, `Retirar`, `Atacar`, `Finalizar Turno`.
- **Log de acciones** visible con historial cronológico de eventos.
- **Notificaciones visuales** para: inicio de turno, ataques resueltos, knockouts, toma de Premio, condiciones aplicadas, fin de partida.
- Visualizar y permitir el uso de **Habilidades de Pokémon** desde el tablero.

Opcional: animaciones para ataques, evoluciones y knockouts.

---

## Tabla de referencia rápida — Cálculo de daño

```
daño_base
  + modificadores_atacante (Entrenadores, etc.)
  × 2  (si defensor tiene debilidad al tipo del atacante)
  − 20 (si defensor tiene resistencia al tipo del atacante; mínimo 0)
  + modificadores_defensor
  ─────────────────────────────────────────
  ÷ 10 → cantidad de contadores de daño a colocar
```

**Ejemplo**:

- Charizard ataca con `Fire Spin` (daño base 100).
- No hay modificadores de atacante (0).
- Squirtle tiene debilidad ×2 al fuego: `100 × 2 = 200`.
- Squirtle no tiene resistencia al fuego: `200 − 0 = 200`.
- No hay modificadores de defensor: `200`.
- **Resultado**: 20 contadores de daño sobre Squirtle.

Si Squirtle tenía 60 HP → `20 × 10 = 200 ≥ 60` → **KO**.

---

## Cambios a este documento

Cambiar este archivo es **cambiar el contrato del Game Engine**. Política de PR:

1. La PR debe explicar **qué regla cambia, por qué, y qué tests del motor se modifican**.
2. Requiere **2 approves**, uno de ellos del Tech Lead o del owner del Game Engine.
3. Si la regla difiere del XY1 Rulebook oficial, citar la sección del rulebook y justificar la divergencia.
