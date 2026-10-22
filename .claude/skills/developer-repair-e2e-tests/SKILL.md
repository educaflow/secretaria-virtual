---
name: developer-repair-e2e-tests
description: Deja en verde la suite E2E de Playwright (`src/test/e2e/`) arrancando la app, ejecutando los tests y, por cada uno que falla, diagnosticando con un subagente si lo que está mal es el test (desactualizado respecto a un cambio intencionado de la app) o el código de la app (regresión) y reparando lo que corresponda (un test desactualizado se actualiza, se renombra o, si lo que comprobaba ya no existe, se borra; nunca se crean tests nuevos); cada reparación la verifica sobre su diff alguien distinto de quien la hizo y la que falla se deshace; lo que no se puede decidir no se toca. No recibe entrada obligatoria; la salida es el fichero de estado `repair-e2e-test.md` de la raíz del proyecto (una línea `- [x] <test>` / `- [ ] <test>` por test), los `.spec.ts`/`.desc.md` o el código reparados, sin ningún commit, y un informe final en tabla. Es reanudable — si `repair-e2e-test.md` ya existe solo prueba los tests que no están en `[x]`.
---

# developer-repair-e2e-tests

Asumes el rol de **reparador de la suite E2E**: arreglas en cada fallo lo que de verdad está mal (el test o la app) y lo anotas test a test en `repair-e2e-test.md`.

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

- `npx playwright test --list` falla → `ERROR: <error de --list>` y detente.
- Nada que probar (§4.1 paso 3) → `DONE: nada que probar` y termina sin arrancar la app.
- Puerto ocupado por `/build` u otra cosa (§4.2 paso 2) → `ERROR: puerto <APP_PORT> ocupado por <qué>`.
- La app no responde `200` en el arranque inicial (§4.2) → `ERROR: la app no arranca — revisa src/test/e2e/.app.log`.
- La app no vuelve a arrancar tras deshacer (§6.8 paso 6) → `BLOCKED: la app no arranca tras deshacer la reparación de <test>`.
- Modo `preguntar` y diagnóstico `DUDA` → `BLOCKED: <test> — no se sabe si falla el test o la app` en ese test y pregunta (§6.3).
- Reparación fallida que no queda deshecha (§6.8 paso 3) → `STOP-LIMIT: 2 peticiones de deshacer — <ficheros que siguen cambiados>`.

Tokens de parada → `agent_docs/sdd-workflow.md` §«Tokens de parada».

---

## 1. Entrada y salida

### 1.1 Entrada

- La suite `src/test/e2e/**/*.spec.ts` y sus `.desc.md` hermanas (→ `k-playwright/conventions.md` §"Estructura de carpetas").
- `repair-e2e-test.md` de la raíz del proyecto, si existe de una ejecución anterior.

### 1.2 Salida

- `repair-e2e-test.md` (§2.1).
- Los `.spec.ts`/`.desc.md` sanados (actualizados, renombrados o borrados; ninguno nuevo) y el código de `src/main` arreglado, **sin commit**.
- El informe final en la conversación (§7).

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
- Un test renombrado pasa a identificarse por su nombre nuevo y uno borrado se queda sin línea: lo resincroniza §6.6 (paso 5).
- `[x]` → el test pasa (de entrada o tras repararlo). `[ ]` → no pasa, se omite a sí mismo o está sin procesar.
- `<causa>` es una de: `test desactualizado`, `bug de app`, `pasa en solitario`, `sin determinar`, `no reparado`, `manual`.
- **Test manual** (tag `@manual` en su `.spec.ts`, o línea con nota `manual:`): necesita a una persona (p. ej. AutoFirma) y `playwright.config.ts` lo excluye salvo con `E2E_MANUAL=1`.
  **MUST NOT** ejecutarse, diagnosticarse, repararse ni consultarse al usuario, en ningún modo: se queda en `[ ] <test> ⇒ manual: necesita a una persona` (lo escribe `sync`) y se pasa al siguiente.
  `E2E_MANUAL=1` va **solo** delante de los `--list`, nunca de una ejecución.
- ✅ CORRECTO: `- [x] system/gestion/t-003-alta.spec.ts › Gestión › Alta de un cargo ⇒ test desactualizado: el campo «tipo» pasó a RadioSelect`
- ❌ INCORRECTO: `- [x] t-003-alta.spec.ts:138 › Alta de un cargo` (ruta incompleta y con número de línea: no casa con el runner)
- ❌ INCORRECTO: `- [ ] system/gestion/t-004-baja.spec.ts › Gestión › Baja de un cargo — sin determinar` (el separador de la nota es ` ⇒ `; los títulos ya usan ` — `)

**MUST** leer y escribir el fichero solo con `estado.py` (en la carpeta de este skill), nunca a mano:

