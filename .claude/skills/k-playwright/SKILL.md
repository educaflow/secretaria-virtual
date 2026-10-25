---
name: k-playwright
description: Testing E2E con Playwright en la secretaría virtual — las dos integraciones disponibles para Claude (Playwright Test Agents vía MCP con los subagentes planner/generator/healer, y Playwright Agent CLI vía comandos shell), las convenciones del proyecto sobre dónde van y cómo se llaman los `.desc.md`/`.spec.ts`, y el criterio de cuándo usar cada herramienta. Úsalo al crear, ejecutar o arreglar tests E2E, al verificar una pantalla de la app en el navegador o al dudar dónde va o cómo se llama un test.
---

# k-playwright

Cubre cómo se hacen los tests end-to-end de la aplicación con **Playwright** y las dos formas que tiene Claude Code de pilotarlo; lo cargan `sdd-create-tests-e2e`, `sdd-debug-with-test-e2e-desc` y `developer-repair-e2e-tests`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `test-agents.md` | Los **Playwright Test Agents** (vía MCP): subagentes `planner`, `generator`, `healer` de `.claude/agents/`; flujo plan → test → heal. | «Crear tests de la pantalla X» (planner + generator) o «los tests fallan» (healer). |
| `agent-cli.md` | La **Playwright Agent CLI** (`playwright-cli`): pilotar el navegador desde Bash, headless y barato en tokens. | «Abre la app y comprueba Y». |
| `conventions.md` | Convenciones del proyecto: carpeta de `src/test/e2e/` espejo de la ruta del código (`system`, `subsystem`, `tramites`), pares `<base>.desc.md` ↔ `<base>.spec.ts`, helper `_support/auth.ts`, `seed.spec.ts`, URLs, ejecución y arranque de la app. | «¿Dónde va este fichero / cómo se llama?» y al escribir o ejecutar un test. |
| `when-to-use.md` | Criterio de decisión: cuándo Test Agents, cuándo Agent CLI, cuándo `npx playwright test` directo. | Duda sobre qué herramienta usar. |

## Contexto rápido

URL base y login de la app → `conventions.md` §«URLs».

Las dos integraciones (Test Agents y Agent CLI) ya están instaladas (→ `test-agents.md` §«Infraestructura instalada» y `agent-cli.md` §«Comandos»).

- Antes de elegir herramienta, lee `when-to-use.md`.
- Al lanzar planner, generator o healer, lee `test-agents.md`.
- Al pilotar el navegador con `playwright-cli`, lee `agent-cli.md`.
- Al decidir dónde va o cómo se llama un test, o al escribirlo o ejecutarlo, lee `conventions.md`.
