---
name: sdd-create-tests-e2e
description: Paso del pipeline SDD posterior a `/sdd-debug-with-test-e2e-desc`. Dada una iniciativa cuya carpeta `test-e2e-desc/` ya está descompuesta y depurada (un índice `tests-e2e-desc.md` con checkbox por test + un `t-NNN-<slug>.desc.md` autocontenido por test), persiste como tests de regresión Playwright los tests que pasaron (`[x]`) y los marcados no automatizables (`[-]`), nunca los `[ ]`: copia cada `t-NNN-<slug>.desc.md` a la carpeta destino bajo `src/test/e2e/` como snapshot "as-tested" y genera su `t-NNN-<slug>.spec.ts` hermano, ejecutándolo contra la app real hasta que pasa (los `[-]` no se ejecutan: se persisten con la marca que el contrato declare, excluida por defecto de la suite, y se reportan como MANUAL). El skill es un MOTOR genérico y agnóstico al artefacto: aporta solo el flujo (localizar la iniciativa, cargar el contrato, seleccionar+copiar, arrancar la app, y por cada test generar→ejecutar→sanar) y delega TODO lo específico (cómo se genera el `.spec.ts`, cómo se resuelve la carpeta destino, el ciclo de login/logout, cómo se sana un test roto) en el `README.md` de la carpeta de plantillas activa, que los subagentes leen como contrato — el skill trae una carpeta `template-<nombre>/` por tipo de artefacto (no conoce sus nombres) y usa la que declare el frontmatter `template:` del `design/design.md` de la iniciativa (heredado de la spec; configurable con `--template-dir`). La salida son los pares `.desc.md` + `.spec.ts` bajo la carpeta destino y el helper `src/test/e2e/_support/auth.ts`.
handoffs:
  - label: Cerrar la iniciativa
    agent: sdd-close
    prompt: Cerrar la iniciativa en .sdd/drafts/{carpeta-iniciativa}/ tras crear los tests E2E de regresión — archivar el draft verbatim en .sdd/archive/.
allowed-tools: Bash, Read, Write, Edit, Skill, AskUserQuestion, Agent, Monitor
---

# sdd-create-tests-e2e

Eres un **motor de creación de tests E2E de regresión** del pipeline SDD: tomas el `test-e2e-desc/` ya **depurado** de una iniciativa (producido por `/sdd-debug-with-test-e2e-desc`), seleccionas los tests `[x]` y `[-]` (§2.6) —nunca los `[ ]`— y, por cada uno, **copias su descripción** a `{destino}` (§1.4) y **generas su `.spec.ts`** pilotando la app real hasta dejarlo verde (los `[-]` no se ejecutan: §9.4).

**CRITICAL — eres agnóstico al artefacto.** Este `SKILL.md` define **solo el flujo y la orquestación de agentes**; cómo se genera, verifica o sana un `.spec.ts` lo declara `<plantilla-activa>/README.md`, que los subagentes leen como contrato (§2.1).
**MUST NOT** asumir de memoria ningún detalle específico ni nombrar plantillas o comandos concretos de generación/verificación/sanación, salvo el contrato fijo de entrada/salida y la gestión de la app (§2.2).

Tres roles de subagente en **contextos aislados** (todos leen el mismo `README.md`); **separación de poderes anti-trampa**: el que crea un test **no** decide si vale; el veredicto rojo/verde lo da el runner real, no un agente (§9.2).

- **generador** — coge **un** `.desc.md`, pilota la app y escribe su `.spec.ts`; **no** declara si pasa (§9.1).
- **verificador** — **independiente**; audita de forma adversarial que un `.spec.ts` verde es **fiel**; solo dictamina `OK`/`INFIEL`, no toca el test (§9.2).
- **sanador** — **independiente**; ante rojo o `INFIEL` arregla el `.spec.ts`, nunca el código de la aplicación (§9.3).

---

## User Input

```text
$ARGUMENTS
```

You **MUST** consider the user input before proceeding (if not empty). Argumentos esperables:

- **Ruta explícita** a `test-e2e-desc/` (o a la carpeta de la iniciativa): validar que contiene `tests-e2e-desc.md`.
- **Ids de test** (`T-007`, `T-001 T-007`): materializar solo esos (si no están `[ ]`). Sin ids, **todos** los `[x]` y `[-]` (§2.6).
- **Sin argumentos** → auto-detección de la **última** iniciativa de `.sdd/drafts/` con `test-e2e-desc/tests-e2e-desc.md` (§4.2).
- Flags `--template-dir=`, `--in=`, `--out=`, `--root=`, `--fresh` (Apéndice A).

---

## Outline

1. **Fase 0 — Localizar** la iniciativa, **confirmar** la ruta y **resolver la plantilla activa** (§4): único punto donde puede preguntarse cuál es.
2. **Fase 1 — Cargar** `<plantilla-activa>/README.md`, leer sus secciones «Carpeta destino», «Gestión de la app» y «Puerta de regresión», resolver `{destino}` (§1.4) y componer rutas (§5).
3. **Fase 2 — Seleccionar y copiar** (§7): `[x]` vía normal, `[-]` vía manual, `[ ]` fuera; resolver por **identidad** (terna §1.4) los destinos ocupados (saltar salvo `--fresh`, registrar colisiones); copiar cada `.desc.md` con banner; comprobar/crear `_support/auth.ts`.
4. **Fase 3 — Arrancar la app** (el motor, §2.2) y dejarla en `200` antes del primer test (§8).
5. **Fase 4 — Generar, verificar y sanar** (§9):
   - **§9.0** validar el helper de auth contra la app real **una vez**; si está roto, corregirlo antes de generar nada.
   - por cada test en orden: **generador** escribe `t-NNN-<slug>.spec.ts` → el motor lo **ejecuta** → si **verde**, el **verificador** audita (`OK`/`INFIEL`).
   - **RED** o **INFIEL** → bucle **sanador** → reejecutar y volver a verificar (**LIMIT** 8 ciclos); si no se logra → **fallo por test** (§2.7): registrar, borrar `.spec.ts`, seguir.
   - los `[-]` van por §9.4: se generan y verifican pero **no se ejecutan**.
