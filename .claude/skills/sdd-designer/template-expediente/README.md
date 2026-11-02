# Plantilla de diseño de un tipo de expediente — guía e índice

Esta carpeta define todo lo específico de convertir una especificación funcional en el DISEÑO de un trámite y de su tipo de expediente (`tramites/<tramite>/` y su carpeta de versión `<vN>/`); el skill `sdd-designer` aporta solo el flujo.

Este `README.md` es el único fichero que el motor conoce por nombre; lo leen los nueve roles y cada uno lee desde él solo los ficheros que su tarea necesita (§1, §2).
**MUST NOT** copiarse ningún bloque explicativo de esta plantilla al `design.md` de salida.

> **Contrato fijo** (entrada `specification.md`, salida `design/` con índice `design.md` `type: design` + `template:`) → `sdd-designer/SKILL.md` §1.2/§2.2. Todo lo demás lo define esta plantilla.

---

## 0. REGLA DE GENERALIDAD — léela antes que nada

**CRITICAL.** Esta plantilla describe **el patrón**, nunca un trámite concreto.

- **MUST NOT** aparecer en la parte normativa el nombre de ningún trámite, fase, estado, evento, campo, enum, perfil, panel ni documento reales: se usan los placeholders de `design-contract.md` §0.1.
- **MUST NOT** escribirse ninguna regla que solo valga para un número fijo de fases, estados, eventos, documentos PDF, perfiles o registros. El patrón **MUST** funcionar con 1..N fases; 0..N documentos PDF; firma en cliente, en servidor, en ambas o en ninguna; 0..N registros de entrada/salida; estados con y sin `profile`; eventos con y sin guarda.
- Todo ejemplo **MUST** ir en un bloque que empiece por `> **Ejemplo** (ilustrativo, NO normativo):`, con nombres inventados.
- El diseño producido, en cambio, es concreto, con los nombres reales que fija la especificación: la generalidad aplica a la plantilla, no a su salida.

---

## 1. Ficheros de esta carpeta de plantillas

**MUST NOT** copiarse ninguno al output.

| Fichero | Qué define | Quién lo lee |
|---|---|---|
| `README.md` | Esta guía/índice. | Los nueve roles. |
| `design-contract.md` | Qué produce el diseño y cómo: estructura de `design/` (§1), las 15 secciones del `design.md` (§2), qué se materializa verbatim y qué se describe, máquina de estados y `.puml`, modelo, documentos PDF, tabla de ficheros, orden de pasos, especificación quirúrgica del `InitialEventManagerImpl` y de los `PhaseEventManagerImpl` (notación de acciones de los `trigger*`), DSL del `StateEventValidatorImpl`, reparto de reglas, asignación de perfiles y checklist del diseñador (§17). | Diseñador (produce); juez y enriquecedor (criterio); verificador (qué debería existir); corrector (regla a la que ajustar); los tres roles de tests unitarios (§15.2). |
| `vistas.md` | Las vistas, en formato preprocesado (form plantilla `exp-<Entidad>-Templates`, `<form state= profile=>` por estado, `<include-panels>` y prefijo `-`, `<footer>`, `header`), la maquetación ASCII Layout (§2.7, única pieza de `k-vistas` que aplica), las reglas duras X1–X3/Y1–Y4 (§4), los patrones (visor PDF, firma en cliente) y su checklist (§8). | Diseñador (materializa y pasa §8); juez y enriquecedor (criterio); verificador (§4 y §8); corrector (si el fallo afecta a una vista); roles de tests (qué botón dispara cada evento). |
| `validacion.md` | Validación mecánica de cada XML (§1) y comprobaciones semánticas numeradas (§2), cada una con qué se mira, qué es fallo y la corrección esperada. | Verificador (entera); corrector (por qué es fallo y corrección esperada). |
| `tests-e2e.md` | Contrato de `design/test-e2e-desc.md` (escenario por transición y perfil, datos de demo, plantilla, trazabilidad `ESC-NNN → test`, checklist). Contrato fijo hacia abajo: lo consume `/sdd-debug-with-test-e2e-desc`. | Diseñador (produce); verificador (cobertura y formato); corrector (si el fallo afecta a `test-e2e-desc.md`). |
| `tests-unitarios.md` | Contrato de `design/test-unit-desc.md`: en un tipo de expediente, declaración explícita de que no procede (motivo, plantilla literal, criterio de excepción) y el puntero a las comprobaciones de su verificador (§4 → `tests-unitarios-verificacion.md`). | test-unitarios (produce); verificador-test-unitarios (§4); corrector-test-unitarios (plantilla §3). |

