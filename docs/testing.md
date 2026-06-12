# Testing

Niveles de prueba, cobertura mínima, herramientas y patrones para el TPI. **La cobertura está evaluada** — ver tabla de calificación del TPI: 5 pts por unitarios, 3 pts por integración, 2 pts por E2E.

---

## Cobertura mínima (RNF-03)

| Ámbito | Cobertura mínima | Herramienta |
|---|---|---|
| Backend global | **≥ 80%** | JaCoCo |
| `RuleValidator` | **≥ 90%** | JaCoCo |
| `DamageCalculator` | **≥ 90%** | JaCoCo |
| `StatusEffectManager` | **≥ 90%** | JaCoCo |
| Frontend componentes core | ≥ 70% | Karma + ng test |
| E2E del flujo principal | 1+ tests pasando | Cypress o Playwright |

**El CI bloquea el merge** si alguna cobertura cae bajo el umbral.

---

## Mutation testing (PITest) — opt-in, a demanda

La cobertura (JaCoCo) dice qué líneas **se ejecutaron**; no dice si el test realmente **verifica** algo (ver anti-patrón _Coverage gaming_). PITest cierra ese hueco: muta el código de producción (invierte condiciones, cambia operadores, borra llamadas) y mide cuántas mutaciones **matan** los tests. Es la métrica de calidad real de la suite.

**Convención del equipo:**

- **NO corre automático en el CI** y **NO bloquea el merge.** Es una herramienta de QA, no un gate.
- **Pero siempre preguntárselo**: antes de mergear cambios que tocan el **Game Engine** o un **componente crítico** (`RuleValidator`, `DamageCalculator`, `StatusEffectManager`), planteate "¿le corro el mutation test a esto?". Si la lógica es delicada, corrélo y adjuntá el score en el PR.
- Referencia actual de la suite del engine: **~98% mutation score** (495 mutantes, 483 muertos). Si tu cambio lo baja sensiblemente, probablemente falten asserts.

**Cómo correrlo** (a demanda, desde `BE/`):

```bash
# Toda la suite del engine
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage

# Solo un test puntual (ej. el de integración)
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage \
  -DtargetTests=ar.edu.utn.frc.tup.piii.engine.MatchEngineIntegrationTest
```

Reporte HTML navegable en `BE/target/pit-reports/index.html` (🟢 mutante muerto / 🔴 sobrevive = punto ciego). El plugin ya está declarado en el `pom.xml`, sin atarse al ciclo de vida del build.

---

## Niveles de prueba

### 1. Unitarios (backend)

**Ámbito**: una clase / método aislado, con dependencias mockeadas.

**Herramientas**: JUnit 5 + Mockito + AssertJ.

**Convenciones**:

- Una clase de test por clase de producción: `DamageCalculator` → `DamageCalculatorTest`.
- Nombre de test con patrón: `metodo_condicion_resultadoEsperado()` o `should_X_when_Y()`.
  - `calculateDamage_whenDefenderHasWeakness_doublesBaseDamage()`
  - `validateAttack_whenPokemonIsConfused_failsWithCoinFlipMessage()`
- **Citar el RF correspondiente** en el `@DisplayName` cuando aplique:
  - `@DisplayName("RF-01c.6.iii — aplica debilidad x2 al daño base")`
- Tres bloques: **Arrange / Act / Assert** (o **Given / When / Then**).
- Sin lógica condicional en los tests. Cada test prueba **un caso**.
- Sin sleeps. Sin acceso a red. Sin acceso a DB real (usar mocks o `@DataJpaTest`).

**Ejemplo**:

```java
@DisplayName("RF-01c.6.iii — aplica debilidad x2 al daño base")
@Test
void calculateDamage_whenDefenderHasWeakness_doublesBaseDamage() {
    // Arrange
    var attacker = pokemonOfType("FIRE").withAttack(attack("Ember", 30));
    var defender = pokemonOfType("WATER").withWeakness("FIRE");

    // Act
    int damage = calculator.calculate(attacker.attacks().get(0), attacker, defender);

    // Assert
    assertThat(damage).isEqualTo(60);
}
```

### 2. Integración (backend)

**Ámbito**: varios componentes trabajando juntos. Spring Context levantado parcial o completo.

**Herramientas**: `@SpringBootTest`, `@DataJpaTest`, `@WebMvcTest`, Testcontainers (PostgreSQL).

**Casos obligatorios a cubrir** (del TPI):

1. **Partida completa** de inicio a fin (crear → setup → varios turnos → victoria).
2. **Mulligan múltiple** (un jugador hace 3 mulligan; el oponente roba 3 cartas adicionales).
3. **Evolución** (Básico → Fase 1 → Fase 2, con restricciones del turno).
4. **Knockout** y toma de carta de Premio (1 normal, 2 si es EX).
5. **Victoria** por las 3 condiciones (Premios, knockout total, mazo vacío).

Ubicación: `backend/src/test/java/com/utn/pokemontcg/integration/`.

### 3. End-to-End (E2E)

**Ámbito**: navegador → frontend → backend → DB. Flujo completo de un usuario real.

