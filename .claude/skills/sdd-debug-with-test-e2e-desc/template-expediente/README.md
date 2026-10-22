# Plantilla de testing E2E de un tipo de expediente — guía e índice

Esta carpeta define todo lo específico de ejecutar la descripción de tests E2E de un trámite (`test-e2e-desc.md`) contra la aplicación real, corrigiendo el código hasta que pase; el skill `sdd-debug-with-test-e2e-desc` aporta solo el flujo y lo lee todo de aquí.

Este `README.md` es el único fichero que el skill conoce por nombre (→ `SKILL.md` §2.1 "El README es el contrato único"); lo leen los tres subagentes, cada uno con su tarea (§3), y el motor lee de él «Gestión de la app» (§5; → `SKILL.md` §2.2).
Cada subagente lee solo los ficheros de esta carpeta que su tarea necesita (§3).

> **Contrato fijo (lo garantiza el skill, no esta plantilla; → `SKILL.md` §1.1 "Entrada"):** entrada `implementation/test-e2e-desc.md`; salida en `{iniciativa}/test-e2e-desc/` y en `src/main/...`.

---

## 0. REGLA DE GENERALIDAD — léela antes que nada

**CRITICAL.** Esta plantilla describe el patrón, nunca un trámite concreto.

- **MUST NOT** aparecer en la parte normativa el nombre de ningún trámite, fase, estado, evento, campo, perfil ni documento reales: se usan los placeholders de §0.1.
- **MUST NOT** escribirse ninguna regla que solo valga para un número fijo de fases, estados, eventos, documentos PDF o perfiles: el patrón **MUST** funcionar con 1..N fases, 0..N documentos PDF y firma en cliente, en servidor, en ambas o en ninguna.
- Todo ejemplo **MUST** ir en un bloque que empiece por `> **Ejemplo** (ilustrativo, NO normativo):`, con nombres inventados.

### 0.1 Placeholders

| Placeholder | Significado |
|---|---|
| `<tramite>` / `<Code>` | carpeta del trámite (`snake_case`) / su `code` (`UpperCamelCase`) |
| `<vN>` / `<VN>` | carpeta de versión (`v1`, `v2`…) / la versión en UpperCamel |
| `<Entidad>` | entidad JPA y code del tipo de expediente (`<Code><VN>`) |
| `<FASE>` / `<fase>` | `name` de una fase / su carpeta y paquete (en minúsculas) |
| `<ESTADO>` / `<EVENTO>` | `name` de un estado / de un evento (`UPPER_SNAKE_CASE`) |
| `<PERFIL>` | valor del enum `Profile`: `CREADOR`, `TRAMITADOR`, `COLABORADOR`, `AFECTADO`, `SECRETARIO`, `DIRECTOR`, `AUDITOR` |

---

## 1. Ficheros de esta carpeta de plantillas

| Fichero | Qué define | Quién lo lee |
|---|---|---|
| `README.md` | Esta guía/índice: contrato fijo, reparto por rol, estructura de entrada/salida, la UI real del subsistema de expedientes (§4), la gestión de la app (§5) y los principios comunes. | Los tres subagentes y el motor (§5). **MUST NOT** copiarse al output. |
| `decomposition.md` | Cómo descomponer `test-e2e-desc.md` en un fichero por test: cabecera común (`Actores` + `Datos de demo`), los siete campos de cada test, las plantillas de `t-NNN-<slug>.desc.md` y del índice (estados `[ ]`/`[x]`/`[-]`), numeración y checklist. | El **descomponedor** (§3.1). |
| `execution.md` | Cómo ejecutar un test contra la app: crear un expediente, por qué bandeja se abre cada perfil, disparar un evento, dónde se lee la fase/estado de llegada y los mensajes de validación, errores recurrentes, equivalencia semántica y el formato `SUCCESS`/`FAIL`. | El **ejecutor** (§3.2). |
| `correction.md` | Cómo corregir el código del tipo de expediente: mapa síntoma → clase responsable, qué skills cargar, qué **MUST NOT** tocarse (XML materializados → `DESIGN-ERROR`) y el formato `CORREGIDO`/`MANUAL`/`BLOCKED`/`STOP-LIMIT`/`DESIGN-ERROR`, con la traducción de los estados de `developer-code-implementer`. | El **corrector** (§3.3). |

