# Plantilla de diseño de una feature libre («free») — guía e índice

Esta carpeta define **todo lo específico de convertir una especificación de feature libre en un DISEÑO**; el skill `sdd-designer` aporta solo el flujo.
Feature libre: la que no encaja en otra plantilla (toca varios sistemas, es transversal —seguridad, i18n, infraestructura, configuración…—, vive en `base` o no es sistema/subsistema ni tipo de expediente).

**La libertad de esta plantilla es de forma, no de rigor.**
No hay esquema de entidad/servicio/controlador ni de fases: el diseñador decide arquitectura, estructura y piezas, pero explicitando y justificando cada decisión y con trazabilidad y regla de tests de `design-contract.md` (§3 `## 6`).

Este `README.md` es **el único fichero que el skill conoce por nombre**; lo leen los nueve roles (§2), y cada uno lee desde él **solo los ficheros de esta carpeta que su tarea necesita**.
Entrada (`specification.md`) y salida (`design/` con `design.md`, `type: design` + `template:`) las garantiza el skill.

---

## 1. Ficheros de esta carpeta de plantillas

Qué lee cada rol: columna «Lee de esta plantilla» de §2.

---

## 2. Tareas de los nueve roles

Rutas de entrada, tokens y orquestación: los fija el skill.

> **Común a los nueve:** reglas comunes → `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes». **MUST NOT** copiar ningún bloque explicativo de la plantilla al `design.md`.

| Rol | Escenario — qué hace | Entrada propia | Lee de esta plantilla | Resultado |
|---|---|---|---|---|
| **Diseñador** (§2.1) | **Crea** un diseño desde cero | spec (+ guías) + contexto del proyecto (§4) | `design-contract.md` + `tests-e2e.md` (siempre que la spec tenga escenarios, lo normal) | la carpeta `design_<n>/` completa |
| **Juez** (§2.2) | **Elige** entre dos diseños, con ventajas **y defectos** de cada uno | las dos carpetas `design_<n>/` | `design-contract.md` (criterios) + `validacion.md` §2 d (ubicación) | el ganador + ventajas/defectos de cada uno |
| **Enriquecedor** (§2.5) | **Detecta** ventajas de los descartados que faltan y defectos del ganador que persisten | `design/` ganadora + `log_best.txt` | `design-contract.md` | la lista de mejoras (no las aplica) |
| **Crítico** (§2.9), uno por lente | **Critica** la calidad con una sola lente | `design/` ganadora + el rasero de su lente | `design-contract.md` | la lista de críticas (no las aplica) |
| **Verificador** (§2.3) | **Busca problemas** de cumplimiento | `design/` ganadora | `validacion.md`; consulta `design-contract.md` / `tests-e2e.md` para saber qué debería existir | la lista de fallos, o conforme |
| **Corrector** (§2.4) | **Corrige** fallos, **incorpora** mejoras y **aplica** críticas | `design/` + la lista | `validacion.md` + `design-contract.md`; `tests-e2e.md` solo si un fallo afecta a `test-e2e-desc.md` | `design/` corregida en sitio |
| **test-unitarios** (§2.6) | **Describe** los tests unitarios de las piezas con lógica | `design/` (sobre todo `design.md`) + spec | `tests-unitarios.md` | `design/test-unit-desc.md` |
| **verificador-test-unitarios** (§2.7) | **Comprueba** la coherencia de `test-unit-desc.md` con el diseño | `test-unit-desc.md` + `design.md` | `tests-unitarios-coherencia.md` | la lista de incoherencias, o conforme |
| **corrector-test-unitarios** (§2.8) | **Corrige** `test-unit-desc.md` | `test-unit-desc.md` + la lista | `tests-unitarios.md` + `tests-unitarios-coherencia.md` §7.2 | `test-unit-desc.md` corregido |

### 2.0 Perfil del rol y rasero de calidad

**Perfil del rol**:

- diseñador, juez, enriquecedor, verificador y corrector: arquitecto experto en Java y el framework Axelor.
- crítico: crítico de diseño senior en Java y el framework Axelor.
- test-unitarios, verificador-test-unitarios y corrector-test-unitarios: experto en tests unitarios del stack del proyecto (Java sobre Axelor/Guice/JPA).

**Rasero de calidad** (`k-code-quality`):

- diseñador y enriquecedor: `.claude/skills/k-code-quality-disenyo/disenyo.md` (prueba del segundo desarrollador; una ventaja que añade un olor no es ventaja).
- juez: `disenyo.md` y, para las clases y métodos que describan los diseños, las reglas de **clases (SOLID)** y de **métodos** de `k-code-quality-estructura` (`metodos.md`, `clases.md`).
- crítico: el de la fila de su lente (§2.9).

### 2.1 Diseñador — crea un diseño

**Tarea:** producir un **diseño completo y autosuficiente** en `design_<n>/` desde la spec (y las guías), siguiendo `design-contract.md` al pie de la letra.

- **Produce:** `design.md`, `test-e2e-desc.md` y los XML que permita `design-contract.md` §4.
- Decisiones de ubicación obligatorias: `design-contract.md` §3 `## 2` y §8.
- Antes de darlo por terminado: `checklist-disenador.md`.
- **MUST NOT** inventar funcionalidad que la spec no pide.

