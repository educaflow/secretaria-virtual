# Plantilla de implementación de un sistema — guía e índice

Esta carpeta define todo lo específico de convertir un diseño (`design.md`) en código real de un sistema/subsistema de EducaFlow; el skill `sdd-implementer` aporta solo el flujo.
Este `README.md` es el único fichero que el skill conoce por nombre y lo leen los cuatro subagentes (→ `SKILL.md` §"2.2 El README es el contrato único"); desde él cada uno sigue solo a los ficheros de §1 que su rol necesita (§2).
Contrato fijo (entrada `design.md` con `type: design`; salida en `implementation/` y en `src/main/...`, `src/test/...`) → `SKILL.md` §"1. Entrada y salida"; todo lo demás lo define esta plantilla.

---

## 1. Ficheros de esta carpeta de plantillas

Quién lee cada uno: columna «Lee de esta plantilla» de §2.

| Fichero | Qué define |
|---|---|
| `README.md` | Esta guía: estructura de entrada/salida, contexto del proyecto y lo común a los roles (lo leen todos). |
| `decomposition.md` | Descomponer el diseño en tareas: qué tareas, agrupación, orden, skills por tarea, texto verbatim, propagación de contratos, plantillas `task_NN.md` / `tasks.md` y checklist. |
| `implementation.md` | Materializar una tarea: XML literales, `menus.xml`, delegación del Java, conflictos/bloqueos. |
| `materializar-java.md` | Delegación del Java en `developer-code-implementer` y superficie cerrada (§2 de `implementation.md`). |
| `materializar-xml.md` | XML `Crear`/`Modificar`, comprobación de conservación y fusión de `menus.xml` (§3 de `implementation.md`). |
| `tokens-bloqueo.md` | Cuándo detenerse y qué token usar (§5 de `implementation.md`). |
| `tests-code.md` | Código de los tests unitarios (JUnit 5 + Mockito) desde `design/test-unit-desc.md`: ubicación en `src/test/...`, skills y delegación. |
| `plantilla-tarea-test.md` | Plantilla del `<texto del prompt>` de una tarea de test. |
| `build.md` | Verificar el build: comando (`./gradlew clean build --info`), criterio de éxito y reporte JSONL. |
| `build-corrector.md` | Qué puede y qué no puede tocar el corrector-build (§4 de `build.md`). |
| `build-conformidad.md` | Chequeo de conformidad de superficie (§5 de `build.md`). |

---

## 2. Tareas de los cuatro subagentes

> **Común a los cuatro:** **MUST** leer este `README.md` y seguir desde él a los ficheros que su rol necesite.
> **MUST NOT** copiar ningún bloque explicativo de la plantilla a los ficheros de salida.
> Sin `AskUserQuestion` → `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

| Rol | Qué hace | Entrada propia | Lee de esta plantilla | Resultado |
|---|---|---|---|---|
| **descomponedor** (§2.1) | Lee el diseño y escribe las tareas | `{iniciativa}/design`, sobre todo `design.md` (tabla de ficheros y pasos) y las descripciones de tests si existen | `decomposition.md`; `tests-code.md` y `plantilla-tarea-test.md` si el diseño describe tests unitarios (`design/test-unit-desc.md`) | `{iniciativa}/implementation/` con las tareas, su índice y los ficheros propagados |
| **implementador** (§2.2) | Materializa una tarea en el árbol | la ruta de su `task_NN.md` + `{iniciativa}/design` | `implementation.md`; `materializar-xml.md` en tareas de XML o `menus.xml`; `materializar-java.md` en tareas de Java o tests; `tests-code.md` solo en tareas de tests; `tokens-bloqueo.md` ante un bloqueo | la tarea materializada en `src/main/...` o `src/test/...` |
| **verificador-build** (§2.3) | Compila y reporta | el árbol del proyecto | `build.md` (comando, criterio de éxito, JSONL); `build-conformidad.md` tras `BUILD SUCCESSFUL` | `OK-COMPILA`, la lista de errores o `BLOCKED` |
| **corrector-build** (§2.4) | Corrige los errores de compilación | el árbol + la lista de errores | `build.md` + `build-corrector.md` + `implementation.md` (qué puede tocar) + `materializar-java.md` (al corregir Java) | el árbol corregido en sitio |

Solo el descomponedor lee el diseño íntegro; verificador-build y corrector-build trabajan sobre el código ya escrito.

### 2.1 descomponedor — lee el diseño y escribe las tareas

**Tarea:** escribir en `{iniciativa}/implementation/` una tarea por fichero (agrupando los fuertemente acoplados), cada una con sus skills y el texto del diseño que la describe, más el índice y los ficheros de contrato propagados.

- Sin código en `src/...` → `SKILL.md` §"7. Fase 2 — Descomponer (subagente descomponedor)".
- Antes de darla por terminada → checklist de `decomposition.md` §7.

### 2.2 implementador — materializa una tarea

**Tarea:** colocar los XML ya materializados, fusionar menús y delegar el Java y los tests en `developer-code-implementer`.

- XML contrato fijo, no se regeneran → `implementation.md` §1.
- Cargar skills con `Skill` y delegar verbatim → `materializar-java.md`.
- No adivinar ante un bloqueo → `../prompts/implementador.md`; el token (`CONFLICT` / `BLOCKED` / `DESIGN-ERROR` / `DESIGN-ERRATA` / `STOP-LIMIT`) → `tokens-bloqueo.md`.

### 2.3 verificador-build — compila y reporta

**Tarea:** compilar con el comando que prescribe la plantilla y reportar si pasa o los errores.

- Éxito incluye los tests unitarios del build → `build.md` §2.
- Lo ejecuta el propio subagente con `Bash` y no corrige nada → `../prompts/verificador-build.md`.

### 2.4 corrector-build — corrige los errores de compilación

**Tarea:** corregir en sitio los errores reportados por el verificador-build, sin tocar lo que el contrato prohíbe.

- Delegar el Java con los skills de la tarea de origen → `build-corrector.md`.
- XML materializados como fuente de verdad, sin editarlos (XML mal → `DESIGN-ERRATA` / `DESIGN-ERROR`) y solo lo reportado, sin reescribir lo que funciona → `../prompts/corrector-build.md`.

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

Copia tal cual de los XML → `implementation.md` §1.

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

`implementation/test-e2e-desc.md` es contrato fijo → `decomposition.md` §5.

---

## 4. Contexto del proyecto a cargar

- Ningún rol carga skills por defecto: los del implementador van por tarea en cada `task_NN.md` (→ `decomposition.md` §3); verificador-build y corrector-build solo los que la tarea afectada implique.
- Arquitectura, capas, tipos de usuario y árbol de subsistemas: el `CLAUDE.md` del proyecto y los de cada carpeta, cuando el contrato lo pida.
- **MUST NOT** usar como referencia el código de `expedientes`/`tramites` (siguen otra arquitectura); diseños de otras iniciativas → `SKILL.md` §"2.1 El diseño es la fuente de verdad".