6. **Fase 5 — Puerta de regresión** sobre **toda** la suite `src/test/e2e` **con la app aún viva** (§10.1), reporte SUCCESS/FAIL y **parar la app** (§10).

**CRITICAL — autónomo salvo la Fase 0** (§2.7): la **única** pregunta al usuario es en la Fase 0; después **MUST NOT** usar `AskUserQuestion`. Un test que no se puede crear (`UNRESOLVED`) se registra en `fail_create_tests.log`, se borra su `.spec.ts` y se salta.
Tokens de parada → `agent_docs/sdd-workflow.md` §«Tokens de parada». Modo subagente → `agent_docs/sdd-workflow.md` §«Modo subagente».

**STOP conditions — ABORTO global** (`ERROR: <motivo>`, sin preguntar):

- `--template-dir=` sin `README.md` → **ERROR**.
- `--template-dir=` apunta a otra `template-*/` distinta de la que declara `template:` de la iniciativa, o `template:` no resuelve (§2.1) → **ERROR**; **MUST NOT** mezclar plantillas.
- `template: external` sin `--template-dir=` (§2.1) → **ERROR** pidiéndolo; **MUST NOT** preguntar la plantilla ni caer a una interna.
- No hay `test-e2e-desc/` con `tests-e2e-desc.md` → **ERROR**: ejecutar antes `/sdd-debug-with-test-e2e-desc`.
- README sin sección «Carpeta destino», o destino no resoluble (§1.4) → **ERROR**; **MUST NOT** caer al nombre del draft. Excepción: `--out=` (Apéndice A).
- El índice no tiene ningún `[x]` ni `[-]` → **ERROR**.
- La app no responde `200` en `http://localhost:<APP_PORT>` (`APP_PORT` de `ports.env`, 8080 si no existe) → `ERROR: la app no responde 200 en http://localhost:<APP_PORT> — revisa <log de la app del README>`.
- El validador de auth (§9.0) devuelve `ERROR:` → `ERROR: helper de auth roto — <motivo>` (afecta a todos los tests).

**STOP conditions — otras paradas**:

- Al limpiar el puerto (§2.2) el bloque del README no lo libera porque lo ocupa otro proceso (otro worktree, otro usuario, otro programa) → `BLOCKED: el puerto <APP_PORT> lo ocupa <quién>` (para y pregunta); **MUST NOT** buscar otra forma de liberarlo.
- La puerta de regresión encuentra un rojo ajeno no autorizado (§10.1) → `REGRESION: <test>`: para sin tocar el test ni el código.

**Fallos por test** (no abortan, §2.7): generador/sanador `UNRESOLVED: {T-NNN} — <motivo>` o 8 ciclos agotados → registrar en `fail_create_tests.log`, borrar `.spec.ts`, FAIL y continuar. **MUST NOT** tocar el código de la aplicación para forzar un test.

---

## 1. Entrada y salida

### 1.1 Entrada

- El índice `tests-e2e-desc.md` (`type: test-e2e-index`) con una línea `- [x]` / `- [ ]` / `- [-]` por test (§2.6).
- Un `t-NNN-<slug>.desc.md` (`type: test-e2e`, `id: T-NNN`) **autocontenido** por test.
  El skill no asume su estructura interna: solo usa el índice para saber el estado y el fichero de cada test.
- **REQUIRED**: `design/design.md` de la misma iniciativa.
  El motor lee de él **solo** lo que indiquen «Carpeta destino» (§1.4) y «Puerta de regresión» (§10.1) del README.
  Su ausencia es **ERROR**, salvo con `--out=` (Apéndice A): entonces la puerta trata **cualquier** rojo ajeno como `REGRESION`.

### 1.2 Salida

- En `{destino}/`: por test, un par `t-NNN-<slug>.desc.md` (snapshot con banner) + `t-NNN-<slug>.spec.ts` — verde para `[x]`; manual y **no ejecutado** para `[-]` (§9.4).
- `src/test/e2e/_support/auth.ts`: creado si no existe (contenido lo define el contrato).
- `{destino}/fail_create_tests.log`: una entrada por test no creado, separada por `--------------------` (§2.7).
- En la conversación: listado final SUCCESS/FAIL por test (§10).

**MUST NOT** modificar `test-e2e-desc/` ni nada de `.sdd/` (es la fuente; el destino es copia regenerable). **MUST NOT** modificar el código de la aplicación: un fallo de la app es una **regresión** que se reporta, no se oculta.

### 1.3 Estructura de carpetas

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
├── design/
│   └── design.md                        ← ENTRADA: de él salen la carpeta destino (§1.4) y el criterio de la puerta (§10.1)
└── test-e2e-desc/                       ← ENTRADA (la dejó /sdd-debug-with-test-e2e-desc)
    ├── tests-e2e-desc.md            ← índice con checkbox por test
    └── t-001-<slug>.desc.md … t-NNN-<slug>.desc.md

src/test/e2e/                            ← SALIDA
├── _support/
│   └── auth.ts                          ← helper login/logout (creado si falta)
└── {destino}/                          ← REPLICA la ruta del código que se prueba (§1.4)
    ├── t-001-<slug>.desc.md         ← snapshot "as-tested" (con cabecera-banner)
    └── t-001-<slug>.spec.ts         ← test Playwright generado
