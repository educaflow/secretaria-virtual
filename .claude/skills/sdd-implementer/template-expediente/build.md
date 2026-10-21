# Contrato de build — verificar y corregir la compilación

Lo leen el **verificador-build** (`README.md` §3.3) y el **corrector-build** (`README.md` §3.4): cómo compilar, qué cuenta como éxito, cómo reportar y qué puede tocar el corrector.
El bucle lo orquesta el motor (`SKILL.md` §10).
Los placeholders son los de `README.md` §0.1.

---

## 1. Comando de compilación

El verificador-build **MUST** compilar con:

```bash
./gradlew clean build
```

Ese comando compila Java y Kotlin, genera (`States`, entidades y `Repository`, vistas preprocesadas, `documentospdf`, `i18n_*.csv`, data-init), ejecuta **todos** los tests (incluidos `com/educaflow/tiposexpedientes` y `com/educaflow/views`) y regenera `estados.png`: el fallo de **cualquiera** de esos pasos es un fallo del build.

- **MUST NOT** usarse `./gradlew run` ni `--debug-jvm`.
- **MUST NOT** lanzarse `./run.sh` en este rol: arranca el servidor y bloquea.
- Lo ejecuta el propio verificador-build con `Bash` (nunca el motor: `SKILL.md` §2.2).

### 1.1 CRITICAL — nota de entorno: el *sandbox* y Gradle

El sandbox de `Bash` impide escribir en `.gradle/` y en `build/`; Gradle falla entonces por **creación de directorio**, no por el proyecto. Síntomas literales:

```
Cannot create directory '…/.gradle/…'
Failed to create parent directory '…/build/…'
```

- **MUST**: ante cualquiera de esos errores, reintentar el **mismo** comando con `dangerouslyDisableSandbox: true` antes de reportar nada.
- **MUST NOT** reportarse un fallo de creación de directorio como error del build.
- **MUST NOT** cambiarse el comando, añadirse flags ni tocarse ningún fichero para sortear el sandbox.
- Solo si el reintento sin sandbox falla por la misma causa → bloqueo de entorno (`BLOCKED:`), no JSONL.
- ✅ CORRECTO: `Failed to create parent directory` → relanzar con `dangerouslyDisableSandbox: true` → `BUILD SUCCESSFUL` → `OK-COMPILA`.
- ❌ INCORRECTO: emitir `{"id":"E-001","tipo":"COMPILE",…,"mensaje":"Cannot create directory '.gradle/8.5'",…}` sin haber reintentado sin sandbox.

---

## 2. Criterio de éxito

- **Éxito** = `BUILD SUCCESSFUL` (incluye los tests de `src/test/java/com/educaflow/tiposexpedientes/` y de `src/test/java/com/educaflow/views/`) **Y** sin warning de Error Prone en `src/` (§2.1) **Y** §5 sin hallazgos → responde exactamente `OK-COMPILA`.
- **Fallo** = error de compilación, warning de Error Prone en `src/`, test que falla o hallazgo de §5 → JSONL de §3.
- **Bloqueo** = el build no se puede ni ejecutar por el entorno (falta una herramienta, no hay red, la BD no responde) → primera línea `BLOCKED: {motivo}` (`SKILL.md` §10). **MUST NOT** inventarse un JSONL.

**CRITICAL** — los tests de `tiposexpedientes` son la verificación de forma del tipo frente a su `TipoExpedienteInstance.xml` y su `domains.xml`: un fallo suyo **es** un fallo del trámite. **MUST NOT** darse el build por bueno si alguno falla. Qué exige cada uno: `tests-code.md` §2.

### 2.1 Warnings de Error Prone

Corre dentro de `javac` (`agent_docs/deploy.md`, «Análisis estático»); sus avisos no rompen el build: salen como `warning: [NombreDelCheck] …` precedidos de ruta y línea.
Solo analiza Java: en el `.kt` no se buscan.

- **MUST** guardar la salida completa del build y buscar `warning: [` en ficheros bajo `src/` (lo generado bajo `build/`, `States.java` incluido, está excluido).
- **MUST NOT** deducir «sin warnings» de un build incremental; por eso el comando es `clean build`.
- Cada warning es una línea JSONL con `tipo: WARNING`; **MUST NOT** responder `OK-COMPILA` mientras quede alguno.
- ✅ CORRECTO: `BUILD SUCCESSFUL` con un `warning: [MissingOverride]` en un `PhaseEventManagerImpl.java` → una línea `tipo: WARNING`, no `OK-COMPILA`.
- ❌ INCORRECTO: `OK-COMPILA` sin haber buscado `warning: [` en la salida.

---

## 3. Formato de reporte de errores (verificador-build)

Formato y campos del JSONL (`id`, `tipo`, `fichero`, `ubicacion`, `tarea`, `mensaje`, `correccion`; una línea por error, sin texto fuera) → `SKILL.md` §10.
Valores de `tipo` en este artefacto:

