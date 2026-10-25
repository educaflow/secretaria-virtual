# Criterio de uso — qué herramienta para qué tarea

En este proyecto coexisten **tres formas** de interactuar con Playwright.

## Modelo mental — dónde actúa la IA

- Un `.spec.ts` lleva IA **solo al generarlo** (generator); al ejecutarse con `npx playwright test` es determinista (sin IA ni tokens, repetible en CI) y si la UI cambia **falla**, que es lo que se quiere: un test existe para **detectar regresiones**.
- El Agent CLI lleva IA **en cada ejecución** y se adapta sobre la marcha: sirve para *explorar*, pero **MUST NOT** usarse como suite de tests, porque al improvisar puede pasar por encima de un bug real y **ocultar la regresión**.

**Tradeoff asumido a propósito**: el generator (MCP) cuesta bastantes más tokens que el Agent CLI, pero deja un artefacto **determinista y barato de re-ejecutar**; la resiliencia ante cambios legítimos de UI la aporta el **healer** bajo demanda, no la IA improvisando en cada run.

## Las tres opciones

| Herramienta | Cómo se usa | Documentada en |
|-------------|-------------|----------------|
| **Test Agents (MCP)** | Invocando subagentes `playwright-test-planner` / `generator` / `healer` | `test-agents.md` |
| **Agent CLI** | Ejecutando comandos `playwright-cli ...` por Bash | `agent-cli.md` |
| **`@playwright/test` directo** | `npx playwright test ...` por Bash | `conventions.md` |

## Árbol de decisión

```
¿Quieres construir o mantener tests E2E reutilizables?
├── Sí, diseñar plan de tests para una pantalla nueva
│   → planner (Test Agents)
├── Sí, convertir un plan ya hecho en .spec.ts
│   → generator (Test Agents)
├── Sí, los tests existentes fallan tras un cambio, o antes de un release
│   → healer (Test Agents)
└── No, solo quiero pilotar el navegador puntualmente
    │
    ├── ¿Para verificar manualmente un comportamiento tras un cambio de código?
    │   → Agent CLI (`playwright-cli open ...`)
    ├── ¿Para depurar un bug de UI viendo consola/network?
    │   → Agent CLI (`console`, `requests`)
    ├── ¿Para correr la suite existente y ver si pasa?
    │   → @playwright/test directo (`npx playwright test`)
    └── ¿Para abrir el informe HTML del último run?
        → @playwright/test directo (`npx playwright show-report`)
```

## Casos concretos

### "Crea tests para la pantalla de expedientes"

1. **planner** → `src/test/e2e/subsystem/expedientes/expedientes.desc.md`.
2. Revisa el plan con el usuario (→ `test-agents.md` §«Reglas para Claude al usar Test Agents»).
3. **generator** → el `.spec.ts` hermano de cada descripción, en `src/test/e2e/subsystem/expedientes/`.

### "Los tests de login se han roto"

`npx playwright test src/test/e2e/login` → **healer** sobre los que fallan → re-ejecuta.

### "Cambié el formulario de registro, ¿sigue funcionando?"

- Si **existe un test** que lo cubre → `npx playwright test src/test/e2e/subsystem/registroentradasalida/`.
- Si **no existe test** y solo quieres verificar una vez → Agent CLI (patrón en `agent-cli.md` §«Patrón de uso típico en este proyecto»).
- Si **debería existir test** y aún no → planner + generator para crearlo.

## Reglas duras

1. **Un `.desc.md` ↔ un `.spec.ts`** → `conventions.md` §«Descripción y test: mismo nombre base, misma carpeta».
2. **En escenarios complejos, no te saltes el planner.**
   Las reglas sobre revisar el plan antes de generar, editar a mano un `.spec.ts` generado y qué hace el healer ante un bug de la app → `test-agents.md` §«Reglas para Claude al usar Test Agents».
3. **No mezcles herramientas en una sola tarea.** Si has decidido usar Test Agents, no te pases a Agent CLI a mitad.
4. **El Agent CLI no escribe tests** → `agent-cli.md` §«Reglas para Claude al usar Agent CLI».
5. Arrancar la app antes de los tests y lo que no se commitea → `conventions.md` §«Pre-requisito: arrancar la app» y §«Lo que NO se commitea».