### 2.2 Juez — elige entre dos diseños

**Tarea:** decidir cuál de **dos** diseños **cumple mejor** la spec, las guías y `design-contract.md` (cobertura, ubicación justificada, reglas fijas de arquitectura, estrategia de verificación completa y justificada, superficie mínima), detallando ventajas y defectos de **cada uno**.

- **En una feature libre pesa especialmente**:
  1. la ubicación del código (`validacion.md` §2 d);
  2. que la estrategia de verificación no se escaquee (un «no se puede testear» que sí se puede es un defecto grave);
  3. que no reinvente lo que `base/infrastructure` o un sistema ya tienen.
- **MUST NOT** ejecutar la validación ni modificar ningún diseño. Si ambos son deficientes, elige el menos malo.

### 2.3 Verificador — busca problemas en un diseño

**Tarea:** **reportar todos los fallos de cumplimiento** de `design/` según `validacion.md`, o declararlo conforme (los olores son de los críticos).

- Si hay XML materializados: `validacion.md` §1.
- **MUST NOT** corregir nada.

### 2.4 Corrector — corrige un diseño

**Tarea:** aplicar en sitio sobre `design/` la lista de fallos, mejoras o críticas recibida, sin regenerar el diseño.

- **MUST NOT** resolver un problema añadiendo piezas si se resuelve modificando lo que hay.

### 2.5 Enriquecedor — incorpora ventajas de los descartados y sanea los defectos del ganador

**Tarea:** con `log_best.txt`, decidir (a) qué ventajas de los descartados faltan en el ganador y procede incorporar, y (b) qué defectos que el juez atribuyó al ganador persisten; **reportarlos**, no aplicarlos.

- **MUST NOT** cargar el contexto de §4.

### 2.6 test-unitarios — describe los tests unitarios (TDD)

**Tarea:** describir en `design/test-unit-desc.md` los tests unitarios de **cada pieza con lógica** del diseño, según `tests-unitarios.md`.

- De `design/` usa el inventario de piezas y su «Estrategia de verificación»; de `specification.md`, los mensajes exactos.

### 2.7 verificador-test-unitarios — comprueba la coherencia de los tests unitarios

**Tarea:** revisar `test-unit-desc.md` y **reportar incoherencias** con el diseño (`tests-unitarios-coherencia.md`).

### 2.8 corrector-test-unitarios — corrige los tests unitarios

**Tarea:** corregir en sitio `test-unit-desc.md` según `tests-unitarios.md`.

### 2.9 Crítico — critica el diseño con una sola lente

**Tarea:** mirar `design/` con **su lente y solo la suya**, cargando **entero** el rasero de su fila, y reportar lo que un revisor senior no dejaría pasar: que el diseño sea **bueno**, no que cumpla.

**Tabla de lentes** (contrato con el skill: **MUST** conservar la primera columna `Lente`):

