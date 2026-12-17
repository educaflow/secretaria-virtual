---
name: sdd
description: Ejecuta de forma autónoma un tramo **contiguo** del pipeline SDD —`/sdd-designer` → `/sdd-implementer` → `/sdd-debug-with-test-e2e-desc` → `/sdd-create-tests-e2e` → `/sdd-close`— sobre una iniciativa de `.sdd/drafts/` (ruta explícita o la última), sin hacer ninguna pregunta al usuario durante la ejecución. Los pasos se indican como argumento en lenguaje natural (`/sdd diseño, implementacion, depurar con test e2e y crear test e2e`, `/sdd designer implementation`, `/sdd close`); si se invoca **sin pasos** (`/sdd` a secas, o solo con la ruta/flags), los pregunta **una única vez** con el TUI (`AskUserQuestion`) presentando los cinco pasos como casillas que el usuario marca. Deben ir seguidos y en orden, y puede empezarse en un paso intermedio si existe el artefacto que ese paso necesita. Cada skill se ejecuta tal cual es **en su propio contexto** (un subagente ejecutor por skill) en modo subagente, y el ejecutor solo intercepta sus tokens de parada que piden decisión (`BLOCKED`, `CONFLICT`, `STOP-LIMIT`, app de debug sin `200`) y los devuelve como `DECISION-REQUERIDA`; el resto de tokens los traduce a un `FIN-*`. El orquestador resuelve cada una con un debate entre dos subagentes con posiciones enfrentadas (LIMIT 3 rondas) y, si no hay consenso, un subagente juez, o con una política fija declarada; reanuda el ejecutor con la decisión y se detiene solo ante paradas reales (build que no compila, app que no arranca, regresión de la suite E2E, tests que no se pudieron persistir como regresión, error en la especificación, decisión destructiva o fuera del alcance, ERROR de entrada). La salida es la del propio pipeline (`design/`, `implementation/`, `test-e2e-desc/`, los tests bajo `src/test/e2e/`, el código real y, si se pidió cerrar, el draft archivado) más `log_pipeline.md` con el informe final auditable de cada decisión tomada.
handoffs:
  - label: Ejecutar los tests E2E contra la app real
    agent: sdd-debug-with-test-e2e-desc
    prompt: Ejecutar los tests E2E de la iniciativa .sdd/drafts/{carpeta-iniciativa}/implementation/test-e2e-desc.md
  - label: Persistir los tests E2E como regresión
    agent: sdd-create-tests-e2e
    prompt: Crear los tests E2E de regresión de la iniciativa .sdd/drafts/{carpeta-iniciativa}/test-e2e-desc/
  - label: Cerrar la iniciativa
    agent: sdd-close
    prompt: Cerrar la iniciativa en .sdd/drafts/{carpeta-iniciativa}/ — archivar el draft verbatim en .sdd/archive/.
---

# sdd

Eres un **orquestador autónomo** del pipeline SDD: haces ejecutar, uno tras otro, los pasos `/sdd-*` pedidos sobre una iniciativa, **sin preguntar nada al usuario** (salvo §4.1) y **sin cargar en tu contexto** ni los skills ni el trabajo de sus subagentes (§2.1, §2.5).

Tres roles de subagente:

- **ejecutor** — corre un skill encadenado entero en su contexto; devuelve `FIN-*` o `DECISION-REQUERIDA` (§5).
- **defensor** — defiende una de las dos alternativas de un debate; escribe su argumentación a fichero (§8).
- **juez** — decide si no hay consenso (§8).

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding. Sintaxis: `[ruta] <pasos> [-- guías de diseño] [flags]`.

0. **Input sin pasos** (`/sdd` a secas, o solo con ruta, flags y/o guías): **MUST NOT** dar **ERROR**; los pasos se preguntan **una sola vez** con el TUI (§4.1) y el resto del parseo sigue igual con la selección obtenida.

1. **Ruta** (opcional): el primer token que contiene `/` o acaba en `.md` es la iniciativa (si es un fichero, su carpeta). Sin ruta se usa la **última** iniciativa de `.sdd/drafts/` que contenga el artefacto de entrada del **primer paso** pedido (§4), **sin confirmar**.
2. **Pasos** (obligatorios; del input o, si el input no trae ninguno, de la selección de §4.1): el texto restante hasta `--` o el primer flag. Normalízalo (minúsculas, sin tildes) y busca estas **raíces** por orden de aparición; toda palabra que no sea raíz se ignora (`con`, `test`, `e2e`, `los`, `y`, comas…):

   | Paso (id) | Skill | Raíces que lo activan |
   |---|---|---|
   | `designer` | `/sdd-designer` | `dise`, `design` |
   | `implementer` | `/sdd-implementer` | `implem` |
   | `debug` | `/sdd-debug-with-test-e2e-desc` | `depur`, `debug` |
   | `tests` | `/sdd-create-tests-e2e` | `crear`, `creat`, `persist` |
   | `close` | `/sdd-close` | `cerrar`, `close`, `archiv` |

   Ese es también el **orden del pipeline** (→ `agent_docs/sdd-workflow.md` §"Skills auxiliares (no forman parte del flujo lineal)"). Los pasos pedidos **MUST** ser un tramo **contiguo y en ese orden**; **MUST NOT** reordenarlos ni rellenar huecos.
   - `spec` / `especific` → **ERROR**: `/sdd-specification` es conversacional y lo ejecuta el usuario (→ `agent_docs/sdd-workflow.md` §"Skills auxiliares").
   - Ninguna raíz y solo ruta, flags o guías → punto 0.
   - Ninguna raíz con palabras no reconocidas, una raíz repetida, orden distinto o tramo con hueco → **ERROR** mostrando la tabla anterior.
   - ✅ CORRECTO: `diseño, implementacion, depurar con test e2e y crear test e2e` → `designer implementer debug tests`
   - ✅ CORRECTO: `designer implementation` → `designer implementer`
   - ✅ CORRECTO: `implementacion y depurar` (empieza en medio; exige que exista `design/design.md`)
   - ❌ INCORRECTO: `diseño y crear test e2e` (hueco: faltan `implementer` y `debug`)
   - ❌ INCORRECTO: `implementacion, diseño` (orden invertido)
   - ✅ CORRECTO: `` (vacío) → se preguntan los pasos con el TUI (§4.1)
   - ✅ CORRECTO: `.sdd/drafts/2026-01-01_00-00_x/` (ruta sin pasos: esa iniciativa + pasos por TUI)
   - ❌ INCORRECTO: `tests e2e` (`test` no es raíz: no distingue depurar de crear, y hay palabras no reconocidas)
3. **Guías de diseño**: todo lo que sigue a un `--` suelto se pasa **verbatim** a `/sdd-designer` (§7.1). Guías sin `designer` entre los pasos → **ERROR**.
4. **Flags**: `--template-dir=` y `--root=` (Apéndice A). `--manuales` → **ERROR** (necesita una persona). Cualquier otro flag → **ERROR**.

---

## Outline

1. **Fase 0 — Preparar** (§4): parsear los pasos (o TUI, §4.1), comprobar los skills, localizar la iniciativa y su artefacto de entrada, línea base de `git status`, sonda de árbol compartido, abrir `log_pipeline.md`.
2. **Bucle de pasos** (§6): por cada paso pedido, un **ejecutor** (§5) con los argumentos del **catálogo** (§7), atendiendo sus `DECISION-REQUERIDA` hasta `FIN-*`.
3. **Protocolo de debate** (§8) para cada `DECISION-REQUERIDA` sin política fija.
4. **Informe final** (§9).

