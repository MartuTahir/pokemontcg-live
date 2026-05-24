## Qué cambia

<!-- 1-2 párrafos. Foco en el "qué" y el "por qué", no el "cómo". -->

## Cómo probarlo

<!-- Pasos para validar localmente. -->

## Refs

Closes #

## Checklist

- [ ] Branch sale de `develop` (o `main` solo si es hotfix)
- [ ] Tests unitarios agregados/actualizados
- [ ] Cobertura JaCoCo ≥ 80% global (≥ 90% en RuleValidator, DamageCalculator, StatusEffectManager si toca el engine)
- [ ] `mvn clean verify` pasa local
- [ ] `ng lint && ng test --watch=false` pasa local
- [ ] Swagger/OpenAPI actualizado si se agregaron/modificaron endpoints
- [ ] `docs/` actualizados si se cambian reglas, contratos o flujos
- [ ] No introduce vulnerabilidades CRITICAL/HIGH

### Si este PR cierra la última issue pendiente de una fase

- [ ] Marqué la tarea como ✅ en la **tabla de status** de la fase correspondiente en [docs/roadmap.md](../docs/roadmap.md)
- [ ] Si era la última tarea de toda la fase, marqué la fase como **COMPLETA** en el encabezado
- [ ] Avisé en el canal del equipo a quien depende de esta fase para arrancar la siguiente

> **Por qué:** la próxima fase puede arrancar apenas se desbloquean sus dependencias. Si el roadmap no refleja el estado real, alguien queda esperando algo que ya está listo.