- `COMPILE` — error del compilador o de una tarea de generación del build.
- `WARNING` — aviso de Error Prone (§2.1).
- `TEST` — test que falla.
- `CONFORMANCE` — superficie o inventario no declarados (§5).

`tarea` es la `task_NN.md` de `implementation/` de la que probablemente proviene: le dice al corrector qué skills aplican.

> **Ejemplo** (ilustrativo, NO normativo), con nombres inventados:
>
> ```jsonl
> {"id":"E-001","tipo":"TEST","fichero":"src/main/java/com/educaflow/tramites/solicitud_de_ejemplo/v1/revision/PhaseEventManagerImpl.java","ubicacion":"PhaseEventManagerTest [E3]","tarea":"task_07.md","mensaje":"[E3] Falta el método onEnterPendiente anotado con @OnEnterState","correccion":"Añadir onEnterPendiente(SolicitudDeEjemploV1, EventContext) anotado @OnEnterState, con cuerpo vacío, según la lista de onEnter de design.md seccion 9."}
> ```

- ❌ INCORRECTO: `BUILD FAILED, hay 3 errores` (prosa); `OK-COMPILA` con un test de `tiposexpedientes` fallando; una línea por un error de sandbox (§1.1).

---

## 4. Qué puede y qué NO puede tocar el corrector-build

El corrector-build resuelve cada línea JSONL:

- **MUST** corregir el Java y el Kotlin del trámite (`InitialEventManagerImpl.java`, `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt`), delegando en `developer-code-implementer` tras cargar los skills de la tarea de origen (`tarea`).
- **CRITICAL — los XML del diseño ya colocados son contrato fijo**: `TramiteInstance.xml`, `TipoExpedienteInstance.xml`, `domains.xml`, los `views.xml` (raíz y fases), los `documentospdf/*.xml` y `estados.puml` son copias verbatim de `design/`. **MUST NOT** editarse para que cuadre el Java: se corrige el Java. Si el error apunta a un XML del diseño, primera línea `DESIGN-ERRATA: corrector-build` + líneas `ERRATA:` si es errata pequeña (`SKILL.md` §2.4), o `DESIGN-ERROR: {motivo detallado}` si no; la columna «Corrección» de §6 dice cuál en cada caso típico.
- `tipo: WARNING`: corrige como indica el check (suele traer `Did you mean …`). `@SuppressWarnings("NombreDelCheck")` en el sitio concreto **solo** ante falso positivo, con el motivo en un comentario. **MUST NOT** desactivarse el check en `build.gradle`.
- **CRITICAL — MUST NOT** editarse, debilitarse ni excluirse los tests de `tiposexpedientes` ni de `views`: si uno falla, el fallo está en el trámite → `tests-code.md` §1.
- `i18n_es.csv`/`i18n_ca.csv`, `States.java`, `estados.png`, `<extra-code-model>`, `build/`: → `implementation.md` §5.
- **MUST NOT** legitimarse superficie no diseñada: un método, clase o acción que compila pero que ninguna tarea ni sección del `design.md` declara se **elimina**, no se amplía la especificación. Antes, **MUST** comprobarse con `git diff` / `git log` si preexistía a la iniciativa: si preexistía, **MUST NOT** eliminarse — detente y repórtalo.
- Tokens (`CORREGIDO`, `BLOCKED: {motivo}`), sin `AskUserQuestion` → `SKILL.md` §10; fallo persistente entre iteraciones → `SKILL.md` §10.

---

## 5. Chequeo de conformidad (verificador-build)

Compilar y pasar los tests no detecta lo escrito **de más**, y el bucle de build tiende a legitimarlo: por eso, **solo** con `BUILD SUCCESSFUL`, el verificador-build **MUST** ejecutar este chequeo antes de `OK-COMPILA`.

### 5.1 Conformidad de superficie de las clases

Qué exigen los tests sobre esa superficie: `tests-code.md` §2.

1. Superficie **declarada**: unión de §8, §9 y §10 del `design.md` (copiadas en las `task_NN.md`): lista de `trigger<Evento>`, lista de `onEnter<Estado>`, tablas de cobertura de cada fase y el único `triggerInitialEvent`.
2. Superficie **real**: métodos anotados `@WhenEvent`, `@OnEnterState` y `@BeanValidationRulesForStateAndEvent` de cada clase del trámite, más los métodos y clases públicos añadidos.
3. Compara y **MUST** reportar como `CONFORMANCE`:
   - un anotado que **sobra** (su evento, estado o pareja no está declarado para **esa** fase);
   - uno que **falta**;
   - un método **renombrado** o con **firma distinta** de la declarada;
   - cualquier clase, método público, campo o constante **añadido** que ninguna sección del `design.md` liste.
