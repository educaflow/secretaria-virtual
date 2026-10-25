# Convenciones de Playwright en este proyecto

Estructura, nombres y patrones para todos los tests E2E de la secretaría virtual.

## Índice

- URLs
- Estructura de carpetas
- Reglas de nombres (descripción y test, auth compartida, seed)
- Patrones de código (locators, asserciones, estructura mínima, i18n)
- Ejecución
- Lo que NO se commitea
- Pre-requisito: arrancar la app

## URLs

- **Base local:** `http://localhost:<APP_PORT>/` (`APP_PORT` de `ports.env` del worktree, 8080 si no existe; ver `agent_docs/deploy.md`)
- **Login:** `http://localhost:<APP_PORT>/#/login`

`playwright.config.ts` tiene `baseURL` = `http://localhost:<APP_PORT>` (su `baseURL`, `testDir` y la ausencia de `webServer`, leer en tiempo real desde `playwright.config.ts`).
**MUST** preferir rutas relativas en los tests; usa la URL absoluta solo si necesitas otro host.

- ✅ CORRECTO: `page.goto('/#/login')`
- ❌ INCORRECTO: `page.goto('http://localhost:8080/#/login')` (URL absoluta: se salta el `baseURL` y el puerto del worktree)

## Estructura de carpetas

**CRITICAL — los tests replican la ruta del código que prueban (la `<carpeta espejo>`):**

- La carpeta de un test de sistema o subsistema es **`src/test/e2e/<capa>/<sistema>/`**, espejo de `src/main/java/com/educaflow/<capa>/<sistema>/`, con `<capa>` = `system` o `subsystem`.
- La de un test de trámite es **`src/test/e2e/tramites/<grupo>/<tramite>/<vN>/`**, espejo de `src/main/java/com/educaflow/tramites/<grupo>/<tramite>/<vN>/`, incluidas las carpetas intermedias que tenga el código (p. ej. `tramites/profesores/justificacion_falta_profesorado/actual/v1/`).
- La unidad de agrupación es la carpeta del código (sistema o versión del trámite), no la iniciativa: varias iniciativas sobre el mismo código **comparten carpeta**.

- ✅ CORRECTO: `src/test/e2e/subsystem/criptografia/`, `src/test/e2e/system/gestioncentro/`
- ✅ CORRECTO: `src/test/e2e/tramites/alumnos/anulacion_matricula_ciclo_formativo/v1/`
- ❌ INCORRECTO: `src/test/e2e/deshabilitar-certificado-digital/` (nombre de la iniciativa, no del sistema)
- ❌ INCORRECTO: `src/test/e2e/criptografia/` (falta la capa; no distingue `system` de `subsystem`)

Dentro de esa carpeta puede haber **varios pares descripción/test** (→ Reglas de nombres). `src/test/e2e/` es el `testDir` de `playwright.config.ts` y es **recursivo** (a cualquier profundidad).

Quedan **fuera del espejo** los tests que no pertenecen a ningún sistema (`login/`, `seed.spec.ts`) y las carpetas anteriores a esta convención: **MUST NOT** migrarse sin que el usuario lo pida.

```
secretaria-virtual/
├── playwright.config.ts          # config global del runner (testDir: ./src/test/e2e)
├── package.json
└── src/test/e2e/                 # raíz de los tests E2E (testDir, recursivo)
    ├── _support/                 # helpers compartidos (auth.ts…) — el runner los ignora (no son *.spec.ts)
    │   └── auth.ts               # ensureLoggedOut / login / logout
    ├── seed.spec.ts              # punto de entrada común
    ├── login/                    # fuera del espejo: no pertenece a ningún sistema
    ├── system/                   # espejo de .../com/educaflow/system/
    ├── tramites/                 # espejo de .../com/educaflow/tramites/
    └── subsystem/                # espejo de .../com/educaflow/subsystem/
        └── criptografia/         # = subsystem/criptografia del código
            ├── t-001-<slug>.desc.md  # la DESCRIPCIÓN del test (markdown) — el runner la ignora
            ├── t-001-<slug>.spec.ts  # su TEST — MISMO nombre base, misma carpeta
            ├── t-002-<slug>.desc.md
            └── t-002-<slug>.spec.ts
```

Las carpetas y tests que existen hoy, leer en tiempo real desde `src/test/e2e/`.

**Ojo con la profundidad del import** del helper compartido: un `../` por cada nivel de carpeta bajo `src/test/e2e/`.

- ✅ CORRECTO: `'../../_support/auth'` desde `subsystem/criptografia/`
- ✅ CORRECTO: `'../../../../_support/auth'` desde `tramites/alumnos/anulacion_matricula_ciclo_formativo/v1/`
- ✅ CORRECTO: `'../../../../../_support/auth'` desde `tramites/profesores/justificacion_falta_profesorado/actual/v1/` (carpeta intermedia)
- ❌ INCORRECTO: `'../_support/auth'` desde `subsystem/criptografia/` (le falta un nivel)

## Reglas de nombres

### Descripción y test: mismo nombre base, misma carpeta