El resto de ficheros de la carpeta los carga el fichero que los cita (este README §2–§5 u otro de la tabla), cuando lo indica.

**MUST NOT** existir en esta carpeta ningún script de validación: los comandos los escribe `validacion.md` §1 y los ejecuta el verificador.

---

## 2. Tareas de los nueve roles

Los nueve reciben las mismas rutas de entrada (este `README.md`, `specification.md` y, si existe, `design-guidelines.md`) más su entrada propia.

> **Común a los nueve:** reglas comunes → `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes». Confinamiento de escritura a `design_<n>/` o `design/` (→ `SKILL.md` §2.4). Solo el verificador ejecuta `validacion.md`.

| Rol | Qué hace | Entrada propia | Lee de esta plantilla | Produce | Token de salida |
|---|---|---|---|---|---|
| **diseñador** (§2.1) | **Crea** un diseño completo | spec (+ guías) + el contexto del proyecto de §4 | `design-contract.md`, `vistas.md`, `tests-e2e.md`; `tests-unitarios.md` **no** le aplica | la carpeta `design_<n>/` entera | `ESCRITO: design_<n>` |
| **juez** (§2.2) | **Elige** entre dos diseños | las dos carpetas `design_<n>/` | `design-contract.md` + `vistas.md` (como rasero) | el ganador + ventajas y defectos de **ambos** | `GANADOR: design_<n>` + los cinco bloques `=== … ===` |
| **verificador** (§2.3) | **Busca problemas** | la carpeta `design/` | `validacion.md` (entera) + `vistas.md` §4/§8; consulta `design-contract.md` y `tests-e2e.md` | la lista de fallos, o conforme | `OK-CORRECTO` o líneas JSONL `P-NNN` |
| **corrector** (§2.4) | **Corrige / incorpora** | `design/` + las líneas JSONL | `validacion.md` + `design-contract.md`; `vistas.md` / `tests-e2e.md` solo si el fallo les afecta | `design/` corregida en sitio | `CORREGIDO` + 1-3 líneas |
| **enriquecedor** (§2.5) | **Detecta** ventajas a incorporar y defectos del ganador que persisten | `design/` + `design/log_best.txt` | `design-contract.md` (+ `vistas.md` si aplica) | la lista de mejoras (no las aplica) | `OK-SIN-MEJORAS` o líneas JSONL `M-NNN` |
| **test-unitarios** (§2.6) | **Escribe** la declaración de tests unitarios | `design/` (sobre todo `design.md`) | `tests-unitarios.md` | `design/test-unit-desc.md` | `ESCRITO: test-unit-desc.md` |
| **verificador-test-unitarios** (§2.7) | **Comprueba** la coherencia de `test-unit-desc.md` | `design/test-unit-desc.md` + `design.md` | `tests-unitarios-verificacion.md` | la lista de incoherencias, o conforme | `OK-CORRECTO` o líneas JSONL `P-NNN` |
| **corrector-test-unitarios** (§2.8) | **Corrige** `test-unit-desc.md` | `design/test-unit-desc.md` + las líneas JSONL | `tests-unitarios.md` (plantilla §3) + `tests-unitarios-verificacion.md` | `test-unit-desc.md` corregido en sitio | `CORREGIDO` + 1-3 líneas |
| **crítico** (§2.9), uno por lente | **Critica** la calidad con una sola lente | `design/` + el rasero de su lente (§2.9) | `design-contract.md` (+ `vistas.md` si la crítica toca una vista) | la lista de críticas (no las aplica) | `OK-SIN-CRITICAS` o líneas JSONL `C-<lente>-NNN` |

### 2.0 Perfil del rol y rasero de calidad

**Perfil del rol**:

- diseñador, juez, enriquecedor, verificador y corrector: arquitecto experto en Java y el framework Axelor.
- crítico: crítico de diseño senior en Java y el framework Axelor.
- test-unitarios, verificador-test-unitarios y corrector-test-unitarios: experto en tests unitarios del stack del proyecto (Java sobre Axelor/Guice/JPA).

**Rasero de calidad** (`k-code-quality`):

- diseñador y enriquecedor: `.claude/skills/k-code-quality-disenyo/disenyo.md` (prueba del segundo desarrollador; una ventaja que añade un olor no es ventaja).
- juez: `disenyo.md` y, para las clases y métodos que describan los diseños, las reglas de **clases (SOLID)** y de **métodos** de `k-code-quality-estructura` (`metodos.md`, `clases.md`).
- crítico: el de la fila de su lente (§2.9).

Solo el diseñador carga el contexto del proyecto de §4 (el verificador, solo su §4.3) y cada crítico el rasero de su lente (§2.9); los otros siete trabajan sobre lo que ya está en disco, salvo las lecturas del verificador que `validacion.md` §2 autoriza.

### 2.1 Diseñador — crea el diseño

Produce en `design_<n>/` un diseño completo y autosuficiente del trámite y de su tipo de expediente a partir del `specification.md` (y las guías, si existen).

- Lee **siempre y entero** `design-contract.md` (y su checklist `checklist-disenador.md`), `vistas.md` (incluido el checklist §8) y `tests-e2e.md`; carga además el contexto del proyecto de §4.
- Produce todos los ficheros de `design-contract.md` §1 más las partes condicionales de §5 cuando apliquen.
- Qué no se materializa (`.java`/`.kt` salvo el DSL del validador) y qué no se inventa → `design-contract.md` §1.1/§1.2.
- **MUST NOT** escribir `design/test-unit-desc.md` (§3).
- Antes de terminar pasa los checklists de `checklist-disenador.md` y `vistas.md` §8 (residuos → `checklist-disenador.md`).

### 2.2 Juez — elige entre dos diseños

Dadas dos carpetas de diseño completas, decide cuál cumple mejor la especificación, las guías y esta plantilla (formato de respuesta: lo fija el motor).

- Rasero: `design-contract.md` y `vistas.md` — cobertura de la máquina de estados, coherencia XML ↔ `.puml` ↔ vistas ↔ métodos descritos, clasificación `usuario`/`servidor`, frontera de confianza del validador, calidad de vistas y pasos.
- Detalla ventajas y defectos concretos de los DOS (qué punto de spec/guías/reglas incumple, qué estado o evento queda sin método, qué transición no cuadra con el `.puml`): los del ganador se auditan después (§2.5).
- **MUST NOT** modificar, completar ni corregir ninguno, ni cargar el contexto de §4 (su rasero de calidad, §2.0, no cuenta). Si ambos son deficientes, elige el menos malo.

### 2.3 Verificador — busca problemas en el diseño

Revisa `design/` y reporta todos los fallos, o lo declara conforme.

- `validacion.md` es la lista de qué cuenta como fallo: ejecuta él mismo, con `Bash`, los comandos de §1 y aplica todas las comprobaciones de §2 (las de vistas, en `vistas.md` §4 y §8).
- Comprueba que lo obligatorio (§5) existe y que lo condicional existe si y solo si su condición se cumple.
- Puede leer (nunca escribir) los ficheros reales que `validacion.md` §2 autoriza.
- Solo cumplimiento → `../prompts/verificador.md`.
- **MUST NOT** corregir nada, ni compilar ni arrancar la aplicación.

### 2.4 Corrector — corrige el diseño

Aplica en sitio sobre `design/` (`Edit`/`Write`) la lista JSONL del verificador (§2.3), del enriquecedor (§2.5) o de los críticos (§2.9), sin regenerar el diseño.

- Coherencia transversal: un cambio en la máquina de estados arrastra la tabla de transiciones, el `TipoExpedienteInstance.xml`, el `estados.puml`, los `trigger*`/`onEnter*`, los métodos del validador, las vistas de la fase y `test-e2e-desc.md`.
- **MUST NOT** resolver añadiendo clases, métodos, campos, estados o reglas si se resuelve modificando lo que ya hay.
- Críticas contradictorias → `../prompts/corrector-criticas.md`; no renombrar/mover `design/` ni regenerarlo → `../prompts/comun-correctores.md`.

### 2.5 Enriquecedor — incorpora ventajas y sanea defectos del ganador

Dado el ganador y `design/log_best.txt`, reporta (a) qué ventajas de los descartados conviene incorporar y (b) qué defectos que el juez atribuyó al ganador siguen presentes; las aplica el corrector (detalle → `../prompts/enriquecedor.md`).

- **MUST NOT** cargar el contexto de §4.

### 2.6 test-unitarios — escribe `test-unit-desc.md`

Escribe `design/test-unit-desc.md` según `tests-unitarios.md`.

- Lee `tests-unitarios.md` entero (motivo, plantilla literal y prohibiciones): en un tipo de expediente no proceden tests unitarios de clases.
- Puede consultar `design.md` para nombrar el tipo y sus fases y para detectar la excepción de `tests-unitarios.md` §2 (clase auxiliar propia con lógica aislable).
- **MUST NOT** modificar ningún otro fichero del diseño.

### 2.7 verificador-test-unitarios — comprueba la coherencia

Revisa `design/test-unit-desc.md` y reporta toda incoherencia con el diseño y el contrato, o lo declara conforme.

- Aplica `tests-unitarios-verificacion.md`. Fuente de verdad: `design.md`. **MUST NOT** modificar nada.

### 2.8 corrector-test-unitarios — corrige `test-unit-desc.md`

Aplica en sitio cada incoherencia reportada, ajustándose a la plantilla de `tests-unitarios.md` §3.

- Fuente de verdad: `design.md`; tarea y prohibiciones → `tests-unitarios-verificacion.md` §«Tarea del corrector-test-unitarios».

### 2.9 Crítico — critica el diseño con una sola lente

Un crítico por lente, en paralelo (→ `SKILL.md` §10): mira `design/` solo con su lente, carga entero el rasero de su fila y reporta lo que un revisor senior no dejaría pasar.

**Tabla de lentes** (contrato con el motor, columna `Lente` → `SKILL.md` §2.2):

| Lente | Rasero que carga | Qué busca |
|---|---|---|
| `solid` | El skill `k-code-quality` **entero**: el paraguas y todos sus hermanos `k-code-quality-*` (su `SKILL.md` los indexa); el peso está en sus reglas de **clases (SOLID)**, de **métodos** y en los **olores de diseño**. | En las clases que el `design.md` describe (el `InitialEventManagerImpl`, cada `PhaseEventManagerImpl`, el `<Code>Util`, el DSL de cada `StateEventValidatorImpl` y cualquier auxiliar): una clase con más de una razón para cambiar; un `trigger*`/`onEnter*` que valida, muta, firma y notifica en un solo método sin descomponer; una rama por tipo o por valor de enum que habrá que reabrir en el siguiente caso parecido; una clasificación repetida en el validador, en la vista y en un `trigger*`; una regla del DSL que decide por dentro si aplica; ramas no complementarias; un retorno defensivo que delega; dos piezas que se conocen entre sí; una dependencia de un concreto donde el proyecto ya ofrece la abstracción. |
| `simplicidad` | **El resto del proyecto**, no el encargo: el código real de `contexto-proyecto.md` §4.2 — los trámites hermanos de `src/main/java/com/educaflow/tramites/`, los actos `tramites/actos/` y las operaciones `tramites/operaciones/`, el común `tramites/shared/`, `base/infrastructure/`, la API de `subsystem/tramitador` — más los `CLAUDE.md` que §4.2 manda leer y el skill `k-tipo-expediente` (para saber qué recetas existen). | Piezas que la especificación **no pide** (campos, estados, eventos, clases, parámetros o configuración «por si acaso»); **reinvención** de algo que ya existe en un acto, en el común, en `base`, en el motor o en una receta; **divergencia** — resolver de otra forma lo que los trámites hermanos ya resuelven, sin declararlo patrón nuevo en `decisiones.md`; **indirección gratuita** (interfaz con una sola implementación, auxiliar de un solo uso, métodos que solo delegan); **ubicación** — una pieza que compartirán varios tipos enterrada en la carpeta de versión, o una propia del trámite propuesta para el común o el motor; en `decisiones.md`, una alternativa más simple descartada por un motivo que no se sostiene. Pregunta final obligatoria: **¿se consigue lo mismo con la mitad de piezas?** Si sí, di cuáles sobran. |
| `skills` | Los skills de `contexto-proyecto.md` §4.1 que apliquen al contenido del diseño, **enteros** (el `SKILL.md` de cada uno indexa sus ficheros): siempre `k-tipo-expediente`, `k-tramite`, `k-validaciones`, `k-secure-coding`, `k-datainit` y `k-i18n`; `k-guice` solo si el diseño cablea DI. Más el `CLAUDE.md` del proyecto. | Cada regla `MUST`/`MUST NOT`/`CRITICAL`/`REQUIRED` de esos skills contrastada contra el diseño: una receta seguida a medias o con pasos cambiados; un nombre, una ubicación o una firma que el skill fija y el diseño altera; un campo `servidor` que el cliente puede dictar; el usuario autenticado, el centro o la i18n resueltos de una forma que `CLAUDE.md` prohíbe. El `origen` **MUST** citar `<skill>/<fichero> § <sección>`. **MUST NOT** aplicar `k-vistas` ni ninguna regla `VAR-` (§4.3). |

- Lee `design-contract.md` (qué es cada pieza) y `vistas.md` solo si su crítica toca una vista.
- Carga el rasero de su fila aunque sea contexto de §4; el código real es de solo lectura.
- Qué no reporta (cumplimiento, otras lentes) → `../prompts/critico.md`.
- **MUST NOT** proponer ampliar `subsystem/tramitador` ni `subsystem/expedientes` (`contexto-proyecto.md` §4.2) ni añadir piezas no pedidas: una crítica quita, funde, mueve o sustituye, y la aplica el corrector (§2.4).

---

## 3. Estructura de salida `design/`

La estructura exacta la define `design-contract.md` §1: el verificador comprueba que no falta ni sobra nada. Además:

- El índice `design.md` (frontmatter: contrato fijo de la cabecera) lo consume `/sdd-implementer`.
- `test-e2e-desc.md` lo escribe el **diseñador**; `test-unit-desc.md`, el rol **test-unitarios** en una fase posterior.
- `decisiones.md` lo declara el motor (`SKILL.md` §2.5); `log_best.txt`, `log_critica.txt`, `log_revision.txt` y `log_revision_unit-test.txt` son logs del motor: el verificador **MUST** ignorarlos y no reportarlos como sobrantes.

---

## 4. Contexto del proyecto a cargar

→ `contexto-proyecto.md` (cárgalo cuando seas diseñador —antes de generar—, crítico cuya fila de lente cite §4.1/§4.2, o verificador —qué no aplica, §4.3—): skills técnicos (§4.1), código a explorar (§4.2) y qué no aplica (§4.3).

---

## 5. Partes del diseño: siempre vs. condicionales

→ `partes-diseno.md` (cárgalo cuando seas diseñador o verificador): qué partes existen siempre (§5.1), las condicionales (§5.2), el caso MODIFICACIÓN y los artefactos prohibidos.