| Lente | Rasero que carga | Qué busca |
|---|---|---|
| `solid` | `k-code-quality` **entero** (el paraguas y todos sus hermanos `k-code-quality-*`); el peso, en sus reglas de **clases (SOLID)**, **métodos**, **convenciones del proyecto** y **olores de diseño**. | En las piezas Java/Kotlin que el `design.md` describe:<br>- una clase con más de una razón para cambiar;<br>- un método con varios pasos sin descomponer o que mezcla cálculo puro y efectos;<br>- una rama por tipo que habrá que reabrir;<br>- una decisión con varios dueños;<br>- una regla que decide por dentro si aplica;<br>- un retorno defensivo que delega;<br>- dos piezas que se conocen entre sí;<br>- lógica de negocio en un controlador o en una vista;<br>- una dependencia de un concreto donde cabía una abstracción;<br>- una colaboradora que falta o que sobra. |
| `simplicidad` | **El resto del proyecto**, no el encargo: el código real de `contexto-proyecto.md` §4.2 (`base/`, los sistemas y subsistemas que la feature toca y sus hermanos) más el `CLAUDE.md` del proyecto, `agent_docs/architecture.md` y los `CLAUDE.md` de `subsystem/tramitador`, `subsystem/expedientes`, `tramites/actos`, `tramites/operaciones` y `tramites/shared`. | - Piezas que la spec **no pide**;<br>- **reinvención** de algo que ya existe en `base/infrastructure`, `tramites/actos`, `tramites/shared` o un sistema;<br>- **divergencia**: resolver de otra forma lo que el proyecto ya resuelve, sin declararlo patrón nuevo en `decisiones.md`;<br>- **indirección gratuita** (interfaz con una sola implementación que no es un `ModelService`, colaboradora de un solo uso, capas que solo delegan, `Provider` o módulo Guice innecesarios);<br>- **ubicación**: pieza genérica enterrada en un sistema, pieza de un sistema metida en `base`, o lo que veta `validacion.md` §2 d;<br>- una alternativa más simple descartada en `decisiones.md` por un motivo que no se sostiene.<br>Pregunta final obligatoria: **¿se consigue lo mismo con la mitad de piezas?** |
| `skills` | Los skills de `contexto-proyecto.md` §4.1 que apliquen al diseño, **enteros**: siempre `k-secure-coding` y `k-code-quality`; `k-sistemas`, `k-vistas`, `k-validaciones`, `k-guice`, `k-scheduler`, `k-datainit`, `k-i18n`, `k-tramite`/`k-tipo-expediente` **solo** si el diseño toca esa parte. Más el `CLAUDE.md` del proyecto y `agent_docs/architecture-rules.md`. | Cada regla `MUST`/`MUST NOT`/`CRITICAL`/`REQUIRED` de esos skills y de `architecture-rules.md` contrastada contra el diseño:<br>- un patrón seguido a medias;<br>- un nombre, ubicación o firma que el skill fija y el diseño altera;<br>- un campo `servidor` que el cliente puede dictar o un `AllowProperties` que falta;<br>- `AuthUtils.getUser()` en vez de `SecurityUtil.getUser()`;<br>- el multicentro o la i18n resueltos de una forma que `CLAUDE.md` prohíbe;<br>- una dependencia entre capas que `architecture-rules.md` veta.<br>El `origen` **MUST** citar `<skill>/<fichero> § <sección>` o la regla `C-N`. |
| `verificacion` | Esta plantilla: `design-contract.md` §3 `## 6` («Estrategia de verificación»), `tests-unitarios.md` §1 y `tests-e2e.md`; más `k-code-quality-tests/tests.md` y el `playwright.config.ts` del proyecto. | Que la estrategia de verificación sea **real y honesta**, no un trámite:<br>- una pieza «sin test» o un escenario manual con una justificación inválida según `design-contract.md` §3 `## 6` (p. ej. «es difícil de mockear» cuando el stack ya se mockea en el proyecto);<br>- un `ESC-` sin `T-NNN`;<br>- un `T-NNN` cuyo resultado esperado no comprueba lo que el escenario afirma;<br>- tests unitarios previstos que repetirían el valor del código (`k-code-quality-tests/tests.md`);<br>- lógica colocada donde no se puede testear unitariamente: la crítica es **moverla**. |

- Carga el rasero de su fila aunque sea contexto de §4; el código real es de **solo lectura**.
- **MUST NOT** proponer ampliar `subsystem/tramitador` ni `subsystem/expedientes` (→ `contexto-proyecto.md` §4.2 y el `CLAUDE.md` de `subsystem/expedientes` que allí se carga), ni añadir piezas que la spec no pide (§2.1).

---

## 3. Estructura de salida `design/`

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/   ← carpeta de la iniciativa
├── specification.md                      ← input (type: specification)
├── anexo-*.md                            ← input, si la spec los tiene
├── design-guidelines.md                  ← opcional (input)
└── design/                               ← salida del skill
    ├── design.md                         ← índice (type: design) — SIEMPRE
    ├── decisiones.md                     ← decisiones del diseñador — lo declara el motor, no esta plantilla
    ├── test-e2e-desc.md                  ← SIEMPRE que la spec tenga escenarios (tests-e2e.md)
    ├── test-unit-desc.md                 ← lo produce el rol test-unitarios (tests-unitarios.md)
    ├── domains/<Entidad>.xml             ← SOLO si la solución crea o modifica entidades (design-contract.md §4)
    ├── views/<Fichero>.xml               ← SOLO si la solución crea o modifica vistas
    ├── menus.xml                         ← SOLO si la solución añade menús
    └── data-init/…                       ← SOLO si la solución necesita datos iniciales
```

- **MUST** producirse tal cual (la consumen los pasos siguientes del pipeline).
- Cabecera del `design.md` con `**Ubicación del código:**` y `**Carpeta de tests E2E:**`: `design-contract.md` §2.

---

## 4. Contexto del proyecto a cargar

→ `contexto-proyecto.md` (cárgalo cuando seas diseñador, o crítico cuya fila de la tabla de lentes lo declare): skills técnicos (§4.1) y código existente a explorar (§4.2).
