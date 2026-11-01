---
name: k-code-quality-proyecto
description: Convenciones de código propias de la secretaría virtual sobre Axelor — controladores, fronteras entre subsistemas, capa de servicio (JPQL en el repositorio, `@Transactional`), DI/Guice, invariantes del modelo en el `domains.xml`, zona horaria (`Convert.defaultZoneId`) y Error Prone sin warnings. Úsalo al escribir o revisar controladores, servicios, accesos entre subsistemas, DI, `domains.xml` o código con fechas. Es una de las lentes de `k-code-quality`.
---

# k-code-quality-proyecto

Convenciones del proyecto que no se deducen del código genérico; lo cargan `k-code-quality` (paraguas) y el agente `developer-code-reviewer/agents/proyecto.md`.
Al escribir o revisar controladores, servicios, accesos entre subsistemas, DI/Guice, `domains.xml` o código con fechas, lee `proyecto.md`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `proyecto.md` | Controladores Axelor, fronteras entre subsistemas, capa de servicio, DI/Guice, invariantes en el `domains.xml`, zona horaria (`Convert.defaultZoneId`), Error Prone | Al escribir o revisar controladores, servicios, fronteras entre subsistemas, DI/Guice, `domains.xml` o fechas/zona horaria |
