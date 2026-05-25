# Contributing

Onboarding paso a paso para devs nuevos del equipo. **Leer antes del primer commit.**

---

## 1. Setup local

### Requisitos

- Java 21+ (recomendado: `sdkman install java 21.0.x-tem`)
- Node.js 20+ y npm
- PostgreSQL 16+ (recomendado: docker)
- Maven 3.9+ (o usar el wrapper `./mvnw`)
- Git con tu `user.name` y `user.email` configurados

### Clonar y arrancar

```bash
git clone https://github.com/2026-P3-BE/tpi-pokemon-2w2-04.git
cd tpi-pokemon-2w2-04

# 1. Levantar Postgres con docker
docker compose up -d postgres

# 2. Backend
cd backend
cp .env.example .env  # editar si hace falta
./mvnw flyway:migrate
./mvnw spring-boot:run

# 3. Frontend (en otra terminal)
cd frontend
npm install
npm start
```

App en `http://localhost:4200`. API en `http://localhost:8080`. Swagger en `http://localhost:8080/swagger-ui.html`.

> **Importante:** correr `npm install` en `FE/` activa automáticamente los **hooks de pre-commit con Husky** (script `prepare`). A partir de ese momento, cada `git commit` corre `ng lint --fix` sobre los archivos `.ts/.html` staged. Si lint falla, el commit se rechaza. El hook está en `.husky/pre-commit` y solo procesa archivos dentro de `FE/`.

### Verificar que todo anda

```bash
# Backend
cd BE && mvn clean verify   # debe pasar verde: enforcer + Checkstyle + PMD + JaCoCo ≥ 80%

# Frontend
cd FE && npm run lint && npm run test -- --watch=false
```

`mvn verify` corre además el **maven-enforcer-plugin** que valida: Java ≥ 21, Maven ≥ 3.8, sin dependencias duplicadas, convergencia de versiones.

Si algo falla → abrí un issue con label `onboarding` antes de tocar nada.

---

## 2. Lectura obligatoria (en este orden)

1. **[AGENTS.md](./AGENTS.md)** — constitución del proyecto. 5 minutos.
2. **[docs/product.md](./docs/product.md)** — glosario del dominio. Si no sabés qué es un Pokémon-EX o cómo funciona Mulligan, leelo despacio.
3. **[docs/architecture.md](./docs/architecture.md)** — capas y patrones obligatorios.
4. **[docs/workflow.md](./docs/workflow.md)** — GitFlow, commits, PRs.
5. **[docs/game-rules.md](./docs/game-rules.md)** — **léelo si vas a tocar el Game Engine**. Si no, basta con conocer el glosario.

Total: ~45 minutos de lectura. Vale la pena.

---

## 3. Tu primera contribución

### Buscar issue

Issues con label `good first issue` están pensadas para nuevos. Casos típicos:

- Agregar un test que falta para un caso borde del `DamageCalculator`.
- Implementar una `EffectStrategy` puntual de una carta de Entrenador.
- Mejorar un mensaje de error del Deck Builder.
- Agregar una página o componente del frontend ya diseñado.

### Workflow

```bash
# 1. Asegurate que tu develop está actualizado
git checkout develop
git pull origin develop

# 2. Crear rama
git checkout -b feature/<scope>-<descripcion-kebab>

# 3. Trabajar — commits chicos y temáticos
git add <archivos>
git commit -m "feat(scope): add X"

# 4. Antes de pushear: smoke test
cd backend && ./mvnw clean verify
cd ../frontend && npm run lint && npm run test -- --watch=false

# 5. Push
git push -u origin feature/<scope>-<descripcion-kebab>

# 6. Abrir PR en GitHub contra develop
gh pr create --base develop
```

### Pedir review

Etiquetar a 2 reviewers (al menos uno con experiencia en el área del cambio). Si tocás Game Engine → etiquetar al Tech Lead.

---

## 4. Convenciones de código

### Java

- Java 21+. Usar `records` para DTOs, `switch` expressions, `var` cuando agrega claridad.
- Naming: clases `PascalCase`, métodos `camelCase`, constantes `SCREAMING_SNAKE_CASE`.
- Sin comentarios redundantes — el código se documenta solo. Comentar el **por qué** cuando no es obvio.
- Inmutabilidad por default. Mutación solo donde sea necesario.
- Validar precondiciones con `Objects.requireNonNull` o `Optional`.
- Excepciones específicas (`RuleViolationException`, `MatchNotFoundException`), no `RuntimeException` genérica.

