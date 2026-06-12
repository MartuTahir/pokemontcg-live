# Workflow

GitFlow, commits, code review, ciclo SDD opcional, quality gates. **Todo dev del equipo debe leer este archivo antes de su primer PR.**

---

## GitFlow

Workflow obligatorio para el TPI (RNF-02). Cinco tipos de ramas:

### Ramas permanentes

- **`main`** — estado productivo del TPI. Solo recibe merges de `release/*` y `hotfix/*`. **Cada commit en `main` debe ser una versión entregable.**
- **`develop`** — integración. Todas las features se mergean acá primero. Debe estar siempre en estado verde (tests pasando, build OK).

### Ramas temporales

- **`feature/<scope>-<descripción-kebab>`** — features nuevas. Nacen de `develop`, mueren en `develop` vía PR.
  - Ejemplos: `feature/engine-damage-calculator`, `feature/deck-builder-validation`, `feature/ws-state-sync`.
- **`release/<version>`** — preparación de una release. Nacen de `develop`, mergean a `main` y a `develop`.
  - Ejemplos: `release/v1.0`, `release/v1.1`.
- **`hotfix/<descripción>`** — arreglos urgentes en producción. Nacen de `main`, mergean a `main` y a `develop`.
  - Ejemplo: `hotfix/damage-calculation-off-by-one`.

### Reglas

- Nadie pushea directo a `main` ni `develop`. **Branch protection en GitHub** configurado.
- Cada PR contra `develop` requiere **mínimo 2 approves** (equipo grande).
- Cambios al Game Engine, `docs/game-rules.md` o `docs/api-contract.md` requieren **1 approve adicional del Tech Lead**.
- Merge commit por default (preserva la historia de la rama). Si la rama tiene commits ruidosos o intermedios poco útiles, se puede squash and merge (decisión del reviewer).
- Branch auto-delete después del merge.

### Diagrama

```
main         ●─────────────────●─────────────────●  (v1.0, v1.1)
              \               / \               /
               \             /   \             /
release         ●──●──●──●──●     ●──●──●──●──●     (release/v1.0, release/v1.1)
                /                   /
develop  ●──●──●──●──●──●──●──●──●──●──●──●──●──●
            \  /          \  /
feature      ●●            ●●                       (feature/xxx)
```

---

## Naming de ramas

`<tipo>/<scope>-<descripción-kebab>`

| Tipo | Cuándo |
|---|---|
| `feature` | Nueva funcionalidad |
| `fix` | Bugfix sobre `develop` (no es hotfix de producción) |
| `refactor` | Cambio sin nueva funcionalidad |
| `docs` | Solo cambios en `docs/`, `README`, `AGENTS.md` |
| `chore` | Tooling, deps, config |
| `test` | Solo agrega/refactoriza tests |
| `release` | Preparación de release |
| `hotfix` | Arreglo urgente sobre `main` |

**Scopes recomendados**: `engine`, `match`, `deck`, `card`, `web`, `ws`, `ui-lobby`, `ui-deck-builder`, `ui-board`, `db`, `auth`, `ci`.

**Ejemplos**:

- `feature/engine-status-effect-manager`
- `feature/ui-board-drag-and-drop`
- `fix/deck-validation-copy-limit-count`
- `docs/game-rules-clarify-mulligan`
- `chore/upgrade-spring-boot-3.2`

---

## Commits

Convenciones de **Conventional Commits**:

```
<tipo>(<scope>): <descripción imperativa, sin punto final>

[cuerpo opcional con detalle]

[footer opcional con BREAKING CHANGE: o refs a issues]
```

**Tipos**: `feat`, `fix`, `refactor`, `docs`, `style`, `test`, `chore`, `perf`, `ci`, `build`.

**Reglas**:

- Imperativa: "add", "fix", "remove" — NO "added", "fixes", "removes".
- Sin punto final.
- Primera línea ≤ 72 caracteres.
- Cuerpo explica el **por qué**, no el qué (el diff dice el qué).

**Ejemplos**:

```
feat(engine): add damage calculator with weakness and resistance

Implements the 7-step damage pipeline from RF-01c using Chain of Responsibility.
Tests cover weakness x2, resistance -20, and modifier accumulation.

Closes #42
```

```
fix(deck): allow unlimited basic energies in deck validation

Previously the validator counted basic energies against the 4-copy limit,
which contradicts RF-04. Now ENERGIA_BASICA is exempted.
```

```
docs(game-rules): clarify status effect processing order

Adds explicit order (Poisoned → Burned → Asleep → Paralyzed) and a worked
example showing simultaneous Burned + Poisoned + Paralyzed.
```

**NO usar**:

- "WIP" → si está WIP, no PR todavía.
- "stuff", "various changes", "small fixes" → ser específico.
- Co-Authored-By (no agregar atribuciones de IA al commit).

---

## Pull Requests

### Template

Cada PR debe usar este template (configurar `.github/pull_request_template.md`):

```markdown
## Qué cambia

[1-2 párrafos. Foco en el "qué" y el "por qué".]

## Cómo probarlo

[Pasos para validar localmente.]

## Checklist

- [ ] Tests unitarios agregados/actualizados
- [ ] Cobertura JaCoCo sigue en ≥ 80% global y ≥ 90% en componentes críticos
- [ ] `mvn clean verify` pasa local
- [ ] `ng lint && ng test --watch=false` pasa local
- [ ] Swagger/OpenAPI actualizado si se agregaron/modificaron endpoints
- [ ] Docs actualizados si se cambian reglas/contratos
- [ ] No introduce vulnerabilidades CRITICAL/HIGH

## Refs

Closes #N · Tracking #M
```

