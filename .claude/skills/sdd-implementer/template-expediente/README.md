# Plantilla de implementación de un tipo de expediente — guía e índice

Esta carpeta define **todo lo específico de convertir el DISEÑO (`design.md`) de un trámite y su tipo de expediente en código real** del árbol del proyecto; el motor `sdd-implementer` solo aporta el flujo (→ `SKILL.md` §2.2 "El README es el contrato único").

Lo leen los cuatro subagentes; cada uno lee **solo los ficheros de esta carpeta que su tarea necesita** (§3, columna «Lee de esta plantilla»).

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

| Fichero | Qué define |
|---|---|
| `README.md` | Esta guía/índice: estructura de entrada/salida, contexto del proyecto a cargar y principios comunes a todos los roles. |
| `decomposition.md` | Cómo descomponer el diseño en tareas: orden obligatorio, texto verbatim por tarea, skills por tarea, propagación de `test-e2e-desc.md`, plantillas de `task_NN.md` / `tasks.md` y checklist. |
| `implementation.md` | Cómo materializar una tarea: XML verbatim, `.java`/`.kt` sobre el esqueleto de `CreateFilesTask`, prohibiciones duras y tokens de bloqueo. |
| `materializar-xml.md` | Mapeo origen → destino de los XML y el `.puml`, y la copia encima del esqueleto (§2 de `implementation.md`). |
| `createfilestask.md` | Ejecución y verificación de `CreateFilesTask` (§3 de `implementation.md`). |
| `materializar-java.md` | Rellenar `.java`/`.kt` sobre el esqueleto delegando en `developer-code-implementer` (§4 de `implementation.md`). |
| `tokens-bloqueo.md` | Qué token usar y qué es errata y qué error de diseño en este artefacto (§6 de `implementation.md`). |
| `build.md` | Cómo verificar y corregir el build: comando, *sandbox*, criterio de éxito y formato JSONL. |
| `build-corrector.md` | Qué puede y qué no puede tocar el corrector-build (§4 de `build.md`). |
| `build-conformidad.md` | Chequeo de conformidad de superficie y de inventario (§5 de `build.md`). |
| `catalogo-errores.md` | Catálogo de errores típicos: síntoma, causa, qué lo caza y corrección (§6 de `build.md`). |
| `tests-code.md` | Qué tests se generan (ninguno propio salvo su §4) y cómo se tratan `test-e2e-desc.md` y `test-unit-desc.md`. |
| `tests-existentes.md` | Qué exige cada test existente de `tiposexpedientes` (H1…P1) (§2 de `tests-code.md`). |

---

## 2. Estructura de entrada y de salida

### 2.1 Entrada — la carpeta `design/`

El diseñador (`/sdd-designer`) dejó en `{iniciativa}/design/` **exactamente** esta estructura:

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
└── design/
    ├── design.md                          ← índice (frontmatter type: design + template: heredada de la spec)
    ├── TramiteInstance.xml                ← XML materializado, listo para copiar
    ├── TipoExpedienteInstance.xml         ← XML materializado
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
  Que falte el de una fase, o que llegue con el `<object-views>` sin ningún hijo, es un **DESIGN-ERROR**: un `<object-views>` vacío tumba el arranque y el build no lo detecta.
- **MUST NOT** existir ningún `.java` ni `.kt` en `design/`: el código se **describe** en `design.md` §8, §9 y §10 y se escribe aquí.
- `log_best.txt`, `log_revision.txt` y `log_revision_unit-test.txt` son logs del designer: **MUST NOT** tratarse como diseño ni generar tareas.

El `design.md` tiene **exactamente** estas 15 secciones, con estos títulos y en este orden:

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

§8, §9 y §10 son la **especificación quirúrgica** del código y van verbatim en cada tarea de `.java`/`.kt` → `decomposition.md` §4.1.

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
    ├── estados.png                      ← generado (→ implementation.md §5)
    ├── InitialEventManagerImpl.java
    ├── <fase>/PhaseEventManagerImpl.java
    ├── <fase>/StateEventValidatorImpl.kt
    ├── <fase>/views.xml
    └── documentospdf/<doc>.xml, documentospdf/_<fragmento>.xml
