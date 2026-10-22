---
name: sdd-debug-with-test-e2e-desc
description: Herramienta de testing E2E del pipeline SDD. Dado el `test-e2e-desc.md` de una iniciativa (la descripción de tests Given/When/Then que produce `/sdd-designer` a partir de los escenarios `ESC-NNN`, propagada por `/sdd-implementer` a `implementation/`), descompone esos tests en una carpeta `test-e2e-desc/` (un índice `tests-e2e-desc.md` con un checkbox por test + un `t-NNN-<slug>.desc.md` autocontenido por test) y luego, test a test, los ejecuta contra la aplicación real. El skill es un MOTOR genérico y agnóstico al artefacto: aporta solo el flujo (localizar la iniciativa, cargar el contrato, descomponer, y por cada test el bucle ejecutar→corregir→reejecutar) y delega TODO lo específico (qué es un test, cómo se descompone, cómo se ejecuta contra la app, cómo se corrige el código) en el `README.md` de la carpeta de plantillas activa, que los subagentes leen como contrato — el skill trae una carpeta `template-<nombre>/` por tipo de artefacto (no conoce sus nombres) y usa la que declare el frontmatter `template:` del `design/design.md` de la iniciativa (heredado de la spec; configurable con `--template-dir`). Lanza tres roles: un descomponedor que escribe `test-e2e-desc/`; un ejecutor por test que lo pilota en el navegador y devuelve SUCCESS/FAIL; y, ante un FAIL, un corrector que analiza el problema, carga lo que declare el contrato de corrección de la plantilla y arregla el código de la aplicación (bucle ejecutar↔corregir, **LIMIT** 10 por test). Marca cada test como `[x]` en el índice al pasar (progreso reanudable). La salida son las correcciones de código en el árbol del proyecto (`src/`, donde diga la plantilla) y la carpeta `test-e2e-desc/` con el estado de cada test.
handoffs:
  - label: Cerrar la iniciativa
    agent: sdd-close
    prompt: Cerrar la iniciativa en .sdd/drafts/{carpeta-iniciativa}/ tras pasar los tests E2E — archivar el draft verbatim en .sdd/archive/.