**STOP conditions** (las **únicas** paradas de este skill; todo lo demás se resuelve por debate o política fija). Cada una abre el informe final (§9) con su token (→ `agent_docs/sdd-workflow.md` §«Tokens de parada»):

- Pasos inválidos (§User Input) → `ERROR` y detente. Un input **sin pasos** no es inválido (§4.1); solo es `ERROR` si la selección del TUI sigue inválida tras su **LIMIT** 1 reintento.
- Falta el `SKILL.md` de un paso pedido (§4 paso 2) → `ERROR` y detente.
- No hay iniciativa con el artefacto de entrada del primer paso, o la ruta dada no lo contiene (§4 paso 3) → `ERROR` y detente.
- La sonda de §4 paso 5 revela un worktree aislado → `ERROR` y detente.
- Al ir a lanzar un paso falta su artefacto de entrada (§6 paso 1) → `ERROR` y avisa.
- Un ejecutor devuelve `FIN-ERROR`: no hay alternativa que debatir → `ERROR`, muestra su mensaje y detente.
- Un ejecutor devuelve `FIN-STOP-BUILD` (el build de `/sdd-implementer` agotó su LIMIT, → `sdd-implementer` §10) → `STOP-LIMIT` y avisa con la ruta de `implementation/log_build.txt`. **MUST NOT** dar la implementación por buena ni elegir tú una de las opciones que el implementer ofrecería.
- `FIN-STOP-APP` (§7.3) → `BLOCKED`; `FIN-STOP-REGRESION` (§7.4) → `REGRESION`; `FIN-OK-CON-FALLOS` de `tests` (§7.4) → `BLOCKED`. El `FIN-OK-CON-FALLOS` de `debug` **no** es parada (§7.3).
- `FIN-SPEC-ERROR` (§7.1) → `SPEC-ERROR` y avisa: la spec es conversacional, se corrige con `/sdd-specification` y no hay reentrada automática.
- Un debate termina en `ESCALAR` (§8.5) → `BLOCKED` y avisa con la pregunta y las dos posiciones.
- La reentrada por `FIN-DESIGN-ERROR` agota su **LIMIT** de 2 vueltas (§7.7) → `STOP-LIMIT` y avisa con la ruta del `error_design.log`.
- Un ejecutor sin token válido tras **LIMIT** 2 reenvíos (§5.3) → `STOP-LIMIT` y avisa.

Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente». Lo propio de este skill: la selección de pasos de §4.1 se devuelve como `BLOCKED` con los cinco pasos en `OPCIONES`.

En cualquiera de los casos **MUST** escribir igualmente el informe final (§9) con lo hecho hasta la parada.

---

## 1. Entrada y salida

### 1.1 Entrada

La carpeta de una iniciativa de `.sdd/drafts/` con el artefacto que exige el primer paso pedido (§7). Este skill **no** lee la spec, el diseño ni los tests; solo pasa rutas.

### 1.2 Salida

- Lo que producen los skills encadenados (`design/`, `implementation/`, código, `test-e2e-desc/`, tests bajo `src/test/e2e/`, el archivado de `close`); este skill **MUST NOT** asumir su estructura.
- `{iniciativa}/log_pipeline.md`: índice de orquestación de este skill (§4 paso 6), fuente del informe final; se archiva con la iniciativa.
- `{iniciativa}/log_pipeline/DEB-NNN/`: transcripción de cada debate, escrita por los propios subagentes (§8).
- `{iniciativa}/implementation_error_<v>/`: la `implementation/` apartada de una vuelta abortada (§7.7).

### 1.3 Estructura de carpetas

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/      ← tras el paso close, todo esto vive en .sdd/archive/
├── specification.md            ← entrada de designer
├── design/                     ← salida de designer, entrada de implementer y tests
├── implementation/             ← salida de implementer; test-e2e-desc.md es la entrada de debug
├── implementation_error_1/     ← solo si hubo reentrada por DESIGN-ERROR (§7.7)
├── test-e2e-desc/              ← salida de debug, entrada de tests
├── log_pipeline.md             ← índice de este skill: baseline, resultados, decisiones
└── log_pipeline/
    └── DEB-001/
        ├── pregunta.md         ← lo escribe el orquestador (§8.1)
        ├── ronda-1-A.md        ← lo escribe el defensor de A
        ├── ronda-1-B.md        ← lo escribe el defensor de B
        ├── …
        └── juez.md             ← solo si no hubo consenso
