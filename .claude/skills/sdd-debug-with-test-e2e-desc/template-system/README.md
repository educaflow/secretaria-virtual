# Plantilla de testing E2E — guía e índice

Esta carpeta define **todo lo específico** de ejecutar un `test-e2e-desc.md` contra la aplicación real y corregir el código hasta que pase; el skill `sdd-debug-with-test-e2e-desc` aporta solo el flujo (→ `SKILL.md` §2.1: este `README.md` es el único fichero que conoce por nombre).
Lo leen los tres subagentes, cada uno con su tarea (§2), y el **motor** lee de aquí «Gestión de la app» (§4; → `SKILL.md` §2.2).

> **Contrato fijo (→ `SKILL.md` §1.1):** entrada `implementation/test-e2e-desc.md` (siempre bajo `implementation/`); salida en `{iniciativa}/test-e2e-desc/` y en el árbol del proyecto (`src/main/...`).
> Todo lo demás (descomponer, ejecutar, corregir, gestionar la app) lo define esta plantilla.

---

## 1. Ficheros de esta carpeta de plantillas

| Fichero | Qué define | Quién lo lee |
|---|---|---|
| `README.md` | **Esta guía/índice**: contrato fijo, estructura de entrada/salida, gestión de la app y principios comunes a todos los roles. | Todos los subagentes y el **motor** (la sección «Gestión de la app»). |
| `decomposition.md` | **Cómo descomponer `test-e2e-desc.md`** en un fichero por test: la cabecera común que hace autocontenido a cada uno, las plantillas exactas de `t-NNN-<slug>.desc.md` y del índice `tests-e2e-desc.md`, la numeración y el checklist. | El **descomponedor** (§2.1). |
| `execution.md` | **Cómo ejecutar un test** contra la app: skill de pilotaje, URL base, cómo interpretar los pasos, errores recurrentes a evitar, equivalencia semántica de mensajes, qué recoger al fallar y el formato `SUCCESS`/`FAIL`. | El **ejecutor** (§2.2). |
| `correction.md` | **Cómo corregir el código** para que un test pase: localizar la causa, decidir y cargar los skills de dominio, delegar en `developer-code-implementer`, qué **MUST NOT** tocarse (error de **diseño** vs recurso del **entorno**) el formato `CORREGIDO`/`DESIGN-ERROR`/`BLOCKED`/`STOP-LIMIT` y la traducción de los estados de `developer-code-implementer`. | El **corrector** (§2.3). |

---

## 2. Tareas de los tres subagentes

Todos reciben este `README.md` más **su** entrada propia, y cada uno lee un subconjunto distinto de los ficheros de esta carpeta.

> **Común a los tres:** Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes». Además:
> - seguir desde este `README.md` solo a los ficheros que su tarea necesite;
> - **MUST NOT** copiar ningún bloque explicativo de la plantilla (este README incluido) a los ficheros de salida.

| Rol | Qué hace | Entrada propia | Lee de esta plantilla | Resultado |
|---|---|---|---|---|
| **descomponedor** (§2.1) | **Lee `test-e2e-desc.md` y escribe los ficheros de test** | la ruta del `test-e2e-desc.md` | `decomposition.md` | `{iniciativa}/test-e2e-desc/` con el índice y un fichero por test |
| **ejecutor** (§2.2) | **Pilota un test** en el navegador | la ruta de **un** `t-NNN-<slug>.desc.md` | `execution.md` | `SUCCESS {id}` o `FAIL {id}` + `=== FALLO ===` (no toca código) |
| **corrector** (§2.3) | **Corrige el código** ante un `FAIL` | la ruta del test + el problema + el log de la app | `correction.md` | el árbol corregido en `src/main/...` + `CORREGIDO`/`DESIGN-ERROR`/`BLOCKED`/`STOP-LIMIT` |

### Perfil del rol

Cada prompt del motor pide al subagente que asuma este perfil:

| Rol | Perfil |
|---|---|
| **descomponedor** | experto en testing E2E de la secretaría virtual (Axelor) |
| **ejecutor** | ejecutor de un único test E2E de la secretaría virtual (Axelor) |
| **corrector** | experto arquitecto en Java/Kotlin y el framework Axelor |

### 2.1 descomponedor — lee `test-e2e-desc.md` y escribe los ficheros de test

**Tarea:** leer el `test-e2e-desc.md` íntegro y escribir `{iniciativa}/test-e2e-desc/`: un `t-NNN-<slug>.desc.md` **autocontenido** por test y el índice `tests-e2e-desc.md` con un checkbox sin marcar por test (→ `decomposition.md`).

- **MUST NOT** ejecutar tests ni materializar código.
- Checklist obligatorio antes de terminar → `decomposition.md` §4.

### 2.2 ejecutor — pilota un test en el navegador

**Tarea:** dado **un** `t-NNN-<slug>.desc.md` (autocontenido: estado inicial + credenciales + test), ejecutarlo contra la app real en `<URL_APP>` (§4.1) y reportar `SUCCESS`/`FAIL` (→ `execution.md`).

- Premisa, prohibiciones (no arrancar/parar/recompilar, no modificar ficheros) → `execution.md` §1.

### 2.3 corrector — corrige el código

**Tarea:** dado un test que falla, su bloque `=== FALLO ===` y el extracto del log de la app, analizar la causa, cargar los skills necesarios y corregir el código Java para que el test pase (→ `correction.md`).

- Qué skills cargar antes de corregir y cómo delegar en `developer-code-implementer` → `correction.md` §2 y §3.
- Qué **MUST NOT** tocar (`test-e2e-desc.md`, `test-e2e-desc/`, XML/contrato del diseño → `DESIGN-ERROR`; recurso del entorno → `BLOCKED`) → `correction.md` §4.

---

## 3. Estructura de entrada y de salida

### 3.1 Entrada — `implementation/test-e2e-desc.md`

Se lee **siempre** de `implementation/test-e2e-desc.md` (es la copia que `/sdd-implementer` propaga desde `design/`). Un único fichero con esta forma:

```
# Tests E2E
<intro>

## Estado inicial de la base de datos        ← cabecera común (datos maestros + credenciales)
- <datos maestros previos a todos los tests>
**Usuarios de acceso** … | Login | Contraseña | Rol | Centro |

## T-001 — <nombre>                           ← un bloque por test
**Origen ESC:** …  **Verifica:** …  **Pantalla principal:** …  **Tipo:** …
### Precondiciones / ### Pasos / ### Resultado esperado

## T-002 — <nombre>
…
```

Cabecera común que se copia en cada fichero de test → `decomposition.md` §1.

### 3.2 Salida — `test-e2e-desc/` y el árbol del proyecto

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
└── test-e2e-desc/
    ├── tests-e2e-desc.md         ← índice con un checkbox por test (type: test-e2e-index)
    ├── t-001-<slug>.desc.md … t-NNN-<slug>.desc.md  ← un fichero autocontenido por test (type: test-e2e)
    └── app.log                   ← log de la app (lo escribe el MOTOR; los subagentes lo ignoran)