---

## 2. Estructura de entrada y de salida

### 2.1 Entrada — `implementation/test-e2e-desc.md`

Un único fichero, producido por `/sdd-designer` con la plantilla de expediente, con esta forma:

```
# Tests E2E — <nombre visible del trámite> (`<Entidad>`)
<intro>

## Actores                                  ← tabla de credenciales (Login | Contraseña | Tipo/Cargo | Centro | Perfil | Origen del perfil)
## Datos de demo                            ← estado previo + un juego de datos válido por fase
## Cobertura de transiciones                ← tabla de control transición ↔ T-NNN

## T-001 — <nombre>                          ← un bloque por test
**Origen ESC:** …
**Perfil:** …
**Desde:** …
**Evento:** …
**Hasta:** …
**Tipo:** happy | error | solo-lectura
**Manual:** no | sí — <motivo>       ← si es `sí`, el test NO es automatizable (§4.4)
- **Given** … / **When** … / **Then** … / **And** …

## T-002 — <nombre>
…
```

- Cabecera común (`## Actores` + `## Datos de demo`) y uso de `## Cobertura de transiciones` → `decomposition.md` §1 "Qué leer y qué escribir".
- **MUST NOT** asumir que el fichero trae `## Precondiciones` / `## Pasos` / `## Resultado esperado`: en un trámite el test es un bloque de bullets `Given` / `When` / `Then` / `And` (o `Dado` / `Cuando` / `Entonces` / `Y`).

### 2.2 Salida — `test-e2e-desc/` y el árbol del proyecto

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
└── test-e2e-desc/
    ├── tests-e2e-desc.md        ← índice con un checkbox por test (type: test-e2e-index)
    ├── t-001-<slug>.desc.md … t-NNN-<slug>.desc.md   ← un fichero autocontenido por test (type: test-e2e)
    └── app.log                  ← log de la app (lo escribe el MOTOR; los subagentes lo ignoran)

src/main/java/com/educaflow/tramites/<tramite>/…/<vN>/   ← correcciones de código del tipo de expediente
```

Los tres estados del índice (`[ ]`/`[x]`/`[-]`) y qué hace el motor con cada uno → `SKILL.md` §2.6; su estado inicial → `decomposition.md` §3 "Plantilla del índice".

---

## 3. Tareas de los tres subagentes

> **Común a los tres:** Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes». Además: seguir desde este `README.md` solo a los ficheros que su tarea necesite y **MUST NOT** copiar ningún bloque explicativo de la plantilla a los ficheros de salida.

| Rol | Qué hace | Entrada propia | Lee de esta plantilla | Resultado |
|---|---|---|---|---|
| **descomponedor** (§3.1) | **Lee `test-e2e-desc.md` y escribe los ficheros de test** | la ruta del `test-e2e-desc.md` | `decomposition.md` | `{iniciativa}/test-e2e-desc/` con el índice y un fichero por test |
| **ejecutor** (§3.2) | **Pilota un test** en el navegador | la ruta de **un** `t-NNN-<slug>.desc.md` | `execution.md` (+ contexto §4) | `SUCCESS {id}` o `FAIL {id}` + `=== FALLO ===` (no toca código) |
| **corrector** (§3.3) | **Corrige el código** ante un `FAIL` | la ruta del test + el problema + el log de la app | `correction.md` (+ contexto §4) | el árbol corregido en `src/main/...` + `CORREGIDO`/`MANUAL`/`BLOCKED`/`STOP-LIMIT`/`DESIGN-ERROR` |

### Perfil del rol

Cada prompt del motor pide al subagente que asuma este perfil:

| Rol | Perfil |
|---|---|
| **descomponedor** | experto en testing E2E de la secretaría virtual (Axelor) |
| **ejecutor** | ejecutor de un único test E2E de la secretaría virtual (Axelor) |
| **corrector** | experto arquitecto en Java/Kotlin y el framework Axelor |

### 3.1 descomponedor — lee `test-e2e-desc.md` y escribe los ficheros de test

**Tarea:** leer el `test-e2e-desc.md` íntegro y escribir `{iniciativa}/test-e2e-desc/`: un `t-NNN-<slug>.desc.md` autocontenido por test y el índice `tests-e2e-desc.md`.

- **Lee de esta plantilla:** `decomposition.md`.
- **MUST NOT** ejecutar tests ni materializar código.
- No reescribir/resumir/renumerar y checklist obligatorio → `decomposition.md` §1 y §4 "Checklist del descomponedor".

### 3.2 ejecutor — pilota un test en el navegador

**Tarea:** dado **un** `t-NNN-<slug>.desc.md`, ejecutarlo contra la app real (`http://localhost:<APP_PORT>`, §5.1) y reportar `SUCCESS`/`FAIL`.