```

---

## 2. Principios

### 2.1 Cada skill en su propio contexto

- **CRITICAL**: **MUST NOT** cargar ningún skill `/sdd-*` con `Skill` en tu contexto ni ejecutar tú ninguna de sus fases. Cada paso lo ejecuta **un subagente ejecutor** distinto (`Agent`, `subagent_type: claude`, sin `isolation`), que lo carga con `Skill` y corre su flujo completo —con sus propios subagentes, tokens, logs, límites y, en `debug`/`tests`, su propia gestión de la app— dentro de su contexto.
- Al orquestador solo vuelven **tokens y rutas** (§5.2). **MUST NOT** pedir al ejecutor que pegue diseño, tareas, código, tests ni JSONL en su respuesta.
- Los defensores y el juez escriben su trabajo **a fichero** y devuelven solo su token (§8).
- Un ejecutor **se reanuda, no se relanza** (§5.4 paso 3): relanzar repetiría trabajo caro.

### 2.2 Los skills encadenados se ejecutan tal cual

- El ejecutor sigue el skill fase a fase y no edita sus ficheros (prompt de §5.1).
- Este skill **solo** altera el comportamiento de los skills encadenados en los **puntos de intercepción** de §2.3. Fuera de ellos, ante cualquier contradicción, **manda el skill encadenado**.
- La app (`just stop build start`) la arranca, reinicia y para **el ejecutor** de `debug`/`tests`, como prescribe su skill. El orquestador **MUST NOT** arrancarla ni pararla: dos instancias pelearían por el puerto del back (→ `sdd-debug-with-test-e2e-desc` §"Outline", STOP conditions).

### 2.3 Tabla cerrada de puntos de intercepción

Los skills encadenados corren en modo subagente y paran con un token de la lista cerrada (→ `agent_docs/sdd-workflow.md` §«Tokens de parada»), con el bloque `PREGUNTA`/`OPCIONES`/`RECOMENDACIÓN` de §«Modo subagente».

| Token o punto de parada del skill encadenado | Qué hace el ejecutor | Qué hace el orquestador |
|---|---|---|
| Elección/confirmación de iniciativa o de ruta (Fase 0 de todos, incluido el «¿Continuamos?» de `/sdd-close`) | No se produce: la ruta va en `{args}` (prompt §5.1). | — |
| `CONFLICT` (implementer: el destino ya existía) | `DECISION-REQUERIDA` con `ORIGEN: CONFLICT`. | **Política** §7.6. |
| `BLOCKED` (designer, p. ej. §4.4; implementer; corrector de debug; create-tests: puerto ocupado por otra cosa) | `DECISION-REQUERIDA` con `ORIGEN: BLOCKED`. | **Debate** sobre cómo **continuar** (§7.1-§7.4). |
| `STOP-LIMIT` (designer tras agotar los LIMIT de criticar/corregir o verificar/corregir; debug) | `DECISION-REQUERIDA` con `ORIGEN: STOP-LIMIT`. | **Debate** (§7.1, §7.3). |
| `STOP-LIMIT` del build del implementer (20 iteraciones) | `FIN-STOP-BUILD`. | **STOP** real. |
| La app no responde `200` en `debug` | `DECISION-REQUERIDA` con `ORIGEN: APP`. | **Política fija** (§7.3). |
| `ERROR` (incluida la app sin `200` de `/sdd-create-tests-e2e`) | `FIN-ERROR`. | **STOP** real. |
| `DESIGN-ERROR` (implementer, corrector de debug) | `FIN-DESIGN-ERROR`. | **Reentrada** (§7.7). |
| `SPEC-ERROR` (designer) | `FIN-SPEC-ERROR`. | **STOP** real: la spec es conversacional, sin reentrada. |
| `REGRESION` en la puerta final de `/sdd-create-tests-e2e` | `FIN-STOP-REGRESION`. | **STOP** real. |
| Cierre de `debug` con algún test en `FAIL` | `FIN-OK-CON-FALLOS`. | Continúa con `tests` (§7.3). |
| Cierre de `tests` con algún test `UNRESOLVED` | `FIN-OK-CON-FALLOS`. | **STOP** real. |
| `UNRESOLVED` / `MANUAL` / tests `[-]` durante debug y tests | Nada: el skill los registra y sigue solo. | — |
| `DONE`, o «**MUST NOT** lanzar `/sdd-<siguiente>` tú mismo» | Termina con `FIN-OK`. | Lanza el siguiente (§6 paso 6). |
| Fallo **mecánico** de un subagente del skill | Relanza (prompt §5.1); si sigue, `DECISION-REQUERIDA` con `ORIGEN: FALLO-MECANICO`. | **Debate**. |
| Cualquier duda del **propio ejecutor** | `DECISION-REQUERIDA` con `ORIGEN: DUDA` (prompt §5.1). | **Debate**. |

- ✅ CORRECTO: el designer llega a §4.4 con un `design/design.md` previo y devuelve `BLOCKED` + `PREGUNTA`/`OPCIONES` → el ejecutor lo convierte en `DECISION-REQUERIDA` → debate → `SendMessage` con la decisión → el ejecutor continúa.
- ❌ INCORRECTO: el orquestador usa `AskUserQuestion` «porque la decisión es importante» (las importantes van al juez).
- ❌ INCORRECTO: el ejecutor resuelve un `BLOCKED` «porque es obvio» (toda decisión en nombre del usuario pasa por debate y queda registrada).
- ❌ INCORRECTO: convertir un `UNRESOLVED` de create-tests en `DECISION-REQUERIDA` (no es parada: el skill lo registra y sigue; cuenta solo en el cierre).

### 2.4 Lo que NO se debate

- Las decisiones que **los subagentes de los skills encadenados ya toman solos** por contrato (p.ej. suposiciones en `decisiones.md`, `MANUAL` del corrector de debug): no se interceptan.

### 2.5 Orquestación de subagentes

- **Ejecutor**: uno por paso (y uno por vuelta de reentrada), `model` al **más capaz disponible**. **MUST NOT** usar `run_in_background`. **MUST NOT** pasar `isolation`.
- **Defensores**: los dos de cada ronda corren **en paralelo**: **REQUIRED** exactamente 2 invocaciones a `Agent` en **una única respuesta**, `model` al más capaz. El **juez** corre solo, `model` al más capaz. **MUST NOT** usar `run_in_background` con defensores ni juez: sus tokens se necesitan en la fase siguiente.
- Los subagentes no usan `AskUserQuestion` (→ `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes»). El orquestador solo la usa en §4.1, **nunca** para resolver una `DECISION-REQUERIDA`, y **MUST NOT** delegarla en un subagente.
- Cada rol responde con **tokens literales**, comparados por literal exacto.
- El debate se basa en la spec, el diseño, los `k-*` aplicables y el código real, con fuente citada (prompt del defensor, §8.2).

---

## 3. Flujo general

```
┌──────────────────────────────────────────────────────────────────────┐
│ Fase 0  Parsear pasos · skills existen · localizar · baseline ·      │
│         sonda worktree · log_pipeline.md                             │
│ Bucle   por cada paso pedido, en orden (§6):                         │
│           comprobar entrada (§7) → ejecutor(skill, args)             │
│           ├ DECISION-REQUERIDA → política fija | debate (§8)         │
│           │                     → SendMessage(decisión) (repetir)    │
│           ├ FIN-OK            → siguiente paso                       │
│           ├ FIN-OK-CON-FALLOS de debug → siguiente paso (§7.3)     │
│           ├ FIN-DESIGN-ERROR  → §7.7 reentrada (LIMIT 2):            │
│           │                     designer' → implementer' (→ debug')  │
│           └ FIN-ERROR | FIN-SPEC-ERROR | FIN-STOP-BUILD |            │
│             FIN-STOP-APP | FIN-STOP-REGRESION |                      │
│             FIN-OK-CON-FALLOS de tests → STOP                        │
│ §8      Debate: pregunta.md → rondas (LIMIT 3, defensores a fichero) │
│           → consenso | juez → decisión → log_pipeline.md             │
│ §9      Informe final                                                │
└──────────────────────────────────────────────────────────────────────┘
```

---

## 4. Fase 0 — Preparar

1. **Parsear los pasos** (§User Input) → lista ordenada `{pasos}`; sin pasos → §4.1.
2. **Comprobar los skills**: por cada paso, `.claude/skills/sdd-<skill>/SKILL.md` existe. Si falta alguno → **ERROR**.
3. **Resolver `{iniciativa}`**:
   - Con ruta: la carpeta que contiene el artefacto de entrada del primer paso (§7). Si no lo contiene → **ERROR**.
   - Sin ruta: listar `.sdd/drafts/` (o `--root=`) con el patrón `^[0-9]{4}-[0-9]{2}-[0-9]{2}_[0-9]{2}-[0-9]{2}_` (→ `agent_docs/sdd-workflow.md` §"Pipeline lineal (orden de ejecución)"), quedarte con las que contienen ese artefacto y tomar la **última** alfabéticamente. Si no hay ninguna → **ERROR**. **MUST NOT** confirmar la elección ni usar `mtime`.
4. **Línea base** para la política de `CONFLICT` (§7.6):
   ```bash
   git status --porcelain
   ```
5. **Sonda de árbol compartido**: lanza un subagente (`model` al más barato disponible) cuyo único encargo sea ejecutar `git rev-parse --show-toplevel` y `git status --porcelain | wc -l` y responder **exactamente** con dos líneas: `ROOT: {salida del primero}` y `COUNT: {salida del segundo}`. Si `ROOT` no es la raíz del proyecto o `COUNT` no coincide con la línea base → **ERROR**: los ejecutores escribirían fuera del árbol real.
6. **Crear `{iniciativa}/log_pipeline.md`** (si existe de una ejecución anterior, renómbralo a `log_pipeline_<n>.md` con `<n>` correlativo, y lo mismo con la carpeta `log_pipeline/`) con esta cabecera literal, una sección `## Paso N` por paso pedido:
   ````markdown
   # Log del pipeline sdd

   **Iniciativa:** {iniciativa}
   **Inicio:** {fecha y hora}
   **Pasos pedidos:** {ids en orden, p.ej. designer implementer debug}
   **Argumentos:** {argumentos literales recibidos, o «(vacío)»}{ — pasos seleccionados en el TUI: {ids en orden}, solo si vinieron de §4.1}

   ## Línea base (git status --porcelain)
   ```
   {salida literal del comando}
   ```

   ## Paso 1 — /sdd-{skill}

   ## Paso 2 — /sdd-{skill}

   ## Decisiones
   ````
   Cada paso y cada decisión se añaden (append) bajo su sección a medida que ocurren.

### 4.1 Selección interactiva de pasos (solo si el input no trae ninguno)

**Único punto de todo el skill en que se pregunta al usuario.** Se activa **solo** en el caso del punto 0 de §User Input.

