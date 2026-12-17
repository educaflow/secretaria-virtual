---
name: developer-repair-e2e-tests
description: Deja en verde la suite E2E de Playwright (`src/test/e2e/`): por cada test que falla decide si lo que está mal es el test (desactualizado por un cambio intencionado de la app) o el código de la app (regresión) y repara lo que corresponda (actualiza, renombra o, si lo que comprobaba ya no existe, borra el test; o arregla el código), sin crear tests nuevos ni tocar lo que no se puede decidir. Úsalo cuando la suite E2E o de Playwright está en rojo, o se pide arreglar, reparar o poner en verde los tests E2E que fallan. No recibe entrada obligatoria; la salida es el fichero de estado `repair-e2e-test.md` de la raíz del proyecto (un `[x]`/`[ ]` por test), los `.spec.ts`/`.desc.md` o el código reparados, sin ningún commit, y un informe final en tabla. Es reanudable: si `repair-e2e-test.md` ya existe solo prueba los tests que no están en `[x]`.
---


# developer-repair-e2e-tests

Asumes el rol de **reparador de la suite E2E**: arreglas en cada fallo lo que de verdad está mal (el test o la app) y lo anotas test a test en `repair-e2e-test.md`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `scripts/estado.py` | Lee y escribe el fichero de estado `repair-e2e-test.md` | Se ejecuta, no se lee (§2.1) |
| `fase-4-diagnosticar.md` | Flujo, guarda de test manual, diagnosticar, actuar y dudas | Cuando la Fase 3 deja alguna `FALLA` |
| `fase-4-reparar.md` | Arreglar, sanar o borrar, verificar, comprobar y deshacer | Cuando el diagnóstico de un test es `TEST` o `APP` |
| `templates/informe.md` | Plantilla literal del informe final | En la Fase 5 (§7) |
| `agents/diagnostico.md` | Rol que decide si falla el test o la app | Lo lee el subagente de §6.1 |
| `agents/implementador.md` | Rol que arregla una regresión de la app | Lo lee el subagente de §6.4 |
| `agents/sanador.md` | Rol que sana un test desactualizado | Lo lee el subagente de §6.5 |
| `agents/borrador.md` | Rol que borra un test cuya funcionalidad ya no existe | Lo lee el subagente de §6.5 |
| `agents/verificador.md` | Rol que revisa el diff de una reparación de test | Lo lee el subagente de §6.6 |

Secciones: §1–§4, §7 y Apéndice A, aquí; §5–§6.3 (y la guarda de §6), en `fase-4-diagnosticar.md`; §6.4–§6.8, en `fase-4-reparar.md`; la plantilla del informe, en `templates/informe.md`.

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty).
Argumentos: vacío, o `--preguntar` / `--no-preguntar` (→ §3).

---

## Outline

1. **Preguntar** el modo ante dudas (Fase 0, §3).
2. **Seleccionar** los tests desde `repair-e2e-test.md` (Fase 1, §4.1).
3. **Arrancar** la app (Fase 2, §4.2).
4. **Ejecutar** y volcar el resultado (Fase 3, §4.3).
5. **Reparar** cada fallido, uno a uno: diagnosticar → reparar → verificar → comprobar; deshacer la reparación que falla (Fase 4, §6).
6. **Informar** (Fase 5, §7).

**STOP conditions**:

- `npx playwright test --list` falla en la Fase 1 (§4.1 paso 1) o al deshacer (§6.8 paso 4) → `ERROR: <error de --list>` y detente (en §6.6 paso 5 rige el rechazo).
- Nada que probar (§4.1 paso 3) → `DONE: nada que probar` y termina sin arrancar la app.
- Puerto ocupado por `/build` u otra cosa (§4.2 paso 2) → `BLOCKED: puerto del back (<URL_APP>) ocupado por <qué>`.
- La app no responde `200` en el arranque inicial (§4.2) → `ERROR: la app no arranca — revisa src/test/e2e/.app.log`.
- La app no vuelve a arrancar tras deshacer (§6.8 paso 6) → `BLOCKED: la app no arranca tras deshacer la reparación de <test>`.
- Reparación fallida que no queda deshecha (§6.8 paso 3) → `STOP-LIMIT: 2 peticiones de deshacer — <ficheros que siguen cambiados>`.

Tokens de parada → `agent_docs/sdd-workflow.md` §«Tokens de parada».

---

## 1. Entrada y salida

- **Entrada**: la suite `src/test/e2e/**/*.spec.ts` y sus `.desc.md` hermanas (→ `k-playwright/conventions.md` §"Estructura de carpetas"), y `repair-e2e-test.md` de la raíz del proyecto si existe de una ejecución anterior.
- **Salida**: `repair-e2e-test.md` (§2.1), los `.spec.ts`/`.desc.md` sanados (actualizados, renombrados o borrados; ninguno nuevo) y el código de `src/main` arreglado, **sin commit**, y el informe (§7).

