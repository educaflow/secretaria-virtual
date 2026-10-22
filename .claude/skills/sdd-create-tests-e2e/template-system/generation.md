# Generación: de `t-NNN-<slug>.desc.md` a su `.spec.ts`

Lo lee el **generador** (§2.1 del `README.md`): convierte **una** descripción autocontenida en su test Playwright hermano, pilotando la app real.

- Cargar `/k-playwright`, cerrar la sesión con `browser_close` y lo que no se toca → `README.md` §2.
- **MUST** usar las tools MCP `generator_setup_page` / `browser_*` / `generator_write_test` para grabar el test contra la app levantada.

**CRITICAL — disciplina de tiempo** (redescubrir la UI en cada test es el mayor coste del flujo):

1. **Reutiliza los `.spec.ts` hermanos ya verdes** de `src/test/e2e/<capa>/<sistema>/` **antes** de pilotar: ya resuelven login, navegación, locators de Axelor e idempotencia (§4). Cópialos como base y usa el navegador **solo** para lo específico de **este** test.
2. **MUST NOT** explorar la UI de forma exhaustiva si un spec hermano ya muestra el camino.

---

## 1. Qué leer de la descripción

El `.desc.md` es autocontenido. Extrae:

1. Frontmatter `id: T-NNN` y la línea `**Origen ESC:**` → comentarios de trazabilidad.
2. **Usuario**: lo nombra `## Precondiciones` (p.ej. "El usuario `supervisor1@mislata.es` ha iniciado sesión"); su **contraseña** está en la tabla **Usuarios de acceso** de `## Estado inicial de la base de datos`. Si la precondición no nombra usuario, el más razonable (normalmente el actor del escenario).
3. `## Pasos` (Given/When/Then) → las acciones.
4. `## Resultado esperado` → las aserciones (`expect`). **MUST** materializar **todas**.

---

## 2. Nombre y ubicación del fichero

- **MUST** escribir el `.spec.ts` con **el mismo nombre base** que el `.desc.md` y en **la misma carpeta**: `t-001-crear-un-grupo-con-sus-alumnos.desc.md` → `t-001-crear-un-grupo-con-sus-alumnos.spec.ts`.
- ❌ nombre distinto, otra carpeta, repartir en varios ficheros.

---

## 3. Ciclo de autenticación (autocontenido)

Cada test **MUST** gestionar su propia sesión con `src/test/e2e/_support/auth.ts`:

1. `await ensureLoggedOut(page)` — logout defensivo.
2. `await login(page, '<login>', '<contraseña>')` — el usuario de la precondición.
3. Pasos + aserciones.
4. `await logout(page)`.

`_support/auth.ts` es test code: si sus selectores no casan con la UI real, **MUST** ajustarlo pilotando la app (lo que no se toca → `README.md` §2).

---

## 4. Idempotencia OBLIGATORIA (BD compartida, sin reset)

**CRITICAL** — la BD es compartida y NO se resetea entre ejecuciones: un `.spec.ts` que pasa una vez y falla al reejecutarse está **ROTO**. Cada test **MUST** pasar en verde **repetidamente** sin limpiar la BD a mano:

1. **Nombres únicos por ejecución**: todo dato que el test cree **MUST** llevar sufijo `Date.now()`, usado en el `fill` y en **todas** las aserciones que comparan el nombre.
   - ✅ ``const grupo = `1º DAM A t001-${Date.now()}`;``
   - ❌ `await nombre.fill('1º DAM A');` (choca con runs previos y con la unicidad).
2. **Teardown en `try/finally`**: lo creado **MUST** borrarse al final **aunque falle una aserción** (cuerpo en `try`, borrado en `finally`); borrar el padre libera sus hijos (orphanRemoval).
3. **Pre-limpieza defensiva (self-healing)**: si una regla de negocio puede dejar un recurso "pegado" por un run abortado (p.ej. un alumno atado a un grupo residual), el test **MUST** liberarlo **al arrancar**, no solo al final.
4. **Datos poco contendidos**: elige del seed datos que otros tests no fijen y documenta en comentario por qué.
5. **Excepción documentada**: si una regla de negocio impide borrar lo creado (p.ej. grupo cerrado), confía en el nombre único y documenta en comentario por qué el teardown no borra y que el `.catch(() => {})` es intencional.

**MUST** comprobar la idempotencia ejecutando el test **2 veces seguidas** en verde **sin** limpiar la BD antes de devolver `ESCRITO`.

---

## 5. Plantilla literal del `.spec.ts`

**CRITICAL — profundidad del import**: el test vive en `src/test/e2e/<capa>/<sistema>/`, así que **MUST** importar `'../../_support/auth'` (`'../_support/auth'` no resuelve y deja el test rojo).