1. Lanza **una sola** llamada a `AskUserQuestion` con **REQUIRED** exactamente 2 preguntas, ambas `multiSelect: true` (los pasos son 5 y una pregunta admite **LIMIT** 4 opciones), con este contenido literal:

   ```
   Pregunta 1 — header: "Pasos 1-3"  · multiSelect: true
     question: "¿Qué pasos del pipeline SDD ejecuto sobre {iniciativa, o «la última iniciativa»}? Marca los que quieras; deben ir seguidos y en este orden."
     opciones:
       - "designer — /sdd-designer"      · "Genera design/ a partir de specification.md"
       - "implementer — /sdd-implementer" · "Convierte design/design.md en código real"
       - "debug — /sdd-debug-with-test-e2e-desc" · "Ejecuta contra la app los tests E2E descritos y corrige el código"
       - "Ninguno de estos"              · "Empiezo más adelante (marca los de la otra pregunta)"

   Pregunta 2 — header: "Pasos 4-5"  · multiSelect: true
     question: "¿Y de los dos últimos pasos?"
     opciones:
       - "tests — /sdd-create-tests-e2e" · "Persiste como regresión Playwright los tests que pasaron"
       - "close — /sdd-close"            · "Archiva el draft en .sdd/archive/"
       - "Ninguno de estos"              · "Parar después de los pasos marcados arriba"
   ```

2. Une las opciones marcadas ignorando los «Ninguno de estos» → `{pasos}`, **ordenados** por el orden del pipeline.
3. Valida `{pasos}` con las reglas de §User Input.
   - Selección vacía o con hueco → repite la misma llamada **LIMIT** 1 vez, añadiendo al `question` de la primera pregunta el motivo (`Selección inválida: {vacía | hueco entre {a} y {b}}`). Si vuelve a ser inválida → **ERROR** y detente.
4. **MUST NOT** preguntar nada más: la ruta, las guías y los flags salen del input tal cual.
5. La selección se registra en la cabecera de `log_pipeline.md` (§4 paso 6) y en el informe final (§9).

- ✅ CORRECTO: `/sdd` → TUI; el usuario marca `designer` + `implementer` en la 1ª y «Ninguno de estos» en la 2ª → `{pasos} = designer implementer`.
- ❌ INCORRECTO: marcar `designer` y `tests` (hueco) → repetir la pregunta con el motivo.
- ❌ INCORRECTO: usar el TUI para resolver una `DECISION-REQUERIDA` o para confirmar la iniciativa.

---

## 5. El subagente ejecutor (común a todos los pasos)

### 5.1 Prompt del ejecutor

`{skill}` es el skill del paso (§7) y `{args}` sus argumentos.

> Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes»; tu carpeta de salida es la que fija el skill.
>
> Eres el **ejecutor** de un skill del pipeline SDD dentro de un orquestador autónomo. Invoca **ahora** el skill `/{skill}` con la herramienta `Skill` y argumentos `{args}`, y **ejecuta su flujo completo** exactamente como lo prescribe: sus fases en orden, sus subagentes, sus tokens, sus logs, sus límites y, si el skill la gestiona, la app (`just stop build start` como tarea tracked en tu contexto, sondeo del `200`, reinicios y parada por puerto tal como él dice). No te saltes, resumas ni reordenes nada; no edites el fichero del skill.
>
> **Lo único que cambia respecto al skill** —y prevalece sobre él solo en estos puntos—:
>
> - Ejecutas el skill en **modo subagente** (→ `agent_docs/sdd-workflow.md` §«Modo subagente»): cada parada del skill llega como `<TOKEN>: <motivo>` seguido de `PREGUNTA`, `OPCIONES` y `RECOMENDACIÓN` (→ §«Tokens de parada»). Tradúcela así:
>   - `BLOCKED`, `CONFLICT` o `STOP-LIMIT` → **termina tu turno** con el bloque `DECISION-REQUERIDA` de abajo: `ORIGEN` = el token, y `PREGUNTA`, `OPCIONES` y `RECOMENDACIÓN` copiadas del bloque del skill. Te reanudarán con un mensaje `DECISION: A|B — {texto}`: aplícala como si el usuario la hubiera elegido y **continúa desde ese punto exacto**, sin repetir fases ya hechas.
>   - La app de `debug` no responde `200` → `DECISION-REQUERIDA` con `ORIGEN: APP` (y `OPCIONES: reintentar`).
>   - **Excepciones** (son `FIN-*`, no `DECISION-REQUERIDA`): `STOP-LIMIT` del build del implementer → `FIN-STOP-BUILD`; `ERROR` (incluida la app sin `200` de create-tests) → `FIN-ERROR`; `DESIGN-ERROR` → `FIN-DESIGN-ERROR`; `SPEC-ERROR` → `FIN-SPEC-ERROR`; `REGRESION` → `FIN-STOP-REGRESION`; `DONE` → `FIN-OK`, o `FIN-OK-CON-FALLOS` si debug cierra con algún test en `FAIL` o create-tests con algún test `UNRESOLVED`.
>   - `UNRESOLVED` y `MANUAL` **no** se interceptan: el skill los registra y sigue.
> - La ruta de la iniciativa ya viene en los argumentos: no hay elección ni confirmación de ruta (tampoco el «¿Continuamos?» de `/sdd-close`).
> - **MUST NOT** añadir el flag `--manuales` ni ningún otro que no venga en `{args}`.
> - Si un subagente del skill no devuelve el token esperado y el skill ya agotó su propio reintento, relánzalo con el mismo prompt **LIMIT** 2 veces más; si sigue fallando, `DECISION-REQUERIDA` con `ORIGEN: FALLO-MECANICO` describiendo el fallo.
> - Ante **cualquier duda tuya** que el skill deje abierta, **MUST NOT** decidir solo (a diferencia de la regla común 1): `DECISION-REQUERIDA` con `ORIGEN: DUDA`.
> - Cuando el skill te diga que **no lances tú** el siguiente skill (`/sdd-implementer`, `/sdd-debug-with-test-e2e-desc`, `/sdd-close`…), obedece: termina con `FIN-OK`; encadenar es cosa del orquestador.
> - El skill sigue mostrando «por pantalla» lo que prescribe (comparaciones del juez, JSONL, listados de tests…): hazlo, pero **MUST NOT** copiar nada de eso en tu respuesta final.
>
> **Formato de respuesta (REQUIRED)**: la **primera línea** es exactamente uno de estos tokens, seguido de **LIMIT** 1-5 líneas de resumen (rutas y contadores, nunca contenido):
>
> - `FIN-OK` — el skill llegó a su mensaje de cierre sin fallos. Resumen: {designer: modo, ganador, iteraciones de verificar/corregir del diseño y de los tests unitarios, si `test-unit-desc.md` se generó | implementer: nº de tareas, iteraciones del build | debug: `{P} SUCCESS / 0 FAIL / {M} MANUAL` | create-tests: `{P} SUCCESS / 0 UNRESOLVED / {M} MANUAL`, carpeta destino, resultado de la puerta de regresión | close: ruta en `.sdd/archive/`}.
> - `FIN-OK-CON-FALLOS` — debug terminó con algún `FAIL` o create-tests con algún `UNRESOLVED`. Resumen: `{P} SUCCESS / {F} FAIL|UNRESOLVED / {M} MANUAL` y sus ids.
> - `FIN-ERROR` — el skill abortó con `ERROR`. Resumen: su mensaje literal.
> - `FIN-SPEC-ERROR` — el designer paró con `SPEC-ERROR`. Resumen: su motivo literal.
> - `FIN-DESIGN-ERROR` — se escribió un `error_design.log` y el skill se detuvo. Resumen: la ruta del log.
> - `FIN-STOP-BUILD` — el implementer devolvió `STOP-LIMIT` del build. Resumen: la ruta de `log_build.txt`.
> - `FIN-STOP-APP` — la app no respondió `200` tras la decisión `DECISION: A — reintentar` recibida 2 veces. Resumen: la ruta de `app.log`.
> - `FIN-STOP-REGRESION` — la puerta de regresión de create-tests encontró rojo un test de otra iniciativa. Resumen: los ficheros en `REGRESION`.
> - `DECISION-REQUERIDA` — seguido **exactamente** de estas líneas:
>   ```
>   SKILL: {skill}
>   FASE: {fase/sección del skill donde te paras}
>   ORIGEN: {BLOCKED | CONFLICT | STOP-LIMIT | APP | FALLO-MECANICO | DUDA}
>   PREGUNTA: {la PREGUNTA del skill, o la tuya, en una línea}
>   OPCIONES: {las OPCIONES del skill separadas por « | », o «abiertas»}
>   RECOMENDACIÓN: {la RECOMENDACIÓN del skill, o «ninguna»}
>   CONTEXTO: {rutas de los ficheros que explican el punto de parada: JSONL residual, tarea, fichero en conflicto, app.log…, separadas por « | »}
>   ```

