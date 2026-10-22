# Contrato de plantilla — tests E2E de regresión de un tipo de expediente

Esta carpeta es el **contrato** que leen los subagentes de `/sdd-create-tests-e2e` cuando lo que se persiste son los tests de un **trámite y su tipo de expediente**: el `SKILL.md` es un motor agnóstico y **todo** lo específico (destino, generación, sanación) está aquí.
Respecto a `template-system/` cambian la carpeta destino (§3.1), qué se pilota (una máquina de estados recorrida por perfiles, §3.2) y qué hace idempotente a un test (§3.3).

---

## 0. REGLA DE GENERALIDAD — léela antes que nada

**CRITICAL.** Esta plantilla describe **el patrón**, nunca un trámite concreto.

- **MUST NOT** aparecer en la parte normativa el nombre de ningún trámite, fase, estado, evento, campo, perfil ni documento reales: se usan placeholders (`<tramite>`, `<Code>`, `<vN>`, `<FASE>`, `<ESTADO>`, `<EVENTO>`, `<PERFIL>`).
- **MUST NOT** escribirse ninguna regla que solo valga para un número fijo de fases, estados, eventos, documentos o perfiles.
- Todo ejemplo va en un bloque que empieza por `> **Ejemplo** (ilustrativo, NO normativo):`, con nombres inventados.

---

## 1. Ficheros de la plantilla

| Fichero | Lo lee | Para qué |
|---------|--------|----------|
| `README.md` (este) | los tres roles + el motor | índice del contrato, contexto del trámite y las tres secciones que ejecuta el motor: **«Carpeta destino»** (§3.1), **«Gestión de la app»** (§4) y **«Puerta de regresión»** (§6) |
| `generation.md` | **generador** | cómo convertir un `t-NNN-<slug>.desc.md` en su `.spec.ts`: los siete campos de cabecera, el ciclo de login/logout **por tramo**, la navegación real, la idempotencia por número de expediente, la plantilla del test —y la del test **manual** (§3.4)—, la trazabilidad y el checklist |
| `verification.md` | **verificador** | qué hace **fiel** a un test ya verde: una aserción por cada `Then`/`And`, la comprobación de **fase y estado** de llegada, el perfil correcto, sin atajos por REST ni aserciones debilitadas |
| `healing.md` | **sanador** | cómo diagnosticar y arreglar un `.spec.ts` rojo o declarado `INFIEL`, sin tocar el código ni los XML del trámite |

---

## 2. Roles

**CRITICAL — separación de poderes anti-trampa**: los tres roles corren en **contextos aislados**.
El generador **no** decide si el test vale: deciden el **runner mecánico** (lo ejecuta el motor) y un **verificador** que no escribió el test.

| Rol | Qué hace | Entrada propia | Lee de esta plantilla | Resultado |
|---|---|---|---|---|
| **generador** (§2.1) | **Genera** un `.spec.ts` desde su descripción, pilotando la app real. **No** declara si pasa | la ruta de **un** `t-NNN-<slug>.desc.md` (la copia en el destino) + la ruta destino del `.spec.ts` | `generation.md` (+ contexto §3) | el fichero `t-NNN-<slug>.spec.ts` hermano + token `ESCRITO: {ruta}` o `UNRESOLVED: {T-NNN} — {motivo}` |
| **verificador** (§2.2) | **Audita** de forma adversarial que un `.spec.ts` ya verde es **fiel** a su descripción. NO modifica el test | la ruta del `.spec.ts` (verde) y su `.desc.md` | `verification.md` (+ contexto §3) | token `OK: {T-NNN}` (fiel) o `INFIEL: {T-NNN} — {motivo}` |
| **sanador** (§2.3) | **Arregla** un `.spec.ts` rojo o declarado `INFIEL` | la ruta del `.spec.ts`, su `.desc.md` y el fallo (salida del runner o motivo `INFIEL`) | `healing.md` (+ contexto §3) | el `.spec.ts` corregido **en sitio** + token `CORREGIDO: {T-NNN}`/`UNRESOLVED: {T-NNN} — {motivo}` |