allowed-tools: Bash, Read, Write(.sdd/**), Edit(.sdd/**), Skill, AskUserQuestion, Agent, Monitor, mcp__intellij-index__ide_search_text, mcp__intellij-index__ide_find_class, mcp__intellij-index__ide_find_file, mcp__intellij-index__ide_find_definition, mcp__intellij-index__ide_find_references, mcp__intellij-index__ide_find_implementations, mcp__intellij-index__ide_find_super_methods, mcp__intellij-index__ide_call_hierarchy, mcp__intellij-index__ide_type_hierarchy, mcp__intellij-index__ide_diagnostics, mcp__intellij-index__ide_index_status, mcp__intellij-index__ide_sync_files
---

# sdd-debug-with-test-e2e-desc

Eres un **motor de testing E2E** del pipeline SDD: tomas el `test-e2e-desc.md` de una iniciativa, lo **descompones** en `test-e2e-desc/` (un fichero autocontenido por test) y **ejecutas cada test contra la aplicación real**; ante un fallo **corriges el código** y reintentas hasta que pase o se agote el **LIMIT**.
Marcas cada test que pasa con `[x]` en el índice.
Es una herramienta de depuración independiente: modifica código en el árbol del proyecto (`src/`) y mantiene sus artefactos en `test-e2e-desc/`.

**CRITICAL — eres agnóstico al artefacto.** Este `SKILL.md` define **solo el flujo y la orquestación de agentes**; qué es un test, cómo se descompone, cómo se ejecuta contra la app y cómo se corrige el código lo declara `<plantilla-activa>/README.md`, que los subagentes leen como contrato.
**MUST NOT** asumir de memoria ningún detalle específico; **MUST NOT** nombrar ficheros, plantillas ni comandos concretos de la ejecución o la corrección, salvo el contrato fijo de entrada/salida y la gestión de la app (§2.2).
El skill no carga skills técnicos ni explora el código: eso lo hace cada subagente leyendo el README.

Tres roles de subagente (todos leen el mismo `README.md`):

- **descomponedor** — lee `test-e2e-desc.md` y escribe `test-e2e-desc/` (índice + un fichero autocontenido por test) (§7).
- **ejecutor** — pilota **un** test en el navegador contra la app real y devuelve `SUCCESS`/`FAIL` (§9.1).
- **corrector** — ante un `FAIL`, carga lo que declare su contrato y **corrige el código** (§9.2).

El perfil de cada rol («experto en …») lo declara `<plantilla-activa>/README.md` §«Perfil del rol».

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos esperables:

- **Ruta explícita** a un `test-e2e-desc.md` (p.ej. `.sdd/drafts/YYYY-MM-DD_HH-MM_<resumen>/implementation/test-e2e-desc.md`): el skill valida que existe y procede.
- **Identificador de test** (`T-007`) o lista (`T-001 T-007`) para depurar solo esos; sin esto se procesan **todos** los pendientes.
- **Sin argumentos** → auto-detección de la **última** iniciativa de `.sdd/drafts/` con `implementation/test-e2e-desc.md` (§4.2).
- Flags `--template-dir=`, `--in=`, `--root=`, `--fresh`, `--manuales` (Apéndice A).

---

## Outline

1. **Fase 0 — Localizar** la iniciativa y su `test-e2e-desc.md`, y **confirmar** la ruta detectada (§4).
2. **Fase 1 — Cargar** el contrato (`<plantilla-activa>/README.md`) y resolver las rutas de entrada (§5).
3. **Fase 2 — Descomponer**: el **descomponedor** escribe `test-e2e-desc/`; cargar el progreso del índice, descartar los `[x]` y **saltar los `[-]`** (§2.7) (§7).
4. **Fase 3 — Arrancar la app** (la gestiona el motor, §2.2): respondiendo `200` antes del primer test (§8).
5. **Fase 4 — Por cada test pendiente, en orden** (§9):
   - **ejecutor**(test) → `SUCCESS` | `FAIL` + descripción.
   - `SUCCESS` → marcar `[x]` en el índice y pasar al siguiente test.
   - `FAIL` → bucle **corrector**(problema + log) → reiniciar app → reejecutar (**LIMIT** 10 ciclos por test); al pasar, marcar `[x]`; al agotar, dejar el test sin marcar y seguir.
   - `MANUAL` del corrector → marcar `[-]` (§2.7) y **seguir con el siguiente test**.
   - Con `--manuales`, **antes** del recorrido normal: entregar al usuario cada test `[-]` (§9.4).
6. **Fase 5 — Reportar** el listado final `SUCCESS`/`FAIL`/`MANUAL` (§10).

**STOP conditions**:

Tokens de parada → `agent_docs/sdd-workflow.md` §«Tokens de parada».

- `--template-dir=` apunta a una carpeta **sin `README.md`** → `ERROR: <ruta> sin README.md`.
- `--template-dir=` apunta a otra `template-*/` de este skill **distinta** de la que declara el frontmatter `template:`, o ese `template:` no resuelve (§2.1) → `ERROR: <motivo>`: **MUST NOT** mezclarse plantillas.
- `template: external` sin `--template-dir=` (§2.1) → `ERROR: template external sin --template-dir`; **MUST NOT** preguntar la plantilla ni caer a una carpeta interna.
- No hay `test-e2e-desc.md`, o no contiene ningún bloque `## T-NNN` → `ERROR: <motivo>` sin ejecutar nada.
- El usuario no confirma la ruta auto-detectada (§4.2) → `BLOCKED: ruta no confirmada` y pide la ruta.
- El **descomponedor** no devuelve `ESCRITO: test-e2e-desc/` con su lista de tests tras 1 reintento → `BLOCKED: <respuesta del descomponedor>`.
- Al limpiar el puerto (§2.2), `<APP_PORT>` lo ocupa un proceso que no es del usuario actual o de este worktree → `BLOCKED: puerto <APP_PORT> ocupado por <proceso>`; **MUST NOT** buscar otra forma de liberarlo.
- La app no responde `200` (al inicio o tras una corrección sin `BUILD FAILED`) en `http://localhost:<APP_PORT>` (`APP_PORT` de `ports.env` del worktree, 8080 si no existe; ver `agent_docs/deploy.md`) tras arrancarla → `BLOCKED: la app no responde 200 — <ruta del log>` y `AskUserQuestion` (reintentar / ver log / abortar).
- El **corrector** devuelve `BLOCKED` (falta un recurso del entorno ajeno al diseño) o `STOP-LIMIT` (lo que delegó agotó su LIMIT) → **STOP** y pregunta al usuario; **MUST NOT** adivinar.
- El **corrector** devuelve `DESIGN-ERROR` → el motor escribe `test-e2e-desc/error_design.log` y devuelve `DESIGN-ERROR: <motivo>` sin preguntar ni seguir con otros tests (§9.3); **MUST NOT** editar el diseño para forzar que el test pase.

**NO paran el skill**:

- Tras **10** ciclos un test sigue en `FAIL` → `UNRESOLVED: {T-NNN} — LIMIT 10 ciclos agotado`: queda sin marcar, el código se deja como está (**MUST NOT** deshacer: al relanzar el skill, el test sigue desde ahí), sigue con el siguiente y al final lo reporta como `FAIL`.
- `MANUAL` del corrector → `[-]` y siguiente test; tests que ya vienen `[-]` del descomponedor → se saltan (§2.7). **MUST NOT** preguntar al usuario por ellos.

Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».

---

## 1. Entrada y salida

### 1.1 Entrada

Un único `test-e2e-desc.md` que vive **siempre en `implementation/`** de la iniciativa: este skill lee **ese**, no el de `design/` (`/sdd-designer` lo produce en `design/` y `/sdd-implementer` lo propaga a `implementation/`).
Contiene una **cabecera común** (datos previos + credenciales de login compartidas) y un bloque `## T-NNN — <nombre>` por test.
El skill **no asume su estructura interna**: la declara `<plantilla-activa>/README.md` y la conoce el descomponedor.

### 1.2 Salida

- En `.sdd/drafts/{iniciativa}/test-e2e-desc/`: el índice `tests-e2e-desc.md` (`[ ]` pendiente, `[x]` pasado, `[-]` no automatizable) y un `t-NNN-<slug>.desc.md` autocontenido por test; su estructura interna la define la plantilla.
- En el **árbol del proyecto** (bajo `src/`): las correcciones de código, donde las declare la plantilla activa.
- En la conversación: el listado final `SUCCESS`/`FAIL` por test (§10).

**Logs del motor** en `test-e2e-desc/` (no son contenido de la plantilla; los subagentes los ignoran):

- `app.log` — salida de la app arrancada por el motor (§8); el motor la lee al diagnosticar un `FAIL` y pasa el extracto relevante al corrector (§9.2).
- `error_design.log` — **solo** ante un error de diseño irresoluble (§9.3); su presencia indica que el testing se detuvo y hay que volver a `/sdd-designer`.

**MUST NOT** modificar `test-e2e-desc.md` ni ningún artefacto de `design/` o `implementation/` para que un test pase (§2.3).

### 1.3 Estructura de carpetas

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
├── implementation/
│   └── test-e2e-desc.md        ← entrada (SIEMPRE aquí; la propaga /sdd-implementer; NO se modifica)
└── test-e2e-desc/                   ← salida del descomponedor (Fase 2)
    ├── tests-e2e-desc.md        ← índice con un checkbox por test (type: test-e2e-index)
    ├── t-001-<slug>.desc.md … t-NNN-<slug>.desc.md   ← un fichero autocontenido por test (type: test-e2e)
    ├── app.log                  ← log del motor: salida de la app arrancada en la Fase 3
    └── error_design.log         ← log del motor: solo si hay un error de diseño irresoluble (§9.3)

src/...                          ← código de la aplicación que se corrige (qué y dónde lo declara la plantilla)
```

---

## 2. Principios (aplican a todas las fases)

### 2.1 El README es el contrato único

**Carpeta de plantillas activa (por frontmatter `template:`).** Este skill trae una carpeta `template-<nombre>/` por tipo de artefacto y **no conoce sus nombres** (tipo nuevo = carpeta nueva, sin tocar este skill).
Cada plantilla es una arquitectura distinta y **MUST NOT** mezclarse.
La activa se resuelve **antes** de cargar el contrato (Fase 1):

1. `--template-dir=<ruta>` explícito → esa carpeta. **ERROR** si apunta a otra `template-*/` de este skill **distinta** de la que declara la iniciativa.
2. Sin flag → clave `template:` del frontmatter de **`design/design.md`** (heredada de la spec) → `template-<valor>/`; si no la trae, del `specification.md`; si tampoco → `AskUserQuestion` con una opción por carpeta `template-*/`. Si `template-<valor>/` no existe → **ERROR** indicando las disponibles o que se pase `--template-dir=`.
3. **`template: external`** (la iniciativa se especificó con un `--template-dir` externo) → la plantilla **solo** puede venir de `--template-dir=`, apuntando a la carpeta externa de **este** skill. Sin flag → **ERROR** pidiéndolo; **MUST NOT** preguntar la plantilla, **MUST NOT** caer a una carpeta interna y **MUST NOT** buscar `template-external/` (`external` no es una ruta: la ruta externa de un skill no designa nada en otro).

En el resto del skill, `<plantilla-activa>/README.md` = «el `README.md` de la carpeta de plantillas activa» resuelta aquí.

- Todo lo específico (qué es un test, cómo se descompone, cómo se ejecuta, cómo se corrige y qué **MUST NOT** tocarse) lo define `<plantilla-activa>/README.md` y los ficheros que referencie; los subagentes los **leen de disco**. El skill **MUST NOT** asumirlos, restatarlos ni hardcodearlos: solo pasa a cada subagente **las rutas** de entrada y su rol.
- **CRITICAL — `README.md` es el ÚNICO fichero de la plantilla que el motor conoce por nombre.** **MUST NOT** nombrar, leer ni ejecutar ningún otro fichero de la plantilla. Único acoplamiento por nombre: `README.md` + entrada `test-e2e-desc.md` / salida `test-e2e-desc/`.
- **REQUIRED**: cualquier `README.md` de plantilla (interna o externa por `--template-dir=`) **MUST** estar redactado para los **tres roles**, delimitando por rol qué tarea hace y qué ficheros le aplican.

### 2.2 La app la gestiona el MOTOR (única excepción al agnosticismo)

La app es un **recurso compartido** por los ejecutores secuenciales y **MUST** sobrevivir entre subagentes, así que la gestiona el motor (un proceso en segundo plano lanzado por un subagente muere al cerrarse su contexto).
Los comandos concretos (arrancar, parar por puerto, sondear, dónde va el log) los define la sección **«Gestión de la app»** del README, que el motor lee en la Fase 1 y sigue al pie de la letra.

- **Arrancar** como **tarea tracked en segundo plano** (`Bash` con `run_in_background: true`), log al fichero que indique el README, y sondear hasta `200` (**LIMIT** de sondeo amplio: el arranque hace `clean build`). **MUST NOT** dejar que un subagente arranque la app.
- **CRITICAL — limpiar el puerto de verdad antes de arrancar** con el procedimiento del README: una instancia colgada hace fallar el bind en silencio y la app nunca da `200`.
- **Parar** siempre con el bloque «Parar la app» de [`agent_docs/deploy.md`](../../../agent_docs/deploy.md#parar-la-app): **solo** el PID que escucha en `<APP_PORT>`, solo si es del usuario actual y de este worktree, nunca por handle de proceso. **MUST NOT** `pkill -f`, `killall` ni `fuser -k` a pelo (alcanzan el contenedor `/build` y otros worktrees).
- Arranque **idempotente**: comprobar el `200` y arrancar solo si no responde. **MUST NOT** levantar una segunda instancia.
- Tras una corrección de código, **parar y rearrancar** (el arranque recompila) antes de reejecutar el test.

### 2.3 No tocar el contrato — solo código de la aplicación

- **MUST NOT** modificar `test-e2e-desc.md` ni los ficheros de `test-e2e-desc/` para que un test pase.
- **MUST NOT** tocar lo que la plantilla activa declare como contrato del diseño (artefactos materializados, firmas declaradas…): eso es un **error de diseño** → el corrector devuelve `DESIGN-ERROR`, el motor escribe `error_design.log` y **detiene el skill** sin preguntar (§9.3); la corrección vuelve a `/sdd-designer`.
- Falta un recurso del **entorno** ajeno al diseño → el corrector devuelve `BLOCKED` y el motor hace **STOP** y pregunta al usuario.
- Este skill corrige **código de la aplicación** según el contrato de corrección de la plantilla activa.

### 2.4 Orquestación de subagentes

- El **descomponedor** corre **una vez** (§7); **ejecutores** y **correctores**, **de uno en uno y en secuencia** (§9): comparten `<APP_PORT>`.
- **MUST NOT** lanzar subagentes en paralelo ni con `run_in_background` (salvo el arranque de la app, que lo hace el motor): el skill necesita cada resultado para continuar.
- Cada rol responde con un **token literal**; el skill compara por literal exacto.
- Reglas de los subagentes → `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes»; el motor lleva al usuario el bloqueo que reporten con su token.

### 2.5 Cada fichero de test es autocontenido

Cada `t-NNN-<slug>.desc.md` **MUST** incluir la cabecera común que defina el contrato (datos previos + credenciales) **además** del bloque del test: el ejecutor recibe **solo ese fichero**.
El formato exacto lo define el README.

### 2.6 Progreso reanudable por el índice

El índice `tests-e2e-desc.md` es el checkpoint, con **tres** estados por línea:

| Marca | Significado | Qué hace el motor |
|---|---|---|
| `- [ ]` | pendiente | lo ejecuta (Fase 4) |
| `- [x]` | pasó contra la app real | lo **descarta** al (re)invocar |
| `- [-]` | **no automatizable**: necesita una persona | lo **salta** y lo reporta aparte (§2.7) |

- Test que pasa → el motor marca `[x]`.
- El test es la unidad atómica: si el skill se interrumpe a mitad, queda `[ ]` y se reejecuta entero.
- `--fresh` reinicia a `[ ]` los `[ ]`/`[x]`, **nunca** los `[-]` (Apéndice A).

### 2.7 Tests no automatizables (`[-]`) — no detienen la pasada

**CRITICAL — el motor es agnóstico**: no sabe **qué** hace a un test no automatizable; lo decide la plantilla por dos vías:

1. **Declarado de origen**: el descomponedor escribe la línea ya como `- [-]`.
2. **Descubierto al depurar**: el corrector devuelve `MANUAL: {T-NNN} — {motivo}` (§9.2) → el motor pasa la línea a `- [-]`, anota el motivo y **continúa con el siguiente test**.

En ambos casos el motor **MUST NOT** detenerse, **MUST NOT** preguntar y **MUST NOT** dar el test por pasado: se reporta como `MANUAL` en la Fase 5.
Es la diferencia con `BLOCKED` (→ **STOP** y pregunta) y `DESIGN-ERROR` (→ **STOP** y `error_design.log`).
Con `--manuales` el motor **sí** procesa los `[-]`, entregándolos al usuario uno a uno (§9.4): es la única forma real de ejecutarlos, porque el ejecutor pilota **su** navegador y no puede compartirlo con una persona.

---

## 3. Flujo general

```
┌──────────────────────────────────────────────────────────────────────┐
│  Fase 0  Localizar test-e2e-desc.md (ruta explícita | más nueva)     │
│  Fase 1  Cargar el contrato (README) y resolver rutas                │
│  Fase 2  descomponedor(test-e2e-desc.md) → test-e2e-desc/ (índice + tests)│
│          + cargar el índice → descartar [x] y saltar [-] (manuales)  │
│  Fase 3  Motor: arrancar la app (tracked bg) hasta 200               │
│  Fase 4  Por cada test PENDIENTE (en secuencia):                     │
│            ├─ ejecutor(test) ──► SUCCESS | FAIL + descripción        │
│            ├─ SUCCESS → marcar [x] en el índice → siguiente test     │
│            └─ FAIL → bucle (LIMIT 10):                               │
│                 corrector(problema + log app) → parar/rearrancar app │
│                 → reejecutar; al pasar marcar [x]; al agotar, FAIL   │
│                 ├ MANUAL → marcar [-] + seguir con el siguiente test │
│                 └ DESIGN-ERROR → test-e2e-desc/error_design.log + STOP    │
│          (con --manuales: antes, cada [-] se entrega al usuario §9.4)│
│  Fase 5  Reporte final SUCCESS/FAIL/MANUAL de todos los tests        │
└──────────────────────────────────────────────────────────────────────┘
```

Las fases van **en orden**; salvo la confirmación inicial (Fase 0) y los `STOP`, el flujo **no pide aprobación**; ante `DESIGN-ERROR` se detiene sin preguntar (§9.3).

---

## 4. Fase 0 — Localizar el `test-e2e-desc.md`

### 4.1 Caso 1 — Ruta explícita

Comprueba que existe; la **carpeta de la iniciativa** es la que contiene la subcarpeta `implementation/` donde vive. Pasa a la Fase 1.

### 4.2 Caso 2 — Sin ruta (auto-detección)

1. Lista las carpetas con formato de iniciativa:
   ```bash
   ls -d .sdd/drafts/[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]_[0-9][0-9]-[0-9][0-9]_*/ 2>/dev/null
   ```
2. Ordena alfabéticamente y toma la **última** que contenga `implementation/test-e2e-desc.md`. **MUST** buscar el fichero **solo** en `implementation/` (nunca en `design/`).
3. Si ninguna lo contiene → `ERROR: no hay implementation/test-e2e-desc.md (¿se ejecutó /sdd-implementer?)`.
4. Muestra la ruta detectada y confirma con `AskUserQuestion` (usar / dar otra ruta).

**MUST NOT** usar `mtime` ni elegir una carpeta que no sea la última por orden alfabético.

---

## 5. Fase 1 — Cargar el contrato y resolver rutas

1. **REQUIRED — lee con `Read` `<plantilla-activa>/README.md`** (resuelta según §2.1): si no existe → **ERROR**; entiende a alto nivel qué pide a cada rol y **lee su sección «Gestión de la app»** (§2.2). El resto del contrato lo leen los subagentes de disco.
2. **Resuelve las rutas** que se pasarán a los subagentes (no su contenido): `<plantilla-activa>/README.md`, el `test-e2e-desc.md` y la carpeta de la iniciativa, y la carpeta de salida `{iniciativa}/test-e2e-desc/`.
3. **Valida que `test-e2e-desc.md` contiene al menos un bloque `## T-`**; si no → `ERROR: test-e2e-desc.md sin bloques 

---

## 6. Fases con subagentes — patrón común del prompt

Cada prompt de subagente (§7, §9) **MUST** empezar por «Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».» y pasar, además de su tarea:

- **Contrato**: la ruta de `<plantilla-activa>/README.md` (con los ficheros que referencie) y el rol, cuyo perfil declara el README §«Perfil del rol».

---

## 7. Fase 2 — Descomponer (subagente descomponedor)

Lanza **un** descomponedor (`subagent_type: claude`, `run_in_background: false`): escribe `test-e2e-desc/` con un `t-NNN-<slug>.desc.md` **autocontenido** por test y el índice `tests-e2e-desc.md` con un **checkbox sin marcar** por test. **MUST NOT** ejecutar ningún test ni tocar código.

**Prompt del subagente descomponedor**:

> Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
>
> Eres el **descomponedor**: asume el perfil que declara `{ruta de <plantilla-activa>/README.md}` §«Perfil del rol» y **descompón una descripción de tests E2E en ficheros individuales**.
>
> - **Contrato de descomposición**: `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie para tu rol: cómo trocear `test-e2e-desc.md` en un fichero por test, qué cabecera común copiar en cada uno para que sea autocontenido, las plantillas exactas de `t-NNN-<slug>.desc.md` y del índice `tests-e2e-desc.md` (con checkbox por test) y el checklist.
> - **Entrada**: lee `{ruta del test-e2e-desc.md}` íntegro.
> - **Salida**: escribe en `{iniciativa}/test-e2e-desc/` un `t-NNN-<slug>.desc.md` por test y el índice `tests-e2e-desc.md`, con la estructura exacta que define el contrato. **MUST NOT** ejecutar tests ni materializar código.
> - Al terminar, responde con este formato **exacto**:
>   - Primera línea: **exactamente** `ESCRITO: test-e2e-desc/`.
>   - Una línea **exactamente** `=== TESTS ===` y, debajo, **una línea por test** en orden, con el formato `{fichero} | {T-NNN} | {nombre}` (p.ej. `t-001-<slug>.desc.md | T-001 | <nombre>`).

- El skill parsea `ESCRITO: test-e2e-desc/` y, tras `=== TESTS ===`, la lista ordenada (fichero + id + nombre) para la Fase 4. Si el token no aparece o no hay líneas de test → **reintenta 1 vez**; si vuelve a fallar → `BLOCKED` (STOP conditions).
- **Cargar el progreso** (§2.6): lee el índice; los `[x]` se **descartan** (salvo `--fresh`); la Fase 4 solo recorre los `[ ]`. Si el usuario pasó ids, filtra a esos. Indica cuántos se saltan y cuántos quedan.

- ✅ CORRECTO: `ESCRITO: test-e2e-desc/` + `=== TESTS ===` + `t-001-<slug>.desc.md | T-001 | <nombre>`
- ❌ INCORRECTO: `He generado 9 tests` (token no parseable); pegar el contenido de los ficheros; ejecutar un test (es de la Fase 4)

---

## 8. Fase 3 — Arrancar la app (la gestiona el motor)

Sigue la sección **«Gestión de la app»** del README (§2.2): limpia el puerto, arranca `./run.sh` como tarea tracked en segundo plano con el log al fichero indicado y sondea hasta `200`.
Si el puerto lo ocupa otro proceso ajeno → `BLOCKED: puerto <APP_PORT> ocupado por <proceso>`. Si no responde `200` → `BLOCKED: la app no responde 200 — <ruta del log>` y `AskUserQuestion` (reintentar / ver `test-e2e-desc/app.log` / abortar). **MUST NOT** continuar a la Fase 4 sin la app en `200`.

---

## 9. Fase 4 — Ejecutar y corregir cada test (en secuencia)

Recorre los tests `[ ]` **en orden**; los `[x]` se descartan y los `[-]` se **saltan** (§2.7; con `--manuales` se procesan antes, §9.4).

### 9.1 Lanzar el ejecutor

Lanza **un** subagente con `Agent` (`subagent_type: claude`, `run_in_background: false`), que recibe **solo** la ruta de **su** fichero de test y el contrato.

**Prompt del subagente ejecutor**:

> Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
>
> Eres el **ejecutor de un único test E2E**: asume el perfil que declara `{ruta de <plantilla-activa>/README.md}` §«Perfil del rol». NO modifiques código fuente: solo ejecutas el test y reportas el resultado.
>
> - **Contrato de ejecución**: `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie para tu rol (qué skill cargar para pilotar el navegador, la URL base, cómo interpretar Given/When/Then, los errores recurrentes a evitar, y el criterio de equivalencia semántica de los mensajes).
> - **Test a ejecutar**: lee `{ruta del t-NNN-<slug>.desc.md}` —es **autocontenido**: trae la cabecera común (datos previos + credenciales de login) y el bloque de su test, con la estructura que declare el contrato—.
> - **Premisa**: la app YA está levantada en `http://localhost:<APP_PORT>` (la arrancó el orquestador). NO la arranques ni la pares. Si no responde, repórtalo como `FAIL` con motivo "app no disponible".
> - **MUST NOT** modificar ficheros del proyecto.
> - **Formato de salida (REQUIRED)**: primera línea **exactamente** `SUCCESS {T-NNN}` o `FAIL {T-NNN}`. Si `FAIL`, debajo un bloque `=== FALLO ===` con la descripción concreta de qué falló (paso, valor esperado vs observado) y toda la información de la UI en el momento del fallo (snapshot/mensajes/toasts de error, valores de campos, URL, errores de consola y peticiones fallidas con su status) que el contrato pida recoger.

El skill parsea la primera línea:

- `SUCCESS {T-NNN}` → **marca `[x]`** en `tests-e2e-desc.md` (Edit sobre la línea) y pasa al siguiente test.
- `FAIL {T-NNN}` → **bucle de corrección** (§9.2) con el bloque `=== FALLO ===`.

### 9.2 Bucle de corrección (solo si FAIL)

**Variables**: `**LIMIT**: max_ciclos = 10`, `ciclo = 1`.

Cada **ciclo**:

1. **Reúne el contexto del fallo**: el bloque `=== FALLO ===` + el **extracto relevante de `test-e2e-desc/app.log`** (`Read`, normalmente el final: trazas/excepciones del momento del fallo).
2. **Lanza el corrector** (`Agent`, `subagent_type: claude`, `run_in_background: false`): analiza la causa, **carga lo que declare el contrato de corrección** y corrige el código según él (delegando donde el contrato indique; si delega en otro skill, el contrato traduce los estados del delegado a los tokens de abajo). **MUST NOT** tocar el contrato (§2.3).

   **Prompt del subagente corrector**:

   > Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
   >
   > Eres el **corrector**: asume el perfil que declara `{ruta de <plantilla-activa>/README.md}` §«Perfil del rol» y **corrige el código para que un test E2E pase**.
   >
   > - **Contrato de corrección**: `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie para tu rol (cómo localizar la causa, qué cargar, cómo y en qué delegar el código, cómo traducir los estados del delegado, y qué **MUST NOT** tocarse).
   > - **Test que falla**: lee `{ruta del t-NNN-<slug>.desc.md}` (autocontenido).
   > - **Problema observado** (lo reportó el ejecutor): `{bloque === FALLO ===}`.
   > - **Log de la app** (extracto relevante): `{extracto de test-e2e-desc/app.log}`.
   > - **OBLIGATORIO**: decide qué necesitas cargar para el arreglo **según el contrato de corrección** (es él, y no este prompt, quien declara qué aplica a este artefacto y qué **MUST NOT** cargarse), **cárgalo con la herramienta `Skill` antes de corregir** y delega el código donde el contrato indique.
   > - **MUST NOT** modificar `test-e2e-desc.md` ni los ficheros de `test-e2e-desc/`, ni lo que el contrato declare como diseño, para cuadrar el test.
   > - Distingue el **origen** del bloqueo: si la corrección **solo** se puede lograr cambiando el diseño (`test-e2e-desc.md`, lo que el contrato declare como diseño, reglas contradictorias) es un `DESIGN-ERROR`; si lo que falta es un recurso del **entorno** ajeno al diseño es un `BLOCKED`; y si el paso que falla **no lo puede ejecutar ninguna automatización** (lo define el contrato) es un `MANUAL`. **MUST NOT** editar el diseño para forzar que cuadre.
   > - Al terminar, responde con **exactamente uno** de estos tokens en la primera línea + 1-2 líneas de resumen:
   >   - `CORREGIDO: {T-NNN}` — aplicaste un cambio de código que debería hacer pasar el test.
   >   - `MANUAL: {T-NNN} — {motivo}` — el test no es automatizable según el contrato: necesita una persona. No hay nada que corregir en el código. **MUST NOT** usarlo para un fallo que sí se puede arreglar (locator, timing, mensaje, vista).
   >   - `BLOCKED: {T-NNN} — {motivo}` — falta un recurso del entorno ajeno al diseño; no se puede arreglar solo con código de la aplicación.
   >   - `STOP-LIMIT: <LIMIT> — {T-NNN}: <estado>` — en lo que delegaste se agotó un LIMIT sin converger.
   >   - `DESIGN-ERROR: {T-NNN} — {motivo detallado}` — el test no se puede hacer pasar sin tocar el diseño (§9.3). Da el **máximo detalle**: qué fichero del diseño, qué es inconsistente o falta y por qué no se puede resolver escribiendo código de la aplicación.

3. **Interpreta el token**:
   - `MANUAL: …` → marca la línea `- [-]` en `tests-e2e-desc.md` (Edit) con el motivo al final y **pasa al siguiente test** (§2.7). **MUST NOT** parar, preguntar ni marcarlo `[x]`.
   - `BLOCKED: …` / `STOP-LIMIT: …` → **STOP** y `AskUserQuestion` con el motivo. **MUST NOT** seguir con este test por tu cuenta.
   - `DESIGN-ERROR: …` → escribe `test-e2e-desc/error_design.log` y **detén el skill** (§9.3).
   - `CORREGIDO: …` → paso 4.
4. **Para y rearranca la app** (§2.2): por puerto, y sondea hasta `200`. Lee el final de `test-e2e-desc/app.log`: `BUILD FAILED` (error de compilación, criterio en el README) → fallo de este ciclo; sin `BUILD FAILED` y sin `200` → `BLOCKED: la app no responde 200 — <ruta del log>` (STOP conditions).
5. **Reejecuta el test** con el ejecutor (§9.1):
   - `SUCCESS` → **marca `[x]`** y sal del bucle.
   - `FAIL` → `ciclo++`. Si `ciclo <= 10`, repite desde el paso 1 con la nueva descripción. Si `ciclo > 10`, el test queda `UNRESOLVED` (sin `[x]`; deshaz lo que el último ciclo dejó a medias, p. ej. un cambio que no compila), se reporta como **FAIL** y pasa al siguiente.

**MUST NOT** superar los **10** ciclos por test.

- ✅ CORRECTO (ejecutor): `SUCCESS T-001` / `FAIL T-001` + bloque `=== FALLO ===`
- ✅ CORRECTO (corrector): `CORREGIDO: T-001` + 1 línea de resumen
- ✅ CORRECTO (corrector, error de diseño): `DESIGN-ERROR: T-009 — el test espera que <Pieza>.<operacion>() exista, pero el diseño no la declara en ninguna firma; no se puede arreglar con código`
- ✅ CORRECTO (corrector, no automatizable): `MANUAL: T-014 — el paso exige firmar en la máquina del usuario con una aplicación de escritorio` → el motor marca `[-]` y sigue
- ❌ INCORRECTO: `El test pasa ✅` (token no exacto); pegar el código en la respuesta; que el corrector **edite** `test-e2e-desc.md` o un artefacto del diseño en vez de devolver `DESIGN-ERROR`
- ❌ INCORRECTO: que el motor **pare** ante un `MANUAL`, o que lo marque `[x]` (el test no se ha ejecutado)

### 9.3 Error de diseño irresoluble (`DESIGN-ERROR` → `error_design.log`)

Un **error de diseño** es un fallo cuyo origen está en el diseño (`design/`, lo materializado que la plantilla declare como diseño o el propio `test-e2e-desc.md`) y que **NO se resuelve corrigiendo código de la aplicación** (p.ej. el test espera una operación que el diseño no declara, una pieza materializada inconsistente con lo que el test exige, o un `test-e2e-desc.md` que contradice el diseño).

- El corrector lo señala con `DESIGN-ERROR: {T-NNN} — {motivo detallado}` en la primera línea, **en vez** de `BLOCKED` o `CORREGIDO`; **MUST NOT** editar el diseño.
- Al recibirlo, el motor **MUST**:
  1. Escribir con `Write` `{iniciativa}/test-e2e-desc/error_design.log` con la plantilla de abajo, volcando **verbatim** el motivo.
  2. **Detener el skill inmediatamente** con `DESIGN-ERROR: <motivo>`: **MUST NOT** preguntar al usuario, relanzar subagentes, seguir con otros tests ni pasar a la Fase 5.
  3. Mostrar la ruta de `error_design.log` y avisar de que hay que corregir el diseño con `/sdd-designer` y relanzar el pipeline. **MUST NOT** lanzar `/sdd-designer` tú mismo.

**Plantilla de `error_design.log`** (literal; rellena los `{…}`):

```
# Error de diseño — testing E2E detenido

Iniciativa: {carpeta-iniciativa}
Test: {T-NNN — nombre}
Detectado por: corrector, ciclo {ciclo}

## Problema
{motivo detallado del token DESIGN-ERROR, verbatim}

## Por qué no se puede resolver con código de la aplicación
{por qué es un fallo del diseño y no del código: el diseño/contrato es fijo y corregir el código no hace pasar el test}

## Acción requerida
Corregir el diseño con /sdd-designer (y reimplementar con /sdd-implementer si procede) y volver a lanzar /sdd-debug-with-test-e2e-desc.
```

### 9.4 Tests manuales entregados al usuario (solo con `--manuales`)

Solo con `--manuales` (Apéndice A) y algún `[-]` en el índice; va **antes** del recorrido de §9, con la app ya levantada (Fase 3), porque necesita a una persona delante.

**CRITICAL — aquí NO hay subagente ejecutor**: el ejecutor pilota **su** navegador y no puede compartirlo con el usuario; el motor hace de intermediario.

Por cada test `[-]`, **en orden**:

1. **Muestra al usuario** el contenido de su `t-NNN-<slug>.desc.md` (`Read` y vuélcalo) y la URL `http://localhost:<APP_PORT>`.
2. **`AskUserQuestion`** con el `T-NNN` y el motivo de la marca, y estas opciones:
   - **Pasó** → marca `- [x]` y pasa al siguiente.
   - **Falló** → pide en la misma pregunta qué falló y entra en el **bucle de corrección** (§9.2) con esa descripción como `=== FALLO ===`; tras cada `CORREGIDO` el motor rearranca la app y **vuelve a pedir al usuario** que reejecute (paso 1), no lanza al ejecutor.
   - **Saltar** → lo deja `[-]` y pasa al siguiente.
3. Si el usuario **no responde** o cancela → deja `[-]` y continúa: **MUST NOT** bloquear la pasada.

**MUST NOT** ejecutar esta fase sin `--manuales`: sin el flag los `[-]` se saltan y solo salen en el reporte final.

---

## 10. Fase 5 — Reporte final

**MUST** mostrar el listado final construido **desde el índice `tests-e2e-desc.md`** (incluye los `[x]` de pasadas anteriores): `[x]` = SUCCESS, `[ ]` = FAIL en esta pasada, `[-]` = MANUAL (no ejecutado).

```
Resultado del testing E2E ({N} tests) — .sdd/drafts/{iniciativa}/test-e2e-desc/

SUCCESS  T-001 — <nombre>
FAIL     T-009 — <nombre>
         ↳ {última descripción del fallo}
MANUAL   T-014 — <nombre>
         ↳ {motivo por el que no es automatizable}
SUCCESS  T-011 — <nombre>
...

Resumen: {P} SUCCESS / {F} FAIL / {M} MANUAL (no ejecutados).
```

- Por cada `FAIL`, una línea sangrada con la última descripción del fallo; por cada `MANUAL`, el motivo. **MUST NOT** ocultar fallos ni declarar éxito si algún test quedó en `FAIL`.
- **MUST NOT** contar los `MANUAL` como pasados ni sumarlos a los `SUCCESS`. Si hay alguno, indica que se verifican con `--manuales` (§9.4) o, ya persistidos como regresión, con el tag que declare la plantilla.

---

## Quick Guidelines

- **Agnosticismo** (§2.1): motor de flujo; todo lo específico lo define `<plantilla-activa>/README.md`, que leen los subagentes. Contrato fijo: entrada `test-e2e-desc.md`, salida `test-e2e-desc/` + árbol del proyecto. Única excepción: la gestión de la app (§2.2).
- **Localizar** (§4): ruta explícita o última iniciativa alfabética con `implementation/test-e2e-desc.md`, y confirmar; **MUST NOT** `mtime`.
- **Descomponer** (§7): un descomponedor → `ESCRITO: test-e2e-desc/` + `=== TESTS ===`; ficheros autocontenidos (§2.5).
- **App por el motor** (§2.2, §8): tracked en segundo plano, puerto limpio antes, sondeo hasta `200`, parar por puerto, idempotente.
- **Ejecutar y corregir** (§9): un subagente cada vez, en secuencia; tokens `SUCCESS`/`FAIL` y `CORREGIDO`/`MANUAL`/`BLOCKED`/`STOP-LIMIT`/`DESIGN-ERROR`; **LIMIT** 10 ciclos por test (agotado → `UNRESOLVED`, se sigue).
- **No automatizables** (§2.7): `[-]` se salta sin preguntar y no cuenta como pasado; `--manuales` los entrega al usuario (§9.4).
- **No tocar el contrato** (§2.3): `DESIGN-ERROR` → `error_design.log` y detener (§9.3); `BLOCKED` → **STOP** y preguntar.
- **Progreso** (§2.6): `[x]` al pasar; `--fresh` no toca los `[-]`.

---

## Apéndice A — Override de rutas (para testing y versatilidad)

- `--template-dir=<ruta>` — carpeta de plantillas alternativa; prioridad y restricciones según §2.1 (mezcla → **ERROR**; obligatorio con `template: external`). **MUST** contener un `README.md` redactado para los **tres roles** y con sección «Gestión de la app»; si falta → **ERROR**.
- `--in=<ruta>` — `test-e2e-desc.md` de entrada explícito. **Desactiva la auto-detección** (§4.2).
- `--root=<ruta>` — raíz alternativa a `.sdd/drafts/`.
- `--fresh` — pone a `[ ]` los `[ ]`/`[x]` del índice antes de la Fase 4. **MUST NOT** tocar los `[-]`: no son progreso, son una propiedad del test.
- `--manuales` — procesa también los `[-]`, **entregándoselos al usuario** uno a uno (§9.4). Sin él se saltan y solo aparecen como `MANUAL` en el reporte.

En uso normal no se especifican.