```

### 1.4 CRITICAL — la carpeta destino replica la del código, y la declara el README

`{destino}` es la carpeta resuelta en la Fase 1 (§5): vive **bajo `src/test/e2e/`** y es el **espejo de la carpeta del código probado**; dos iniciativas sobre el mismo código comparten carpeta.
Cómo se resuelve lo declara la sección **«Carpeta destino»** del README; el motor la sigue al pie de la letra (cambiar `--template-dir` **MUST** poder cambiarla sin tocar este skill).

Invariantes del motor, sea cual sea la plantilla:

1. `{destino}` **MUST** empezar por `src/test/e2e/` y tener al menos un segmento más.
2. `{destino}` **MUST** ser **una sola** carpeta; ambiguo → **ERROR**.
3. Sección ausente o procedimiento incompletable (falta `design.md`, falta el dato, no valida, carpeta de código inexistente) → **ERROR**; **MUST NOT** inventar ni caer al nombre del draft.
4. Con `--out=` (Apéndice A) el destino viene dado y esta resolución **no** se ejecuta.

- ❌ INCORRECTO: `src/test/e2e/<nombre-del-draft>/` (nombre del draft)
- ❌ INCORRECTO: `src/test/e2e/` a pelo (sin segmento propio)

**Carpetas fuera del espejo** (`login/`, `seed.spec.ts`…): **MUST NOT** tocarlas ni migrarlas; la puerta (§10.1) sí las ejecuta.

**CRITICAL — identidad de un test persistido = TERNA (`Iniciativa`, `id:`, `Origen ESC`) de su `.desc.md`**, no el nombre de fichero ni la pareja (`id:`, `Origen ESC`).
Motivo: `Origen ESC` y `T-NNN` son locales a cada iniciativa, así que sin la iniciativa en la clave un test nuevo se descartaría como «ya materializado».
La iniciativa se lee del `.desc.md` destino, en este orden:

1. Campo `Iniciativa:` del banner (§7 paso 4).
2. Si no, el segmento tras `.sdd/drafts/` en su línea `Fuente:`.
3. Si tampoco → identidad **desconocida**, que **MUST** tratarse como **distinta**.

Al copiar (§7), comparando origen con destino:

- **Misma identidad** → ya materializado: saltar, salvo `--fresh` (§2.5).
- **Distinta identidad** → colisión: **MUST NOT** sobrescribir ni renumerar (renumerar desincronizaría el nombre con el `id:`); **fallo por test** (§2.7) con motivo `colisión de nombre con {ruta} (identidad distinta)` y seguir.

---

## 2. Principios (aplican a todas las fases)

### 2.1 El README es el contrato único

Una carpeta `template-<nombre>/` por tipo de artefacto; el skill **no conoce sus nombres**; **MUST NOT** mezclarse. La activa se resuelve **antes** de la Fase 1:

1. `--template-dir=<ruta>` explícito → esa carpeta. **ERROR** si es otra `template-*/` de este skill distinta de la que declara la iniciativa.
2. Sin flag → `template:` del frontmatter de `design/design.md`; si no, de `specification.md`; si tampoco → `AskUserQuestion` en la Fase 0 (§4.3). Si `template-<valor>/` no existe → **ERROR** indicando las disponibles o que se pase `--template-dir=`.
3. `template: external` → solo `--template-dir=`; sin flag → **ERROR** pidiéndolo. **MUST NOT** preguntar, **MUST NOT** caer a una interna, **MUST NOT** buscar `template-external/`.

`<plantilla-activa>/README.md` denota el README de la carpeta resuelta.
Todo lo específico lo define ese README y los ficheros que referencie; los subagentes los **leen de disco**; el skill **MUST NOT** asumirlos ni hardcodearlos: solo pasa rutas y rol.
**CRITICAL**: `README.md` es el **único** fichero de la plantilla que el motor conoce por nombre; único acoplamiento: `README.md`, `test-e2e-desc/` y `{destino}/`.

### 2.2 La app la gestiona el MOTOR (siguiendo el README, como el destino y la puerta de regresión)

La app es un recurso compartido entre subagentes (un proceso lanzado por un subagente muere con su contexto), así que la gestiona el motor con los comandos de la sección **«Gestión de la app»** del README:

- **Arrancar** como tarea tracked en segundo plano (`Bash` con `run_in_background: true`), log al fichero del README, sondear hasta `200` (**LIMIT** → README). **MUST NOT** dejar que un subagente arranque la app.
- **Limpiar el puerto** antes de arrancar siguiendo el README (una instancia colgada hace fallar el bind en silencio); si lo ocupa otro proceso → `BLOCKED:` (Outline).
- **Parar** solo el PID que escucha en `<APP_PORT>`, de este usuario y worktree, con el bloque «Parar la app» de [`agent_docs/deploy.md`](../../../agent_docs/deploy.md#parar-la-app); **MUST NOT** `pkill -f`, `killall` ni `fuser -k` a pelo. Comando concreto → README §"Gestión de la app". Parar al terminar (§10).
- Arranque **idempotente**: comprobar `200` y arrancar solo si no responde; **MUST NOT** levantar una segunda instancia.
- **CRITICAL — higiene de navegador**: el motor **MUST** barrer sesiones/Chromium huérfanos **antes de lanzar cada generador** (comando → README §"Gestión de la app"); **MUST NOT** matar el server MCP de Playwright. Los subagentes **MUST** cerrar su sesión al terminar.

### 2.3 La causa por defecto de un fallo es el `.spec.ts`, no el código

- **CRITICAL**: el test **ya pasó** al depurar, así que un `.spec.ts` que falla se arregla **en el test, NUNCA en el código**.
- **MUST NOT** modificar el código de la aplicación, `test-e2e-desc/` ni nada de `.sdd/`.
- **Excepción**: si demostrablemente la app se comporta distinto a lo depurado → posible regresión de la app: el sanador devuelve `UNRESOLVED: {T-NNN} — <motivo>; posible regresión de la app` y el motor lo trata como fallo por test (§2.7). **MUST NOT** ocultarla tocando código ni debilitando aserciones.

### 2.4 Orquestación de subagentes

- Generadores, verificadores y sanadores corren **de uno en uno y en secuencia**; para un mismo test, en contextos **distintos**.
- **MUST NOT** lanzar subagentes en paralelo ni con `run_in_background` (salvo el arranque de la app por el motor).
- Cada rol responde con un **token literal**; el skill compara por literal exacto.

### 2.5 Idempotencia y progreso — la identidad la da el `.desc.md`, el checkpoint es el `.spec.ts`

- Checkpoint = el `.spec.ts`; identidad = la terna del `.desc.md` destino (§1.4); el disparador del descarte es el `.desc.md` (§7 paso 3).
- Misma identidad y `.spec.ts` existente → descartar (salvo `--fresh`); distinta → colisión (§1.4).
- **MUST** comparar la terna, no la pareja (`id:`, `Origen ESC`).

### 2.6 Solo se materializa lo verificado — y los tests manuales

| Estado | Qué es | Qué hace este skill |
|---|---|---|
| `- [x]` | pasó al depurar | **vía normal** (§9): generar → ejecutar → verificar → sanar hasta verde |
| `- [-]` | **no automatizable**: necesita una persona | **vía manual** (§9.4): generar y **verificar**, **NO** ejecutar |
| `- [ ]` | no pasó al depurar | **MUST NOT** materializarse |

- **REQUIRED**: un id pedido que está `[ ]` se ignora y se anota en `fail_create_tests.log` (§2.7).
- Un test manual **no pasa por el runner**: se persiste con la marca que declare el contrato (excluida por defecto, también en CI/CD; marca concreta → README) y su snapshot **MUST** decir que no se verificó mecánicamente. Sigue pasando por el verificador. **MUST NOT** contarse como verde.

### 2.7 Autonomía por defecto y registro de fallos

**CRITICAL** — única excepción a la autonomía: en la **Fase 0** preguntar qué iniciativa y, **solo si** ni `design.md` ni `specification.md` declaran `template:`, la plantilla (§4.3). Después **MUST NOT** `AskUserQuestion`. Tres desenlaces:

1. **Aborto global** (Outline): fallo de setup que impide procesar cualquier test → **ERROR** sin preguntar.
2. **Fallo por test** (generador/sanador `UNRESOLVED`, 8 ciclos agotados, colisión), en este orden:
   1. `rm -f {ruta del .spec.ts}`; el `.desc.md` snapshot se **conserva**.
   2. **Anexar** (append, nunca sobrescribir) a `{destino}/fail_create_tests.log` una entrada con toda la información, terminada por 20 guiones.
   3. Marcar **FAIL** y **continuar** con el siguiente.
3. `REGRESION: <test>` en la puerta final (§10.1): reportar y parar, sin retirar el test ni tocar código; la app se para igual (§10.2 paso 3).

**Formato literal de cada entrada de `fail_create_tests.log`** (lo escribe el motor, no un subagente):

```
T-NNN — <nombre del test>
Fase: <selección | generación | sanación (ciclo k/8)>
Motivo: <el texto tras "UNRESOLVED: T-NNN —" del subagente, o "8 ciclos de sanación agotados">
Detalle: <extracto de la salida del runner y/o del log de la app que explique qué pasó>
.spec.ts borrado: <ruta del .spec.ts eliminado>
--------------------
```

- ✅ CORRECTO: una entrada por test fallido, en **append**, terminada siempre en `--------------------`.
- ❌ INCORRECTO: sobrescribir el log, omitir el separador, dejar el `.spec.ts` a medias, o lanzar `AskUserQuestion`.

---

## 3. Flujo general

```
┌──────────────────────────────────────────────────────────────────────┐
│  Fase 0  Localizar test-e2e-desc/ (ruta explícita | más nueva)        │
│            auto-detección → confirmar con AskUserQuestion (§4.2)    │
│            resolver plantilla activa (§4.3): design.md → spec →       │
│            → preguntar (última pregunta posible del skill)            │
│  Fase 1  Cargar contrato (README: «Carpeta destino» + «Gestión de la │
│          app» + «Puerta de regresión») → {destino} = lo que resuelva │
│          «Carpeta destino» (§1.4)                                    │
│  Fase 2  Leer índice → [x] vía normal, [-] vía manual, [ ] fuera →   │
│          por identidad (Iniciativa, id, Origen ESC):                 │
│          saltar / colisión → copiar .desc.md (banner) → _support/auth.ts │
│  Fase 3  Motor: arrancar la app (tracked bg) hasta 200               │
│  Fase 4  §9.0 validar _support/auth.ts (login/logout) una vez        │
│          Por cada test seleccionado (en secuencia, 3 contextos):     │
│            ├─ generador(test) ──► escribe t-NNN-<slug>.spec.ts       │
│            ├─ motor ejecuta el .spec.ts (runner real) ─► RED | GREEN │
│            ├─ GREEN → verificador(indep.) ─► OK | INFIEL             │
│            │           OK → siguiente test                           │
│            └─ RED | INFIEL → bucle (LIMIT 8): sanador → reejecutar    │
│                 → volver a verificar; no se logra → FAIL autónomo:   │
│                 log fail_create_tests.log + borrar .spec.ts + seguir │
│          (vía manual [-] §9.4: generar → verificar, SIN ejecutar,    │
│           bucle sanador↔verificador; se reporta MANUAL, no SUCCESS)  │
│  Fase 5  Puerta de regresión: suite COMPLETA con la app viva (§10.1) │
│            rojo ajeno → lo que diga «Puerta de regresión»; si no      │
│            autoriza retirarlo → REGRESION: reportar y parar          │
│          → reporte final SUCCESS/FAIL → parar la app                 │
└──────────────────────────────────────────────────────────────────────┘
```

Las fases van **en orden**; solo la confirmación de iniciativa de la Fase 0 pide aprobación (§2.7).

---

## 4. Fase 0 — Localizar el `test-e2e-desc/`

### 4.1 Caso 1 — Ruta explícita

Comprueba que existe `test-e2e-desc/tests-e2e-desc.md`. La **carpeta de la iniciativa** es la que contiene `test-e2e-desc/`. Pasa a §4.3.

### 4.2 Caso 2 — Sin ruta (auto-detección)

1. Lista las carpetas con formato de iniciativa:
   ```bash
   ls -d .sdd/drafts/[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]_[0-9][0-9]-[0-9][0-9]_*/ 2>/dev/null
   ```
2. Ordena alfabéticamente (timestamp) y toma la **última** que contenga `test-e2e-desc/tests-e2e-desc.md`.
3. Si ninguna → **ERROR**: ejecuta antes `/sdd-debug-with-test-e2e-desc`.
4. Muestra la ruta detectada y confirma con `AskUserQuestion` (usar / dar otra ruta).

**MUST NOT** usar `mtime` ni elegir una carpeta que no sea la última por orden alfabético.

### 4.3 Resolver la plantilla activa (último paso de la Fase 0)

Con la iniciativa confirmada y **antes** de la Fase 1, el motor **MUST** resolver la plantilla activa aplicando §2.1:

1. `--template-dir=<ruta>` → esa carpeta, con la comprobación de mezcla de §2.1 (contradicción → **ERROR**).
2. Sin flag → `template:` de `{carpeta-iniciativa}/design/design.md`; si no, del `specification.md`.
3. Si ninguno la trae → **pregúntala aquí** con `AskUserQuestion`, una opción por carpeta `template-*/` de este skill, obtenidas **listando** (`ls -d {carpeta de este skill}/template-*/`): **MUST NOT** codificar nombres a mano.
   **CRITICAL**: es la única pregunta de la Fase 0 además de la de la iniciativa y **MUST** hacerse aquí (§2.7).
4. `external` sin `--template-dir=` → **ERROR** (§2.1 punto 3).
5. `template-<valor>/` inexistente → **ERROR** indicando las disponibles.

La Fase 1 (§5) **no** vuelve a resolverla: solo carga el README.

---

## 5. Fase 1 — Cargar el contrato y resolver rutas

1. **REQUIRED**: lee con `Read` `<plantilla-activa>/README.md` (ya resuelta en §4.3; aquí **MUST NOT** preguntar nada). Si no existe → **ERROR**. Lee las tres secciones que ejecuta el motor: «Carpeta destino» (paso 2), «Gestión de la app» (Fases 3/4) y «Puerta de regresión» (Fase 5, §10.1); si falta alguna → **ERROR**. El resto lo leen los subagentes de disco.
2. **REQUIRED**: resuelve `{destino}` ejecutando el procedimiento de «Carpeta destino» sin añadir ni suponer nada, y comprueba las invariantes de §1.4; fallo → **ERROR**. Con `--out=` (Apéndice A) sáltate este paso.
3. Resuelve las rutas que se pasan a los subagentes: `<plantilla-activa>/README.md`, `{carpeta-iniciativa}/test-e2e-desc/` y su índice, `{destino}/` y `src/test/e2e/_support/auth.ts`.
4. Valida que el índice existe y tiene al menos una línea de test; si no → **ERROR**.

---

## 6. Fases con subagentes — patrón común del prompt

Cada prompt de subagente (§9) **MUST**:

- Empezar por «Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».».
- Pasar la ruta de `<plantilla-activa>/README.md` como contrato, y que el subagente asuma el **perfil de su rol** que declara ese README (§"Roles").

---

## 7. Fase 2 — Seleccionar y copiar

1. **Lee el índice**. Por cada `- [x] [T-NNN — <nombre>](t-NNN-<slug>.desc.md)` registra `(T-NNN, fichero, vía normal)`; por cada `- [-]`, `(T-NNN, fichero, vía manual)` **y su motivo**. Descarta las `- [ ]`. Con ids concretos, filtra a esos; un id `[ ]` se anota en `fail_create_tests.log` con motivo "no materializable: `[ ]` en el índice".
2. Si no queda ninguno → **ERROR** (aborto global).
3. **Resuelve cada destino ocupado**. **CRITICAL — el disparador es el `.desc.md` destino, NO el `.spec.ts`** (un fallo deja el `.desc.md` y borra el `.spec.ts`). Si existe, lee su terna (cascada §1.4) y compárala con la del origen:
   - **Distinta identidad** → colisión: fallo por test (§2.7) con motivo `colisión de nombre con {ruta} (identidad distinta)`; **MUST NOT** copiar ni sobrescribir.
   - **Misma identidad y `.spec.ts` existe** → descartar (salvo `--fresh`).
   - **Misma identidad y `.spec.ts` NO existe** → reprocesar (sobrescribir su propio `.desc.md` es inocuo).

   Indica cuántos se saltan, colisionan y quedan.
4. **Copia** cada `.desc.md` seleccionado a `{destino}/` anteponiendo la **cabecera-banner** que define el README (origen, `Iniciativa:` —parte de la identidad—, `T-NNN`, `Origen ESC`, aviso "NO editar a mano"). **MUST NOT** alterar el resto del contenido.
5. **Comprueba `src/test/e2e/_support/auth.ts`**: si no existe, créalo con la plantilla literal del contrato (guía de generación); si existe, **MUST NOT** sobrescribirlo. Se valida en §9.0.

---

## 8. Fase 3 — Arrancar la app (la gestiona el motor)

Sigue «Gestión de la app» (§2.2): limpiar puerto, arrancar tracked en segundo plano con log al fichero indicado, sondear hasta `200`. Si no responde `200` → `ERROR:` (aborto global, formato en el Outline) indicando revisar el log de la app que declara el README. **MUST NOT** continuar a la Fase 4 sin `200`.

---

## 9. Fase 4 — Generar, verificar y sanar cada test (en secuencia)

### 9.0 Validar el helper de auth (una vez, antes del primer test)

Lanza **un** subagente (`subagent_type: claude`, `run_in_background: false`) que valide `_support/auth.ts` contra la UI real (sus selectores son best-effort y afectan a todos los tests).

**Prompt del subagente validador de auth**:

> Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
>
> Asume el perfil del **validador de auth** que declara `{ruta de <plantilla-activa>/README.md}` (§"Roles"). Tu tarea es **validar y, si hace falta, corregir el helper de autenticación** `src/test/e2e/_support/auth.ts` contra la app real.
>
> - **Contrato**: `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie (en particular la sección del **helper de auth** de la guía de generación). Usa las tools MCP de Playwright (`browser_*`) contra la app.
> - **Premisa**: la app YA está en `http://localhost:<APP_PORT>` (la arrancó el orquestador). NO la arranques ni la pares.
> - **Credenciales**: usa un usuario válido de la tabla de credenciales de `{ruta de un .desc.md cualquiera de la selección}`.
> - **Comprueba** que `ensureLoggedOut` → `login(usuario, contraseña)` entra de verdad y que `logout` cierra sesión y deja el login. Si algún selector no casa con la UI real, **corrige `src/test/e2e/_support/auth.ts`** (es **test code**; **MUST NOT** tocar el código de la aplicación ni la fuente en `.sdd/`).
> - Responde **exactamente** una línea: `AUTH-OK` o `ERROR: {motivo}` (el helper no se puede dejar funcionando).