src/main/java/com/educaflow/…     ← correcciones de código Java (las escribe el corrector vía developer-code-implementer)
```

El índice es la fuente del **progreso reanudable**: un test que pasa se marca `[x]`.

> **En esta familia NO hay tests manuales:** el índice solo usa `- [ ]` y `- [x]` (el motor admite `- [-]`, pero esta plantilla no declara ninguno).
> - Descomponedor **MUST NOT** escribir `- [-]` → `decomposition.md` §3.
> - Corrector **MUST NOT** devolver `MANUAL` → `correction.md` §4.

---

## 4. Gestión de la app — la ejecuta el MOTOR

> **CRITICAL:** esta sección la ejecuta el **motor** (`sdd-debug-with-test-e2e-desc`), **no** un subagente.
> La app es un recurso compartido por todos los ejecutores secuenciales y **MUST** sobrevivir entre subagentes: la arranca el orquestador como **tarea tracked en segundo plano**.

### 4.1 Comprobar si está levantada (idempotencia)

`<URL_APP>` = `just info | jq -r .services.front.url`: la URL y los puertos salen siempre de `just info`/`just status`, **MUST NOT** escribirlos a mano ni suponerlos.

La app se considera levantada si responde `200`:

```bash
curl -s -o /dev/null -w "%{http_code}" "$(just info | jq -r .services.back.url)"
```

**MUST NOT** arrancar una segunda instancia si ya responde `200`.

### 4.2 Parar la instancia previa de verdad (antes de arrancar)

**CRITICAL:** con una instancia previa en el puerto del back, Tomcat falla el bind en silencio (el proceso loga «Running at…» pero nunca da `200`).

1. Ejecuta `just stop` ([`agent_docs/deploy.md`](../../../../agent_docs/deploy.md#parar-la-app)): mata **solo** el PID que escucha en el puerto del back, y solo si es del usuario actual y de este worktree; espera a que el puerto quede libre.
2. Si el puerto lo ocupa otra cosa (contenedor `/build`, otro worktree, otro usuario, otro programa), `just stop` no la toca y lo dice: el motor devuelve `BLOCKED: puerto del back (<URL_APP>) ocupado por <proceso>` (→ `SKILL.md` STOP conditions). **MUST NOT** buscar otra forma de liberarlo.
3. **MUST NOT** matar por nombre o línea de comandos (`pkill -f`, `killall`, `kill $(pgrep …)`) ni con `fuser -k`/`lsof … | xargs kill` a pelo: alcanzan procesos del contenedor `/build`, de otros worktrees y el propio shell.
4. El contenedor Docker `secretaria-virtual-dev` **NO** ocupa el puerto del back del host (ahí solo hay instancias de `just`). **MUST NOT** parar ni matar procesos del contenedor.

### 4.3 Arrancar (tracked, en segundo plano)

Usa **siempre** `just stop build start`. **MUST NOT** `gradlew run` a mano ni `--debug-jvm` (suspende la JVM esperando un depurador: nunca da `200`).

- Lánzalo con `Bash`, `run_in_background: true` y `dangerouslyDisableSandbox: true` (`just` escribe en `~/.gradle`, fuera del sandbox), redirigiendo el log al fichero del motor:
  ```bash
  just stop build start > .sdd/drafts/{iniciativa}/test-e2e-desc/app.log 2>&1
  ```
  **MUST NOT** añadir `&`/`nohup`: morirían al cerrarse el job; `run_in_background` mantiene la tarea viva entre subagentes.
- **Sondea** hasta `200` repitiendo el `curl` con `Monitor`/reintentos, **LIMIT** ~420 s por ventana, varias ventanas si hace falta (el `clean build` tarda minutos). Verifica también `lsof -p <pid> -a -iTCP -sTCP:LISTEN` o `just status` (JSON con `running`).
- Si tras el sondeo no da `200` → el motor devuelve `BLOCKED: la app no responde 200 — <ruta del log>` y `AskUserQuestion`.

### 4.4 Parar

Siempre **por el PID que escucha en el puerto** (nunca por handle de proceso: los contextos del subagente y del motor son distintos), con `just stop` y las restricciones de §4.2.

### 4.5 Rearrancar tras una corrección

Tras un `CORREGIDO` del corrector, el motor **para** (§4.4) y **arranca de nuevo** (§4.2 + §4.3), que recompila el fix.
`BUILD FAILED` en el log = error de compilación, no de test: fallo del ciclo, vuelve a corregir.

---

## 5. Contexto del proyecto

- Ningún rol carga skills «por defecto»: el **ejecutor** carga el de pilotaje que indique `execution.md`; el **corrector** decide y carga **en runtime** los que el fallo requiera (`correction.md`).
- Referencia de arquitectura, tipos de usuario y subsistemas: el `CLAUDE.md` del proyecto y los de cada carpeta, cuando el contrato lo pida.
- **MUST NOT** usar como referencia el código de `expedientes`/`tramites` (otra arquitectura).
