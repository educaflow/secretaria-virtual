# Plantilla de implementación de una feature libre («free») — guía e índice

Esta carpeta define lo específico de convertir el diseño de una feature libre en código real; el skill `sdd-implementer` aporta solo el flujo.

Las piezas, su ubicación y su orden los dicta el `design.md`; la plantilla fija el rigor: tareas verbatim, TDD (→ `decomposition.md` §2), superficie cerrada y build limpio.

Este `README.md` es el único fichero que el skill conoce por nombre (→ `SKILL.md` §2.2).

> **Contrato fijo** (entrada `design/design.md`, salida `implementation/` + árbol) → `SKILL.md` §1. La estructura interna de `implementation/` la define esta plantilla (§3.2).

---

## 1. Ficheros de esta carpeta de plantillas

Quién lee cada fichero → columna «Lee» de §2.

| Fichero | Qué define |
|---|---|
| `README.md` | Esta guía/índice: roles, estructura de entrada/salida, contexto. **MUST NOT** copiarse al output. |
| `decomposition.md` | Del diseño a las tareas: tabla de ficheros y «Pasos» del `design.md`, agrupación, orden TDD, skills por tarea, plantillas de `task_NN.md` y `tasks.md`, propagación de `test-e2e-desc.md` y checklist. |
| `implementation.md` | Materializar una tarea: XML del diseño literales, Java/Kotlin delegado en `developer-code-implementer`, superficie cerrada, `Crear`/`Modificar`, tokens de bloqueo, marcar `[x]`. |
| `tdd-pieza.md` | Cierre de la tarea de pieza con su test en verde (§3 de `implementation.md`). |
| `tests-code.md` | Código de los tests unitarios desde `design/test-unit-desc.md`: ubicación, skills y test antes que la pieza (fase red). |
| `plantilla-tarea-test.md` | Plantilla del `<texto del prompt>` de una tarea de test (la marca `(TDD red)` está en `decomposition.md` §6). |
| `build.md` | El build: comando, criterio de éxito (warnings de Error Prone, tests de arquitectura/vistas/orden de métodos, CPD y CRAP), formato JSONL de errores. |
| `build-corrector.md` | Qué puede tocar el corrector-build por `tipo` (§4 de `build.md`). |
| `build-conformidad.md` | Chequeo de conformidad de superficie, con el especial de feature libre (§5 de `build.md`). |

---

## 2. Tareas de los cuatro subagentes

Los cuatro reciben este `README.md`, la ruta de `design/` y su entrada propia.