### TypeScript / Angular

- TypeScript estricto (`strict: true`). Sin `any` sin comentario justificativo.
- Componentes standalone (default en Angular 21+).
- `OnPush` change detection donde aplique.
- RxJS: usar `takeUntilDestroyed()` para auto-unsubscribe.
- Componentes: prefijo `app-`. Selectores en kebab-case. Templates `.html` separados si pasan las 30 líneas.

### Estructura de paquetes

**Backend**: ver [architecture.md](./architecture.md#estructura-del-repo-monorepo).

**Frontend**: feature folder pattern. Cada feature tiene su propio `components/`, `services/`, `models/`.

---

## 5. Memoria persistente (Engram)

Si tenés Engram MCP configurado en tu setup local, te servirá para no perder contexto entre sesiones con Claude / Cursor. **Es local por máquina**.

**Decisiones team-wide NO van a Engram** — van a `docs/` y se commitean. Esto incluye:

- Interpretaciones del Rulebook → `docs/game-rules.md`.
- Cambios de contrato REST/WS → `docs/api-contract.md`.
- Decisiones de arquitectura → `docs/architecture.md`.

---

## 6. Comunicación del equipo

- **Canal asincrónico** (Discord / Slack — definir): updates diarios.
- **Daily de 15 min** (sincrónica si es posible, asincrónica si no).
- **Demo + retro cada viernes**.
- **Pair / mob programming** semanal del Game Engine (especialmente al principio).
- **Decisiones técnicas** se discuten en PR o en un issue, no en chat efímero. Si quedó algo importante en chat → resumir en un issue o doc.

---

## 7. Preguntas frecuentes

### ¿Puedo usar Claude / Copilot / Cursor para esto?

Sí. Está explícitamente permitido. **Pero**:

- Vos sos responsable del código que pusheás. Si la IA genera algo que viola las reglas (ej: una decisión de juego en el frontend), es tu PR el que se rechaza.
- Leé AGENTS.md y los docs. La IA no los conoce de memoria — necesita el contexto del repo.
- Si la IA mete `any` en TypeScript o llama a `pokemontcg.io` desde el motor, **arreglalo**.

### ¿Qué hago si encuentro una contradicción entre el XY1 Rulebook y el TPI?

Frená. Abrí un issue con label `rule-clarification`. El Tech Lead decide cómo se resuelve y actualiza `docs/game-rules.md`.

### ¿Puedo agregar una librería al `pom.xml` o `package.json`?

Sí, pero:

- Justificá en el PR por qué la necesitás (qué problema resuelve, alternativas consideradas).
- Sin vulnerabilidades CRITICAL/HIGH (chequear con `mvn dependency-check:check` o `npm audit`).
- Licencia compatible (MIT, Apache 2.0, BSD).

### ¿Cómo corro solo los tests del Game Engine?

```bash
cd backend
./mvnw test -Dtest='com.utn.pokemontcg.engine.**'
```

### Mi cobertura JaCoCo es 79.8%, ¿qué hago?

Agregar tests hasta llegar a 80%. No bajar el threshold. El TPI lo evalúa.

### Mi PR tiene 600 líneas, ¿está bien?

Probablemente no. Considerá partir en PRs encadenados. Si justifica quedarse así → comentá en el PR explicando por qué.

---

## 8. Recursos del proyecto

- **TPI oficial**: PDF entregado por la cátedra (`TUP_3C_PIII_TPI_POKEMON_TCG.pdf`).
- **Reglamento oficial**: XY1 Rulebook (PDF entregado por la cátedra).
- **API de cartas**: <https://docs.pokemontcg.io>
- **Cliente oficial de referencia**: <https://tcg.pokemon.com/es-es/tcgl/> (Pokémon TCG Live, para ver UX).
- **Patrones de diseño**: <https://refactoring.guru/design-patterns> (en español).
- **GitFlow**: <https://nvie.com/posts/a-successful-git-branching-model/>.

---

¡Bienvenido al equipo! Si algo de este documento no quedó claro → abrí un issue con label `documentation`. Lo arreglamos.
