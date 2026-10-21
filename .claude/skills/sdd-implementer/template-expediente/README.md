# Plantilla de implementación de un tipo de expediente — guía e índice

Esta carpeta define **todo lo específico de convertir el DISEÑO (`design.md`) de un trámite y su tipo de expediente en código real** del árbol del proyecto; el motor `sdd-implementer` solo aporta el flujo (→ `SKILL.md` §2.2 "El README es el contrato único").

Este `README.md` lo leen los cuatro subagentes y, según su rol, cada uno hace una tarea distinta:

- **descomponedor** — lee el diseño y **escribe la lista de tareas** en `implementation/` (§3.1).
- **implementador** — coge **una** tarea y la **materializa** en el árbol del proyecto (§3.2).
- **verificador-build** — **compila** el proyecto y reporta si pasa o los errores (§3.3).
- **corrector-build** — **corrige** los errores que el verificador-build reportó (§3.4).

Cada subagente lee **solo los ficheros de esta carpeta que su tarea necesita** (§1).

> **Contrato fijo** (entrada `design.md` con `type: design`; salida en `implementation/` y en `src/main/...`): → `SKILL.md` §1 "Entrada y salida". Todo lo demás lo define esta plantilla.

---

## 0. REGLA DE GENERALIDAD — léela antes que nada

**CRITICAL.** Esta plantilla describe **el patrón**, nunca un trámite concreto.

- **MUST NOT** aparecer en la parte normativa el nombre de ningún trámite, fase, estado, evento, campo, enum, perfil ni panel reales: se usan **placeholders** (§0.1).
- **MUST NOT** escribirse ninguna regla que solo valga para un número fijo de fases, estados, eventos, documentos PDF o perfiles. El patrón **MUST** funcionar con **1..N fases**; **0..N** documentos PDF; firma **en cliente, en servidor, en ambas o en ninguna**; **0..N** registros de entrada/salida; estados **con y sin** `profile`.
- Todo ejemplo va en un bloque que empieza por `> **Ejemplo** (ilustrativo, NO normativo):`, con nombres inventados.

### 0.1 Placeholders

| Placeholder | Significado | Forma |
|---|---|---|
| `<tramite>` | carpeta del trámite bajo `com/educaflow/tramites/` (puede llevar segmentos de agrupación) | `snake_case` |
| `<Code>` | `<code>` del `TramiteInstance.xml` | `UpperCamelCase`, sin guiones ni underscores |
| `<vN>` | carpeta de versión (`v1`, `v2`, …), posiblemente bajo segmentos de agrupación | `v` + número |
| `<VN>` | la versión en UpperCamel (`V1`, `V2`, …) | |
| `<Entidad>` | entidad JPA y **code del tipo de expediente** | `<Code><VN>` |
| `<basePackageName>` | paquete de la carpeta de versión | lo que sigue a `/java/`, con `/`→`.` |
| `<FASE>` / `<fase>` | `name` de una fase / su carpeta y paquete | `UPPER_SNAKE_CASE` / `toLowerCase` |
| `<ESTADO>` / `<Estado>` | `name` de un estado / en UpperCamel | `UPPER_SNAKE_CASE` / `UpperCamel` |
| `<EVENTO>` / `<Evento>` | `name` de un evento / en UpperCamel | `UPPER_SNAKE_CASE` / `UpperCamel` |
| `<PERFIL>` | valor del enum `Profile`: `CREADOR`, `TRAMITADOR`, `COLABORADOR`, `AFECTADO`, `SECRETARIO`, `DIRECTOR`, `AUDITOR` | `UPPER_SNAKE_CASE` |
| `<Campo>` | campo de la entidad, en UpperCamel para el getter | |
| `<doc>` | nombre base de un documento de `documentospdf/` | `camelCase` |
| `<carpeta de versión>` | `src/main/java/com/educaflow/tramites/<tramite>/<…segmentos…>/<vN>` | ruta desde la raíz del proyecto |

---

## 1. Ficheros de esta carpeta de plantillas