```bash
E="python3 .claude/skills/developer-repair-e2e-tests/estado.py"
$E sync <list.json>               # crea el fichero o añade como `[ ]` los tests que falten (los manuales, con su nota `manual: …`) y elimina los que ya no existen
$E pendientes                     # ficheros .spec.ts con algún test sin `[x]` que no sea manual, uno por línea
$E aplicar <report.json>          # vuelca una ejecución: imprime `PASA|FALLA|OMITIDO <test>` y el resumen
$E marcar <ok|ko> "<test>" "<causa>: <texto>"
$E resumen                        # TOTAL · PASAN · PENDIENTES · MANUALES
```

- `sync` elimina la línea (en `[x]` o `[ ]`) de un test borrado o con el título o un `describe` cambiado, imprime `AÑADIDO <test>` / `ELIMINADO <test>` por cada línea y los recuentos `AÑADIDOS <n>` / `ELIMINADOS <n>`; con un listado parcial solo elimina las de los ficheros listados o que ya no existen.
- `aplicar` nunca toca una línea ya en `[x]`; si ese test ahora falla imprime `REGRESION <test>`, que solo usa §6.7 (paso 5).
- `aplicar` escribe por su cuenta dos notas sin `<causa>`: `pasa al reintentar` (en `[x]`) y `omitido por el propio test (skip)` (en `[ ]`).
- Un test `OMITIDO` se queda en `[ ]` y su fichero se vuelve a ejecutar en cada reanudación.
- **MUST** actualizar la línea de un test en cuanto se conoce su resultado, no al final (permite reanudar).

### 2.2 El test o la app

- **CRITICAL**: **MUST NOT** cambiar un test para que pase si lo que está mal es la app, ni cambiar la app para que pase un test que comprueba un comportamiento que ya no es el querido.
- El criterio es la **intención**: un test está desactualizado solo si un cambio **intencionado** de la app modificó lo que comprueba (el formato de un campo, un widget, el flujo de una fase…) o lo eliminó.
  El `git log` (y el `git diff` sin commitear) de los ficheros implicados muestra qué ha ocurrido y con qué intención.
- Sin un cambio intencionado que lo justifique, el fallo es una regresión: se arregla el código.
- Si no se puede decidir con confianza, **MUST NOT** tocarse nada (§6.3).
- `.sdd/` **MUST NOT** leerse ni usarse como evidencia (ver `CLAUDE.md`).

### 2.3 Modo ante dudas

- `preguntar` / `no preguntar`: qué se hace ante un `DUDA` → §6.3.
- Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente». En ese modo, el modo ante dudas es siempre `no preguntar`.
- Un test manual no es una duda (§2.1).

### 2.4 Recursos compartidos