```

- Nada bajo `src/test/...` salvo la excepción de una clase auxiliar aislable → `tests-code.md` §1 y §4.
- Ficheros generados que **MUST NOT** escribirse → `implementation.md` §5 "Prohibiciones duras".
- `implementation/test-e2e-desc.md` es contrato fijo hacia abajo → `decomposition.md` §5.

---

## 3. Tareas de los cuatro subagentes

Todos reciben este `README.md` y la carpeta `{iniciativa}/design`; el implementador, además, la ruta de su tarea, y el corrector-build las líneas JSONL de errores.

**Común a los cuatro:**
- **MUST** leer este `README.md` y seguir desde él a los ficheros que su tarea necesite.
- **MUST NOT** copiar ningún bloque explicativo de la plantilla a los ficheros de salida.
- Bloqueos con el token de su rol (→ `../prompts/<rol>.md`).

| Rol | Qué hace | Entrada propia | Lee de esta plantilla | Resultado |
|---|---|---|---|---|
| **descomponedor** (§3.1) | Lee el diseño y escribe las tareas en el orden obligatorio | la carpeta `design` | `decomposition.md`; `tests-code.md`; `createfilestask.md` §3 (al escribir la tarea 3) | `implementation/` con `task_NN.md`, `tasks.md` y `test-e2e-desc.md` |
| **implementador** (§3.2) | Materializa **una** tarea en el árbol | la ruta de una tarea | `implementation.md` y, según la tarea, `materializar-xml.md` (XML o `.puml`), `createfilestask.md` (tarea de `CreateFilesTask`), `materializar-java.md` (`.java`/`.kt`), `tests-existentes.md` (código o XML); `tokens-bloqueo.md` ante un bloqueo; `tests-code.md` si la tarea lo referencia | la tarea materializada bajo `src/main/...` |
| **verificador-build** (§3.3) | Compila y reporta (no corrige) | el árbol del proyecto | `build.md`; `build-conformidad.md` tras `BUILD SUCCESSFUL` | `OK-COMPILA`, el JSONL de errores o `BLOCKED` |
| **corrector-build** (§3.4) | Corrige en sitio los errores reportados | el JSONL de errores | `build.md`, `build-corrector.md`, `implementation.md` (qué puede tocar); `catalogo-errores.md` al diagnosticar; `materializar-java.md` al delegar; `tests-existentes.md` al leer un fallo de test; `tests-code.md` §1 al tocar o leer un test que falla | el árbol corregido |

### 3.1 descomponedor — lee el diseño y escribe las tareas

**Tarea:** leer **entera** la carpeta `{iniciativa}/design` y escribir las tareas en `{iniciativa}/implementation/`, en el **orden obligatorio** de `decomposition.md` §2, cada una con sus skills y el texto del `design.md` que la especifica copiado **verbatim**; más el índice `tasks.md` y la copia literal de `test-e2e-desc.md`.

- Número de tareas → `decomposition.md` §2.
- Sin código en `src/...` → `SKILL.md` §7; checklist final → `decomposition.md` §7.

### 3.2 implementador — materializa una tarea

**Tarea:** dada **una** tarea de `{iniciativa}/implementation/`, materializarla en el árbol del proyecto → `implementation.md` §1 (copiar XML/`.puml`, ejecutar `CreateFilesTask`, rellenar `.java`/`.kt` sobre el esqueleto).

- XML del diseño = contrato fijo, se copian sin regenerar → `materializar-xml.md` §2.
- Cargar los skills de la tarea con `Skill` y delegar en `developer-code-implementer` → `materializar-java.md`.
- Ante un bloqueo, token según `tokens-bloqueo.md` §6; nunca adivinar (→ `../prompts/implementador.md`).

### 3.3 verificador-build — compila y reporta

**Tarea:** compilar con el comando de `build.md` §1, aplicar el chequeo de `build-conformidad.md` §5 y reportar.

- Quién ejecuta el comando → `SKILL.md` §2.2; que no corrige → `../prompts/verificador-build.md`.

### 3.4 corrector-build — corrige los errores

**Tarea:** dada la lista JSONL del verificador-build, corregir los errores en sitio sin tocar lo que el contrato prohíbe.

- Qué puede tocar, fuente de verdad y tokens → `build-corrector.md` (parte genérica → `../prompts/corrector-build.md`).
- Tests de `tiposexpedientes` y `views` intocables → `tests-code.md` §1.

### 3.5 Perfil del rol

Cada `prompts/<rol>.md` del motor toma de aquí el perfil con el que trabaja su subagente:

| Rol | Perfil |
|---|---|
| **descomponedor** | experto arquitecto en Java y el framework Axelor |
| **implementador** | experto arquitecto en Java y el framework Axelor |
| **verificador-build** | experto en build Java/Gradle sobre Axelor |
| **corrector-build** | experto arquitecto en Java y el framework Axelor |

---

## 4. Contexto del proyecto a cargar

Los skills técnicos van **por tarea** en cada `task_NN.md`: cuáles lleva cada una (mínimos, `k-secure-coding` CRITICAL en todo `.java`/`.kt`/`domains.xml`) → `decomposition.md` §3; cómo los carga el implementador → `materializar-java.md`.
Son `k-tramite`, `k-tipo-expediente`, `k-validaciones`, `k-secure-coding`, `k-i18n` y `k-code-quality`.

### 4.1 CRITICAL — aquí el código real de `tramites/` SÍ es referencia legítima

- **Es legítimo** leer los trámites de `src/main/java/com/educaflow/tramites/` para ver cómo se resuelve un patrón (la forma de un `PhaseEventManagerImpl`, el DSL de un `StateEventValidatorImpl`, un `views.xml` de fase, un documento de `documentospdf/`, un `<extra-code-model>`).
- **SHOULD** consultarse cuando el diseño describe una acción cuya sintaxis exacta no está en la especificación (firma en servidor, visor de PDF embebido, maestro-detalle).
- **CRITICAL — la fuente de verdad sigue siendo el diseño.** Otro trámite enseña **cómo se escribe**, nunca **qué hay que escribir**: **MUST NOT** copiarse de él un campo, estado, evento, panel, botón, documento ni regla de validación que el `design.md` de esta iniciativa no declare (lo reporta `build-conformidad.md` §5).
- Diseños de otras iniciativas → `SKILL.md` §2.1.

- ✅ CORRECTO: mirar un `PhaseEventManagerImpl` existente para ver cómo se escribe una llamada a `CertificadoDigitalService.getByCentroCargo` y replicar **la forma**, con el cargo, el rectángulo y el documento que dice **este** diseño.
- ❌ INCORRECTO: copiar de él un `trigger<Evento>` entero, o añadir un campo o un botón «porque el otro trámite lo tiene» sin que este diseño lo declare.