4. Los métodos **preexistentes** a la iniciativa (no añadidos por su `git diff`) **MUST NOT** reportarse.

### 5.2 Conformidad de inventario de ficheros

Compara los ficheros **reales** de la carpeta del trámite con la tabla `## 6` del `design.md` (copiada en las tareas). **MUST** reportar como `CONFORMANCE` cualquiera **de más** y cualquiera **de menos**.

**Exclusiones** (no se comparan en ninguna dirección):

| Excluido | Motivo |
|---|---|
| `**/estados.png` | Lo genera `GenerateDocs`. Ni su presencia ni su ausencia son hallazgo. El `.puml` **sí** se compara |
| `documentospdf/originales/**` | Material de entrada aportado a mano, no producto de la cadena |
| `build/**` y todo lo generado (`States.java`, data-init de trámites/tipos, vistas preprocesadas, PDFs compilados) | No están en `src/` |

**CRITICAL — excepción de los `i18n_*.csv`**: excluidos por nombre, **pero** un `i18n_es.csv` o `i18n_ca.csv` presente en el `git diff` de la iniciativa bajo `src/main/java/com/educaflow/tramites/…` **MUST** reportarse como `CONFORMANCE` bloqueante con la corrección de **borrarlo** (→ `implementation.md` §5).

### 5.3 Formato del hallazgo

Línea JSONL de §3 con `tipo: CONFORMANCE`, `tarea` = la más cercana (o `null`) y `correccion` = eliminar lo que sobra o añadir lo que falta según el diseño; si falta en el diseño, volver a `/sdd-designer`.

> **Ejemplo** (ilustrativo, NO normativo), con nombres inventados:
>
> ```jsonl
> {"id":"E-004","tipo":"CONFORMANCE","fichero":"src/main/java/com/educaflow/tramites/solicitud_de_ejemplo/v1/revision/PhaseEventManagerImpl.java","ubicacion":"triggerArchivar","tarea":"task_07.md","mensaje":"Metodo @WhenEvent triggerArchivar cuyo evento ARCHIVAR no esta declarado en ningun <state> de la fase REVISION ni en design.md seccion 9.","correccion":"Eliminar triggerArchivar: es superficie inventada (build.md seccion 4)."}
> ```

---

## 6. Catálogo de errores típicos de este artefacto

La columna «lo caza» indica qué lo detecta (IDs de test: `tests-code.md` §2).