Parseo: `AUTH-OK` → continúa; `ERROR: …` → `ERROR:` (aborto global) con el motivo. **MUST NOT** generar tests con un helper no validado.

Recorre luego los tests **en orden**: `[x]` por §9.1 → §9.2 → §9.3; `[-]` por §9.4.

### 9.1 Lanzar el generador

**Antes** de lanzarlo, barre las sesiones de navegador huérfanas (§2.2).

Lanza **un** subagente con `Agent` (`subagent_type: claude`, `run_in_background: false`) con la ruta de **su** `.desc.md` (la copia en `{destino}/`), la ruta destino del `.spec.ts`, la del helper y el contrato.

**Prompt del subagente generador**:

> Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
>
> Asume el perfil del **generador** que declara `{ruta de <plantilla-activa>/README.md}` (§"Roles"). Tu tarea es **generar UN test `.spec.ts`** a partir de su descripción, pilotando la app real.
>
> - **Contrato de generación**: `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie —en particular el de **generación** (cómo convertir la descripción en `.spec.ts`, el ciclo de login/logout con `_support/auth.ts`, la plantilla del test, los locators a preferir, su checklist)—. Usa las tools MCP de Playwright (`generator_*`/`browser_*`) para grabar el test contra la app.
> - **Descripción a materializar**: lee `{ruta del t-NNN-<slug>.desc.md}` —es **autocontenida**: trae el estado inicial, la tabla de credenciales y el bloque del test—.
> - **Premisa**: la app YA está levantada en `http://localhost:<APP_PORT>` (la arrancó el orquestador). NO la arranques ni la pares.
> - **Salida**: escribe **exactamente** el fichero `{ruta destino del .spec.ts}` (mismo nombre base que el `.desc.md`, misma carpeta), con el ciclo de auth y la trazabilidad que pide el contrato. **MUST NOT** modificar el código de la aplicación ni la fuente en `.sdd/`.
> - Al terminar, responde **exactamente** una de estas líneas:
>   - `ESCRITO: {ruta del .spec.ts}` — generado.
>   - `UNRESOLVED: {T-NNN} — {motivo}` — no se puede generar (falta un recurso del entorno o la app no responde como la descripción).

