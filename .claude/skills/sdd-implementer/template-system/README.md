# Plantilla de implementación de un sistema — guía e índice

Esta carpeta define todo lo específico de convertir un diseño (`design.md`) en código real de un sistema/subsistema de EducaFlow; el skill `sdd-implementer` aporta solo el flujo y lo lee todo de aquí.
Este `README.md` es el único fichero que el skill conoce por nombre y lo leen los cuatro subagentes (→ `SKILL.md` §"2.2 El README es el contrato único"); desde él cada uno sigue solo a los ficheros de §1 que su rol necesita (§2).
Contrato fijo (entrada `design.md` con `type: design`; salida en `implementation/` y en `src/main/...`, `src/test/...`) → `SKILL.md` §"1. Entrada y salida"; todo lo demás lo define esta plantilla.

---

## 1. Ficheros de esta carpeta de plantillas

| Fichero | Qué define | Quién lo lee |
|---|---|---|
| `README.md` | Esta guía/índice: estructura de entrada/salida, contexto del proyecto y lo común a los roles. | Todos. |
| `decomposition.md` | Cómo descomponer el diseño en tareas: qué tareas crear (XML, Java, tests unitarios), cómo agrupar los ficheros acoplados, el orden, los skills por tarea, el texto del diseño a copiar verbatim, la propagación de los ficheros de contrato, las plantillas exactas de `task_NN.md` / `tasks.md` y el checklist. | El **descomponedor** (§2.1). |
| `implementation.md` | Cómo materializar una tarea: copiar literalmente los XML materializados, fusionar y validar `menus.xml`, delegar el Java en `developer-code-implementer`, y el manejo de conflictos/bloqueos. | El **implementador** (§2.2); el **corrector-build** (§2.4) para saber qué puede tocar. |
| `tests-code.md` | Cómo generar el código de los tests unitarios (JUnit 5 + Mockito) desde `design/test-unit-desc.md`: ubicación en `src/test/...`, skills y delegación en `developer-code-implementer`. | El **descomponedor** (§2.1, tareas de test); el **implementador** (§2.2, materializarlas). |
| `build.md` | Cómo verificar y corregir el build: comando (`./gradlew clean build`), criterio de éxito, reporte JSONL, fallos persistentes y qué puede tocar el corrector. | El **verificador-build** (§2.3); el **corrector-build** (§2.4). |

---

## 2. Tareas de los cuatro subagentes

Todos reciben las mismas rutas de entrada (este `README.md` y la carpeta `{iniciativa}/design`); el implementador recibe además la ruta de su tarea y el corrector-build las líneas JSONL de errores.
El contrato de tokens y la orquestación los fija el skill; aquí solo se delimita el trabajo de cada rol.

> **Común a los cuatro:** **MUST** leer este `README.md` y seguir desde él a los ficheros que su rol necesite.
> **MUST NOT** copiar ningún bloque explicativo de la plantilla a los ficheros de salida.
> **MUST NOT** usar `AskUserQuestion`: el bloqueo se reporta con el token del rol (→ `SKILL.md` §"6. Fases con subagentes — patrón común del prompt").

**Resumen por rol** (detalle en §2.1–§2.4):

| Rol | Escenario — qué hace | Entrada propia | Lee de esta plantilla | Resultado |
|---|---|---|---|---|
| **descomponedor** (§2.1) | **Lee el diseño y escribe las tareas** | la carpeta `{iniciativa}/design` | `decomposition.md`; `tests-code.md` (para las tareas de test) | la carpeta `{iniciativa}/implementation/` con las tareas, su índice y los ficheros propagados |
| **implementador** (§2.2) | **Materializa una tarea** en el árbol | la carpeta `design` + la ruta de **una** tarea | `implementation.md`; `tests-code.md` si la tarea es de tests | la tarea materializada en `src/main/...` o `src/test/...` |
| **verificador-build** (§2.3) | **Compila y reporta** | el árbol del proyecto | `build.md` (comando, criterio de éxito, formato de error) | `OK-COMPILA`, la lista de errores o `BLOCKED` (no corrige) |
| **corrector-build** (§2.4) | **Corrige** los errores de compilación | el árbol + la lista de errores | `build.md` + `implementation.md` (qué puede tocar) | el árbol corregido en sitio |

Solo el descomponedor lee el diseño íntegro; el implementador carga los skills que su tarea lista; verificador-build y corrector-build trabajan sobre el código ya escrito.

### 2.1 descomponedor — lee el diseño y escribe las tareas

**Tarea:** leer `{iniciativa}/design` y escribir en `{iniciativa}/implementation/` la lista de tareas, una por fichero (agrupando los fuertemente acoplados), cada una con sus skills y el texto del diseño que la describe; más el índice y los ficheros de contrato propagados.

- **Lee de esta plantilla:** `decomposition.md`; y `tests-code.md` para las tareas de tests unitarios (desde `design/test-unit-desc.md`), si el diseño los describe.
- **Entrada propia:** la carpeta `{iniciativa}/design`, sobre todo `design.md` (tabla de ficheros y secciones de pasos) y las descripciones de tests si existen.
- **MUST NOT** materializar código en `src/...`: solo escribe `implementation/` (→ `SKILL.md` §"7. Fase 2 — Descomponer (subagente descomponedor)").
- **MUST NOT** dar la descomposición por terminada sin pasar el checklist de `decomposition.md` §7.