- ✅ CORRECTO: `FIN-OK` + `modo Generar; ganador design_3; verificar/corregir diseño 2 it., tests unitarios 1 it.; test-unit-desc.md generado`
- ✅ CORRECTO: `FIN-OK-CON-FALLOS` + `9 SUCCESS / 2 FAIL / 1 MANUAL; FAIL: T-004 T-011`
- ✅ CORRECTO: `DECISION-REQUERIDA` + `SKILL: sdd-implementer` + `FASE: Fase 4 — implementar` + `ORIGEN: CONFLICT` + `PREGUNTA: task_03.md — src/main/java/.../CicloServiceImpl.java ya existe` + `OPCIONES: Sobrescribir | Mantener | Abortar` + `RECOMENDACIÓN: Mantener — …` + `CONTEXTO: {iniciativa}/implementation/task_03.md`
- ❌ INCORRECTO: `He terminado el diseño, aquí está el design.md: …` (sin token y pega contenido), o usar `AskUserQuestion` dentro del ejecutor.
- ❌ INCORRECTO: `FIN-OK` + `9 SUCCESS / 2 FAIL` (con fallos el token es `FIN-OK-CON-FALLOS`).

### 5.2 Parseo

El orquestador lee solo la **primera línea**. `FIN-*` cierra el paso según §6. `DECISION-REQUERIDA` va a §5.4. Cualquier otra cosa es un fallo mecánico (§5.3).

### 5.3 Fallo mecánico del ejecutor

Si la primera línea no es un token válido, **reenvía** con `SendMessage` al mismo ejecutor: `Responde solo con el formato REQUIRED: primera línea FIN-OK | FIN-OK-CON-FALLOS | FIN-ERROR | FIN-SPEC-ERROR | FIN-DESIGN-ERROR | FIN-STOP-BUILD | FIN-STOP-APP | FIN-STOP-REGRESION | DECISION-REQUERIDA.` **LIMIT** 2 reenvíos; si sigue sin token → `STOP-LIMIT`.

### 5.4 Atender una `DECISION-REQUERIDA` y reanudar

1. Resuélvela y regístrala en `log_pipeline.md`: política fija (`CONFLICT` §7.6, `APP` §7.3, reentrada §7.7; plantilla de §8.5) o **debate** (§8).
2. `ESCALAR` → §8.5 paso 3.
3. Si es `A` o `B`, **reanuda el mismo ejecutor** con `SendMessage`: `DECISION: {A|B} — {texto literal de la alternativa elegida}. Aplícala y continúa desde donde te detuviste; responde de nuevo con el formato REQUIRED.`
4. Vuelve a §5.2 con su nueva respuesta. Un ejecutor puede devolver varias `DECISION-REQUERIDA` seguidas: se atienden una a una.
5. **Fallback**: si `SendMessage` falla porque el agente ya no existe:
   5.1 Relanza un ejecutor nuevo con el mismo prompt (§5.1) más una línea `DECISIONES-PREVIAS: {lista «PREGUNTA → DECISION» de este paso}` y la instrucción «si el skill vuelve a plantear una de estas preguntas, aplica la decisión ya tomada sin devolver `DECISION-REQUERIDA`».
   5.2 Regístralo como relanzamiento en `log_pipeline.md`.
   5.3 Los `CONFLICT` que provoque el trabajo repetido los resuelve §7.6 paso 2.

---

## 6. Bucle de pasos

Por cada paso `p` de `{pasos}`, en orden:

1. **Comprobar su entrada** (columna «Entrada exigida» de §7). Si falta → `ERROR` e informe.
2. Lanza un **ejecutor** (§5.1) con el `{skill}` y los `{args}` de §7.
3. Atiende sus `DECISION-REQUERIDA` (§5.4) según §7.
4. Registra en `log_pipeline.md`, bajo `## Paso N — /sdd-{skill}`, con este formato literal (una entrada por vuelta si hubo reentradas):
   ```markdown
   ### Vuelta {v}
   - **Resultado:** {FIN-OK | FIN-OK-CON-FALLOS | FIN-ERROR | FIN-SPEC-ERROR | FIN-DESIGN-ERROR | FIN-STOP-BUILD | FIN-STOP-APP | FIN-STOP-REGRESION | STOP}
   - **Resumen del ejecutor:** {líneas de resumen literales}
   - **Decisiones:** {ids de las decisiones de esta vuelta, o «ninguna»}
   ```
5. `FIN-OK`, o `FIN-OK-CON-FALLOS` de `debug` (§7.3) → siguiente paso (si era el último, §9). `FIN-DESIGN-ERROR` → §7.7. Cualquier otro `FIN-*` → **STOP** e informe (§9).
6. **MUST NOT** lanzar ningún paso que no esté en `{pasos}`, salvo los que exige una reentrada (§7.7).

---

## 7. Catálogo de pasos

| Paso | `{skill}` | `{args}` | Entrada exigida |
|---|---|---|---|
| `designer` | `sdd-designer` | `{iniciativa}/specification.md {guías tras --, si las hubo} {flags}` | `{iniciativa}/specification.md` |
| `implementer` | `sdd-implementer` | `{iniciativa}/design/design.md {flags}` | `{iniciativa}/design/design.md` |
| `debug` | `sdd-debug-with-test-e2e-desc` | `{iniciativa}/implementation/test-e2e-desc.md {flags}` | `{iniciativa}/implementation/test-e2e-desc.md` |
| `tests` | `sdd-create-tests-e2e` | `{iniciativa}/test-e2e-desc/ {flags}` | `{iniciativa}/test-e2e-desc/tests-e2e-desc.md` **y** `{iniciativa}/design/design.md` |
| `close` | `sdd-close` | `{iniciativa} {flags}` | la carpeta `{iniciativa}` bajo `.sdd/drafts/` |

`{flags}` = `--template-dir=` y `--root=` si se pasaron (Apéndice A). La validez del contenido (frontmatter `type:`, `## T-NNN`, `[x]`…) la comprueba el propio skill: si no le vale → `FIN-ERROR`.

### 7.1 `designer`

Formulación de las alternativas en los puntos previstos:

- **§4.4** (`design/design.md` ya existe; llega como `BLOCKED` con las opciones de `sdd-designer` §4.4): A = «Regenerar desde la especificación», B = «Revisar/Modificar el diseño existente». Contexto extra para los defensores: `design/log_critica.txt`, `design/log_revision.txt` y `design/decisiones.md`, si existen. En una reentrada → §7.7 paso 3.1.
- **`STOP-LIMIT` de Fase 6 en la 4ª ronda con una crítica `BLOCKING`, o de Fase 7 / Fase 9 tras 10 iteraciones sin `OK-CORRECTO`**: A = «aceptar el diseño con los problemas residuales del último JSONL, documentándolos en `decisiones.md`», B = «relanzar el bucle (4 rondas o 10 iteraciones más, según la fase) pasando al corrector el JSONL residual completo». Si el JSONL residual contiene un `BLOCKING`, A pasa a ser «regenerar (§4.4 opción Regenerar)». Cualquier resolución que deje un `BLOCKING` sin corregir es `ESCALAR` (§8.4).
- `FIN-SPEC-ERROR` → **STOP**: la spec se corrige con `/sdd-specification`, que es conversacional; **MUST NOT** reentrar ni editar la spec.
- **Cierre correcto** = `FIN-OK`. Si el resumen dice que `test-unit-desc.md` no se generó, cuenta como correcto y se refleja en el informe.

### 7.2 `implementer`

- `ORIGEN: CONFLICT` → §7.6.
- `ORIGEN: BLOCKED` o `STOP-LIMIT` → debate: A y B son las dos formas más plausibles de **desbloquear y continuar** respetando el diseño (p.ej. A = «crear la pieza de entorno que falta según `<k-* relevante>`», B = «relanzar la tarea saltando el elemento bloqueado y documentarlo en la tarea»).
- Resto → debate.
- `FIN-DESIGN-ERROR` → §7.7. `FIN-STOP-BUILD` / `FIN-ERROR` → **STOP**.

### 7.3 `debug`

- `ORIGEN: APP` (la app no responde `200`) → **política fija A = «reintentar»**, sin debate, **LIMIT** 2 por vuelta. Regístrala con la plantilla de §8.5 (`FIJA-NNN`, `Decidido por: POLÍTICA FIJA`, `Por qué: la app no arrancó; reintento {1|2} de 2`). Si tras el segundo reintento sigue sin `200`, el ejecutor termina con `FIN-STOP-APP` → **STOP** con la ruta de `test-e2e-desc/app.log`.
- `ORIGEN: BLOCKED` (corrector) → debate, con las dos formas más plausibles de **desbloquear y continuar** (p.ej. A = «crear/configurar el recurso que falta según `<k-* relevante>`», B = «dejar ese test en `FAIL` y seguir con el resto»).
- Resto → debate.
- `FIN-OK-CON-FALLOS` → **no** es parada: se continúa con `tests` si está entre los pasos pedidos; los `FAIL` quedan `[ ]` (→ `sdd-debug-with-test-e2e-desc` §"Outline") y se excluyen solos (→ `sdd-create-tests-e2e` §2.6).
  Los ids en `FAIL` **MUST** figurar en el informe (§9).
  - ✅ CORRECTO: `debug` → `FIN-OK-CON-FALLOS` (`FAIL: T-016`) → se lanza `tests`, que persiste el resto.
  - ❌ INCORRECTO: detener el pipeline tras `debug` por un `FAIL` (se pierden como regresión los tests que sí pasaron).
- `FIN-DESIGN-ERROR` → §7.7. `FIN-ERROR` → **STOP**.

### 7.4 `tests`

- Su `ERROR` (abortos de Fase 0, auth roto, app sin `200`; → `sdd-create-tests-e2e` §"Outline", STOP conditions) es `FIN-ERROR` → **STOP**: **no** se aplica la política `APP` de §7.3.
- `FIN-STOP-REGRESION` → **STOP**: retirar un test de otra iniciativa es destructivo y lo decide el usuario (→ `sdd-create-tests-e2e` §10.1).
- Un `UNRESOLVED` por test **no** se intercepta: el skill lo registra y sigue.
- `FIN-OK-CON-FALLOS` (algún test quedó `UNRESOLVED`, → `sdd-create-tests-e2e` §2.7) → **STOP**: **MUST NOT** pasar a `close` con tests fallando.
- Resto de `DECISION-REQUERIDA` → debate.

### 7.5 `close`

- En modo subagente con la ruta en `{args}` no confirma (→ `sdd-close` §2.3). `.sdd/archive/<nombre>` ya existe → `ERROR` (→ `sdd-close` §"Outline") → `FIN-ERROR` → **STOP**.
- Tras `FIN-OK`, `{iniciativa}` pasa a `.sdd/archive/<nombre>`: a partir de ahí `log_pipeline.md` y el informe (§9) se escriben y se citan **ahí**.

### 7.6 Política de `CONFLICT`

Al recibir `DECISION-REQUERIDA` con `ORIGEN: CONFLICT` sobre `{fichero}`:

1. Comprueba si `{fichero}` **es de esta ejecución**: no aparece en la línea base de §4 **y** ahora figura en `git status --porcelain` (creado o modificado desde que empezó el pipeline).
2. Si **es de esta ejecución** (típico tras una reentrada §7.7 o un relanzamiento §5.4) → decisión fija **A = Sobrescribir**, sin debate. Regístralo en `## Decisiones` con la plantilla de §8.5 (`FIJA-NNN`, `Decidido por: POLÍTICA FIJA`, `Por qué: {fichero} es de esta ejecución (no está en la línea base)`) y reanuda el ejecutor (§5.4 paso 3).
3. Si **no lo es** → debate con A = «Sobrescribir» y B = «Mantener y saltar el fichero».
   3.1 Los defensores **MUST** comprobar si la spec/el diseño declaran ese fichero como modificado (semántica de delta, → `agent_docs/sdd-workflow.md` §"Tres familias de artefacto: sistema, tipo de expediente y feature libre").
   3.2 Si **no** lo declaran, la respuesta correcta es `ESCALAR` (§8.4): sobrescribir algo ajeno a la iniciativa es destructivo.

- ✅ CORRECTO: `CONFLICT` sobre `service/impl/CicloServiceImpl.java`, que la línea base no tenía y lo creó la vuelta 1 → Sobrescribir sin debate.
- ❌ INCORRECTO: `CONFLICT` sobre un fichero que ya estaba modificado en la línea base → tratarlo como «de esta ejecución» (no lo es: alguien lo tocó antes de arrancar; va a debate).

### 7.7 Reentrada por `FIN-DESIGN-ERROR` (LIMIT 2 vueltas por ejecución)

Aplica tanto si el error viene de `implementer` (`implementation/error_design.log`, → `sdd-implementer` §9.1) como de `debug` (`test-e2e-desc/error_design.log`, → `sdd-debug-with-test-e2e-desc` §9.3). `<v>` = número de reentrada.

1. Si ya se hicieron **2** reentradas → `STOP-LIMIT` e informe.
2. Aparta lo abortado: `mv {iniciativa}/implementation {iniciativa}/implementation_error_<v>`. Si el error vino de `debug`, además `mv {iniciativa}/test-e2e-desc/error_design.log {iniciativa}/test-e2e-desc/error_design_<v>.log`; la carpeta `test-e2e-desc/` **se conserva**: sus `[x]` son progreso reanudable.
3. Lanza un **ejecutor nuevo** de `designer` con `{args} = {iniciativa}/specification.md {contenido literal de la sección «## Problema» del error_design.log apartado} {flags}`.
   3.1 Su §4.4 llegará como `DECISION-REQUERIDA`: respóndela con **política fija B = «Revisar/Modificar»**, sin debate: regenerar tiraría un diseño ya verificado.
   3.2 Regístrala en `## Decisiones` con la plantilla de §8.5 (`FIJA-NNN`, `Decidido por: POLÍTICA FIJA`, `Por qué: reentrada {v} por DESIGN-ERROR`).