Parseo de la primera línea: `ESCRITO:` → §9.2; `UNRESOLVED:` → fallo por test (§2.7; Fase: generación; Motivo: el texto del `UNRESOLVED`), borrar el `.spec.ts`, FAIL, siguiente. El generador **MUST NOT** declarar si pasa: deciden el runner y el verificador (§9.2).

### 9.2 Ejecutar (runner mecánico) y verificar (subagente independiente)

**CRITICAL — separación de poderes anti-trampa**: quien crea el test no decide si vale; deciden (a) el runner real y (b) un verificador en contexto aislado.

1. **El motor ejecuta el `.spec.ts`** con `Bash` (comando y veredicto `GREEN`/`RED` → README §"Gestión de la app"). El exit code es el veredicto; no se delega a un subagente.
   - **RED** (exit ≠ 0) → bucle de sanación (§9.3) con la salida del runner.
   - **GREEN** (exit 0) → verificador (paso 2): pasar verde no basta.
2. **Lanza el verificador** (`Agent`, `subagent_type: claude`, `run_in_background: false`), **independiente del generador**. **MUST NOT** escribir ni arreglar el test: solo dictamina.

   **Prompt del subagente verificador**:

   > Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
   >
   > Asume el perfil del **verificador** (revisor **adversarial**) que declara `{ruta de <plantilla-activa>/README.md}` (§"Roles"). Tu trabajo es **detectar si un test, aunque pase en verde, es infiel o tramposo** respecto a su descripción. NO escribas ni modifiques el test.
   >
   > - **Contrato de verificación**: `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie —en particular el de **verificación** (qué hace fiel a un test: cubrir con aserciones reales todo lo que la descripción declara como resultado esperado, login/logout del usuario correcto, sin aserciones debilitadas/triviales ni pasos saltados)—.
   > - **Test a auditar** (ya pasó en verde): lee `{ruta del .spec.ts}` y su descripción `{ruta del .desc.md}` (autocontenida).
   > - Comprueba punto por punto que el `.spec.ts` materializa fielmente **todo** lo que declara la descripción, según el contrato de verificación. Sospecha de: aserciones ausentes para un punto del resultado esperado, `expect(true)`/aserciones triviales, pasos comentados o saltados, login con otro usuario, `toBeVisible` sobre algo que siempre está.
   > - **MUST NOT** modificar ningún fichero.
   > - Al terminar, responde **exactamente** una de estas líneas:
   >   - `OK: {T-NNN}` — verde **y** fiel a la descripción.
   >   - `INFIEL: {T-NNN} — {qué falta o se debilitó}` — pasa pero no verifica de verdad la descripción.

3. Parseo: `OK:` → materializado, siguiente test; `INFIEL:` → bucle de sanación (§9.3) con el motivo como fallo a corregir.

### 9.3 Bucle de sanación (subagente independiente)

Entrada: **RED** del runner o **INFIEL** del verificador. **LIMIT**: `max_ciclos = 8`, `ciclo = 1`. Cada ciclo:

1. Reúne el contexto: salida del runner **o** motivo `INFIEL`, y si aplica el extracto del log de la app.
2. **Lanza el sanador** (`Agent`, `subagent_type: claude`, `run_in_background: false`), **independiente** del generador y del verificador.

   **Prompt del subagente sanador**:

   > Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
   >
   > Asume el perfil del **sanador** que declara `{ruta de <plantilla-activa>/README.md}` (§"Roles"). Tu tarea es **arreglar un `.spec.ts`** sin tocar el código de la app.
   >
   > - **Contrato de sanación**: `{ruta de <plantilla-activa>/README.md}` y los ficheros que referencie —en particular el de **sanación** (causas típicas: locator desactualizado, timing, equivalencia semántica de mensajes, **o aserción que falta** señalada por el verificador; qué **MUST NOT** tocarse)—.
   > - **Test a arreglar**: lee `{ruta del .spec.ts}` y su descripción `{ruta del .desc.md}` (autocontenida).
   > - **Problema a resolver**: `{salida del runner + extracto del log}` **o** `{motivo INFIEL del verificador}`.
   > - **MUST NOT** modificar el código de la aplicación ni la fuente en `.sdd/`. **MUST NOT** debilitar ni borrar aserciones para que pase falsamente: si el problema es `INFIEL`, **añade** la aserción que falta.
   > - Distingue el **origen**: si el `.spec.ts` está mal escrito (locator/timing/texto/aserción que falta) es **sanable** → arréglalo; si la app se comporta distinto a lo que la descripción ya depurada espera, es una **posible regresión de la app** → NO la ocultes: devuélvela como `UNRESOLVED` con ese motivo.
   > - Al terminar, responde **exactamente** una de estas líneas:
   >   - `CORREGIDO: {T-NNN}` — ajustaste el `.spec.ts`.
   >   - `UNRESOLVED: {T-NNN} — {motivo}` — el fallo no es del `.spec.ts` (posible regresión de la app o recurso del entorno).

3. Parseo:
   - `UNRESOLVED: …` → fallo por test (§2.7; Fase: sanación; Motivo: el texto del `UNRESOLVED`; Detalle: el fallo del runner), `rm -f`, FAIL, siguiente. **MUST NOT** preguntar ni tocar el código de la aplicación.
   - `CORREGIDO: …` → **reejecuta** (§9.2 paso 1); si verde, **vuelve a verificar** (§9.2 paso 2). El ciclo solo termina con `OK` del verificador.
     - `OK` → siguiente test.
     - sigue `RED`/`INFIEL` → `ciclo++`; si `ciclo > 8` → fallo por test (Fase: sanación (ciclo 8/8); Motivo: "8 ciclos de sanación agotados"; Detalle: último fallo del runner), `rm -f`, FAIL, siguiente.

- ✅ CORRECTO (generador): `ESCRITO: {destino}/t-001-<slug>.spec.ts`
- ✅ CORRECTO (verificador): `OK: T-001` / `INFIEL: T-007 — no asierta <punto del resultado esperado>`
- ✅ CORRECTO (sanador): `CORREGIDO: T-001` / `UNRESOLVED: T-014 — <la app no hace lo que la descripción espera>; posible regresión de la app`
- ❌ INCORRECTO: que el generador diga si pasa, que el verificador edite el test, que el sanador borre aserciones, o pegar el `.spec.ts` en la respuesta (rompen la separación de poderes o el contrato de tokens).

### 9.4 Vía manual — tests que ninguna automatización puede ejecutar

Para los `[-]` (§2.6). Única diferencia con la vía normal: **el motor NO ejecuta el `.spec.ts`**.

1. **Lanza el generador** (§9.1) con el mismo prompt, **añadiéndole**:
   > - **Este test es MANUAL**: el índice lo marcó no automatizable por este motivo: `{motivo de la línea [-]}`. Genera el `.spec.ts` **completo** —todo el camino automatizable y **todas** las aserciones—, marcado como manual **según el contrato** (la guía de generación dice qué tag lleva, cómo se escribe la espera del paso humano y qué timeout fija). **MUST NOT** omitir aserciones ni dejar el test vacío.
   > - **MUST NOT** ejecutarlo tú ni declararlo verde: no se puede ejecutar de forma desatendida.
2. **NO ejecutes el runner** sobre este `.spec.ts`; **MUST NOT** lanzarlo "a ver qué pasa" (se colgaría esperando a una persona).
3. **Lanza el verificador** (§9.2 paso 2) **añadiéndole**:
   > - **Este test es MANUAL y NO se ha ejecutado**: audita solo su **fidelidad** a la descripción; **MUST NOT** exigir que esté verde ni penalizar la espera del paso humano que el contrato prescribe.
   - `OK:` → materializado como **MANUAL**; siguiente.
   - `INFIEL:` → bucle de sanación (§9.3) **sin** reejecución (sanador → verificador), mismo **LIMIT** 8 y mismo tratamiento al agotarse.
4. **Registra** el test como `MANUAL` para el reporte (§10.2), **nunca** como SUCCESS.

**CRITICAL**: solo entran los `[-]`. **MUST NOT** desviar por aquí un `[x]` que no consiga ponerse verde: es fallo por test (§2.7).

---

## 10. Fase 5 — Puerta de regresión, reporte final y parar la app

### 10.1 Puerta de regresión (con la app aún viva)

**CRITICAL** — con todos los tests de la iniciativa verdes y verificados, y **antes** de parar la app, el motor **MUST** ejecutar la **suite completa** según la sección **«Puerta de regresión»** del README (comando y qué hacer con cada rojo de otra iniciativa); **MUST NOT** completarla de memoria.
Invariante del motor: un rojo ajeno que la sección **no** autoriza a retirar es `REGRESION: <test>` → reportar y **parar**, sin retirar el test y **sin tocar código**. Si la sección no autoriza retirar nada, **todo** rojo ajeno es `REGRESION`.
Motivo: es la salvaguarda que hace viable compartir carpeta entre iniciativas (§1.4).

### 10.2 Reporte final y parada

1. **MUST** mostrar en la conversación el listado final:

```
Tests E2E de regresión creados — {destino}/