- El markdown acompañante de un test es su **descripción** `<base>.desc.md`. **CRITICAL:** cada `<carpeta espejo>/<base>.desc.md` se empareja con **un único** `<carpeta espejo>/<base>.spec.ts`, **mismo nombre base** y en la **misma carpeta**.
- Como varias iniciativas comparten carpeta y la numeración `t-NNN` es **local a cada iniciativa**, dos tests distintos pueden querer el mismo nombre. La **identidad** de un test es la pareja (`id:`, `Origen ESC`) de su `.desc.md`, no su nombre de fichero: ante un choque con distinta identidad, `/sdd-create-tests-e2e` lo reporta como colisión y **MUST NOT** sobrescribir.
- La antigua extensión `.plan.md` está **deprecada**: los tests nuevos (también los del planner) usan `.desc.md`.
- En el pipeline SDD el nombre base es `t-NNN-<slug>` (lo fija `/sdd-debug-with-test-e2e-desc` al descomponer y `/sdd-create-tests-e2e` lo copia tal cual): `t-001-crear-un-grupo-con-sus-alumnos.desc.md` ↔ `t-001-crear-un-grupo-con-sus-alumnos.spec.ts`.
- **Todos los escenarios de una descripción van dentro de su único `.spec.ts`** (no se reparte en un fichero por escenario): un `test.describe(...)` por suite y un `test(...)` por escenario. En el flujo SDD cada `.desc.md` es **un solo test** → un solo `test(...)`.

- ✅ CORRECTO: `subsystem/criptografia/t-001-<slug>.desc.md` ↔ `subsystem/criptografia/t-001-<slug>.spec.ts`
- ❌ INCORRECTO: `subsystem/criptografia/t-001-<slug>.desc.md` ↔ `login/t-001-<slug>.spec.ts` (otra carpeta: el par ya no se empareja)
- ❌ INCORRECTO: `certificados.desc.md` ↔ `certificados-alta.spec.ts` + `certificados-baja.spec.ts` (un fichero por escenario: todos van en el único `<base>.spec.ts`)
- ❌ INCORRECTO: `subsystem/criptografia/t-001-<slug>.plan.md` (extensión deprecada: usa `.desc.md`)

### Auth compartida y tests autocontenidos (`src/test/e2e/_support/auth.ts`)

- Helpers reutilizables: `ensureLoggedOut(page)`, `login(page, usuario, contrasena)`, `logout(page)` (firmas exactas, leer en tiempo real desde `src/test/e2e/_support/auth.ts`).
- Cada `.spec.ts` es **autocontenido**: empieza con `ensureLoggedOut` (logout defensivo si quedó sesión), hace `login` con el usuario del test, ejecuta los pasos y termina con `logout`.

### Seed (`src/test/e2e/seed.spec.ts`)

Punto de entrada común: es la semilla del generator para los escenarios que empiezan en el login.

**No lo toques a mano.**

## Patrones de código

### Locators

**Prefiere, en este orden:**

`getByRole` → `getByLabel` → `getByPlaceholder` → `getByText` (regex para datos dinámicos).

- ✅ CORRECTO: `page.getByRole('button', { name: /Guardar/ })`
- ❌ INCORRECTO: `page.locator('#x-123')` (ID autogenerado de Axelor: cambia entre cargas)
- ❌ INCORRECTO: `page.locator('div.panel > button:nth-child(2)')` (selector CSS/XPath: se rompe al cambiar la maqueta)

### Asserciones

- ✅ CORRECTO: `await expect(x).toBeVisible()` (espera por defecto)
- ❌ INCORRECTO: `await page.waitForTimeout(1000)` (**nunca**: espera fija, lenta y frágil)

### Estructura mínima de un test

```ts
// src/test/e2e/subsystem/criptografia/t-001-<slug>.spec.ts
import { test, expect } from '@playwright/test';
import { ensureLoggedOut, login, logout } from '../../_support/auth';

test.describe('Criptografía', () => {
  test('t-001 <título del escenario>', async ({ page }) => {
    await ensureLoggedOut(page);
    await login(page, 'admin', 'admin');

    // Pasos del escenario: rutas relativas (baseURL ya configurada)
    await page.getByRole('menuitem', { name: /Criptografía/ }).click();

    // Verificación
    await expect(page.getByRole('heading', { name: /Criptografía/ })).toBeVisible();

    await logout(page);
  });
});
```

### i18n en los tests

La aplicación es bilingüe (es/ca): los locators por texto **deben asumir el idioma por defecto del usuario de test**, normalmente español.
Para ambos idiomas, configura el `language` del usuario en la BBDD de test o usa regex:

- ✅ CORRECTO: `getByRole('button', { name: /Iniciar sesión|Iniciar sessió/ })`
- ❌ INCORRECTO: `getByRole('button', { name: 'Iniciar sesión' })` en un test que debe pasar en los dos idiomas (falla con el usuario en catalán)

## Ejecución

```bash
npx playwright test --project=chromium                       # todos
npx playwright test src/test/e2e/<carpeta espejo>/   # carpeta o fichero
npx playwright show-report                                  # informe HTML
```

## Lo que NO se commitea

No commitees resultados de ejecución, informes, snapshots ni trazas (`test-results/`, `playwright-report/`, `.playwright-mcp/` de los Test Agents, `.playwright-cli/` del Agent CLI…): ya están en `.gitignore`; la lista exacta, leer en tiempo real desde `.gitignore`.

## Pre-requisito: arrancar la app

Los tests E2E **necesitan la aplicación corriendo** en `localhost:<APP_PORT>` (no hay `webServer` en `playwright.config.ts`; sin ella todo falla por timeout): arráncala antes como dice `CLAUDE.md` §«Script del proyecto».