```ts
import { test, expect } from '@playwright/test';
import { ensureLoggedOut, login, logout } from '../../_support/auth';

// T-NNN — <nombre del test>
// origen: ESC-NNN  |  verifica: <contenido de la línea "Verifica:" del .desc.md>
// fuente: .sdd/drafts/<iniciativa>/test-e2e-desc/t-NNN-<slug>.desc.md
test.describe('<pantalla o grupo del escenario>', () => {
  test('<nombre del test, tal cual el título del .desc.md>', async ({ page }) => {
    await ensureLoggedOut(page);
    await login(page, '<login de la precondición>', '<contraseña de la tabla>');

    // Paso 1: <texto del paso 1 del .desc.md>
    await page.goto('/#/...');            // rutas relativas — baseURL ya configurada
    // ...acciones con locators por rol/label (ver /k-playwright)...

    // Resultado esperado: <texto del resultado esperado>
    await expect(page.getByText('...')).toBeVisible();
    // ...una aserción por cada punto del Resultado esperado...

    await logout(page);
  });
});
```

- Comentario con el texto del paso **antes** de cada acción.
- Locators por rol/label (`getByRole`, `getByLabel`); **nunca** IDs autogenerados de Axelor ni `waitForTimeout` (usa `expect(...).toBeVisible()`).

---

## 6. Plantilla literal de `_support/auth.ts`

El motor lo crea si falta (SKILL.md §7 paso 5) y valida su login/logout contra la app una vez antes de generar (SKILL.md §9.0): **asume que ya funciona** y corrígelo solo si ves un selector roto.
Si no existe, créalo con esta plantilla ajustando los selectores a la UI real; si existe, reúsalo.

```ts
import { Page, expect } from '@playwright/test';

const LOGIN_PATH = '/#/login';
const LOGIN_BTN = /Entrar|Sign in|Iniciar sesión|Iniciar sessió|Login/;
const USER_FIELD = /Usuario|Usuari/;
const PASS_FIELD = /Contraseña|Contrasenya|Password/;

async function enLogin(page: Page): Promise<boolean> {
  return await page.getByRole('button', { name: LOGIN_BTN }).isVisible().catch(() => false);
}

// Logout defensivo: si quedó sesión abierta, ciérrala. Deja la app en el login.
export async function ensureLoggedOut(page: Page): Promise<void> {
  await page.goto(LOGIN_PATH);
  // Esperar a que la SPA renderice antes de decidir: o aparece el login
  // (sesión cerrada) o la barra de usuario de Axelor (sesión abierta).
  // `isVisible()` es instantáneo y daría falsos negativos justo tras el goto.
  const loginBtn = page.getByRole('button', { name: LOGIN_BTN });
  const userMenu = page.getByRole('toolbar', { name: /User Menu/i });
  await loginBtn.or(userMenu).first().waitFor();
  if (!(await enLogin(page))) {
    await logout(page);
  }
  await expect(page.getByLabel(USER_FIELD)).toBeVisible();
}

export async function login(page: Page, usuario: string, contrasena: string): Promise<void> {
  await page.goto(LOGIN_PATH);
  await page.getByLabel(USER_FIELD).fill(usuario);
  await page.getByLabel(PASS_FIELD).fill(contrasena);
  await page.getByRole('button', { name: LOGIN_BTN }).click();
  await expect(page).toHaveURL(/#\/(?!login)/);
}

export async function logout(page: Page): Promise<void> {
  // Menú de usuario (arriba a la derecha) → Cerrar sesión.
  // El botón muestra las iniciales del usuario (dinámicas), así que se localiza
  // por la toolbar "User Menu" de Axelor, no por el nombre del botón.
  await page.getByRole('toolbar', { name: /User Menu/i }).getByRole('button').first().click().catch(() => {});
  await page.getByRole('menuitem', { name: /Cerrar sesión|Tancar sessió|Logout|Log out/i }).click().catch(() => {});
  await expect(page.getByRole('button', { name: LOGIN_BTN })).toBeVisible();
}
```

---

## 7. Checklist del generador

**MUST NOT** terminar si queda algún punto sin cumplir. **LIMIT**: 3 iteraciones de autocorrección.

- [ ] Mismo nombre base y misma carpeta que el `.desc.md` (§2).
- [ ] `ensureLoggedOut` → `login(usuario, contraseña)` → pasos → `logout` (§3).
- [ ] Usuario y contraseña de la precondición + tabla de credenciales (§1).
- [ ] Una aserción por cada punto del `## Resultado esperado`, ninguna omitida ni debilitada (§1).
- [ ] Locators por rol/label, sin IDs autogenerados ni `waitForTimeout` (§5).
- [ ] Idempotente: `Date.now()`, `try/finally`, pre-limpieza defensiva; verde **2 veces seguidas** sin limpiar la BD (§4).
- [ ] Comentarios de trazabilidad `// T-NNN`, `// origen: ESC-NNN`, `// fuente: …` (§5).
- [ ] `_support/auth.ts` funciona contra la app real; si no, ajustado (§6).
- [ ] `browser_close` hecho (`README.md` §2).
- [ ] Respuesta **exactamente** `ESCRITO: {ruta del .spec.ts}` o `UNRESOLVED: {T-NNN} — {motivo}`.