**Perfil de los roles** (lo asume cada subagente):

- **generador**, **sanador** y **validador de auth** (el que el motor lanza una vez para validar `_support/auth.ts`, guía en `generation.md`): experto en testing E2E con Playwright de la secretaría virtual (Axelor) y de su tramitación de expedientes.
- **verificador**: revisor **adversarial** de tests E2E de la secretaría virtual (Axelor).

Los tres roles (y el validador de auth):

- Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
- **MUST** cargar el skill `/k-playwright` (estructura, locators, baseURL, `_support/auth.ts`, login común).
- **MUST NOT** modificar código Java/Kotlin (`src/main/...`), los XML del trámite (`TipoExpedienteInstance.xml`, `domains.xml`, `views.xml`, `documentospdf/`) ni la fuente en `.sdd/`.
- El **generador MUST NOT** declarar si el test pasa; el **verificador MUST NOT** editar el test; el **sanador MUST NOT** debilitar ni borrar aserciones.
- **CRITICAL** — al terminar, **MUST** cerrar su sesión de navegador con `browser_close`: una sesión MCP o un Chromium headless vivos bloquean al siguiente subagente durante minutos.

---

## 3. Contexto del proyecto y carpeta destino

- App sobre **Axelor 8.1** en `http://localhost:<APP_PORT>/` (`APP_PORT` de `ports.env` del worktree, 8080 si no existe; ver `agent_docs/deploy.md`); login en `/#/login`.
  El `baseURL` de `playwright.config.ts` ya es `http://localhost:<APP_PORT>`: **MUST** usar rutas relativas (`page.goto('/#/login')`).
- Pares `.desc.md` ↔ `.spec.ts` y helper `src/test/e2e/_support/auth.ts` → `generation.md` §2.
- La app es **multicentro y bilingüe (es/ca)**: los locators por texto asumen español salvo que el test diga lo contrario.
- **CRITICAL — la BD es compartida y NO se resetea entre ejecuciones**: cada `.spec.ts` **MUST** ser **idempotente** por el **número de expediente** que él mismo crea (§3.3).
  Un test que pasa una vez pero falla al reejecutarse está **roto**.
- **CRITICAL — la carpeta destino la comparten varias iniciativas** (dos versiones del mismo trámite, o dos iniciativas sobre la misma versión, §3.1).
  Los `.spec.ts` hermanos **pueden ser de otra iniciativa**: **reutilízalos como referencia** (login, navegación, locators, idempotencia), pero **MUST NOT** modificarlos, renombrarlos ni "adaptarlos": tocar uno rompe un test ajeno y la puerta de regresión (§6) lo detecta como `REGRESION`.

### 3.1 Carpeta destino (la resuelve el MOTOR en la Fase 1)

Destino = espejo de la **carpeta de versión**: `src/test/e2e/tramites/<tramite>/…/<vN>/` para `src/main/java/com/educaflow/tramites/<tramite>/…/<vN>/`.
Los tests son **de la versión**, no del trámite: los de `v1` siguen siendo válidos cuando nace `v2`.

Procedimiento:

1. Lee del `design/design.md` de la iniciativa, en la tabla de la sección **«Identidad del trámite y del tipo»**, la fila **`Carpeta de la versión`** (la exige `sdd-designer/template-expediente/design-contract.md`); su valor es una ruta desde la raíz del proyecto.
   ```bash
   grep -m1 '^| Carpeta de la versión |' {carpeta-iniciativa}/design/design.md
   ```
2. **MUST NORMALIZAR la celda antes de validar nada**: quita el `| Carpeta de la versión |` inicial y el `|` final, los espacios de los extremos, los **backticks** y la **barra final**.
   - ✅ CORRECTO: `` | Carpeta de la versión | `src/main/java/com/educaflow/tramites/mi_tramite/v1/` | `` → `src/main/java/com/educaflow/tramites/mi_tramite/v1`
   - ❌ INCORRECTO: validar la celda tal cual y abortar con un **ERROR falso** porque "no empieza por `src/main/java/`" (empieza por un backtick).