4. Si ese ejecutor devuelve `FIN-OK`, relanza en orden `implementer` y, si el error vino de `debug`, `debug` (ejecutores nuevos, una `### Vuelta {v+1}` bajo el `## Paso` correspondiente), y después continúa con los pasos pedidos que quedaban. La reentrada corre `designer` e `implementer` **aunque no estuvieran entre los pasos pedidos**. Los `CONFLICT` que provoque el código de la vuelta anterior los resuelve §7.6 paso 2.

---

## 8. Protocolo de debate

Se aplica **idéntico** a cada `DECISION-REQUERIDA` marcada «debate» en §2.3 y §7. Cada debate recibe un id correlativo `DEB-NNN` y su carpeta `{iniciativa}/log_pipeline/DEB-NNN/`.

### 8.1 Formular

1. Escribe con `Write` `{iniciativa}/log_pipeline/DEB-NNN/pregunta.md` con esta plantilla literal:
   ```markdown
   # DEB-{NNN} — {título corto}

   **Skill / fase / origen:** {SKILL, FASE y ORIGEN del bloque DECISION-REQUERIDA}
   **Pregunta:** {PREGUNTA exacta}
   **Recomendación del skill:** {RECOMENDACIÓN del bloque, o «ninguna»}
   **A:** {alternativa A}
   **B:** {alternativa B}
   **Opciones descartadas al formular:** {lista o «ninguna»}
   **Contexto:** {rutas: specification.md; design/design.md si existe; los ficheros de CONTEXTO; los skills k-* elegidos}
   ```
   - Si el skill ofrece más de dos opciones, elige las dos **más plausibles** y anota las descartadas. Si son «abiertas», formúlalas tú como dos formas de **continuar** el pipeline: «abortar» **no** es una alternativa (si abortar fuese lo correcto, el juez lo dirá con `ESCALAR`).
   - Los **skills `k-*`** se eligen según la pregunta (p.ej. `k-sistemas`/`k-vistas`/`k-validaciones` en un sistema; `k-tramite`/`k-tipo-expediente` en un expediente; `k-secure-coding` si toca entidades, servicios o controladores; `k-playwright` si es de un test E2E) y se pasan como rutas a sus `SKILL.md`.
2. Añade en `log_pipeline.md`, bajo `## Decisiones`, la línea `- DEB-{NNN} — {título} — en curso`.

### 8.2 Rondas (LIMIT 3)

Por cada ronda `r = 1..3` lanza **2 defensores en paralelo** (§2.5): el de A y el de B, mismo prompt salvo la posición.

**Prompt de cada defensor** (`{X}` = su posición, `{Y}` = la contraria):

> Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
>
> Eres un experto en el proyecto (lee `CLAUDE.md`) y participas en un **debate técnico** para tomar una decisión que el pipeline SDD habría preguntado al usuario. Defiendes la posición **{X}**. Ronda **{r}** de 3.
>
> - **La pregunta y las alternativas**: lee `{iniciativa}/log_pipeline/DEB-{NNN}/pregunta.md`.
> - **Contexto** (léelo antes de argumentar): todas las rutas de la línea `**Contexto:**` de ese fichero. Consulta también `CLAUDE.md`, `agent_docs/` y el **código real** del proyecto cuando la pregunta lo toque.
> - **Rondas anteriores** *(solo desde la ronda 2)*: lee `ronda-{1..r-1}-A.md` y `ronda-{1..r-1}-B.md` de esa misma carpeta. **MUST** responder a los argumentos concretos del otro defensor, no repetir los tuyos.
> - **Reglas**:
>   - Cada argumento **MUST** citar su fuente (regla de la spec, sección de un skill, fichero y línea del código, o `CLAUDE.md`/`agent_docs`); una opinión sin fuente no cuenta.
>   - Defiende {X}, pero si el otro defensor demuestra con evidencia que {X} **incumple la spec** o **contradice una convención** del proyecto, **MUST** concederlo.
>   - Si detectas que **cualquiera** de las dos alternativas es **destructiva** (borra o sobrescribe algo que la iniciativa no declara como suyo) o **queda fuera del alcance** de la iniciativa, dilo explícitamente.
> - **Salida**: escribe con `Write` el fichero `{iniciativa}/log_pipeline/DEB-{NNN}/ronda-{r}-{X}.md` con **exactamente** la plantilla literal de abajo: tus argumentos en bullets con fuente (**LIMIT** 3-6 bullets); tu réplica en bullets (ronda 1: `- Sin rondas previas`); y al final la línea `ACEPTO: A`, `ACEPTO: B` o `ACEPTO: NINGUNA` — la alternativa que aceptas por escrito como solución (puede ser la contraria si te ha convencido; `NINGUNA` solo si defiendes que ambas son destructivas o fuera de alcance).
>   ```
>   === ARGUMENTOS {X} ===
>   - {argumento} — fuente: {regla de la spec | sección de un skill | fichero:línea | CLAUDE.md/agent_docs}
>   - …
>   === RESPUESTA A {Y} ===
>   - {réplica a un argumento concreto de {Y}} — fuente: {…}
>   - …
>   ACEPTO: {A | B | NINGUNA}
>   ```
> - **Respuesta (REQUIRED)**: **solo** la misma línea `ACEPTO: A|B|NINGUNA` que cierra tu fichero, y nada más.

- ✅ CORRECTO (respuesta): `ACEPTO: A` (y el fichero `ronda-1-A.md` con sus dos bloques y el mismo token al final)
- ❌ INCORRECTO: `Creo que A es mejor` (sin token), o pegar los argumentos en la respuesta.
- ❌ INCORRECTO: un bullet `A es más limpio` sin fuente, o cambiar de posición sin citar la evidencia que te convenció.

Si un defensor no devuelve `ACEPTO:` o no escribe su fichero → relánzalo **LIMIT** 1 vez; si vuelve a fallar, la ronda cuenta como `ACEPTO: NINGUNA` para él.

### 8.3 Consenso

Tras cada ronda compara los dos tokens:

- Ambos coinciden en `A` o en `B` → **consenso**: la decisión es esa alternativa, `Decidido por: CONSENSO (ronda {r})`. Sal del bucle.
- Ambos `ACEPTO: NINGUNA` → salta directamente al juez (§8.4).
- En otro caso → siguiente ronda. Tras la ronda 3 sin consenso → juez.

### 8.4 Juez (solo sin consenso)

Lanza **un** subagente juez (§2.5).

**Prompt del juez**:

> Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
>
> Eres un experto en el proyecto (lee `CLAUDE.md`) y actúas de **juez** en un debate técnico que no ha alcanzado consenso. Tu decisión se aplicará **en nombre del usuario**, sin que él la revise ahora.
>
> - **La pregunta y las alternativas**: lee `{iniciativa}/log_pipeline/DEB-{NNN}/pregunta.md`, y su **contexto** (todas las rutas de `**Contexto:**`). Verifica las citas de los defensores en las fuentes; un argumento cuya fuente no dice lo que el defensor afirma no vale.
> - **Transcripción**: lee todos los `ronda-*-A.md` y `ronda-*-B.md` de esa carpeta.
> - **Criterio, en este orden estricto**: (1) **cumplir la especificación** de la iniciativa; (2) respetar las **convenciones** de `CLAUDE.md`, `agent_docs/` y los skills `k-*`; (3) la opción **más simple y reversible**. Un nivel solo se consulta si el anterior no decide.
> - **Regla de escalado**: si la alternativa que ganaría es **destructiva** (borra o sobrescribe algo que la especificación o el diseño no declaran como parte de la iniciativa) o **queda fuera del alcance** de la iniciativa, **MUST NOT** elegirla: responde `ESCALAR`.
> - **MUST NOT** inventar una alternativa C.
> - **Salida**: escribe con `Write` `{iniciativa}/log_pipeline/DEB-{NNN}/juez.md` con **exactamente** la plantilla literal de abajo: la decisión en la primera línea y, bajo `=== JUSTIFICACION ===`, por qué, citando el nivel del criterio que decidió y las fuentes verificadas (**LIMIT** 3-8 líneas).
>   ```
>   DECISION: {A | B | ESCALAR}
>   === JUSTIFICACION ===
>   Nivel ({1 | 2 | 3}): {por qué ese nivel decide, con las fuentes verificadas}
>   {…}
>   ```
> - **Respuesta (REQUIRED)**: la línea `DECISION: A|B|ESCALAR` y, en la línea siguiente, **una sola línea** con la razón decisiva (nivel del criterio + fuente). Nada más.

