---
description: Renombrar las recetas y scripts de test a la nomenclatura test-<online|offline>-<fast|slow|long-running> y quitar todo «explore» (Bombadil pasa a llamarse bombadil-*).
---

# Renombrar las recetas de test a `test-<online|offline>-<duración>`

Reorganizar `justfile`, `scripts/` y `src/test/explore/` para que los tests se llamen según dos dimensiones: **offline|online** (según si la app está arrancada) y **fast|slow|long-running** (según la duración).
Se eliminan los nombres antiguos (`test-isolated`, `test-live`, `test-smoke`, `test-explore`) y toda mención de «explore».

## Intención

Hoy las recetas de test tienen nombres sueltos (`test-isolated`, `test-live`, `test-smoke`, `test-explore`) que no dicen ni si necesitan la app arrancada ni cuánto tardan, y «explore» es un nombre vago para lo que en realidad es Bombadil.
Se quiere una nomenclatura de seis celdas, de modo que el nombre diga qué se ejecuta y que cada tipo de test futuro (jqwik, por ejemplo) tenga ya su sitio.
Al acabar: `just` lista las seis recetas `test-*`, cada una con su script en `scripts/`, y no queda ninguna referencia a «explore» en nombres, rutas ni documentación.

## Contexto

Estado actual (leído del repo):

- `justfile` (raíz): recetas `test-isolated` (`./gradlew test` inline), `test-live` (`scripts/test-live.sh`), `test-smoke` (`scripts/test-smoke.sh`), `test-explore` (`scripts/test-explore.sh`). Su encabezado dice que los nombres de receta son un «contrato» para los skills.
- `scripts/test-live.sh` ejecuta `npx playwright test src/test/e2e`; `scripts/test-smoke.sh`, `npx playwright test src/test/e2e/smoke-test-desarrollador`. Ambos usan `exigir_app_arrancada` de `scripts/lib/comun.sh`.
- `scripts/test-explore.sh` lanza las vueltas de Bombadil (`VUELTAS`, `MINUTOS`, `ROLES`), escribe los logs en `.run/flujo/` y llama a `scripts/test-explore-usuario.sh`.
- `scripts/test-explore-usuario.sh` hace una sola ejecución con Bombadil; usa `src/test/explore/login-cookies.mjs` y `src/test/explore/spec.ts` por defecto, y escribe `.run/bombadil-<spec>.log` y `.run/bombadil-<spec>-trace.bin`.
- `src/test/explore/` contiene `comun.ts`, `spec.ts`, `spec-{alumno,administrativo,secretario,director,profesor}.ts`, `login-cookies.mjs` y `usuarios-demo.mjs`.
- `agent_docs/deploy.md` (sección «Probar los tests» / recetas, líneas ~29-31) documenta las recetas actuales y `test-explore-usuario.sh`.
- Estado de git al planificar: `scripts/test-explore.sh` aparece como renombrado en el índice a `scripts/test-explore-usuario.sh` y hay además un `scripts/test-explore.sh` nuevo sin trackear. Usar `git mv` para no perder el historial y no deshacer el renombrado ya en el índice.
- No hay `agents_wiki/` ni `agents_plans/` previos: no hay wiki que actualizar. Ningún skill del repo llama a las recetas antiguas; solo las citan `justfile` y `agent_docs/deploy.md`.
- `crapCheck` depende de `jacocoTestReport`, que depende de `test` (`build.gradle`), así que `./gradlew test cpdCheck crapCheck` basta para las dos comprobaciones de calidad.

## Cuerpo: las seis recetas

| Receta | Script | Qué ejecuta |
|---|---|---|
| `test-offline-fast` | `scripts/test-offline-fast.sh` | `./gradlew test cpdCheck crapCheck` |
| `test-offline-slow` | `scripts/test-offline-slow.sh` | `./gradlew pitest` |
| `test-offline-long-running` | `scripts/test-offline-long-running.sh` | Sale con error 1 y un aviso: «jqwik aún no está configurado en el proyecto» |
| `test-online-fast` | `scripts/test-online-fast.sh` (antes `test-smoke.sh`) | Smoke de Playwright (`src/test/e2e/smoke-test-desarrollador`) |
| `test-online-slow` | `scripts/test-online-slow.sh` (antes `test-live.sh`) | Todo el E2E de Playwright (`src/test/e2e`) |
| `test-online-long-running` | `scripts/test-online-long-running.sh` (antes `test-explore.sh`) | Vueltas de Bombadil |

Otros renombrados:

- `scripts/test-explore-usuario.sh` → `scripts/bombadil-usuario.sh` (capa baja, sin receta de `just`).
- `src/test/explore/` → `src/test/bombadil/` (con todo su contenido).
- `.run/flujo/` → `.run/bombadil/` (logs de cada vuelta: `.run/bombadil/vuelta-NN-<rol>.log`).