### Reglas de review

- **2 approves mínimos**.
- Cambios al Game Engine → **1 approve adicional del Tech Lead**.
- Cambios a `docs/game-rules.md` o `docs/api-contract.md` → reviewer aprueba **explícitamente** la modificación del contrato.

### Convención: actualizar el roadmap al cerrar tareas de fase

El [roadmap](./roadmap.md) tiene una **tabla de status por fase**. Es la fuente de verdad de qué está hecho y qué desbloquea qué.

Reglas:

1. **Si tu PR cierra una issue listada en la tabla de status de una fase**, marcá la fila correspondiente como ✅ en el mismo PR (mismo commit que cierra la issue).
2. **Si tu PR cierra la última issue pendiente de una fase**, además:
   - Cambiá el encabezado de la fase a `## Fase X — Nombre ✅ COMPLETA`.
   - Si la fase desbloquea a otras (ver "Orden y dependencias" de cada fase), avisá en el canal del equipo a quien estaba esperando.
3. **El reviewer del PR debe pedir explícitamente este cambio** si falta. No mergear sin el roadmap actualizado.
4. El PR template incluye los checkboxes correspondientes — usalos.

**Por qué:** sin esto, las fases que corren en paralelo terminan bloqueadas porque nadie sabe que su dependencia ya está lista. Es la diferencia entre 30 días útiles y 30 días reales.
- El autor **NO se auto-aprueba**.
- Si el PR tiene > 400 líneas cambiadas, considerar partirlo en PRs encadenados (chained PRs).

### Tamaño objetivo

- **Ideal**: ≤ 400 líneas cambiadas (sin contar tests + lockfiles).
- **Máximo razonable**: 700 líneas.
- **Más grande**: requiere justificación explícita ("size:exception" label) y aprobación del Tech Lead.

---

## Quality gates (antes de pushear)

### Backend

```bash
cd backend
./mvnw clean verify
```

Esto corre:

1. Compilación (Java 21, sin warnings).
2. Tests unitarios (JUnit 5).
3. Tests de integración (`@SpringBootTest` cuando aplique).
4. Cobertura JaCoCo (falla el build si está bajo el umbral).
5. (Opcional) `dependency-check` para vulnerabilidades.

### Frontend

```bash
cd frontend
npm run lint
npm run test -- --watch=false --code-coverage
npm run build -- --configuration=production
```

### Pre-commit hook (recomendado)

Configurar con Husky o pre-commit:

```yaml
# .pre-commit-config.yaml
repos:
  - repo: local
    hooks:
      - id: backend-tests
        name: Backend tests
        entry: bash -c 'cd backend && ./mvnw test'
        language: system
        pass_filenames: false
      - id: frontend-lint
        name: Frontend lint
        entry: bash -c 'cd frontend && npm run lint'
        language: system
        pass_filenames: false
```

---

## CI/CD

Mínimo a configurar en GitHub Actions:

| Workflow | Trigger | Pasos |
|---|---|---|
| `backend-ci.yml` | push/PR | mvn verify + cobertura JaCoCo + upload artifacts |
| `frontend-ci.yml` | push/PR | ng lint + ng test + ng build |
| `e2e.yml` | push a `develop`/`main` | Levanta backend + frontend, corre Cypress/Playwright |

CI debe **bloquear el merge** si alguno falla.

---

## Ciclo SDD (opcional, recomendado para Game Engine y WebSockets)

Para cambios no triviales, usar el flujo SDD (gentle-ai) si está disponible:

```
/sdd-new <change-name>    ← arrancar (explore + proposal)
/sdd-continue             ← siguiente fase (spec → design → tasks → apply → verify → archive)
```

Beneficios:

- Forzás un diseño antes de implementar.
- Las decisiones quedan documentadas (en `openspec/` o Engram).
- Verify chequea que la implementación cumpla las specs.

**Cuándo usarlo**:

- Sí: nuevo componente del Game Engine, cambio en API contract, refactor cross-cutting.
- No: agregar un endpoint chico ya contractualizado, ajustar copy de un mensaje, bumpear una dep.

---

## Code Review — guía rápida para reviewers

1. **Leer la descripción del PR primero**. ¿Tiene sentido el cambio?
2. **Pasar por los tests**. ¿Cubren los casos de RF-XX que toca el PR?
3. **Revisar el diff de código**. Foco en:
   - ¿Sigue los patrones del proyecto (Strategy, Chain of Responsibility, etc.)?
   - ¿El Game Engine queda aislado? (sin imports a `org.springframework.web.*`).
   - ¿Se respeta el shape del `MatchStateDTO` (mano del oponente filtrada)?
   - ¿Hay manejo de errores robusto?
   - ¿TypeScript estricto sin `any` sin justificar?
4. **Correr local si tenés dudas**. El CI es bueno pero no infalible.
5. **Comentar en línea**. Específico y accionable. "Esto puede romper X cuando Y" mejor que "no me gusta".
6. **Aprobar o pedir cambios**. No dejar PRs colgados sin feedback.

---

## Anti-patrones de workflow

- **Mergear sin tests** → bloqueo automático del CI.
- **PRs gigantes** (> 700 líneas) sin justificar → pedir partir.
- **Force push** a ramas compartidas → prohibido. Solo en ramas propias.
- **Commits "WIP"** o "stuff" en `develop` → rechazar el PR.
- **Merge de `feature/x` a `feature/y`** → solo si Y depende de X, y debe documentarse en la descripción.
- **Saltarse el code review** porque "es urgente" → no.