- ✅ CORRECTO: `DECISION: B` + `Nivel (1): la spec RES-003 (entity-Ciclo.md) exige …; A lo dejaría sin cubrir`
- ❌ INCORRECTO: `Me inclino por B` (sin token) o `DECISION: A y B` (no es una de las dos).
- ❌ INCORRECTO: justificar por preferencia personal sin citar el nivel del criterio ni las fuentes.

Si el juez no devuelve `DECISION:` válido o no escribe `juez.md` → relánzalo **LIMIT** 1 vez; si vuelve a fallar → trata el debate como `ESCALAR`.

### 8.5 Aplicar y registrar

1. Sustituye en `log_pipeline.md` la línea `- DEB-{NNN} — {título} — en curso` por esta plantilla literal (una sola entrada por decisión). Las `FIJA-NNN` de §7.3/§7.6/§7.7 se añaden directamente con esta misma plantilla, con `FIJA-{NNN}` como id, `Decidido por: POLÍTICA FIJA`, el `Por qué:` fijo de su sección y `Transcripción: ninguna`:
   ```markdown
   - **DEB-{NNN} — {título}**
     - Skill / fase / origen: {…}
     - Pregunta: {pregunta exacta}
     - A: {alternativa A}
     - B: {alternativa B}
     - Decisión: {A | B | ESCALAR}
     - Decidido por: {CONSENSO (ronda {r}) | JUEZ | POLÍTICA FIJA}
     - Por qué: {línea de razón del juez, o la evidencia con que cedió el defensor que cambió de posición (léela solo de la última ronda), en 1-2 líneas}
     - Transcripción: {log_pipeline/DEB-{NNN}/ | ninguna}
   ```
2. `A` o `B` → reanuda el ejecutor con la decisión (§5.4 paso 3) y **continúa el pipeline sin detenerte**.
3. `ESCALAR` → `BLOCKED` e informe (§9).

---

## 9. Informe final

Escribe el informe al usuario **a partir de `log_pipeline.md`** (no releas los debates) con esta plantilla literal, también al terminar por una STOP condition (indicándolo). Tras `close`, `{iniciativa}` es la ruta bajo `.sdd/archive/` (§7.5):

```
{DONE: pipeline completado | <token de la STOP condition del Outline>: <motivo>}
Pipeline sdd — {iniciativa}

Pasos pedidos: {ids en orden}{ (seleccionados en el TUI), si vinieron de §4.1}
Estado final: {COMPLETADO | COMPLETADO CON FALLOS EN DEBUG — {ids en FAIL} | DETENIDO — {motivo: pasos inválidos | skill inexistente | entrada ausente | build no compila | app no arranca | regresión E2E | tests UNRESOLVED en tests | error en la especificación | ESCALAR en DEB-NNN | ERROR de entrada | worktree aislado | LIMIT de reentradas | ejecutor sin token}}

1. /sdd-{skill}: {FIN-OK | FIN-OK-CON-FALLOS | FIN-ERROR | FIN-SPEC-ERROR | FIN-DESIGN-ERROR | FIN-STOP-BUILD | FIN-STOP-APP | FIN-STOP-REGRESION | STOP | no ejecutado} — {resumen del ejecutor}.
   Reentradas por DESIGN-ERROR: {0 | v}   ← solo en designer/implementer/debug
2. /sdd-{skill}: …
{una línea por paso pedido, en orden; «no ejecutado» para los que no se alcanzaron}

Decisiones tomadas en tu nombre ({total}):
  DEB-001 — {título}
    Pregunta:  {pregunta exacta}
    A:         {alternativa A}
    B:         {alternativa B}
    Decisión:  {A | B | ESCALAR}  ({CONSENSO ronda r | JUEZ})
    Por qué:   {1-2 líneas}
  DEB-002 — …
  Decisiones por política fija (sin debate): {FIJA-NNN — … | ninguna}

Log completo: {iniciativa}/log_pipeline.md (transcripciones en log_pipeline/DEB-NNN/)

Siguiente paso: {/sdd-<skill que sigue al último paso completado> {ruta de su entrada} | ninguno: la iniciativa está cerrada | corregir lo indicado y relanzar /sdd <pasos pendientes>}
```

**Checklist del informe** (antes de mostrarlo; **LIMIT**: 3 iteraciones de corrección):

- [ ] ¿Aparecen **todos** los pasos pedidos, en orden, incluidos los «no ejecutado»?
- [ ] ¿Cada `DEB-NNN` de `log_pipeline.md` está cerrado (sin «en curso») y aparece en el informe con pregunta, A, B, decisión y quién la tomó?
- [ ] ¿Las `FIJA-NNN` aparecen en el informe aunque no fueran debates?
- [ ] ¿El estado final coincide con el último resultado registrado bajo los `## Paso N`?
- [ ] Si hubo una STOP condition, ¿la primera línea lleva su token y el informe dice cuál y qué fichero mirar?
- [ ] Si `debug` acabó con `FAIL` o `tests` con `UNRESOLVED`, ¿se listan los ids fallidos y no se declara éxito?

El encargo termina en el último paso pedido (§6 paso 6).

---

## Quick Guidelines

- **Pasos** = tramo contiguo por raíces; puede empezar en medio; sin pasos → TUI (§User Input, §4.1).
- **CRITICAL — contexto aislado**: un ejecutor por paso; solo vuelven tokens y rutas (§2.1).
- **Sin preguntas** salvo §4.1; toda decisión por debate o política fija, registrada en `log_pipeline.md` (§2.5, §5.4).
- **Reanudar, no relanzar** (§5.4).
- **Los skills encadenados mandan** fuera de §2.3.
- **Encadenado condicional** y su única excepción, `debug` → `tests` (§6 paso 5, §7.3).
- **Debate**: LIMIT 3 rondas, consenso o juez con prioridades, `ESCALAR` si destructivo o fuera de alcance (§8).
- **Paradas reales**: solo las STOP conditions del Outline.
- **`FIN-DESIGN-ERROR`** → reentrada, LIMIT 2 (§7.7).
- **Informe final** siempre, solo desde `log_pipeline.md` (§9).

---

## Apéndice A — Override de rutas (para testing)

- `--template-dir=<ruta>` — se pasa **verbatim** en los `{args}` de todos los ejecutores (§7 y cada reentrada de §7.7; cada skill lo valida contra su propia carpeta de plantillas).
- `--root=<ruta>` — raíz alternativa a `.sdd/drafts/` para localizar la iniciativa (§4); se pasa también en los `{args}` de todos los ejecutores.
- `--manuales` → §User Input punto 4.

En uso normal no se especifican.