Se mantiene: las variables `VUELTAS`, `MINUTOS` y `ROLES`; los nombres `.run/bombadil-<spec>.log` y `.run/bombadil-<spec>-trace.bin`; las palabras «explorar/exploración» en la prosa de los comentarios que describen el comportamiento; las recetas `build`, `start`, `stop`, `status`, `info`, `dev`.

## Tareas

- [✅] Renombrar con `git mv` (no con `mv`), desde la raíz del repo: `src/test/explore` → `src/test/bombadil`; `scripts/test-explore-usuario.sh` → `scripts/bombadil-usuario.sh`; `scripts/test-live.sh` → `scripts/test-online-slow.sh`; `scripts/test-smoke.sh` → `scripts/test-online-fast.sh`. El `scripts/test-explore.sh` actual está sin trackear: hacerle `git add` y luego `git mv scripts/test-explore.sh scripts/test-online-long-running.sh`. Hecho cuando esos seis nombres existan y `git status` los muestre como renombrados, no como borrados y creados.
- [✅] En `scripts/bombadil-usuario.sh`: cambiar `src/test/explore/` por `src/test/bombadil/` (spec por defecto `src/test/bombadil/spec.ts` y `login-cookies.mjs`), y poner al día los comentarios de cabecera (el nuevo nombre del script, y que lo llama `test-online-long-running.sh`). Hecho cuando no contenga la palabra `explore`.
- [✅] En `scripts/test-online-long-running.sh`: llamar a `scripts/bombadil-usuario.sh`; cambiar `src/test/explore/spec-$rol.ts` por `src/test/bombadil/spec-$rol.ts`; el directorio de logs `.run/flujo` por `.run/bombadil` (en el `mkdir -p` y en el `tee`); y en los comentarios `just test-explore` por `just test-online-long-running`. Se mantienen `VUELTAS`, `MINUTOS` y `ROLES`. Hecho cuando no contenga la palabra `explore` ni `flujo`.
- [✅] En las specs de `src/test/bombadil/` (`spec.ts`, `spec-*.ts`, `comun.ts`, `usuarios-demo.mjs`, `login-cookies.mjs`): reemplazar las referencias a `scripts/test-explore-usuario.sh` por `scripts/bombadil-usuario.sh` y a `just test-explore` por `just test-online-long-running` (están en el comentario de la primera línea de cada spec), y cualquier ruta `src/test/explore` por `src/test/bombadil`. NO tocar los identificadores ni la prosa con «explorar/exploración» (`explorarVisor`, `MOTIVOS_EXPLORACION`...). Hecho cuando `grep -rn "explore" src/test/bombadil` no devuelva nada.
- [✅] Crear `scripts/test-offline-fast.sh`, `scripts/test-offline-slow.sh` y `scripts/test-offline-long-running.sh`, ejecutables (`chmod +x`), con el mismo estilo que `scripts/test-online-slow.sh` (shebang `#!/usr/bin/env bash`, comentario de una línea, `set -euo pipefail`). `test-offline-fast.sh` ejecuta `./gradlew test cpdCheck crapCheck`; `test-offline-slow.sh`, `./gradlew pitest`; `test-offline-long-running.sh` escribe en stderr «jqwik aún no está configurado en el proyecto: no hay tests offline long-running» y sale con 1. Estos tres no necesitan `source scripts/lib/comun.sh` ni la app arrancada. Hecho cuando los tres existan y `test-offline-long-running.sh` salga con 1.
- [✅] Actualizar `scripts/test-online-fast.sh` y `scripts/test-online-slow.sh`: el comentario de cabecera con su nuevo nombre; el contenido (el `npx playwright test ...`) no cambia.
- [✅] Reescribir las recetas de test del `justfile`: quitar `test-isolated`, `test-live`, `test-smoke` y `test-explore`, y crear las seis recetas de la tabla de arriba, cada una con un comentario de una línea encima (qué hace; las online dicen «Necesita la app arrancada: no la arranca.») y su línea `scripts/<receta>.sh`. Reescribir el encabezado del justfile (líneas 1-2): ya no habla de los nombres antiguos; que cite las seis recetas `test-<offline|online>-<fast|slow|long-running>` y siga diciendo que el contrato (nombres, salida y códigos de salida) no se cambia. Hecho cuando `just --list` muestre las seis recetas y ninguna de las antiguas.
- [✅] Actualizar `agent_docs/deploy.md` (zona de las líneas 29-31 y la sección «Probar los tests»): sustituir la descripción de `test-isolated`, `test-live`, `test-smoke` y `test-explore` por una tabla o lista con las seis recetas (dimensión online/offline, duración y qué ejecuta cada una, con `test-offline-long-running` marcada como reservada para jqwik y que de momento sale con error); documentar `scripts/bombadil-usuario.sh <minutos> <seguir> <usuario> <contraseña> [spec]` en vez de `test-explore-usuario.sh`, y que las specs están en `src/test/bombadil/` y los logs de cada vuelta en `.run/bombadil/`. Mantener el resto del contenido sobre Bombadil. Seguir las reglas de Markdown del `CLAUDE.md` (una frase por línea, sin cortar a anchura fija). Hecho cuando no contenga `explore` ni los cuatro nombres antiguos.
- [✅] Comprobar que todo funciona: (1) `grep -rIn -i "explore" justfile scripts agent_docs src/test package.json CLAUDE.md` no devuelve nada (las `.claude/` y `src/main/webapp` quedan fuera: sus «explor…» son otra cosa); (2) `grep -rIn -E "test-(isolated|live|smoke)" justfile scripts agent_docs .claude` no devuelve nada; (3) `just` lista las seis recetas `test-*`; (4) `scripts/test-offline-long-running.sh` sale con 1 y el aviso; (5) `just test-offline-fast` termina bien; (6) con la app arrancada (`just stop build start`), `just test-online-fast` pasa y `ROLES=alumno VUELTAS=1 MINUTOS=1 just test-online-long-running` arranca Bombadil y deja el log en `.run/bombadil/vuelta-01-alumno.log`. Si algo falla, arreglarlo y repetir; no marcar la tarea hasta que pasen.

