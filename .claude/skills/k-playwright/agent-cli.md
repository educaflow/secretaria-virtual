# Playwright Agent CLI

CLI para pilotar un navegador desde **Bash**, alternativa a los Playwright Test Agents (MCP); conviven, y cuál elegir está en `when-to-use.md`. Documentación oficial: https://playwright.dev/agent-cli/introduction.

## Comandos

El binario `playwright-cli` **ya está instalado**; sus comandos los documenta el skill `playwright-cli` (`.claude/skills/playwright-cli/`, lo añade `install --skills`), **distinto de este `k-playwright`**, que es la guía del proyecto.

## Instalación (solo si falta en otro entorno)

`npm install -g @playwright/cli@latest`, luego `playwright-cli install-browser --with-deps` y `playwright-cli install --skills`.

## Patrón de uso típico en este proyecto

Verificar visualmente que el login sigue funcionando tras un cambio:

```bash
[ -f ports.env ] && . ./ports.env   # APP_PORT del worktree; 8080 si no hay ports.env
playwright-cli open http://localhost:${APP_PORT:-8080}/#/login
# (Claude lee el snapshot, identifica refs de los inputs)
playwright-cli click <ref-input-usuario>
playwright-cli type "admin"
playwright-cli click <ref-input-password>
playwright-cli type "admin"
playwright-cli click <ref-boton-login>
playwright-cli console   # comprobar que no hay errores
```

## Sesiones aisladas

Una tarea larga que no debe pisar a otra usa su propia sesión (`PLAYWRIGHT_CLI_SESSION=<name> claude`; cada nombre es un navegador independiente con su storage): exporta `PLAYWRIGHT_CLI_SESSION` una vez, no por comando.
La sesión conserva cookies/storage entre comandos, así que el login se hace una vez.

## Diferencias con la integración MCP

| | Test Agents (MCP) | Agent CLI |
|---|---|---|
| Interfaz | Tools `mcp__playwright-test__*` | Comandos shell `playwright-cli ...` |
| Output | Tool result estructurado (verboso) | Texto de shell conciso |
| Modo navegador | Headed por defecto | Headless por defecto |

## Reglas para Claude al usar Agent CLI

1. **MUST NOT** usarla para escribir tests: no genera `.spec.ts`; para eso están los Test Agents.
2. **Lee el snapshot de cada comando antes del siguiente**; no encadenes acciones a ciegas.
