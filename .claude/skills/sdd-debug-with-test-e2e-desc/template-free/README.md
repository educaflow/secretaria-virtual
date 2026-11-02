# Plantilla de testing E2E de una feature libre («free») — guía e índice

Esta carpeta define todo lo específico de ejecutar la descripción de tests E2E de una feature libre (`test-e2e-desc.md`) contra la aplicación real, corrigiendo el código hasta que pase; el skill `sdd-debug-with-test-e2e-desc` aporta solo el flujo y lo lee todo de aquí.

Una feature libre puede tocar cualquier parte de la aplicación (`base`, varios sistemas, configuración, vistas, jobs…): qué pantalla se pilota y qué clase se corrige **lo dicta cada test y el `design.md`**. La plantilla fija el rigor del bucle y que hay **tests manuales** (`Manual: sí`) que el motor salta y entrega a una persona.

Este `README.md` es el único fichero que el skill conoce por nombre (→ `SKILL.md` §2.1); lo leen los tres subagentes, cada uno con su tarea (§2), y el motor lee de él «Gestión de la app» (§4; → `SKILL.md` §2.2).

> **Contrato fijo (lo garantiza el skill; → `SKILL.md` §1.1):** entrada `implementation/test-e2e-desc.md`; salida en `{iniciativa}/test-e2e-desc/` y en el árbol del proyecto.

---

## 1. Ficheros de esta carpeta de plantillas

| Fichero | Qué define | Quién lo lee |
|---|---|---|
| `README.md` | **Esta guía/índice**: roles, entrada/salida, tests manuales, gestión de la app, contexto. | Los tres subagentes y el **motor** («Gestión de la app»). **MUST NOT** copiarse al output. |
| `decomposition.md` | **Cómo descomponer `test-e2e-desc.md`** en un fichero autocontenido por test, la cabecera común, las plantillas de `t-NNN-<slug>.desc.md` y del índice (con `- [ ]` o `- [-]` según `Manual`), y el checklist. | **Descomponedor**. |
| `execution.md` | **Cómo ejecutar un test**: skill de pilotaje, URL base, Given/When/Then, errores recurrentes (esperas, caché SPA, editores, crons), equivalencia semántica de mensajes, qué recoger al fallar, formato `SUCCESS`/`FAIL`. | **Ejecutor**. |
| `correction.md` | **Cómo corregir el código**: localizar la causa (IntelliJ MCP + log), decidir y cargar los skills según **qué parte** de la aplicación falla, delegar en `developer-code-implementer`, qué **MUST NOT** tocarse, cuándo un test es `MANUAL`, los tokens `CORREGIDO`/`MANUAL`/`DESIGN-ERROR`/`BLOCKED`/`STOP-LIMIT` y la traducción de los estados de `developer-code-implementer`. | **Corrector**. |

---

## 2. Tareas de los tres subagentes

> **Común a los tres:** Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes». Además: seguir desde este `README.md` solo a los ficheros que su tarea necesite y **MUST NOT** copiar bloques explicativos al output.

| Rol | Qué hace | Entrada propia | Lee de esta plantilla | Resultado |
|---|---|---|---|---|
| **descomponedor** (§2.1) | **Escribe los ficheros de test** | la ruta del `test-e2e-desc.md` | `decomposition.md` | `{iniciativa}/test-e2e-desc/` con índice y un fichero por test |
| **ejecutor** (§2.2) | **Pilota un test** | la ruta de **un** `t-NNN-<slug>.desc.md` | `execution.md` | `SUCCESS {id}` o `FAIL {id}` + `=== FALLO ===` |
| **corrector** (§2.3) | **Corrige el código** ante un `FAIL` | la ruta del test + `=== FALLO ===` + extracto del log | `correction.md` | código corregido + `CORREGIDO`/`MANUAL`/`DESIGN-ERROR`/`BLOCKED`/`STOP-LIMIT` |

### Perfil del rol

Cada prompt del motor pide al subagente que asuma este perfil:

| Rol | Perfil |
|---|---|
| **descomponedor** | experto en testing E2E de la secretaría virtual (Axelor) |
| **ejecutor** | ejecutor de un único test E2E de la secretaría virtual (Axelor) |
| **corrector** | experto arquitecto en Java/Kotlin y el framework Axelor |

### 2.1 descomponedor

Leer `test-e2e-desc.md` íntegro y escribir `test-e2e-desc/`: un `t-NNN-<slug>.desc.md` **autocontenido** por test y el índice `tests-e2e-desc.md` (estado inicial según `Manual` → `decomposition.md` §3).
**MUST NOT** ejecutar tests ni tocar código. **MUST NOT** terminar sin pasar el checklist de `decomposition.md`.

### 2.2 ejecutor

Ejecutar **un** test contra `http://localhost:<APP_PORT>` (`APP_PORT` de `ports.env` del worktree, 8080 si no existe; §4.1) y reportar.
La app YA está levantada: **MUST NOT** arrancarla, pararla ni recompilarla (→ `execution.md` §1).
Nunca recibe un test `Manual: sí` (el motor lo salta); si lo recibiera, red de seguridad de `execution.md` §1.

### 2.3 corrector

Ante un `FAIL`, analizar la causa, cargar con `Skill` los skills que **esa parte** de la aplicación requiera antes de corregir y delegar el código en `developer-code-implementer` (→ `correction.md` §2 y §3).
Qué **MUST NOT** tocar y cuándo devolver `DESIGN-ERROR` / `BLOCKED` / `MANUAL`: `correction.md` §4.

---

## 3. Estructura de entrada y de salida

### 3.1 Entrada — `implementation/test-e2e-desc.md`