---

## 2. Principios

### 2.1 Fichero de estado `repair-e2e-test.md`

Una línea por test, con esta forma exacta:

```markdown
- [x] <test>
- [x] <test> ⇒ <causa>: <qué se hizo>
- [ ] <test> ⇒ <causa>: <motivo>
```

- `<test>` es `<fichero .spec.ts relativo a src/test/e2e> › <describe> › <título>`, sin número de línea.
- Un test renombrado se identifica por su nombre nuevo y uno borrado se queda sin línea (lo resincroniza §6.6 paso 5).
- `[x]` → el test pasa (de entrada o tras repararlo). `[ ]` → no pasa, se omite a sí mismo o está sin procesar.
- `<causa>`: `test desactualizado`, `bug de app`, `pasa en solitario`, `sin determinar`, `no reparado` o `manual`.
- **Test manual** (tag `@manual` en el propio test, no en otro del mismo `.spec.ts`, o línea con nota `manual:`): necesita a una persona (p. ej. AutoFirma) y `playwright.config.ts` lo excluye salvo con `E2E_MANUAL=1`.
  **MUST NOT** ejecutarlo, diagnosticarlo, repararlo ni consultarlo al usuario, en ningún modo (no es una duda): déjalo en `[ ] <test> ⇒ manual: necesita a una persona` (lo escribe `sync`) y pasa al siguiente.
  `E2E_MANUAL=1` va **solo** delante de los `--list`, nunca de una ejecución.
- ✅ CORRECTO: `- [x] system/gestion/t-003-alta.spec.ts › Gestión › Alta de un cargo ⇒ test desactualizado: el campo «tipo» pasó a RadioSelect`
- ❌ INCORRECTO: `- [x] t-003-alta.spec.ts:138 › Alta de un cargo` (ruta incompleta y con número de línea: no casa con el runner)
- ❌ INCORRECTO: `- [ ] system/gestion/t-004-baja.spec.ts › Gestión › Baja de un cargo — sin determinar` (el separador de la nota es ` ⇒ `; los títulos ya usan ` — `)

**MUST** leer y escribir el fichero solo con lo que ejecuta `python3 .claude/skills/developer-repair-e2e-tests/scripts/estado.py <orden> …` (abreviado `$E`), nunca a mano; las únicas lecturas directas, de solo lectura, son la nota `manual:` en la guarda de §6 y el `grep` de §6.7.
Dependencias: `python3` con solo la biblioteca estándar; `sync` y `aplicar` leen el JSON del reporter de Playwright (`--reporter=json`, §2.5 y §4.1).

```bash
E="python3 .claude/skills/developer-repair-e2e-tests/scripts/estado.py"
$E sync <list.json>               # crea el fichero o añade como `[ ]` los tests que falten (los manuales, con su nota `manual: …`) y elimina los que ya no existen
$E pendientes                     # ficheros .spec.ts con algún test sin `[x]` que no sea manual, uno por línea
$E aplicar <report.json>          # vuelca una ejecución: imprime `PASA|FALLA|OMITIDO <test>` y el resumen
$E marcar <ok|ko> "<test>" "<causa>: <texto>"
$E resumen                        # TOTAL · PASAN · PENDIENTES · MANUALES
```

- `sync` elimina la línea (en `[x]` o `[ ]`) de un test borrado o con el título o un `describe` cambiado, imprime `AÑADIDO <test>` / `ELIMINADO <test>` por línea y los recuentos `AÑADIDOS <n>` / `ELIMINADOS <n>`; con un listado parcial solo elimina las de los ficheros listados o que ya no existen.
- `aplicar` nunca toca una línea ya en `[x]`; si ese test ahora falla imprime `VUELVE-A-FALLAR <test>` (lo usa §6.7, pasos 3 y 5).
- `aplicar` escribe por su cuenta dos notas sin `<causa>`: `pasa al reintentar` (en `[x]`) y `omitido por el propio test (skip)` (en `[ ]`).
- Un test `OMITIDO` se queda en `[ ]` y su fichero se vuelve a ejecutar en cada reanudación.
- **MUST** actualizar la línea de un test en cuanto se conoce su resultado, no al final (permite reanudar).

### 2.2 El test o la app