- **Lee de esta plantilla:** `execution.md` y el contexto de §4.
- Premisa (app ya levantada; MUST NOT arrancarla, pararla, recompilarla ni modificar ficheros) → `execution.md` §1 "Preparación".
- **CRITICAL — el perfil no se elige, se entra por él** (§4.2).

### 3.3 corrector — corrige el código

**Tarea:** dado un test que falla, su problema observado y el log de la app, analizar la causa, cargar los skills necesarios y corregir el código para que el test pase.

- **Lee de esta plantilla:** `correction.md` y el contexto de §4.
- Skills a cargar antes de corregir (`k-tipo-expediente` siempre) → `correction.md` §3.
- Qué no tocar (`test-e2e-desc.md`, `test-e2e-desc/`, XML materializados → `DESIGN-ERROR`) → `correction.md` §5 "Qué NO tocar".

---

## 4. Contexto del proyecto — la UI del subsistema de expedientes

Lo leen el **ejecutor** y el **corrector**.

**CRITICAL — a diferencia de `template-system/`, aquí el código real de `src/main/java/com/educaflow/tramites/` y de `src/main/java/com/educaflow/subsystem/{tramitador,expedientes}/` SÍ es referencia legítima**: los trámites existentes siguen exactamente esta arquitectura. **MUST NOT**, en cambio, copiar sus nombres, estados ni campos: el test lo dicta su `.desc.md`.

### 4.1 Cómo se crea un expediente

Menú **«Mis trámites» → «Nuevo trámite»**: el asistente de `system/ventanilla/views/nuevoexpediente/` (su `CLAUDE.md` describe las tres pantallas —centro, trámite, presentación— y sus `data-testid`). Al pulsar «Crear expediente» se dispara `triggerInitialEvent` y se abre directamente el formulario del estado inicial, con el expediente ya creado. No hay un botón «Nuevo» del grid ni un alta previa que guardar.

- Un trámite que el usuario **no ve en el árbol** es un problema de **permisos** (el `<acl>` del `TramiteInstance.xml` o de la versión activa, o los de security `AceProfileGlobal`/`AceProfileTipoUsuarioTramite`), no de la máquina de estados.

### 4.2 Cómo se abre un expediente ya creado — y por qué importa el perfil

El expediente se abre desde las **listas** del menú, y **ninguna lista fija el perfil**: `BandejaController.abrirExpediente` (ventanilla) lo abre con el perfil **real** del usuario sobre ese expediente —el del estado actual si lo ostenta; si no, el primero que tenga—.

| Menú | Qué lista | Para quién |
|---|---|---|
| «Mis trámites» → «Pendientes de mí» / «En tramitación» / «Finalizados» | los que registré yo: el estado me espera a mí / espera a otro / cerrado | quien lo registró (`CREADOR`) |
| «Tramitación» → «Pendientes de mí» | abiertos de mis centros cuyo estado espera a un perfil que tengo | quien tramita (`TRAMITADOR`, `SECRETARIO`, `DIRECTOR`…) |
| «Tramitación» → «Jefatura de estudios» / «Secretaría» → «Abiertos» / «Cerrados» | todos los de esa unidad tramitadora en mis centros | quien tiene algún perfil de tramitación en esa unidad |
| «Tramitación» → «Todos los centros» | todos, sin filtro de centro | el administrador |