La wiki no se actualiza: el proyecto no tiene `agents_wiki/`.

## Decisiones

Todas tomadas con el usuario; ninguna es candidata a ADR (son convenciones de nombres de recetas, ya documentadas en `agent_docs/deploy.md`).

- Dos dimensiones: **offline|online** (la app está o no arrancada) × **fast|slow|long-running**; todas las recetas empiezan por `test-` (`test-online-fast`, `test-offline-long-running`...).
- offline-slow se fusiona con offline-fast porque no tarda más de un minuto: `test-offline-fast` = `./gradlew test cpdCheck crapCheck` (tests JUnit con JaCoCo más las dos comprobaciones de calidad, sin recompilar todo el build ni `GenerateDocs`/`countLines`).
- PIT va en `test-offline-slow`; jqwik será `test-offline-long-running` (mismo tipo de test que Bombadil, pero para unitarios en vez de para la app).
- `test-offline-long-running` se crea ya, aunque jqwik no esté en el proyecto, y sale con error y un aviso.
- «Long» se llama siempre `long-running`.
- El script de una ejecución con Bombadil se llama `bombadil-usuario.sh`, las specs van en `src/test/bombadil/` y los logs de vueltas en `.run/bombadil/`.
- «Nada de explore» abarca nombres, rutas y referencias; la prosa con «explorar/exploración» y los identificadores `explorarVisor`/`MOTIVOS_EXPLORACION` se quedan.
- Los nombres antiguos se eliminan, sin alias.
- Los scripts de las recetas offline van también a `scripts/*.sh` y `test-offline-slow` es `./gradlew pitest` sin `clean` (estas dos las propuse yo y el usuario las aceptó al pedir guardar el plan).

## Documentación

Solo `agent_docs/deploy.md` (tarea 7). No hay wiki.

## Dudas pendientes

Ninguna.

## Descartado

- Dejar offline-slow como celda aparte (`just build` completo): no tarda más de un minuto, así que se fusiona con offline-fast.
- Que `test-offline-fast` sea `./gradlew build` (idéntico a `just build`): duplicaría la receta y arrastraría `GenerateDocs` y `countLines`.
- Que `test-offline-fast` sea solo `./gradlew test`: dejaría `cpdCheck` y `crapCheck` fuera de los seis tipos.
- Alias de los nombres antiguos: el usuario quiere renombrar del todo y en este repo nadie los usa.
- Llamar al script de Bombadil `test-online-long-running-usuario.sh`: no dice que es Bombadil.
- Cambiar «explorar/exploración» también en la prosa y en los identificadores: toca demasiadas líneas de las specs sin aportar al renombrado.

## Fuera de alcance

- Añadir jqwik (dependencia en `build.gradle`, tests y tarea de Gradle): solo se reserva la receta.
- Medir tiempos reales de cada celda ni partir `test-online-slow` en una suite «críticos» y otra completa.
- Separar con etiquetas de JUnit los unitarios rápidos de los lentos.
- Cambiar `just build`, `start`, `stop`, `status`, `info` o `dev`.
- Cambiar el comportamiento de Bombadil, de las specs o de los E2E de Playwright.