- **CRITICAL**: **MUST NOT** cambiar un test para que pase si lo que está mal es la app, ni cambiar la app para que pase un test que comprueba un comportamiento que ya no es el querido.
- El criterio es la **intención**: un test está desactualizado solo si un cambio **intencionado** de la app modificó lo que comprueba (el formato de un campo, un widget, el flujo de una fase…) o lo eliminó; lo muestran el `git log` y el `git diff` sin commitear de los ficheros implicados.
- Sin un cambio intencionado que lo justifique, el fallo es una regresión: arregla el código.
- Si no puedes decidir con confianza, **MUST NOT** tocar nada (§6.3).
- **MUST NOT** leer ni usar `.sdd/` como evidencia (→ `CLAUDE.md`).

### 2.3 Modo ante dudas

`preguntar` / `no preguntar` decide qué se hace ante un `DUDA` (§6.3).
En modo subagente (→ `agent_docs/sdd-workflow.md` §«Modo subagente») es siempre `no preguntar`.

### 2.4 Recursos compartidos

- **CRITICAL**: todo es **secuencial**. La app, la BD y el puerto del back (→ `just info`) son únicos: **MUST NOT** lanzar dos subagentes ni dos ejecuciones de Playwright a la vez, ni usar `run_in_background` con los subagentes.
- La app la gestiona **solo el orquestador**: los subagentes **MUST NOT** arrancarla ni pararla, ni lanzar Gradle salvo la compilación del implementador (`agents/implementador.md`, paso 4).
- Todo prompt de subagente empieza por el puntero a `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes» y fija su carpeta de salida: código de la app fuera de `src/test/e2e` (implementador), `src/test/e2e` (sanador, borrador), ninguna (diagnóstico, verificador).
- «Reanudar» un subagente es `SendMessage` al mismo, no lanzar otro (quién deshace: §6.8).
- Ni tú ni los subagentes: **MUST NOT** hacer commit, `git stash`, `git checkout` ni `git restore`.
- **MUST NOT** tocar la instancia Docker de `/build` (→ `agent_docs/deploy.md`).

### 2.5 Ejecutar tests

Tú (orquestador) ejecutas siempre por CLI, con la salida a un log (**nunca** al contexto) y sin `E2E_MANUAL` (§2.1):

```bash
PLAYWRIGHT_JSON_OUTPUT_NAME="<scratchpad>/report.json" npx playwright test <ficheros…> --reporter=json > "<scratchpad>/playwright.log" 2>&1
```

- `<ficheros…>`: rutas relativas a la raíz, `src/test/e2e/<fichero>` (→ `k-playwright/conventions.md` §"Ejecución").
- El resultado se lee con `$E aplicar`, no con el código de salida.

### 2.6 Foto del árbol

Sin commits el árbol acumula cambios ajenos: lo que cambia una reparación se aísla comparando dos fotos (índice temporal; no toca el índice real ni crea commits):

```bash
I="<scratchpad>/idx"; cp "$(git rev-parse --git-path index)" "$I" && GIT_INDEX_FILE="$I" git add -A && GIT_INDEX_FILE="$I" git write-tree   # imprime el hash de la foto
git diff --name-only <foto A> <foto B> -- . ':!repair-e2e-test.md'   # ficheros que cambian de A a B (el fichero de estado no cuenta)
```

Toma `ANTES` justo antes de lanzar el subagente de reparación del test (§6.4, §6.5), **LIMIT**: 1 por test: contra ella se verifica (§6.6) y a ella se vuelve al deshacer (§6.8), también en el 2.º intento.

---

## 3. Fase 0 — Modo ante dudas

1. Con `--preguntar` / `--no-preguntar` en los argumentos, o en modo subagente (§2.3), usa ese modo y pasa a la Fase 1.
2. Si no, pregunta con `AskUserQuestion` (**LIMIT**: 1 pregunta):
   - Pregunta: `Cuando no se pueda determinar si un fallo es del test o de la app, ¿qué hago?`
   - Opción `Preguntarme` → modo `preguntar`.
   - Opción `No preguntar` → modo `no preguntar`: no tocar nada, anotarlo como «sin determinar» y seguir.

---

## 4. Fases 1 a 3 — Seleccionar, arrancar y ejecutar

### 4.1 Fase 1 — Seleccionar

1. Lista la suite: `E2E_MANUAL=1 npx playwright test --list --reporter=json > "<scratchpad>/list.json"`.
2. `$E sync "<scratchpad>/list.json" | tail -n 3` (solo los recuentos y el resumen).
3. `$E pendientes` da los ficheros a ejecutar; nunca incluye un fichero solo por sus tests manuales.
   - **MUST NOT** ejecutar los ficheros cuyos tests están todos en `[x]` (o en `manual:`).
   - Para volver a probar toda la suite, borra `repair-e2e-test.md` antes de la Fase 1.
   - Ninguno → termina (STOP).

### 4.2 Fase 2 — Arrancar la app

`<URL_APP>` = `just info | jq -r .services.front.url`: la URL y los puertos salen siempre de `just info`/`just status`, **MUST NOT** escribirlos a mano ni suponerlos.

1. Comprueba si ya responde: `curl -s -o /dev/null -w "%{http_code}" "$(just info | jq -r .services.back.url)"`.
   - `200` → **MUST NOT** arrancar otra; pasa a la Fase 3.
2. Libera el puerto ejecutando **solo** `just stop` ([`agent_docs/deploy.md` §"Parar la app"](../../../agent_docs/deploy.md#parar-la-app)).
   - `just stop` dice que el puerto lo ocupa otra cosa (`/build`, otro worktree, otro usuario) → **BLOCKED**; **MUST NOT** buscar otra forma de liberarlo.
3. Arranca con `Bash`, `run_in_background: true` y `dangerouslyDisableSandbox: true`, sin `&` ni `nohup` (→ `agent_docs/deploy.md` §"Compilar y arrancar la app"):
   ```bash
   just stop build start > src/test/e2e/.app.log 2>&1
   ```
4. Sondea el `curl` del paso 1 hasta `200`. **LIMIT**: 3 ventanas de 420 s.
   - `BUILD FAILED` en el log → no sigas sondeando.
   - Sin `200` → **ERROR**, salvo en un reinicio de la Fase 4 (lo tratan §6.4 y §6.8).

### 4.3 Fase 3 — Ejecutar

1. Ejecuta los ficheros de §4.1 según §2.5, con `run_in_background: true`, y espera a que termine.
2. `$E aplicar "<scratchpad>/report.json"` marca `[x]` los que pasan.
3. La lista de trabajo de la Fase 4 son las líneas `FALLA <test>` de su salida, en ese orden.
4. Las `OMITIDO` no se reparan ni diagnostican: se quedan en `[ ]` con la nota de `aplicar`; **MUST NOT** preguntar por ellas, en ningún modo.
5. Si no hay ninguna `FALLA` → pasa a la Fase 5.

---

## 5–6. Fase 4 — Reparar cada test fallido

- → `fase-4-diagnosticar.md` (cárgalo cuando la Fase 3 deja alguna línea `FALLA`): flujo (§5), guarda de test manual y §6.1–§6.3 (diagnosticar, actuar, dudas).
- → `fase-4-reparar.md` (cárgalo cuando el diagnóstico de un test es `TEST` o `APP`): §6.4–§6.8 (arreglar, sanar o borrar, verificar, comprobar, deshacer).
- Subagentes que lanzan esas fases, uno a uno, con estas entradas: `agents/diagnostico.md` (§6.1: `test`, `fichero`, `URL_APP`), `agents/implementador.md` (§6.4: `test`, `diagnostico`), `agents/sanador.md` (§6.5: `test`, `fichero`, `URL_APP`, `diagnostico`), `agents/borrador.md` (§6.5: `test`, `fichero`, `diagnostico`) y `agents/verificador.md` (§6.6: `test`, `ANTES`, `DESPUES`, `diagnostico`, `respuesta`).

---

## 7. Fase 5 — Informe

1. Deja la app arrancada.
2. Devuelve exactamente la plantilla de `templates/informe.md` (cárgalo al llegar a este paso), con una fila por test de la lista de trabajo de la Fase 4.

---

## Quick Guidelines

- Estado solo con `estado.py`, al momento; todo de nuevo: borra `repair-e2e-test.md` (§2.1, §4.1).
- Test o app: decide la intención; si no se sabe, no se toca (§2.2, §6.3).
- Un subagente por test y paso, en secuencia; verifica otro; decide el runner (§6, §6.6, §6.7).
- Reparación fallida o que rompe otro test: la deshace quien la hizo (lo nuevo del sanador, tu `rm`), sin build roto y con los arrastrados a `[ ]` (§6.4, §6.7, §6.8).
- Omitidos (`skip`) y manuales: a `[ ]` sin preguntar (§4.3, §2.1).
- La app solo la (re)arranca el orquestador, y tras cada arreglo de código (§2.4, §6.4).
- Sanar sin debilitar ni crear; el renombre lo da `sync`; borrar solo si la funcionalidad ya no existe (§6.5, §6.6).

---

## Apéndice A — Override de rutas (para testing)

- `--out=<ruta>` — fichero de estado alternativo a `repair-e2e-test.md` (en uso normal no se especifica); pásalo también a `estado.py` (`$E --out=<ruta> …`) y sustituye por esa ruta el `repair-e2e-test.md` de la nota `manual:` (§6), del `grep` de §6.7, de la exclusión `':!…'` de §2.6 y §6.8 y de `templates/informe.md`.