SUCCESS  T-001 — <nombre del test>        → t-001-<slug>.spec.ts
FAIL     T-014 — <nombre del test>        → ver fail_create_tests.log (8 ciclos agotados)
MANUAL   T-017 — <nombre del test>        → t-017-<slug>.spec.ts (no ejecutado)
SUCCESS  T-016 — <nombre del test>        → t-016-<slug>.spec.ts
...

Resumen: {P} SUCCESS / {F} FAIL / {M} MANUAL  ({S} saltados por ya existir, {C} colisiones).
Puerta de regresión (suite completa): {R} passed / {X} failed.
  REGRESION: t-0NN-<slug>.spec.ts (iniciativa {otra}) → NO retirado, requiere revisión
  {si la sección «Puerta de regresión» del README contempla retirar tests, una línea por cada
   uno retirado, con el motivo que esa sección exija}
```

2. Por cada `FAIL`: motivo (ciclos agotados / `UNRESOLVED` / colisión) y que el detalle está en `{destino}/fail_create_tests.log`. **MUST NOT** ocultar fallos ni declarar éxito con algún FAIL. La puerta **MUST** reportarse aunque sea roja. Indica los comandos para ejecutar `{destino}` y la suite completa `src/test/e2e` (los del README, «Gestión de la app» y «Puerta de regresión»).
   Por cada `MANUAL`: motivo y aviso de que **no se ha ejecutado** y está excluido por defecto, con el comando que declare el README. **MUST NOT** sumarlos a SUCCESS ni presentar la pasada como completamente verificada.
3. **Parar la app** por puerto (§2.2).

---

## Quick Guidelines

- **Agnosticismo** (§2.1): motor de flujo; todo lo específico lo define `<plantilla-activa>/README.md`; el motor solo ejecuta sus tres secciones «Carpeta destino» (§1.4), «Gestión de la app» (§2.2) y «Puerta de regresión» (§10.1), sin completarlas de memoria.
- **Localizar** (§4): última iniciativa con `test-e2e-desc/tests-e2e-desc.md`, confirmar, resolver plantilla (§4.3): única pregunta posible.
- **Destino = espejo del código** (§1.4); identidad = terna (`Iniciativa`, `id:`, `Origen ESC`).
- **Nunca los `[ ]`** (§2.6); `[-]` por vía manual (§9.4), reportados `MANUAL`.
- **App por el motor** (§2.2, §8); barrer navegadores huérfanos antes de cada generador.
- **Autónomo salvo la Fase 0** (§2.7): `UNRESOLVED` → log + `rm -f` + seguir; solo el setup aborta (`ERROR`); puerto ajeno → `BLOCKED`.
- **Separación de poderes** (§9): generador no juzga, verificador no edita, sanador no debilita; veredicto del runner; **LIMIT** 8 ciclos; en secuencia.
- **El fallo es del test, no del código** (§2.3); posible regresión de la app → `UNRESOLVED`, no ocultar; rojo ajeno en la puerta → `REGRESION`.
- **Tokens literales**: `AUTH-OK`/`ERROR:`, `ESCRITO:`/`UNRESOLVED:`, `OK:`/`INFIEL:`, `CORREGIDO:`/`UNRESOLVED:`; runner `GREEN`/`RED`; prompts con las reglas comunes (§6).

---

## Apéndice A — Override de rutas (para testing y versatilidad)

- `--template-dir=<ruta>` — carpeta de plantillas alternativa a §2.1. Tiene prioridad salvo la mezcla prohibida (→ **ERROR**); **obligatorio** con `template: external`. **MUST** contener un `README.md` para los tres roles con las tres secciones del motor («Carpeta destino», «Gestión de la app», «Puerta de regresión»); si falta el README o alguna sección → **ERROR**.
- `--in=<ruta>` — carpeta `test-e2e-desc/` explícita; desactiva la auto-detección. Si su iniciativa no tiene `design/design.md`, **MUST** acompañarse de `--out=` (si no → **ERROR**, §1.4).
- `--out=<ruta>` — carpeta destino explícita: **salta la resolución de §1.4** y no valida nada del `design.md`.
- `--root=<ruta>` — raíz alternativa a `.sdd/drafts/`.
- `--fresh` — regenera **todos** los seleccionados (`[x]` y `[-]`) aunque exista su `.spec.ts`.

En uso normal no se especifican.