- **CRITICAL**: todo es **secuencial**. La app, la BD y el puerto `<APP_PORT>` (→ `agent_docs/deploy.md` §"Puertos y BD por worktree (`ports.env`)"; 8080 si no hay `ports.env`) son únicos: **MUST NOT** lanzar dos subagentes ni dos ejecuciones de Playwright a la vez, ni usar `run_in_background` con los subagentes.
- La app la gestiona **solo el orquestador** (un proceso de un subagente muere al cerrarse su contexto): los subagentes **MUST NOT** arrancarla ni pararla, ni lanzar Gradle salvo la compilación de §6.4.
- Todo prompt de subagente empieza por el puntero a `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes»; además, los subagentes **MUST NOT** hacer commits.
- «Reanudar» un subagente es `SendMessage` al mismo subagente, no lanzar otro: quien editó es quien corrige y quien deshace.
- **MUST NOT** hacer commit, `git stash`, `git checkout` ni `git restore` de nada.
- La instancia Docker de `/build` **MUST NOT** tocarse (→ `agent_docs/deploy.md`).

### 2.5 Ejecutar tests

Siempre por CLI, con el reporter JSON a un fichero del scratchpad y la salida a un log (**nunca** al contexto):

```bash
PLAYWRIGHT_JSON_OUTPUT_NAME="<scratchpad>/report.json" npx playwright test <ficheros…> --reporter=json > "<scratchpad>/playwright.log" 2>&1
```

- `<ficheros…>`: rutas relativas a la raíz, `src/test/e2e/<fichero>` (→ `k-playwright/conventions.md` §"Ejecución").
- Sin `E2E_MANUAL` (§2.1).
- Un código de salida ≠ 0 solo indica que algún test falló: el resultado se lee con `$E aplicar`.

### 2.6 Foto del árbol

Sin commits el árbol acumula cambios ajenos, así que lo que cambia una reparación se aísla comparando dos fotos (`tree` de git con un índice temporal; no toca el índice real ni crea commits):

```bash
I="<scratchpad>/idx"; cp "$(git rev-parse --git-path index)" "$I" && GIT_INDEX_FILE="$I" git add -A && GIT_INDEX_FILE="$I" git write-tree   # imprime el hash de la foto
git diff --name-only <foto A> <foto B> -- . ':!repair-e2e-test.md'   # ficheros que cambian de A a B (el fichero de estado no cuenta)
```

- `ANTES` se toma **una vez por test**, justo antes de lanzar su subagente de reparación (§6.4, §6.5): contra ella se verifica (§6.6) y a ella se vuelve al deshacer (§6.8), también en el 2.º intento.

---

## 3. Fase 0 — Modo ante dudas

1. Si los argumentos traen `--preguntar` o `--no-preguntar`, o estás en modo subagente (§2.3), usa ese modo y pasa a la Fase 1.
2. Si no, pregunta **una única vez** con `AskUserQuestion`:
   - Pregunta: `Cuando no se pueda determinar si un fallo es del test o de la app, ¿qué hago?`
   - Opción `Preguntarme` → modo `preguntar`.
   - Opción `No preguntar` → modo `no preguntar`: no tocar nada, anotarlo como «sin determinar» y seguir.

---

## 4. Fases 1 a 3 — Seleccionar, arrancar y ejecutar

### 4.1 Fase 1 — Seleccionar

1. Lista la suite: `E2E_MANUAL=1 npx playwright test --list --reporter=json > "<scratchpad>/list.json"`.
2. `$E sync "<scratchpad>/list.json" | tail -n 3` (solo los recuentos y el resumen): crea `repair-e2e-test.md` con todo en `[ ]` o, si ya existía, añade los que falten y elimina los que ya no están.
3. `$E pendientes` da los ficheros a ejecutar; nunca incluye un fichero solo por sus tests manuales.
   - Si el fichero no existía, se prueba la suite entera.
   - Si ya existía, solo los ficheros con tests sin `[x]`. **MUST NOT** ejecutar los ficheros cuyos tests están todos en `[x]` (o en `manual:`).
   - Si no devuelve ninguno → termina.

### 4.2 Fase 2 — Arrancar la app

1. Comprueba si ya responde: `[ -f ports.env ] && . ./ports.env; curl -s -o /dev/null -w "%{http_code}" "http://localhost:${APP_PORT:-8080}"`.
   - `200` → **MUST NOT** arrancar otra instancia; pasa a la Fase 3.
2. Libera el puerto ejecutando **tal cual y solo** el bloque de [`agent_docs/deploy.md` §"Parar la app"](../../../agent_docs/deploy.md#parar-la-app): mata **solo** el PID que escucha en ese puerto, y solo si es del usuario actual y de este worktree.
   - El bloque dice que el puerto lo ocupa otra cosa (`/build`, otro worktree, otro usuario) → **ERROR**; **MUST NOT** buscar otra forma de liberarlo.
   - **MUST NOT** matar por nombre o línea de comandos (`pkill -f`, `killall`, `kill $(pgrep …)`) ni con `fuser -k`/`lsof … | xargs kill` a pelo.
3. Arranca con `Bash`, `run_in_background: true` y `dangerouslyDisableSandbox: true`, sin `&` ni `nohup` (→ `agent_docs/deploy.md` §"Compilar y arrancar la app"):
   ```bash
   exec ./run.sh > src/test/e2e/.app.log 2>&1
   ```
4. Sondea el `curl` del paso 1 hasta `200`. **LIMIT**: 3 ventanas de 420 s.
   - `BUILD FAILED` en el log → no sigas sondeando.
   - Sin `200` → **ERROR**, salvo en un reinicio de la Fase 4 (lo tratan §6.4 y §6.8).

### 4.3 Fase 3 — Ejecutar

1. Ejecuta los ficheros de §4.1 según §2.5, con `run_in_background: true`, y espera a que termine.
2. `$E aplicar "<scratchpad>/report.json"` marca `[x]` los que pasan.
3. La lista de trabajo de la Fase 4 son las líneas `FALLA <test>` de su salida, en ese orden.
4. Las `OMITIDO` no se reparan ni se diagnostican: se quedan en `[ ]` con la nota de `aplicar` y se sigue.
   - **MUST NOT** preguntar al usuario por ellas, en ningún modo.
   - ❌ INCORRECTO: `AskUserQuestion` con «¿Qué hago con los tests que se omiten?»
5. Si no hay ninguna `FALLA` → pasa a la Fase 5.

---

## 5. Flujo de la Fase 4

```
por cada test FALLA, en secuencia (salvo el que la reparación de otro ya dejó en [x]):
  ¿manual (tag @manual o nota `manual:`)? → [ ] «manual: necesita a una persona», sin diagnóstico ni pregunta
  diagnóstico (subagente claude)
    ├─ PASA  → [x] «pasa en solitario»
    ├─ MANUAL → [ ] «manual: necesita a una persona» (sin preguntar, en cualquier modo)
    ├─ TEST  → sanador (playwright-test-healer), o borrador (claude) si el diagnóstico trae BORRAR ──┐
    ├─ APP   → implementador (claude) ──────────────────────────────────────────────────────────────┤
    │                                              ▼
    │                         verificar el diff ANTES→DESPUES (orquestador; en TEST, + subagente verificador y resincronizar el estado)
    │                           ├─ rechazada → deshacer → [ ] «no reparado»
    │                           └─ conforme → (APP: reiniciar app) → reejecutar el fichero del test (orquestador)
    │                                 ├─ pasa → [x] con la causa
    │                                 ├─ falla → 2.º y último intento (mismo subagente) → deshacer → [ ] «no reparado»
    │                                 └─ BORRADO → falla un test que pasaba → deshacer → [ ] «no reparado»
    │                                              si no (o ya no hay fichero) → sin línea; va al informe
    │   (UNRESOLVED en cualquier intento, o APP cuyo arreglo no compila o no arranca → deshacer → [ ] «no reparado»)
    └─ DUDA  → modo preguntar: AskUserQuestion → TEST | APP | dejarlo
               modo no preguntar: [ ] «sin determinar»