> **Común a los cuatro:** **MUST** leer este `README.md` y seguir desde él a los ficheros que su tarea necesite. **MUST NOT** copiar bloques explicativos de la plantilla al output. `AskUserQuestion` y pegar en la respuesta contenido que ya está en disco, prohibidos → `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

| Rol | Qué hace | Entrada propia | Lee | Resultado |
|---|---|---|---|---|
| **descomponedor** (§2.1) | Escribe las tareas desde el diseño | `{iniciativa}/design` | `decomposition.md`, `tests-code.md`, `plantilla-tarea-test.md` (al escribir una tarea de test) | `implementation/` con `tasks.md`, `task_NN.md` y `test-e2e-desc.md` |
| **implementador** (§2.2) | Materializa una tarea | la ruta de su `task_NN.md` + `design/` | `implementation.md`, `tdd-pieza.md` (tarea de pieza con tarea de test previa), `tests-code.md` (solo si su tarea es de tests) | código en el árbol + `DONE`/`CONFLICT`/`BLOCKED`/`STOP-LIMIT`/`DESIGN-ERROR`/`DESIGN-ERRATA` |
| **verificador-build** (§2.3) | Compila y reporta | — | `build.md`, `build-conformidad.md` (tras `BUILD SUCCESSFUL`) | `OK-COMPILA`, `BLOCKED: …` o JSONL de errores |
| **corrector-build** (§2.4) | Corrige los errores reportados | las líneas JSONL | `build.md`, `build-corrector.md`; consulta `implementation.md` | código corregido + `CORREGIDO`/`BLOCKED`/`STOP-LIMIT`/`DESIGN-ERROR`/`DESIGN-ERRATA` |

### 2.1 descomponedor — lee el diseño y escribe las tareas

**Tarea:** leer `design.md` íntegro (y `test-unit-desc.md`, `test-e2e-desc.md`) y escribir `implementation/` → `decomposition.md`.

- **Orden TDD** (pareja test → pieza, consecutiva, por cada pieza de `test-unit-desc.md`) → `decomposition.md` §2.
- Nada en `src/` → `SKILL.md` §7; terminar pasando el checklist → `decomposition.md` §7.

### 2.2 implementador — materializa una tarea

**Tarea:** ejecutar **una** `task_NN.md` en el árbol del proyecto según su naturaleza.

- Cargar los skills de la tarea con `Skill` antes de implementar y delegar el Java/Kotlin en `developer-code-implementer` → `implementation.md` §2 y §4.
- Cierre de una tarea de **pieza** con su test en verde → `tdd-pieza.md`.
- XML del diseño como contrato fijo → `implementation.md` §1; superficie cerrada → `implementation.md` §2.1.

### 2.3 verificador-build — compila y reporta

**Tarea:** ejecutar **tú mismo** el comando de `build.md` §1 con `Bash` y reportar; corregir, prohibido → `../prompts/verificador-build.md`.

### 2.4 corrector-build — corrige los errores

**Tarea:** resolver cada línea JSONL del verificador-build tocando solo lo que `build-corrector.md` permite; un test en rojo (`tipo: TEST`) también va por `build-corrector.md`.

### 2.5 Perfil del rol

Cada `prompts/<rol>.md` del motor toma de aquí el perfil con el que trabaja su subagente:

| Rol | Perfil |
|---|---|
| **descomponedor** | experto arquitecto en Java y el framework Axelor |
| **implementador** | experto arquitecto en Java y el framework Axelor |
| **verificador-build** | experto en build Java/Gradle sobre Axelor |
| **corrector-build** | experto arquitecto en Java y el framework Axelor |

---

## 3. Estructura de entrada y de salida

### 3.1 Entrada — la carpeta `design/`

```
design/
├── design.md             ← cabecera con **Ubicación del código:** y **Carpeta de tests E2E:**; tabla «Ficheros a crear o modificar»; «Piezas»; «Estrategia de verificación»; «Pasos»
├── test-e2e-desc.md      ← se propaga verbatim
├── test-unit-desc.md     ← origen de las tareas de test (TDD)
├── domains/ views/ menus.xml data-init/   ← solo si el diseño los materializó
```

### 3.2 Salida — `implementation/` y el árbol del proyecto

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/
└── implementation/
    ├── tasks.md                 ← índice con checkbox por tarea (type: implementation-tasks)
    ├── task_01.md … task_NN.md  ← una tarea por fichero (type: implementation-task)
    ├── test-e2e-desc.md         ← copia literal de design/test-e2e-desc.md (contrato hacia abajo)
    └── log_*.txt / error_design.log   ← los escribe el MOTOR

src/main/…  src/test/java/…  src/main/resources/…   ← el código, donde diga el design.md
```

---

## 4. Contexto del proyecto a cargar

- Los skills los fija **cada tarea** en su `## Skills a usar` → `decomposition.md` §3; ningún rol carga skills «por defecto».
- `CLAUDE.md` del proyecto y los `CLAUDE.md` de las carpetas que la tarea toca (`base/`, `subsystem/tramitador/`, `subsystem/expedientes/`, `tramites/actos/`, `tramites/operaciones/`, `tramites/shared/` si aplica).
- `agent_docs/deploy.md` para los comandos de Gradle (compilar, ejecutar un test concreto).
- `design.md` de otras iniciativas como referencia, prohibido → `SKILL.md` §2.1.