3. **MUST** validar que declara **una sola** ruta y que empieza por `src/main/java/com/educaflow/tramites/`.
4. **MUST** validar que esa carpeta **existe** y contiene un `TipoExpedienteInstance.xml`; si no, **MUST NOT** continuar (falta ejecutar `/sdd-implementer`).
5. Compón el destino **sustituyendo el prefijo** `src/main/java/com/educaflow/` por `src/test/e2e/`, conservando **todos** los segmentos intermedios de agrupación.
6. Sin `design/design.md`, sin esa fila, valor que no valida o carpeta inexistente → **ERROR** y detente.
   **MUST NOT** inventar la carpeta ni caer al nombre del draft.

- ✅ CORRECTO (con segmentos de agrupación): `…/tramites/mi_tramite/alumno/v2/` → `src/test/e2e/tramites/mi_tramite/alumno/v2/`
- ❌ INCORRECTO: `src/test/e2e/tramites/mi_tramite/` (la carpeta del **trámite**: mezclaría los tests de `v1` y `v2`)
- ❌ INCORRECTO: `src/test/e2e/mi-tramite-nuevo/` (nombre del draft, no replica el código)

La profundidad del destino es variable (3 o más niveles bajo `src/test/e2e/`): el import de `_support/auth.ts` **MUST** calcularse contando los segmentos reales → `generation.md` §7.

### 3.2 Qué es la UI de un expediente

Lo necesitan el generador (para pilotar) y el sanador (para diagnosticar):

- **Crear un expediente**: menú **«Mis trámites» → «Nuevo trámite»** (el asistente de `system/ventanilla/views/nuevoexpediente/`, cuyo `CLAUDE.md` describe sus tres pantallas y sus `data-testid`).
  Eso dispara el evento inicial y abre el formulario del estado inicial con el expediente ya creado.
  **No** hay botón «Nuevo» de un grid.
- **Abrir un expediente ya creado**: por las **listas** del menú, localizándolo por su número.
  **Ninguna lista fija el perfil**: al pulsar la fila el servidor abre el expediente con el perfil **real** del usuario sobre él (el del estado actual si lo ostenta, y si no el primero que tenga, con la vista genérica de solo lectura).
  Dónde está cada expediente:
  - Para quien lo registró (`CREADOR`): «Mis trámites» → «Pendientes de mí» (el estado espera al creador), «En tramitación» (espera a otro) o «Finalizados» (cerrado).
    `data-testid`: `item:misTramites-menuitem` y `item:misTramites-{pendientesDeMi|enTramitacion|finalizados}-menuitem`.
  - Para quien tramita (`TRAMITADOR`, `SECRETARIO`, `DIRECTOR`…): «Tramitación» → «Pendientes de mí» (el estado espera a un perfil que el usuario tiene) o «Jefatura de estudios» / «Secretaría» → «Abiertos» / «Cerrados» (todos los de esa unidad en sus centros).
    `data-testid`: `item:tramitacion-menuitem` → `item:tramitacion-pendientesDeMi-menuitem`, o el submenú de dos niveles `item:tramitacion-{jefaturaDeEstudios|secretaria}-menuitem` → `item:tramitacion-{jefaturaDeEstudios|secretaria}-{abiertos|cerrados}-menuitem`.
  - El administrador: «Tramitación» → «Todos los centros» → «Abiertos» / «Cerrados» / «Todos».
- **CRITICAL — «todo en solo lectura» NO es «lista equivocada»**: significa que ese **usuario no tiene el perfil del estado**.
  Un test de solo lectura se monta eligiendo el **usuario**, no la lista; el mismo perfil que eligió la vista es el que autoriza el evento.