```
# Tests E2E
<intro>

## Estado inicial de la base de datos        ← cabecera común (datos + credenciales)
- <datos previos a todos los tests>
**Usuarios de acceso** … | Login | Contraseña | Rol / Tipo | Centro |

## T-001 — <nombre>                           ← un bloque por test
**Origen ESC:** …  **Verifica:** …  **Pantalla principal:** …  **Tipo:** …  **Manual:** no | sí — <motivo>
### Precondiciones / ### Pasos / ### Resultado esperado
```

La cabecera común se copia **verbatim** en cada fichero de test (→ `decomposition.md` §1).

### 3.2 Salida — `test-e2e-desc/` y el árbol del proyecto

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
└── test-e2e-desc/
    ├── tests-e2e-desc.md         ← índice (type: test-e2e-index)
    ├── t-001-<slug>.desc.md …    ← un fichero autocontenido por test (type: test-e2e)
    ├── app.log                   ← lo escribe el MOTOR
    └── error_design.log          ← solo si hubo DESIGN-ERROR (lo escribe el MOTOR)

src/main/…  src/main/resources/…   ← correcciones (donde el design.md puso el código)
```

Índice con tres estados `[ ]`/`[x]`/`[-]`: qué hace el motor con cada uno (`[-]` = `MANUAL`, solo se entrega a una persona con `--manuales`) → `SKILL.md` §2.6 y §2.7; quién escribe `[ ]`/`[-]` al descomponer → `decomposition.md` §3; `[-]` ante el token `MANUAL` → `correction.md` §4.

---

## 4. Gestión de la app — la ejecuta el MOTOR

> **CRITICAL:** esta sección la ejecuta el **motor**, no un subagente. La app **MUST** sobrevivir entre subagentes: la arranca el orquestador como **tarea tracked en segundo plano**.

### 4.1 Comprobar si está levantada (idempotencia)

```bash
[ -f ports.env ] && . ./ports.env   # APP_PORT del worktree; 8080 si no hay ports.env
curl -s -o /dev/null -w "%{http_code}" "http://localhost:${APP_PORT:-8080}"
```

`200` = levantada. **MUST NOT** arrancar una segunda instancia.

### 4.2 Limpiar el puerto `<APP_PORT>` de verdad (antes de arrancar)

**CRITICAL:** con una instancia previa en `<APP_PORT>` el connector Tomcat falla el bind en silencio y nunca llega el `200`.

Ejecuta **tal cual** el bloque de «Parar la app» de [`agent_docs/deploy.md`](../../../../agent_docs/deploy.md#parar-la-app): mata **solo** el PID que escucha en `<APP_PORT>`, y solo si es del usuario actual y de este worktree, y espera a que el puerto quede libre.
Si el puerto lo ocupa otra cosa (el contenedor `/build`, otro worktree, otro usuario u otro programa), el bloque no la toca y lo dice: el motor devuelve `BLOCKED: puerto <APP_PORT> ocupado por <proceso>` (→ `SKILL.md` STOP conditions); **MUST NOT** buscar otra forma de liberarlo.
**MUST NOT** matar por nombre o por línea de comandos (`pkill -f`, `killall`, `kill $(pgrep …)`) ni con `fuser -k`/`lsof … | xargs kill` a pelo: alcanzan los procesos del contenedor `/build`, de otros worktrees y el propio shell.

El contenedor Docker `secretaria-virtual-dev` **NO** ocupa el puerto `<APP_PORT>` del host: **MUST NOT** tocarlo.

### 4.3 Arrancar (tracked, en segundo plano)

Usa **siempre** `./run.sh` (ver `CLAUDE.md`).

- `Bash` con `run_in_background: true` y `dangerouslyDisableSandbox: true`, redirigiendo el log:
  ```bash
  exec ./run.sh > .sdd/drafts/{iniciativa}/test-e2e-desc/app.log 2>&1
  ```
  **MUST NOT** añadir `&`/`nohup`.
- **Sondea** hasta `200` con el `curl` de §4.1. **LIMIT**: 420 s por ventana, máximo 3 ventanas.
- `BUILD FAILED` en el log = el build no pasó (tests unitarios, ArchUnit, vistas, CPD, CRAP…): fallo del ciclo de corrección, no de la app.
- Agotadas las ventanas sin `200` → el motor devuelve `BLOCKED: la app no responde 200 — <ruta del log>` y `AskUserQuestion`.

### 4.4 Parar

Siempre **por el PID que escucha en el puerto**: el bloque «Parar la app» de `deploy.md` con las mismas restricciones de §4.2 (**MUST NOT** `pkill -f`/`killall`/`fuser -k`).

### 4.5 Rearrancar tras una corrección

Tras un `CORREGIDO`, el motor **para** (§4.4) y **arranca de nuevo** (§4.2 + §4.3).

---

## 5. Contexto del proyecto

- Ningún rol carga skills «por defecto»: el **ejecutor** carga el de pilotaje que indique `execution.md`; el **corrector** decide en runtime según la parte que falla (`correction.md` §2).
- El `design.md` de la iniciativa (`**Ubicación del código:**`, «Piezas») dice al corrector **dónde** está el código y **qué** se diseñó: lo lee, nunca lo escribe (→ `correction.md` §1).
- `CLAUDE.md` del proyecto y los de `base/`, `subsystem/tramitador/`, `subsystem/expedientes/`, `tramites/actos/`, `tramites/operaciones/`, `tramites/shared/` cuando el fallo cae ahí.
- Si la feature roza expedientes, el código de `tramites/` **sí** es referencia legítima (sigue `k-tipo-expediente`); si no, no hace falta mirarlo.