- **CRITICAL**: el runtime elige la vista `exp-<Code>-<FASE>-<ESTADO>-<PERFIL>-form` si existe para el perfil resuelto, y si no, la **genérica** `exp-<Code>-<FASE>-<ESTADO>-form` (solo lectura). «He entrado y está todo en solo lectura» significa que **ese usuario no tiene el perfil del estado**, no un fallo del código ni una lista equivocada.
- **CRITICAL — ver los botones SÍ es poder disparar el evento**: el perfil que eligió la vista es el que el tramitador comprueba al disparar. Un test de solo lectura se monta eligiendo el **usuario** (uno sin el perfil del estado), no la lista.
- Si no existe **ninguna** de las dos vistas, la app lanza «No existe la vista en el expediente»: eso **sí** es un fallo real (falta el `<form state=…>` genérico).
- Los `data-testid` de las entradas son `item:<name del menuitem>` (`item:misTramites-pendientesDeMi-menuitem`, `item:tramitacion-pendientesDeMi-menuitem`, `item:tramitacion-jefaturaDeEstudios-abiertos-menuitem`…); los submenús de unidad tienen **dos niveles** que desplegar.

### 4.3 Qué se ve dentro de un expediente

- **Cabecera** (panel global «Información general», salvo `header="false"`): los campos **«Creado por»**, **«Fase»**, **«Estado»** y **«Fecha último estado»**, más el botón **«Ver el historial de estados»** (popup con una fila por estado recorrido: evento, fase, estado, fecha y sus registros de entrada/salida).
  - **REQUIRED — es aquí donde se comprueba a qué fase y estado llega el expediente.** Los textos son el `title` de la fase y el del estado, no sus `name` en `UPPER_SNAKE_CASE`.
- **Footer**: los botones del estado. **El `title` del botón es lo que se pulsa; su `name` es el `<EVENTO>` que dispara.** El `.desc.md` da los dos.
- **Mensajes de validación**: el footer pinta un **recuadro rojo** (`alert-danger`) con una lista de mensajes, cada uno con el título del campo en negrita seguido del texto. **MUST NOT** buscarlos como un toast ni como un diálogo modal.
- Los eventos `EXIT` y `DELETE` responden con `refresh-app`: **la aplicación entera se recarga** y se vuelve al inicio; no se navega a otra vista.

### 4.4 Qué NO se puede automatizar — los tests **manuales**

- **La firma en cliente con AutoFirma** exige un certificado en la máquina del usuario y una aplicación de escritorio: **MUST NOT** intentar pilotarla en el navegador, ni simularla, ni saltársela declarando `SUCCESS`.

**Un test así se marca, no se pelea con él.** El diseño lo declara con `**Manual:** sí — <motivo>` en la cabecera del test; el descomponedor lo escribe como `- [-]` (`decomposition.md` §3) y el motor lo salta y lo reporta aparte.

Si el diseño olvidó la marca:

- **ejecutor** → `FAIL {T-NNN}` con motivo literal «paso no automatizable (AutoFirma)»; → `execution.md` §5 punto 8.
- **corrector** → `MANUAL: {T-NNN} — {motivo}`, no `BLOCKED`; → `correction.md` §5 "Qué NO tocar".
- **CRITICAL — `MANUAL` no es una vía de escape** (locator, timing, vista, mensaje = fallo a corregir) → `correction.md` §5.

Un test manual solo se entrega a una persona con `--manuales` (→ `SKILL.md` §9.4); persistido como regresión lleva el tag `@manual`, excluido por defecto (→ `sdd-create-tests-e2e/template-expediente/README.md`).

---

## 5. Gestión de la app — la ejecuta el MOTOR

> **CRITICAL:** esta sección la ejecuta el **motor** (`sdd-debug-with-test-e2e-desc`), **no** un subagente. La app **MUST** sobrevivir entre subagentes: la arranca el orquestador como **tarea tracked en segundo plano**.

### 5.1 Comprobar si está levantada (idempotencia)