- **CRITICAL — un perfil sin lista propia no existe**: `SECRETARIO`, `DIRECTOR` o `AUDITOR` entran por «Tramitación» igual que `TRAMITADOR`; «Pendientes de mí» lista lo que espera a cualquier perfil que el usuario tenga.
- **Cabecera** (panel «Información general»): campos **«Creado por»**, **«Fase»**, **«Estado»**, **«Fecha último estado»** y botón «Ver el historial de estados».
  **Es donde se comprueba a qué fase y estado llega el expediente**, por su título visible (no por el `UPPER_SNAKE_CASE`); la forma de asertarlo → `generation.md` §7.
- **Footer**: un botón por evento disponible.
  **El título del botón es lo que se pulsa; su `name` es el `<EVENTO>`.**
  Los mensajes de validación salen en un **recuadro rojo** del footer (lista de mensajes con el título del campo en negrita), **no** como toast ni modal.
- **`EXIT` y `DELETE` recargan la aplicación entera** (`refresh-app`): tras ellos hay que volver a navegar desde el menú.
- La firma en cliente con AutoFirma **no es automatizable**: llega `[-]` y va por la **vía manual** (§3.4); **MUST NOT** devolver `UNRESOLVED` por ello, ni pilotarla, ni simularla → `generation.md` §9.

### 3.3 Qué hace idempotente a un test de expediente

Lo identifica el **número de expediente** que asigna el servidor: capturarlo, localizar por él (nunca "el primero" ni por nombre del trámite) y teardown solo si el estado final ofrece `DELETE` → `generation.md` §5.

### 3.4 Tests manuales — los que necesitan a una persona

Un test que el índice marcó `- [-]` (`Manual: sí` en su descripción) se materializa igual, pero **sin ejecutarse** (`SKILL.md` §2.6).
Lo que esta plantilla fija:

| Qué | Cómo |
|---|---|
| **Marca en el `.spec.ts`** | el tag `@manual` en las opciones del `test(...)`, más un comentario de cabecera con el motivo (`generation.md` §6.1) |
| **Cómo se ejecuta** | `E2E_MANUAL=1 npx playwright test --grep @manual --headed` — con una persona delante que realiza el paso manual |
| **Qué pasa en CI/CD** | **nada**: `playwright.config.ts` lleva `grepInvert: /@manual/` salvo que se pase `E2E_MANUAL=1`, así que la suite los excluye **por defecto**, sin depender de que nadie recuerde un flag |
| **Puerta de regresión** (§6) | por lo anterior, la suite completa **no** los ejecuta: no pueden ponerla roja ni colgarla |

- **MUST NOT** usar el tag `@manual` en un test que sí se puede automatizar: quedaría fuera de CI para siempre.
- **MUST NOT** usar `test.skip`/`test.fixme` en su lugar: lo dan por muerto y el verificador los trata como señal de trampa.

---

## 4. Gestión de la app (la ejecuta el MOTOR, no los subagentes)

El motor deja la app respondiendo `200` antes de generar el primer test y la para al terminar.
**MUST** seguir estos comandos al pie de la letra.

### 4.1 Comprobar si está levantada

```bash
[ -f ports.env ] && . ./ports.env   # APP_PORT del worktree; 8080 si no hay ports.env
curl -s -o /dev/null -w "%{http_code}" "http://localhost:${APP_PORT:-8080}"
```

### 4.2 Limpiar el puerto `<APP_PORT>` (antes de arrancar)

**CRITICAL**: una instancia previa colgada hace que el connector falle el bind en silencio.