| Síntoma | Causa | Lo caza | Corrección |
|---|---|---|---|
| `No existe el panel con nombre: <panel>` | Un `<include-panels>` de un `views.xml` de fase referencia un panel que el form plantilla de la raíz no declara | El build (falla al preprocesar) | Los dos `views.xml` son contrato fijo e incoherentes entre sí: **DESIGN-ERRATA** si el panel existe en la plantilla con otro nombre (unificar el nombre); **DESIGN-ERROR** si la plantilla no lo tiene. **MUST NOT** añadirse el panel a mano |
| `The content of element 'object-views' is not complete` al arrancar, y la app queda **sin vistas, sin menús y sin data-init** | Un `views.xml` de fase quedó **vacío** (sin ningún hijo; los comentarios XML no cuentan). Lo valida el `ViewLoader` **al arrancar**, no en build | Nadie en build | **DESIGN-ERROR** (→ `README.md` §2.1). **MUST NOT** «arreglarse» borrando el fichero ni rellenándolo a mano |
| `EXIT` aparece en el atributo `events` de un `<state>` | `TramitadorController` intercepta `EXIT` **antes** del `Tramitador`: nunca llega al manager ni al validador, así que declararlo genera código muerto | Y1/Y2 indirectamente; conformidad §5.1 | **DESIGN-ERRATA**: el `TipoExpedienteInstance.xml` del diseño debe decir el `events` sin `EXIT`. `EXIT` es un **botón puro de UI**, solo va en el `<footer>`. **MUST NOT** quitarse en el árbol |
| `<button name="">` en un `views.xml` de fase | Cáscara de `CreateFilesTask` que no se sobrescribió con el XML del diseño | **Y1** | Recopiar el `views.xml` del diseño encima (`implementation.md` §2.1) |
| `IllegalArgumentException` en runtime al transicionar; en build, referencia a `States` de otro paquete | El `import` de `States` apunta a **otro tipo o versión** (típico al duplicar una versión). **Compila** y revienta en runtime | **R1** | Cambiar el `import` al `States` de la **propia** versión (`<basePackageName>.States`; → `tests-code.md` §2.2) |
| Enum del `domains.xml` que colisiona con el de otro tipo | Todos los tipos comparten el paquete `com.educaflow.subsystem.expedientes.db`: un enum sin el sufijo `<Entidad>` choca con el homónimo de otro tipo | El compilador | **DESIGN-ERRATA**: el `domains.xml` del diseño debe decir el enum con el sufijo `<Entidad>` (y sus usos en el resto del diseño, igual) |
| Falta `getDocumentoPdf` / falta el enum `TipoDocumentoPdf` en la entidad | El `domains.xml` usa `<extra-code>` (inyecta en el `Repository`) en vez de `<extra-code-model>` (inyecta en la **entidad**) | El compilador, al usarlo desde un `trigger*` | **DESIGN-ERRATA**: el `domains.xml` del diseño debe decir `<extra-code-model>` |
| Falla el test `ExpresionesDeDocumentoTest` (**P1**) | Una expresión Groovy de un `documentospdf/*.xml` no compila contra la entidad: propiedad inexistente o FQCN que no resuelve (enum de otra versión) | El test P1, en `./gradlew test` | **DESIGN-ERRATA**: el `documentospdf/*.xml` del diseño debe decir la expresión con la propiedad o el FQCN correctos; en el `Motivo`, el error del compilador que trae el mensaje |
| El evento que genera el PDF falla con `RuntimeException` («Error evaluando la expresión…», «debe devolver Boolean») | Una expresión Groovy que **compila** revienta con los datos (relación a `null` en mitad de la cadena, patrón de fecha inválido), o un `visible`/`<check>` no devuelve `Boolean`; el generador aborta a propósito | **Nadie** en build | Se detecta al ejecutar el evento con datos reales. Lo que depende de un dato opcional se protege con `visible`. Si el `documentospdf/*.xml` del diseño está mal → **DESIGN-ERRATA** con la expresión, el patrón o el `visible` corregidos |
| Un texto sale solo en castellano, o mal traducido | `<valenciano>` puesto **vacío** (→ solo castellano) frente a **omitido** (→ lo traduce el build); ponerlos como **atributos** en vez de elementos hijos también los pierde | **Nadie** en build | **DESIGN-ERRATA**: el `documentospdf/*.xml` del diseño debe omitir el `<valenciano>` vacío, o llevar como elementos hijos lo que puso como atributos |
| `No se ha encontrado el método: getForState<Estado>InEvent<Evento>` en runtime | Falta un método del validador: se recorre **estado a estado**, así que un mismo evento en tres estados son **tres** métodos (en el manager, **un solo** trigger) | **V1** | Añadir el método que falta según la tabla de cobertura de `design.md` §10 |
| `onEnter<Estado>` o `trigger<Evento>` en la clase de **otra** fase | El trigger va en el manager de la fase del estado **desde el que se dispara**; el `onEnter` en el de la fase del estado **al que se llega** | **E2** / **E4** | Mover el método a la clase de la fase que le corresponde |
| `triggerInitialEvent` declarado en un `PhaseEventManagerImpl` | El evento inicial es **del tipo**, no de una fase | **E5** | Eliminarlo; el único va en `InitialEventManagerImpl`, en la **raíz** de la versión |
| El botón de un evento no aparece, o el expediente se atasca sin error | Falta el `<form state profile>` de un estado con `profile` y eventos, o falta el botón de un evento declarado | **X2** / **Y2** | El `views.xml` de fase es contrato fijo → **DESIGN-ERROR** |
| Dos forms con el mismo `(state, profile)` | Producen el mismo nombre de vista y Axelor se queda con **la última** | **X3** | **DESIGN-ERROR** |
| Un botón del footer no dispara nada | Su `onClick` no incluye `subsysTramitador-event-action` (una cadena `serial:` **MUST** terminar en ella) | **Y3** | **DESIGN-ERRATA**: el `views.xml` del diseño debe decir el `onClick` terminado en `subsysTramitador-event-action` |
| El trámite revienta al abrirlo con «No existe el tipo de expediente para el tramite» | `<defaultTipoExpediente>` no apunta al **nombre de la carpeta** de versión; el data-init deja la columna a `null` y nadie avisa en build | **T1** | **DESIGN-ERRATA**: el `TramiteInstance.xml` del diseño debe decir en `<defaultTipoExpediente>` el nombre de la carpeta de versión |
| **NPE** al crear el registro de entrada | `personaSolicitante` o `personaInteresada` a `null`; nada lo verifica en build | **Nadie** | Si `design.md` §8 lo declara y falta en el código → corregir el Java; si §8 no lo declara y algún `trigger*` crea registro de entrada → **DESIGN-ERROR** |
| Falta el `estados.png`, o está desincronizado con el `.puml` | `GenerateDocs` es incremental por fecha | Nadie | Relanzar `./gradlew -q GenerateDocs` (→ `implementation.md` §5.1). **MUST NOT** editarse el PNG |
| Aparecen `i18n_es.csv` / `i18n_ca.csv` en la carpeta del trámite | Alguien los escribió a mano | Conformidad §5.2 | **Borrarlos** (→ `implementation.md` §5) |