### 2.2 implementador — materializa una tarea

**Tarea:** dada una tarea de `{iniciativa}/implementation/`, materializarla en el árbol del proyecto: colocar los XML ya materializados, fusionar menús, delegar el Java y los tests en `developer-code-implementer`.

- **Lee de esta plantilla:** `implementation.md`; y `tests-code.md` solo si la tarea es de tests.
- **Entrada propia:** la ruta de su `task_NN.md` y la carpeta `{iniciativa}/design`.
- Los XML materializados son contrato fijo y no se regeneran → `implementation.md` §1.
- Cargar los skills de la tarea con `Skill` y delegar con el texto verbatim → `implementation.md` §2.
- **MUST NOT** adivinar ante un bloqueo (→ `SKILL.md` §"9. Fase 4 — Implementar las tareas (un subagente por tarea)"); el token (`CONFLICT` / `BLOCKED` / `DESIGN-ERROR` / `DESIGN-ERRATA`) según `implementation.md` §5.

### 2.3 verificador-build — compila y reporta

**Tarea:** compilar el proyecto con el comando que prescribe la plantilla y reportar si pasa o los errores.

- **Lee de esta plantilla:** `build.md` (comando, criterio de éxito —incluye que pasen los tests unitarios del build— y formato JSONL).
- El comando lo ejecuta el propio subagente con `Bash` → `build.md` §1.
- **MUST NOT** corregir nada (→ `SKILL.md` §"10. Fase 5 — Verificar y corregir el build (bucle, LIMIT 20)"); corregir es del corrector-build (§2.4).

### 2.4 corrector-build — corrige los errores de compilación

**Tarea:** dada la lista de errores del verificador-build (§2.3), corregirlos en sitio sobre el árbol del proyecto, sin tocar lo que el contrato prohíbe.

- **Lee de esta plantilla:** `build.md` (qué resolver y qué puede tocar) e `implementation.md` (XML contrato fijo; el Java se corrige delegando en `developer-code-implementer`).
- Fuente de verdad: los XML materializados; **MUST NOT** editarlos; XML mal → `DESIGN-ERRATA` / `DESIGN-ERROR` → `build.md` §4.
- **Aplica** exactamente los errores reportados, sin reescribir lo que ya funciona.

---

## 3. Estructura de entrada y de salida

### 3.1 Entrada — la carpeta `design/`

Los nombres concretos los define la plantilla del designer; el descomponedor los descubre leyendo `design.md`.
A título orientativo:

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
└── design/
    ├── design.md                      ← índice (type: design) — la tabla de ficheros y los pasos
    ├── domains/<Entidad>.xml           ← XML materializados (ya validados con xmllint por el designer)
    ├── views/<Fichero>.xml
    ├── menus.xml                        ← porción de <menuitem> a fusionar
    ├── test-e2e-desc.md                 ← tests E2E (si los hay) — se propaga tal cual
    ├── test-unit-desc.md               ← descripción de los tests unitarios (si hay clases Java)
    └── rules/R-<Entidad>-NNN.md         ← reglas complejas (si las hay) — documentación referenciada
```

Los XML ya están validados con `xmllint`: se copian tal cual → `implementation.md` §1.

### 3.2 Salida — `implementation/` y el árbol del proyecto

La estructura interna de `implementation/` la fija `decomposition.md`.
A título orientativo:

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
└── implementation/
    ├── tasks.md                        ← índice de tareas con checkboxes de progreso (type: implementation-tasks)
    ├── task_01.md … task_NN.md          ← una tarea por fichero/componente (type: implementation-task)
    └── test-e2e-desc.md                 ← copia literal de design/test-e2e-desc.md (si existe) — la consume /sdd-debug-with-test-e2e-desc

src/main/java/com/educaflow/…           ← XML materializados colocados/fusionados + código Java
src/test/java/com/educaflow/…           ← tests unitarios (JUnit+Mockito)
```

`implementation/test-e2e-desc.md` es contrato fijo hacia abajo (lo ejecuta `/sdd-debug-with-test-e2e-desc`): **MUST NOT** modificarlo, resumirlo ni renumerarlo (`decomposition.md`).

---

## 4. Contexto del proyecto a cargar

- Ningún rol carga skills por defecto desde aquí: los del implementador van por tarea en cada `task_NN.md` (los pone el descomponedor según `decomposition.md`) y los carga con `Skill` antes de implementar; verificador-build y corrector-build solo los que la tarea afectada implique.
- Referencia de arquitectura, capas, tipos de usuario y árbol de subsistemas: el `CLAUDE.md` del proyecto y los `CLAUDE.md` de cada carpeta, cuando el contrato lo pida.
- **MUST NOT** usar como referencia el código de `expedientes`/`tramites` (siguen otra arquitectura); diseños de otras iniciativas → `SKILL.md` §"2.1 El diseño es la fuente de verdad".