| Fichero | Qué define | Quién lo lee |
|---|---|---|
| `README.md` | **Esta guía/índice**: estructura de entrada/salida, contexto del proyecto a cargar y los principios comunes a todos los roles. | Los **cuatro** subagentes (es el contrato que el skill nombra). |
| `decomposition.md` | **Cómo descomponer el diseño en tareas**: el **orden obligatorio**, qué texto del `design.md` se copia verbatim en cada una, los skills por tarea, la propagación de `test-e2e-desc.md`, las **plantillas exactas** de `task_NN.md` / `tasks.md` y el checklist. | El **descomponedor** (§3.1). |
| `implementation.md` | **Cómo materializar una tarea**: qué XML se copian verbatim y a qué ruta, cómo se rellenan los `.java`/`.kt` **sobre el esqueleto** de `CreateFilesTask`, las prohibiciones duras y el manejo de `CONFLICT`/`BLOCKED`/`DESIGN-ERROR`/`DESIGN-ERRATA`. | El **implementador** (§3.2); el **corrector-build** (§3.4) lo consulta para saber qué puede tocar. |
| `build.md` | **Cómo verificar y corregir el build**: el comando, la nota del *sandbox*, el criterio de éxito, el formato JSONL, el chequeo de conformidad de superficie, qué puede y qué **NO** puede tocar el corrector y el catálogo de errores típicos. | El **verificador-build** (§3.3); el **corrector-build** (§3.4). |
| `tests-code.md` | **Qué tests se generan**: **ninguno propio**, salvo la excepción de su §4; qué exigen los tests ya existentes de `src/test/java/com/educaflow/tiposexpedientes/` y cómo se tratan `test-e2e-desc.md` y `test-unit-desc.md`. | El **descomponedor** (§3.1) y el **implementador** (§3.2). |

---

## 2. Estructura de entrada y de salida

### 2.1 Entrada — la carpeta `design/`

El diseñador (`/sdd-designer`) dejó en `{iniciativa}/design/` **exactamente** esta estructura:

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
└── design/
    ├── design.md                          ← índice (frontmatter type: design + template: heredada de la spec)
    ├── TramiteInstance.xml                ← XML materializado, listo para copiar (lleva los perfiles en su <acl>)
    ├── TipoExpedienteInstance.xml         ← XML materializado (y su <acl>, si lo lleva)
    ├── domains.xml                        ← XML materializado
    ├── views.xml                          ← XML materializado (form plantilla de la raíz de la versión)
    ├── estados.puml                       ← materializado
    ├── fases/<fase>/views.xml             ← XML materializado, uno por CADA fase declarada
    ├── documentospdf/<doc>.xml            ← XML materializado, uno por documento (0..N)
    ├── documentospdf/_<fragmento>.xml     ← XML materializado, 0..N fragmentos reutilizables
    ├── test-e2e-desc.md                   ← tests E2E en Given/When/Then
    └── test-unit-desc.md                  ← declaración de cobertura de los tests ya existentes
```

- **MUST** haber un `fases/<fase>/views.xml` por **cada** fase declarada en el `TipoExpedienteInstance.xml`, con la carpeta en **minúsculas**, y **ninguno** vacío.
  Que falte el de una fase, o que llegue con el `<object-views>` sin ningún hijo, es un **DESIGN-ERROR**: un `<object-views>` vacío tumba el arranque y el build no lo detecta (`build.md` §6).
- **MUST NOT** existir ningún `.java` ni `.kt` en `design/`: el código Java/Kotlin se **describe** en `design.md` §8, §9 y §10, y se escribe aquí.
- `log_best.txt`, `log_revision.txt` y `log_revision_unit-test.txt` son **logs del motor del designer**: **MUST NOT** tratarse como diseño ni generar tareas.

El `design.md` tiene **exactamente** estas 15 secciones, con estos títulos y en este orden (el descomponedor las usa para repartir el texto verbatim):

| # | Sección |
|---|---|
| 1 | Objetivo |
| 2 | Identidad del trámite y del tipo |
| 3 | Máquina de estados |
| 4 | Modelo |
| 5 | Documentos PDF |
| 6 | Ficheros a crear o modificar |
| 7 | Pasos |
| 8 | **Especificación del InitialEventManagerImpl** |
| 9 | **Especificación de los PhaseEventManagerImpl** |
| 10 | **Especificación de los StateEventValidatorImpl** |
| 11 | Reparto de reglas |
| 12 | Asignación de perfiles |
| 13 | Tests |
| 14 | Notas y supuestos |
| 15 | Checklist del diseñador |

§8, §9 y §10 son la **especificación quirúrgica** del código Java/Kotlin y van verbatim en cada tarea de `.java`/`.kt` → `decomposition.md` §4.1.

### 2.2 Salida — `implementation/` y el árbol del proyecto

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
└── implementation/
    ├── tasks.md                        ← índice de tareas con checkboxes (type: implementation-tasks)
    ├── task_01.md … task_NN.md          ← una tarea por fichero/componente (type: implementation-task)
    └── test-e2e-desc.md                 ← copia literal de design/test-e2e-desc.md

src/main/java/com/educaflow/tramites/<tramite>/
├── TramiteInstance.xml
└── <…segmentos…>/<vN>/
    ├── TipoExpedienteInstance.xml
    ├── domains.xml
    ├── views.xml
    ├── estados.puml
    ├── estados.png                      ← lo genera GenerateDocs; MUST NOT escribirse a mano
    ├── InitialEventManagerImpl.java
    ├── <fase>/PhaseEventManagerImpl.java
    ├── <fase>/StateEventValidatorImpl.kt
    ├── <fase>/views.xml
    └── documentospdf/<doc>.xml, documentospdf/_<fragmento>.xml
```