```

---

## 6. Fase 4 — Reparar cada test fallido

**CRITICAL**: cada test se procesa en **sus propios subagentes**, uno detrás de otro (la salida de Playwright no debe llenar tu contexto). **MUST NOT** lanzar un único subagente para varios fallos ni diagnosticar tú mismo leyendo trazas.

Un test de la lista que §6.7 (pasos 3 y 5) ya marcó `[x]` al reparar otro se salta: **MUST NOT** diagnosticarlo ni cambiar su nota.

**CRITICAL — guarda de test manual, antes de §6.1**: si el test lleva el tag `@manual` (`grep -F "@manual" src/test/e2e/<fichero>`) o su línea ya tiene la nota `manual:`, llegue como llegue a la lista, **MUST NOT** diagnosticarlo, repararlo ni preguntar: `$E marcar ko "<test>" "manual: necesita a una persona"` (si no lo estaba) y siguiente test.

### 6.1 Diagnosticar

Lanza un subagente (`subagent_type: claude`). Rellena solo los placeholders; el resto pásalo tal cual:

```text
Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

Un test E2E de Playwright de la secretaría virtual falla. Tienes que DIAGNOSTICAR si lo que está mal es el test o el código de la app. MUST NOT modificar ningún fichero, ni arrancar o parar la app (ya está en http://localhost:<APP_PORT>: `APP_PORT` de `ports.env` del worktree, 8080 si no existe; ver `agent_docs/deploy.md`).

Test: <test>
Fichero: src/test/e2e/<fichero .spec.ts> (y su descripción hermana .desc.md, si existe)

Lee §2.2 de .claude/skills/developer-repair-e2e-tests/SKILL.md: es el criterio de decisión.

Pasos:
1. Ejecuta su fichero (`npx playwright test src/test/e2e/<fichero> --reporter=list`) y mira solo el resultado de ESTE test. Si pasa, responde PASA.
2. Si falla, localiza el paso que falla y qué comprueba (lee el .spec.ts y el .desc.md; usa las tools de Playwright para ver la pantalla real si hace falta).
3. Localiza el código de la app implicado (vista XML, controlador, servicio, modelo).
4. Mira en el `git log` (y en el `git diff` sin commitear) de esos ficheros y del propio test qué ha ocurrido últimamente y con qué intención.
5. Decide con §2.2. Ante la duda razonable, responde DUDA: es preferible a acertar por casualidad.
6. Si descubres que el test necesita a una persona (p. ej. firmar con AutoFirma de escritorio), responde MANUAL: no es ni TEST, ni APP, ni DUDA.

Responde SOLO con uno de estos formatos (la primera línea es literal):

PASA

MANUAL: <test> — <paso que solo puede hacer una persona>

TEST
Cambio intencionado: <commit o cambio sin commitear, y qué comportamiento cambió>
Qué hay que actualizar en el test: <paso/aserción y nuevo comportamiento esperado>
(si ese cambio eliminó la funcionalidad que el test comprueba, esa línea es en su lugar, literal: `BORRAR: <funcionalidad que ya no existe>`; MUST empezar por `BORRAR:`, no `Qué hay que actualizar en el test: BORRAR: …`)

APP
Regresión: <qué hace la app y qué debería hacer según el test>
Dónde: <fichero:línea del código sospechoso>
Evidencia: <por qué no es un cambio intencionado>

DUDA
Síntoma: <qué falla>
A favor de test desactualizado: <evidencia>
A favor de bug de app: <evidencia>
```

- ❌ INCORRECTO: `Creo que probablemente es el test` (sin token literal: trátalo como `DUDA`)
- ✅ CORRECTO: `MANUAL: system/firmas/t-002-firmar.spec.ts › Firmas › Firmar un documento — firmar con AutoFirma de escritorio`
- ❌ INCORRECTO: `DUDA` con «necesita AutoFirma» como síntoma (necesitar a una persona es `MANUAL`)
- ✅ CORRECTO: `BORRAR: la exportación a CSV, que el commit a1b2c3d retiró` (al principio de su propia línea, en lugar de la línea `Qué hay que actualizar en el test: …`)
- ❌ INCORRECTO: `Qué hay que actualizar en el test: BORRAR: la exportación a CSV` (la línea no empieza por `BORRAR:`: §6.5 lanzaría el sanador en vez del borrador)

### 6.2 Actuar según el diagnóstico

1. `PASA` → `$E marcar ok "<test>" "pasa en solitario: falló en la ejecución conjunta"` y siguiente test.
2. `MANUAL` → `$E marcar ko "<test>" "manual: necesita a una persona"` y siguiente test, en cualquier modo: §6.3 **MUST NOT** aplicarse.
3. `TEST` → sanar o borrar (§6.5), verificar (§6.6) y comprobar (§6.7).
4. `APP` → arreglar el código (§6.4), verificar (§6.6) y comprobar (§6.7).
5. `DUDA` → §6.3.

### 6.3 Dudas

- Modo `no preguntar` → no se toca nada: `$E marcar ko "<test>" "sin determinar: <síntoma en una frase>"` y siguiente test.
- Modo `preguntar` → para en ese test, muestra al usuario el síntoma y las dos evidencias y pregunta con `AskUserQuestion`:
  - `Es el test` → sigue como `TEST`.
  - `Es la app` → sigue como `APP`.
  - En ambos casos, donde un prompt pide el `<bloque TEST|APP del diagnóstico>` pasa el bloque `DUDA` entero precedido de la línea `Decidido por el usuario: es el test; el cambio intencionado es el de «A favor de test desactualizado».` o `Decidido por el usuario: es la app; la regresión es la de «A favor de bug de app».`
  - `Dejarlo` → márcalo `sin determinar` y siguiente test.

### 6.4 Arreglar el código (APP)

1. Toma la foto `ANTES` (§2.6) y lanza un subagente (`subagent_type: claude`) con el bloque `APP` del diagnóstico y estas instrucciones:
   ```text
   Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

   Un test E2E ha destapado una regresión en la app. Arregla el CÓDIGO de la app; MUST NOT modificar nada bajo src/test/e2e.

   Test: <test>
   <bloque APP del diagnóstico>

   - Carga y aplica /k-secure-coding y /k-code-quality, más el skill de dominio del fichero que toques (/k-vistas, /k-sistemas, /k-validaciones, /k-tipo-expediente…).
   - Si colocas una pieza nueva, respeta agent_docs/architecture.md.
   - Haz el cambio mínimo que restaura el comportamiento. Comprueba que compila con `./gradlew compileJava compileTestJava`.
   - MUST NOT arrancar ni parar la app, lanzar ninguna otra tarea de Gradle ni `./run.sh`, ni hacer commits.

   Responde SOLO con uno de estos formatos (la primera línea es literal):

   CORREGIDO
   Cambios: <fichero: qué se cambió>

   UNRESOLVED: <test> — <por qué no se puede arreglar o qué decisión hace falta>
   ```
   - ❌ INCORRECTO: `He revisado el servicio y creo que ya funciona` (sin token literal: trátalo como `UNRESOLVED`)
2. `UNRESOLVED` → deshacer (§6.8), `$E marcar ko "<test>" "no reparado: <motivo>"` y siguiente test.
3. `CORREGIDO` → verifica (§6.6) y, si es conforme, reinicia la app: para por puerto y arranca de nuevo (§4.2, pasos 2 a 4).
   - **LIMIT**: 3 builds por test en total (cada reinicio es un build), sin reiniciar la cuenta en el 2.º intento de reparación (§6.7). Única excepción: el 2.º intento dispone de los builds que queden y, si no queda ninguno, de 1 garantizado (el 4.º del test).
   - El reinicio falla si el log trae `BUILD FAILED` o la app no llega a `200` (aquí no es el **ERROR** de §4.2). Si falla y quedan builds, reanuda al implementador (§2.4) con el extracto del log; esa reanudación no cuenta como intento de reparación.
     - `CORREGIDO` → repite este paso (verificar y reiniciar).
     - `UNRESOLVED`, respuesta sin token o falla el último build disponible → deshacer (§6.8), `$E marcar ko "<test>" "no reparado: el arreglo no compilaba — <error del build>"` (o `la app no arrancaba — <error del log>` si compiló sin llegar a `200`) y siguiente test. El build **MUST NOT** quedar roto.

### 6.5 Sanar o borrar el test (TEST)

Toma la foto `ANTES` (§2.6) y lanza **un** subagente de reparación con el bloque `TEST` del diagnóstico: el borrador si el bloque trae una línea que empieza por `BORRAR:`, el sanador si no.

**Sanador** (`playwright-test-healer`, → `k-playwright/test-agents.md` §"3. Healer — arreglar tests rotos"):

```text
Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

Sana este test de Playwright, que quedó desactualizado por un cambio INTENCIONADO de la app (la app ya está en http://localhost:<APP_PORT>, `APP_PORT` de `ports.env` del worktree, 8080 si no existe; ver `agent_docs/deploy.md`; no la arranques ni la pares).

Test: <test>
Fichero: src/test/e2e/<fichero .spec.ts>
<bloque TEST del diagnóstico>

- Actualiza solo lo que ese cambio dejó obsoleto. MUST NOT quitar ni debilitar aserciones, añadir `test.skip`/`test.fixme`, tocar otros tests ni crear tests o ficheros nuevos (tampoco partiendo o duplicando este).
- Puedes cambiar el título del test si ese cambio deja sin sentido el actual; el de un `describe`, solo si además no contiene ningún otro test.
- MUST NOT borrar el test ni ningún fichero: si ese cambio eliminó la funcionalidad que el test comprueba, no toques nada y responde UNRESOLVED.
- Si existe la descripción hermana (mismo nombre base, .desc.md), actualízala para que siga describiendo lo que hace el .spec.ts, también el título nuevo.
- MUST NOT modificar nada fuera de src/test/e2e.
- Si para que pase tendrías que aceptar un comportamiento que parece un error de la app, no lo sanes.

Empieza tu respuesta con una de estas líneas literales y no añadas nada más:
SANADO: <qué se actualizó>
UNRESOLVED: <test> — <motivo>
```

**Borrador** (`subagent_type: claude`; necesita Bash para borrar ficheros y recrearlos al deshacer):

```text
Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

Borra este test E2E de Playwright: un cambio INTENCIONADO de la app eliminó la funcionalidad que comprueba. MUST NOT arrancar ni parar la app, ejecutar tests, hacer commits ni usar comandos git que modifiquen el índice o el árbol (`git rm`, `git restore`, `git checkout`, `git stash`): borra con `rm`.

Test: <test>
Fichero: src/test/e2e/<fichero .spec.ts>
<bloque TEST del diagnóstico>

1. Confirma en el código de la app que esa funcionalidad ya no existe. Si sigue existiendo (lo que falla es una aserción sobre algo que sigue ahí), no toques nada y responde UNRESOLVED: borrar MUST NOT ser la forma de librarse de una aserción que falla.
2. Si es el único test de su fichero, borra el .spec.ts y su descripción hermana (mismo nombre base, .desc.md). Si hay más tests, quita solo este (entero, sin vaciarlo ni comentarlo) y su parte de la descripción hermana.
3. MUST NOT tocar ningún otro test ni fichero, ni crear ninguno.

Empieza tu respuesta con una de estas líneas literales y no añadas nada más:
BORRADO: <qué funcionalidad comprobaba y por qué ya no existe>
UNRESOLVED: <test> — <motivo>
```

- ✅ CORRECTO (borrador): `BORRADO: comprobaba la exportación a CSV, que el commit a1b2c3d retiró`
- ❌ INCORRECTO: `El test ya pasa tras ajustar el selector` (sin token literal: trátalo como `UNRESOLVED`)
- ❌ INCORRECTO: `BORRADO: …` como respuesta del sanador (ese token es solo del borrador: trátalo como `UNRESOLVED`)
- `SANADO` o `BORRADO` → verificar (§6.6).
- `UNRESOLVED` → como §6.4 paso 2.

### 6.6 Verificar la reparación

Lo que el runner no ve lo comprueba alguien distinto de quien reparó, sobre el diff de esta reparación:

1. Toma la foto `DESPUES` y lista los ficheros que cambian de `ANTES` a `DESPUES` (§2.6).
2. `APP`: alguno bajo `src/test/e2e` → rechazada; si no → conforme.
3. `TEST`: alguno fuera de `src/test/e2e`, o alguno nuevo (`git diff --name-only --diff-filter=A <ANTES> <DESPUES>` no sale vacío) → rechazada; si no, lanza un subagente verificador (`subagent_type: claude`) y toma su respuesta como veredicto:
   ```text
   Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

   Revisa el diff de la reparación de un test E2E de Playwright que ha hecho OTRO agente. MUST NOT modificar ningún fichero ni ejecutar tests.

   Test: <test>
   Diff: `git diff <ANTES> <DESPUES> -- src/test/e2e`
   <bloque TEST del diagnóstico>
   Respuesta de quien reparó: <su línea `SANADO`/`BORRADO`>

   Checklist (se cumple solo si la respuesta a todo es sí; un ítem «Si…» cuyo caso no se da cuenta como sí):
   - [ ] ¿Ninguna aserción se ha quitado, comentado, hecho menos estricta o vuelto condicional sin que el cambio intencionado del diagnóstico lo obligue? (Las de un test borrado entero las juzga el último ítem.)
   - [ ] ¿No se ha añadido ningún `test.skip`, `test.fixme` ni `test.fail`?
   - [ ] ¿Solo cambian el test indicado y su .desc.md hermano, y ningún otro test (del mismo fichero o de otro)?
   - [ ] ¿El diff no añade ningún test, tampoco partiendo o duplicando el indicado?
   - [ ] Si cambia el título del test o el de un `describe`: ¿el cambio intencionado deja sin sentido el anterior y el `describe` renombrado no contiene otros tests?
   - [ ] ¿Cada cambio se explica por el cambio intencionado del diagnóstico?
   - [ ] Si el test se ha borrado: ¿el cambio intencionado del diagnóstico eliminó la funcionalidad que comprobaba (confírmalo en el código de la app), se ha borrado entero y no vaciado ni comentado, y el .desc.md hermano ya no lo describe (o se ha borrado con el .spec.ts, si era su único test)? Un borrado que solo esquiva una aserción que falla sobre algo que sigue existiendo incumple este ítem.

   Responde SOLO con una de estas líneas literales:
   CONFORME
   RECHAZADO: <ítem incumplido — fichero:línea>
   ```
   - ✅ CORRECTO: `RECHAZADO: aserción quitada — system/gestion/t-003-alta.spec.ts:52`
   - ❌ INCORRECTO: `El diff parece razonable` (sin token literal: trátalo como `RECHAZADO`)
4. Rechazada → deshacer (§6.8), `$E marcar ko "<test>" "no reparado: reparación rechazada — <incumplimiento>"` y siguiente test. **MUST NOT** pedir otro intento.
5. Conforme en `TEST` → resincroniza siempre con la suite entera: `E2E_MANUAL=1 npx playwright test --list --reporter=json > "<scratchpad>/list.json"` y `$E sync "<scratchpad>/list.json"`.
   - El `--list` falla → rechazada (paso 4), sin lanzar `$E sync`.
   - Únicas salidas válidas de `sync`; cualquier otra línea `AÑADIDO` o `ELIMINADO` → rechazada (paso 4):
     - `SANADO`: ninguna línea `AÑADIDO` ni `ELIMINADO`, o bien `ELIMINADO <test>` con exactamente un `AÑADIDO` (renombre).
     - `BORRADO`: solo `ELIMINADO <test>`.
   - Si se renombró, desde aquí `<test>` es el de esa línea `AÑADIDO` (para `$E aplicar`, `$E marcar`, §6.7 y el informe); conserva el original: lo necesitan §6.8 y el informe.
6. Conforme → comprobar (§6.7); en `APP`, tras reiniciar la app (§6.4, paso 3).

### 6.7 Comprobar

El veredicto lo da el runner, no el subagente:

1. `BORRADO` y `src/test/e2e/<fichero>` ya no existe → nada que reejecutar: sigue en el paso 5 como si no hubiera salido ninguna línea.
2. Solo antes de la 1.ª reejecución de este test, anota los tests de su fichero que están en `[ ]`, con su nota (única lectura directa del fichero de estado): `grep -F -- "- [ ] <fichero .spec.ts relativo a src/test/e2e> ›" repair-e2e-test.md > "<scratchpad>/pendientes-antes.txt"`.
3. Reejecuta el fichero del test (§2.5) y lee el resultado con `$E aplicar`. `BORRADO` → paso 5. Pasa → `$E marcar ok "<test>" "<test desactualizado|bug de app>: <qué se cambió>"` y, por cada otra línea `PASA <test>` de los `$E aplicar` de este test, `$E marcar ok "<test>" "<la misma causa>: lo arregló la reparación de «<título del test en curso>»"`.
4. Falla u `OMITIDO` → reanuda al subagente de reparación (§2.4) con el error nuevo (si es `OMITIDO`: que el test ahora se omite y **MUST** ejecutarse) y trata su respuesta como la primera (§6.4, pasos 2 y 3, o §6.5). **LIMIT**: 2 intentos de reparación por test, contando el primero; después deshacer (§6.8), `$E marcar ko "<test>" "no reparado: <causa diagnosticada> — <error que persiste>"` y siguiente test.
5. `BORRADO` (el veredicto son los tests que quedan en su fichero):
   - Alguna línea `REGRESION <otro test>` → deshacer (§6.8), `$E marcar ko "<test>" "no reparado: test desactualizado — el borrado hace fallar «<título del otro test>»"` y siguiente test. **MUST NOT** pedir otro intento.
   - Si no → por cada línea `PASA <otro test>`, `$E marcar ok "<otro test>" "test desactualizado: lo arregló el borrado de «<título del test en curso>»"` (las `FALLA` siguen en `[ ]` hasta su turno); conserva `<test>` y el motivo del borrador para el informe (§7) y siguiente test.

### 6.8 Deshacer una reparación fallida

**CRITICAL**: un test que acaba en `[ ] no reparado` **MUST** quedar sobre el árbol de `ANTES` (si no, una reejecución posterior podría marcar `[x]` un test debilitado). Lo deshace el subagente que editó: tú **MUST NOT** editar los ficheros.

1. Toma una foto `AHORA` y lista los ficheros que cambian de `ANTES` a `AHORA` (§2.6). Ninguno → pasa al paso 4.
2. Guarda el diff (`git diff <ANTES> <AHORA> -- . ':!repair-e2e-test.md' > "<scratchpad>/deshacer.diff"`) y reanuda al subagente de reparación (§2.4):
   ```text
   La reparación de este test se descarta. Deshaz TODAS tus ediciones, que son exactamente las de <scratchpad>/deshacer.diff: deja cada fichero como estaba antes, borra los que creaste y recrea los que borraste (el diff trae su contenido). MUST NOT usar git restore, git checkout ni git stash.

   Responde SOLO con la línea literal: DESHECHO
   ```
3. Repite el paso 1, responda lo que responda. **LIMIT**: 2 peticiones; si siguen cambiando ficheros → `STOP-LIMIT` (STOP conditions).
4. Si en algún intento de este test §6.6 (paso 5) llegó a lanzar `$E sync`, repite su `--list` (con `E2E_MANUAL=1`) y su `$E sync`: la línea de un test renombrado o borrado vuelve en `[ ]` con su nombre original (y la del nombre nuevo desaparece). Desde aquí `<test>` es otra vez el nombre original: con él se anota el `no reparado`.
5. Si §6.7 llegó a reejecutar, devuelve a `[ ]` los otros tests que pasaron a `[x]` gracias a esas ediciones: por cada línea `PASA <test>` de sus `$E aplicar` que no sea el test en curso (con ninguno de sus nombres), `$E marcar ko "<test>" "<nota que tenía en pendientes-antes.txt>"` (`""` si no tenía nota; **MUST** pasar siempre el argumento).
6. Si la app se reinició, o se intentó reiniciar, con esas ediciones (`APP`), reiníciala (§4.2, pasos 2 a 4). Si el build falla o la app no llega a `200` → `BLOCKED` (STOP conditions).

---

## 7. Fase 5 — Informe

1. Deja la app arrancada.
2. Devuelve exactamente esta plantilla, con una fila por test de la lista de trabajo de la Fase 4:

```markdown
DONE: <resumen de `$E resumen`>

## Reparación de la suite E2E

Estado: `repair-e2e-test.md` — <resumen de `$E resumen`>

| Test | Causa | Acción |
|---|---|---|
| `<fichero>` › <título; si se renombró, el nuevo y `(antes «<título antiguo>»)`> | test desactualizado / bug de app / pasa en solitario / sin determinar / no reparado / manual | <qué se cambió, `borrado`, o por qué no se tocó> |

**Tests borrados porque lo que comprobaban ya no existe**:
- `<fichero>` › <título>: <motivo del borrador> | ninguno

**Sin tocar porque no se pudo decidir**:
- `<fichero>` › <título>: <síntoma> | ninguno

**Omitidos por el propio test (skip)**:
- `<fichero>` › <título> | ninguno

**No conseguidos: tests manuales (necesitan a una persona)** — lánzalos a mano con `E2E_MANUAL=1 npx playwright test --grep @manual --headed`:
- `<fichero>` › <título> | ninguno

**Ficheros modificados** (sin commit):
- `<ruta>`
```

---

## Quick Guidelines

- Estado solo con `estado.py`, anotado al momento (§2.1); para probarlo todo, borra `repair-e2e-test.md` (§4.1).
- Test o app: decide la intención; si no se sabe, no se toca (§2.2, §6.3).
- Un subagente por test y paso, en secuencia; verifica alguien distinto; el veredicto es del runner (§6, §6.6, §6.7).
- Toda reparación fallida se deshace por quien la hizo, sin build roto y devolviendo a `[ ]` los arrastrados (§6.4, §6.8).
- Omitidos (`skip`) y manuales: a `[ ]` sin preguntar (§4.3, §2.1).
- La app solo la arranca y reinicia el orquestador; tras cada arreglo de código se reinicia (§2.4, §6.4).
- Sanar sin debilitar ni crear; renombre lo da `sync`; borrar solo si la funcionalidad ya no existe (§6.5, §6.6).

---

## Apéndice A — Override de rutas (para testing)

- `--out=<ruta>` — fichero de estado alternativo a `repair-e2e-test.md`; pásalo también a `estado.py` (`$E --out=<ruta> …`) y sustituye por esa ruta el `repair-e2e-test.md` del `grep` de §6.7 y de la exclusión `':!…'` de §2.6 y §6.8.

En uso normal no se especifica.