`APP_PORT` es el de `ports.env` del worktree, 8080 si no existe (ver `agent_docs/deploy.md`).

```bash
[ -f ports.env ] && . ./ports.env   # APP_PORT del worktree; 8080 si no hay ports.env
curl -s -o /dev/null -w "%{http_code}" "http://localhost:${APP_PORT:-8080}"
```

**MUST NOT** arrancar una segunda instancia si ya responde `200`.

### 5.2 Limpiar el puerto `<APP_PORT>` de verdad (antes de arrancar)

**CRITICAL:** con una instancia previa en `<APP_PORT>` el connector Tomcat falla el bind en silencio (el proceso loga "Running at…" pero nunca llega el `200`).

Ejecuta **tal cual** el bloque de «Parar la app» de [`agent_docs/deploy.md`](../../../../agent_docs/deploy.md#parar-la-app): mata **solo** el PID que escucha en `<APP_PORT>`, y solo si es del usuario actual y de este worktree, y espera a que el puerto quede libre.
Si el puerto lo ocupa otra cosa (el contenedor `/build`, otro worktree, otro usuario u otro programa), el bloque no la toca y lo dice: el motor devuelve `BLOCKED: puerto <APP_PORT> ocupado por <proceso>` (→ `SKILL.md` STOP conditions); **MUST NOT** buscar otra forma de liberarlo.
**MUST NOT** matar por nombre o por línea de comandos (`pkill -f`, `killall`, `kill $(pgrep …)`) ni con `fuser -k`/`lsof … | xargs kill` a pelo: alcanzan los procesos del contenedor `/build`, de otros worktrees y el propio shell.

El contenedor Docker `secretaria-virtual-dev` **NO** ocupa el puerto `<APP_PORT>` del host. **MUST NOT** parar ni matar procesos del contenedor Docker.

### 5.3 Arrancar (tracked, en segundo plano)

Usa **siempre** `./run.sh`. **MUST NOT** invocar `gradlew run` a mano ni añadir `--debug-jvm`.

- Lánzalo con `Bash`, `run_in_background: true` y `dangerouslyDisableSandbox: true` (`run.sh` escribe en `~/.gradle`, fuera del sandbox):
  ```bash
  exec ./run.sh > .sdd/drafts/{iniciativa}/test-e2e-desc/app.log 2>&1
  ```
  **MUST NOT** añadir `&`/`nohup`.
- **Sondea** hasta `200` repitiendo el `curl` de §5.1 con `Monitor`/reintentos, **LIMIT** de sondeo ~420 s por ventana, varias ventanas si hace falta.
- **CRITICAL** — el arranque ejecuta `GenerateStatesTask` (proyecta `States` desde `TipoExpedienteInstance.xml`) y `viewProcessorTask` (preprocesa los `views.xml`): un fallo de cualquiera aparece como `BUILD FAILED` antes de que la app levante; trátalo como fallo de compilación (§5.5), no como app caída.
- **CRITICAL — un `<object-views>` sin hijos tumba el arranque sin `BUILD FAILED`**: el síntoma es «The content of element 'object-views' is not complete» en el log y una app en pie **sin vistas, sin menús y sin data-init**; el fallo está en un `views.xml` vacío o con todos sus forms comentados.
- Si tras el sondeo no da `200` → el motor devuelve `BLOCKED: la app no responde 200 — <ruta del log>` y `AskUserQuestion`.

### 5.4 Parar

Siempre **por el PID que escucha en el puerto**, nunca por handle de proceso: el bloque «Parar la app» de `deploy.md` con las mismas restricciones de §5.2 (solo el PID de `<APP_PORT>`, solo si es tuyo y de este worktree; **MUST NOT** `pkill -f`/`killall`/`fuser -k`).

### 5.5 Rearrancar tras una corrección

Tras un `CORREGIDO`, el motor **para** (§5.4) y **arranca de nuevo** (§5.2 + §5.3): el arranque recompila el fix con `clean build` y regenera `States`. Si el log muestra `BUILD FAILED`, es un error de compilación (no de test): fallo del ciclo, vuelve a corregir.