**Herramientas**: Cypress o Playwright (decisión del equipo de frontend / QA).

**Flujo mínimo obligatorio**:

```
1. Usuario abre la app.
2. Crea un mazo con 60 cartas válidas (deck builder).
3. Vuelve al lobby, crea una partida.
4. Un segundo usuario (otra sesión) se une a la partida.
5. Setup automático completa.
6. Player 1 juega su primer turno completo (sin atacar — RF-01b).
7. Player 2 juega un turno: roba, une energía, ataca.
8. El estado se sincroniza en ambos navegadores vía WebSocket.
```

Ubicación: `frontend/cypress/e2e/` o `frontend/tests-e2e/`.

---

## Test data — fixtures

**Backend**:

- `src/test/resources/fixtures/cards/` — JSON de cartas reales del set xy1 para tests.
- Builders fluent en Java (`PokemonBuilder.aBasicPokemon().withHp(60).withWeakness("WATER").build()`).
- **NO usar IDs reales de pokemontcg.io** en tests unitarios — generar fake IDs estables (`"fixture-pikachu-001"`).

**Frontend**:

- `src/app/testing/fixtures/` — JSON con `MatchStateDTO` de ejemplo.
- Stubs de servicios (`MatchService` mock que devuelve un Observable predefinido).

---

## Patrones recomendados

### Backend

- **Builder pattern** para construir entidades complejas en tests (Pokémon, Mazos, MatchState).
- **Fixtures como métodos estáticos** en una clase `Fixtures` o `TestData`.
- **`@ParameterizedTest`** cuando el mismo test corre con N inputs diferentes (ej: cálculo de daño con distintas debilidades/resistencias).
- **`@Nested`** para agrupar tests por RF: `@Nested class RF01c_DamageCalculation { ... }`.
- **Testcontainers** para tests que tocan DB real (PostgreSQL ephemeral).

### Frontend

- **TestBed.configureTestingModule** con providers stubbeados.
- **`HttpClientTestingModule`** para mockear las llamadas REST.
- **`provideRouter([])`** para tests de componentes con routing.
- **Page Object pattern** para tests E2E (encapsular selectores y acciones por pantalla).

---

## CI — pipeline de tests

```yaml
# .github/workflows/backend-ci.yml (resumen)
- mvn -B clean verify
- mvn jacoco:report
- bash <(curl -s https://codecov.io/bash) -f target/site/jacoco/jacoco.xml  # opcional
- if cobertura global < 80 OR cobertura RuleValidator < 90: exit 1
```

```yaml
# .github/workflows/frontend-ci.yml (resumen)
- npm ci
- npm run lint
- npm run test -- --watch=false --code-coverage --browsers=ChromeHeadless
- npm run build -- --configuration=production
```

```yaml
# .github/workflows/e2e.yml (resumen, corre en push a develop/main)
- docker-compose up -d   # backend + frontend + postgres
- wait-on http://localhost:8080/actuator/health
- wait-on http://localhost:4200
- npx cypress run --browser chrome
```

---

## Reglas para tests del Game Engine

Por su criticidad, el motor tiene reglas extra:

1. **Cero dependencia de Spring** en los tests unitarios del engine. Construir el componente con `new` + mocks de colaboradores. Esto valida el aislamiento de la capa.
2. **Cada test cita un RF** en su `@DisplayName` cuando aplique.
3. **Caso happy + casos borde + casos de error**. Ejemplo `DamageCalculator`:
   - Happy: daño base sin modificadores.
   - Borde: debilidad ×2 con resistencia −20 simultánea.
   - Borde: resistencia con resultado negativo → mínimo 0.
   - Error: ataque sin Energía suficiente (debería rechazarse en `RuleValidator`, no llegar al calculator).
4. **Determinístico**. Los tests que dependen de lanzamientos de moneda usan un `CoinFlipper` mockeado.
5. **Rápidos**. Suite unitaria del engine debe correr en **< 5 segundos** en máquina del dev.

---

## Anti-patrones

- **Tests sin assertions** — solo `verify(mock).method()` sin chequear el estado. Asegurate de validar el resultado, no solo la interacción.
- **Tests que dependen del orden de ejecución** — cada test es independiente.
- **`@Disabled` sin comentario** — si está disabled, explicar por qué y abrir issue.
- **Tests que duran > 5s** sin razón — investigar (probablemente acceso a red o DB innecesario).
- **Coverage gaming** — escribir tests que ejecutan código sin validar comportamiento, solo para subir el %. El reviewer rechaza esto.
- **Mockear lo que estás testeando** — si estás testeando `DamageCalculator`, no lo mockees. Mockeá sus colaboradores.

---

## Smoke test rápido (pre-PR)

Antes de pedir review, correr esto local:

```bash
# Backend
cd backend
./mvnw clean verify

# Frontend
cd ../frontend
npm run lint && npm run test -- --watch=false && npm run build

# Si tocaste WebSocket o flujo de partida — correr E2E
npx cypress run --spec "cypress/e2e/full-match.cy.ts"
```

Si todo verde → push y abrí PR.