- Ejecuta **tal cual** el bloque de «Parar la app» de [`agent_docs/deploy.md`](../../../../agent_docs/deploy.md#parar-la-app): mata **solo** el PID que escucha en `<APP_PORT>`, y solo si es del usuario actual y de este worktree, y espera a que el puerto quede libre.
- Si el puerto lo ocupa otra cosa (el contenedor `/build`, otro worktree, otro usuario u otro programa), el bloque no la toca y lo dice: el motor para con `BLOCKED: el puerto <APP_PORT> lo ocupa <quién>` (`SKILL.md` Outline); **MUST NOT** buscar otra forma de liberarlo.
- **MUST NOT** matar por nombre o línea de comandos (`pkill -f`, `killall`, `kill $(pgrep …)`) ni con `fuser -k`/`lsof … | xargs kill` a pelo: alcanzan los procesos del contenedor `/build`, de otros worktrees y el propio shell.

### 4.3 Arrancar (tarea tracked en segundo plano)

Usa **siempre** `./run.sh`, con `Bash`, `run_in_background: true` y `dangerouslyDisableSandbox: true` (`run.sh` escribe en `~/.gradle`, fuera del sandbox), redirigiendo el log:

```bash
exec ./run.sh > src/test/e2e/.app.log 2>&1
```

**Sondea** hasta `200` repitiendo el `curl` de §4.1 con `Monitor`/reintentos, **LIMIT** ~420 s por ventana, varias ventanas si hace falta.

Qué mirar en el log si no llega a `200`:

- `BUILD FAILED` antes de levantar → falló `GenerateStatesTask` (proyecta `States` desde `TipoExpedienteInstance.xml`) o `viewProcessorTask` (preprocesa los `views.xml` de cada fase).
- «The content of element 'object-views' is not complete» → un `<object-views>` sin hijos: la app queda en pie **sin vistas ni menús** y sin `BUILD FAILED`.

### 4.4 Ejecutar un `.spec.ts` (lo hace el motor tras el generador / tras cada `CORREGIDO`)

```bash
npx playwright test {ruta del .spec.ts} --project=chromium --reporter=line
```

Exit code `0` = **GREEN**; distinto de `0` = **RED** (pasa la salida al sanador).
La app **MUST** estar en `200` antes de ejecutar.

**CRITICAL — `--reporter=line` es obligatorio**: el reporter `html` del `playwright.config.ts` tiene `open: 'on-failure'` y al fallar deja el comando colgado.

### 4.5 Parar (al terminar, §10 del skill)

Ejecuta **tal cual** el bloque de «Parar la app» de [`agent_docs/deploy.md`](../../../../agent_docs/deploy.md#parar-la-app), con las mismas restricciones que en §4.2: solo el PID que escucha en `<APP_PORT>`, solo si es tuyo y de este worktree, y **MUST NOT** `pkill -f`/`killall`/`fuser -k`.

> El log `src/test/e2e/.app.log` es del motor; no se commitea y los subagentes lo ignoran.

### 4.6 Limpiar sesiones de navegador huérfanas (entre subagentes)

**CRITICAL**: un Chromium headless o un worker de Playwright **huérfano** bloquea la sesión MCP del siguiente generador/sanador durante minutos.
El motor **MUST** barrerlos **antes de lanzar cada generador**; **MUST NOT** matar el **server MCP** de Playwright (`run-test-mcp-server`), solo los procesos de navegador/worker de test:

```bash
pkill -9 -f 'workerProcessEntry|chrome-headless-shell' 2>/dev/null; true
```

---

## 5. Cabecera-banner del snapshot (la escribe el MOTOR en la Fase 2)

Al copiar un `t-NNN-<slug>.desc.md` de `test-e2e-desc/` al destino, el motor **antepone** este bloque **justo después del frontmatter** (para no romper `type:`/`id:`), dejando el resto del contenido **verbatim**:

```markdown
<!-- ARTEFACTO GENERADO por /sdd-create-tests-e2e — NO editar a mano.
     Snapshot "as-tested": copia de la descripción que pasó al depurar con /sdd-debug-with-test-e2e-desc.
     Fuente: .sdd/drafts/{carpeta-iniciativa}/test-e2e-desc/{fichero}.desc.md
     Iniciativa: {carpeta-iniciativa}
     Test: {T-NNN}  |  Origen ESC: {ESC-NNN, leído de la línea "Origen ESC:" del propio fichero}
     Para regenerar: /sdd-create-tests-e2e (sobrescribe desde la fuente). -->
```

**CRITICAL — `Iniciativa:` es parte de la identidad del test**: `T-NNN` y `ESC-NNN` son locales a cada iniciativa y varias comparten esta carpeta, así que sin ese campo dos tests distintos se confundirían.
Su valor es el **nombre de la carpeta** de la iniciativa, sin `.sdd/drafts/` ni barra final.
**MUST NOT** omitirse ni abreviarse.

**Variante para un test MANUAL** (`- [-]`, §3.4): nadie lo ha ejecutado, así que el motor sustituye la segunda línea del banner por estas dos:

```markdown
     Snapshot NO VERIFICADO: este test es MANUAL y no se ha ejecutado nunca de forma desatendida.
     Su .spec.ts lleva el tag @manual; se lanza con: E2E_MANUAL=1 npx playwright test --grep @manual --headed
```

- ✅ CORRECTO: el banner va entre el `---` de cierre del frontmatter y el `# T-NNN — …`.
- ❌ INCORRECTO: ponerlo **antes** del frontmatter (rompería el parseo de `type:`/`id:`), o reescribir el cuerpo del test.
- ❌ INCORRECTO: dejarle a un test manual el banner «as-tested» — afirmaría una verificación que no ha ocurrido.

---

## 6. Puerta de regresión (la ejecuta el MOTOR, tras persistir los tests nuevos)

Tras dejar verdes y verificados todos los tests de la iniciativa y **antes** de parar la app (§4.5), el motor **MUST** ejecutar **toda** la suite E2E persistida:

```bash
npx playwright test src/test/e2e --project=chromium --reporter=line
```

**CRITICAL — una versión NUEVA nunca superseda; una MODIFICACIÓN in situ sí puede.** Se distinguen por el `design.md`:

- Una versión nueva (`<vN+1>`) vive en su propia carpeta de código y de tests, así que no invalida los tests de la anterior; su `design.md` **no** lleva subsección de supersedidos.
- Una **modificación in situ** (el `design.md` trae la fila «Modificación de» en «Identidad del trámite y del tipo») cambia la versión bajo sus tests existentes y puede invalidar alguno **a propósito**.
  Esos —y solo esos— los declara su `design.md` en la subsección `### Tests E2E supersedidos` de `## 13. Tests` (`sdd-designer/template-expediente/tests-supersedidos.md`), cada línea con la ruta del `.spec.ts`, el ID de spec que lo invalida y el motivo.

Por cada test **de otra iniciativa** que salga rojo:

- Si su ruta figura en `### Tests E2E supersedidos` del `design.md` de **esta** iniciativa → el motor **retira** el par (`git rm` del `.desc.md` y del `.spec.ts`) y lo lista en el informe final como "supersedido por {ID de spec}".
- Si **no** figura → `REGRESION: <test>`: el motor **MUST** reportarlo al usuario y **parar**, sin retirar el test y sin tocar código.
  Salidas: `/sdd-debug-with-test-e2e-desc` si el arreglo es de código, `/sdd-designer` en modo Revisar si el fallo es del diseño, o declarar el superseding en el diseño si el cambio era intencionado.

**MUST NOT** retirar un par que no esté declarado, ni siquiera "porque ya hay una versión nueva".
Sin `design.md` (modo `--out=`) no existe la subsección: **MUST** tratar **cualquier** rojo ajeno como `REGRESION` y **MUST NOT** retirar nada.

Un test rojo **de esta misma iniciativa** aquí se trata como un **RED** del bucle de sanación (§4.4).

- ✅ CORRECTO: un `t-0NN-*.spec.ts` de la `v1` sale rojo tras implementar la `v2` → `REGRESION: <test>`: reportar y parar (el `design.md` de `v2` no puede supersedir tests de otra versión).
- ✅ CORRECTO: `t-004-rechazo-sin-motivo.spec.ts` de la `v1` sale rojo tras una **modificación** de la `v1` que hace obligatorio el motivo, y está listado como supersedido por `VAL-REVISION-PENDIENTE_REVISION-RECHAZAR-002` → retirar el par y reportarlo.
- ❌ INCORRECTO: retirar un rojo ajeno que **no** está declarado como supersedido, o dar el skill por terminado sin ejecutar la suite completa.
