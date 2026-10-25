# Playwright Test Agents (MCP)

Tres subagentes especializados que cooperan para construir y mantener una suite de tests E2E. Documentación oficial: https://playwright.dev/docs/test-agents.

## Infraestructura instalada

| Pieza | Ubicación | Para qué |
|-------|-----------|----------|
| Servidor MCP | `.mcp.json` (`playwright run-test-mcp-server`) | Expone tools `mcp__playwright-test__*` a Claude |
| Subagente planner | `.claude/agents/playwright-test-planner.md` | Explora la app y genera planes de test |
| Subagente generator | `.claude/agents/playwright-test-generator.md` | Convierte cada escenario del plan en un `.spec.ts` |
| Subagente healer | `.claude/agents/playwright-test-healer.md` | Depura y arregla tests rotos |
| Runner | `@playwright/test` en `package.json` | Ejecutar la suite (también vía CLI tradicional) |
| Config | `playwright.config.ts` | Navegadores, paralelismo, reporter, baseURL |

El detalle actual de cada pieza, leer en tiempo real desde esos ficheros.

## Flujo de trabajo

```
planner  →  generator  →  healer
   ↓            ↓            ↓
<carpeta espejo>/X.desc.md   <carpeta espejo>/X.spec.ts   X.spec.ts (arreglado)
```

Cuándo usar cada uno → `when-to-use.md` §«Árbol de decisión».

### 1. Planner — diseñar el plan de tests

**Cómo invocar:**

> "Usa el subagente `playwright-test-planner` para explorar la pantalla de certificados digitales de la app (URL base → `conventions.md` §«URLs») y guardar el plan en `src/test/e2e/subsystem/criptografia/certificados.desc.md`."

**Output:** un `src/test/e2e/<carpeta espejo>/<nombre>.desc.md`, en la carpeta y con el nombre que fija `conventions.md` §«Estructura de carpetas» y §«Reglas de nombres», con escenarios agrupados, cada uno con pasos en lenguaje natural.

### 2. Generator — escribir el test

**Cómo invocar:**

> "Usa el subagente `playwright-test-generator` para generar el test del plan `src/test/e2e/subsystem/criptografia/certificados.desc.md`. Guárdalo en `src/test/e2e/subsystem/criptografia/certificados.spec.ts` (mismo nombre base que el plan, misma carpeta) usando `src/test/e2e/seed.spec.ts` como semilla."

**Convenciones que respeta el generator:**
- Nombre, carpeta y reparto en `describe`/`test()` del `.spec.ts` → `conventions.md` §«Descripción y test: mismo nombre base, misma carpeta».
- Comentario con el texto del paso antes de cada acción.
- Locators → `conventions.md` §«Locators».

### 3. Healer — arreglar tests rotos

**Cómo invocar:**

> "Usa el subagente `playwright-test-healer` para arreglar todos los tests que fallan en `src/test/e2e/subsystem/criptografia/`."

Patrones de los selectores que arregla → `conventions.md` §«Patrones de código».

## Tools MCP relevantes

Las tools `mcp__playwright-test__*` (`test_run`, `test_debug`, `browser_*`…) se invocan directamente, sin subagente, cuando es una sola acción.

## Ejecución manual (sin Claude)

Los tests generados son `@playwright/test` estándar: comandos → `conventions.md` §«Ejecución».

## Reglas para Claude al usar Test Agents

1. **No mezcles roles:** lanza solo el subagente de la tarea (planificar → solo el planner, sin pedirle que genere).
2. **Revisa el plan con el usuario antes de generar.**
3. **No edites a mano un `.spec.ts` recién generado** salvo para ajustes menores (se pierde la reproducibilidad). Si está mal, vuelve a invocar al generator con un escenario corregido.
4. **El healer edita tests, no código de producción.** Si el test falla porque la app está rota, dilo y para. No "arregles" el test ocultando un bug real (el porqué, en `when-to-use.md` §«Modelo mental — dónde actúa la IA»).
5. **Los snapshots en `.playwright-mcp/` son trazas temporales** → `conventions.md` §«Lo que NO se commitea».