- Nada bajo `src/test/...` salvo la excepción de una clase auxiliar aislable → `tests-code.md` §1 y §4.
- Ficheros generados que **MUST NOT** escribirse (`i18n_*.csv`, `States.java`, `estados.png`, data-init, `build/`) → `implementation.md` §5 "Prohibiciones duras".
- `implementation/test-e2e-desc.md` es contrato fijo hacia abajo → `decomposition.md` §5.

---

## 3. Tareas de los cuatro subagentes

Todos reciben las **mismas rutas de entrada** (este `README.md` y la carpeta `{iniciativa}/design`); el **implementador** recibe además la ruta de su tarea, y el **corrector-build** las líneas JSONL de errores.

> **Común a los cuatro:** **MUST** leer este `README.md` y seguir desde él a los ficheros que su tarea necesite. **MUST NOT** copiar ningún bloque explicativo de la plantilla a los ficheros de salida. Bloqueos: con el token de su rol, nunca con `AskUserQuestion` (→ `SKILL.md` §6).

**Resumen por rol** (el detalle en §3.1–§3.4):

| Rol | Escenario — qué hace | Entrada propia | Lee de esta plantilla | Resultado |
|---|---|---|---|---|
| **descomponedor** (§3.1) | **Lee el diseño y escribe las tareas**, en el orden obligatorio | la carpeta `{iniciativa}/design` | `decomposition.md`; `tests-code.md` | `{iniciativa}/implementation/` con `task_NN.md`, `tasks.md` y `test-e2e-desc.md` |
| **implementador** (§3.2) | **Materializa una tarea** en el árbol | la carpeta `design` + la ruta de **una** tarea | `implementation.md`; `tests-code.md` si la tarea lo referencia | la tarea materializada bajo `src/main/...` |
| **verificador-build** (§3.3) | **Compila y reporta** | el árbol del proyecto | `build.md` | `OK-COMPILA`, el JSONL de errores o `BLOCKED` (no corrige) |
| **corrector-build** (§3.4) | **Corrige** los errores reportados | el árbol + el JSONL de errores | `build.md` + `implementation.md` | el árbol corregido en sitio |

### 3.1 descomponedor — lee el diseño y escribe las tareas

**Tarea:** leer **entera** la carpeta `{iniciativa}/design` (el `design.md` íntegro y los ficheros materializados) y escribir las tareas en `{iniciativa}/implementation/`, en el **orden obligatorio** de `decomposition.md` §2, cada una con sus skills y el texto del `design.md` que la especifica copiado **verbatim**; más el índice `tasks.md` y la copia literal de `test-e2e-desc.md`.

- Número de tareas (una por fase, nunca fijado a priori) → `decomposition.md` §2.
- **MUST NOT** materializar código en `src/...` (→ `SKILL.md` §7). **MUST NOT** terminar sin pasar el checklist de `decomposition.md` §7.

### 3.2 implementador — materializa una tarea

**Tarea:** dada **una** tarea de `{iniciativa}/implementation/`, materializarla en el árbol del proyecto → `implementation.md` §1 (copiar XML/`.puml`, ejecutar `CreateFilesTask`, rellenar `.java`/`.kt` sobre el esqueleto).

- XML del diseño = contrato fijo, se copian sin regenerar → `implementation.md` §2.
- Cargar los skills de la tarea con `Skill` y delegar en `developer-code-implementer` → `implementation.md` §4.
- Ante un bloqueo, token (`CONFLICT` / `BLOCKED` / `DESIGN-ERROR` / `DESIGN-ERRATA`) según `implementation.md` §6; nunca adivinar (→ `SKILL.md` §9).

### 3.3 verificador-build — compila y reporta

**Tarea:** compilar el proyecto con el comando de `build.md` §1, aplicar el chequeo de conformidad de `build.md` §5 y reportar (`OK-COMPILA`, JSONL o `BLOCKED`).

- El comando lo ejecuta el subagente con `Bash` → `build.md` §1; el motor nunca (→ `SKILL.md` §2.2).
- No corrige nada (→ `SKILL.md` §10).

### 3.4 corrector-build — corrige los errores

**Tarea:** dada la lista JSONL del verificador-build, corregir los errores en sitio sin tocar lo que el contrato prohíbe.

- Qué puede tocar, fuente de verdad (XML materializados y `design.md` §8/§9/§10, nunca editados para que cuadre el Java) y tokens `DESIGN-ERRATA: corrector-build` / `DESIGN-ERROR` → `build.md` §4.
- Tests de `tiposexpedientes` y `views` intocables → `tests-code.md` §1.

---

## 4. Contexto del proyecto a cargar

Los skills técnicos van **por tarea**, listados en cada `task_NN.md` (los pone el descomponedor según `decomposition.md` §3); el implementador los carga con `Skill` **antes** de implementar nada.

| Skill | Qué aporta |
|---|---|
| `k-tramite` | La carpeta `<tramite>/`, el `TramiteInstance.xml`, la i18n del nombre y los permisos para poder crear expedientes del trámite |
| `k-tipo-expediente` | Todo lo que hay dentro de una carpeta de versión: `TipoExpedienteInstance.xml`, fases y máquina de estados, `CreateFilesTask` y la clase `States` generada; `domains.xml`; `InitialEventManagerImpl` y `PhaseEventManagerImpl`; `StateEventValidatorImpl` y la frontera de confianza; el `views.xml` de la raíz y los de fase; el formato de `documentospdf/`; y las recetas (firmar, presentar por registro de entrada, versionar). Su `SKILL.md` indexa el fichero que toca en cada caso |
| `k-validaciones` | En qué capa vive cada `RES-`/`VAL-`/`RN-`/`RUI-`/`CC-` |
| `k-secure-coding` | Mass-assignment, `AllowProperties` por evento, campos que solo dicta el servidor, multi-centro/IDOR |
| `k-i18n` | `I18n.get(...)`, el sufijo `__!!`, cómo se traducen títulos y mensajes |
| `k-code-quality` | Calidad técnica del Java/Kotlin del proyecto (métodos, clases, idiomas, logger slf4j) |

Qué skill lleva cada tarea (mínimos obligatorios, `k-secure-coding` CRITICAL en todo `.java`/`.kt`/`domains.xml`) → `decomposition.md` §3.

### 4.1 CRITICAL — aquí el código real de `tramites/` SÍ es referencia legítima

Un tipo de expediente nuevo se escribe igual que los que ya existen (misma arquitectura), a diferencia de otros artefactos donde `expedientes`/`tramites` está excluido como referencia.

- **Es legítimo** leer los trámites de `src/main/java/com/educaflow/tramites/` para ver cómo se resuelve un patrón (la forma de un `PhaseEventManagerImpl`, el DSL de un `StateEventValidatorImpl`, un `views.xml` de fase, un documento de `documentospdf/`, un `<extra-code-model>`).
- **SHOULD** consultarse cuando el diseño describe una acción cuya sintaxis exacta no está en la especificación (firma en servidor, visor de PDF embebido, maestro-detalle).
- **CRITICAL — la fuente de verdad sigue siendo el diseño.** Otro trámite enseña **cómo se escribe**, nunca **qué hay que escribir**: **MUST NOT** copiarse de él un campo, estado, evento, panel, botón, documento ni regla de validación que el `design.md` de esta iniciativa no declare (superficie inventada, que reporta el chequeo de conformidad de `build.md` §5).
- Diseños, XML y carpeta `.sdd/` de **otras iniciativas**: **MUST NOT** usarse (→ `SKILL.md` §2.1).

- ✅ CORRECTO: mirar un `PhaseEventManagerImpl` existente para ver cómo se escribe una llamada a `almacenClaveResolver` y replicar **la forma**, con el cargo, el rectángulo y el documento que dice **este** diseño.
- ❌ INCORRECTO: copiar de él un `trigger<Evento>` entero, o añadir un campo o un botón «porque el otro trámite lo tiene» sin que este diseño lo declare.
