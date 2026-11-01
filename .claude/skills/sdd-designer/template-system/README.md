# Plantilla de diseño de un sistema — guía e índice

Esta carpeta define **todo lo específico de convertir una especificación funcional en un DISEÑO de un sistema/subsistema** de EducaFlow; el skill `sdd-designer` aporta solo el flujo.

Este `README.md` es **el único fichero que el skill conoce por nombre** y **lo leen los nueve roles de subagente**, cada uno con una tarea distinta sobre el mismo diseño (§2).
Cada subagente lee desde aquí **solo los ficheros de esta carpeta que su tarea necesita**.

> **Contrato fijo (lo garantiza el skill):** entrada `specification.md` y salida `design/` con índice `design.md` → `../SKILL.md` §1 y §2.2, y `design-contract.md` §10.

---

## 1. Ficheros de esta carpeta de plantillas

Quién lee cada uno → §2.1–§2.9.

| Fichero | Qué define |
|---|---|
| `README.md` | **Esta guía/índice**: tareas por rol, estructura de salida, contexto del proyecto a cargar y partes condicionales. |
| `design-contract.md` | **Qué produce el diseño y cómo**: conversión spec→V/R/U, clasificación `cliente`/`servidor`, capas, reglas arquitectónicas, frontera de confianza `AllowProperties` y estructura del `design.md`. |
| `vistas.md` | **Parte del diseño — vistas**: contrato de `views/*.xml` + `menus.xml` (incluido el **ASCII Layout**) y su checklist; su verificación, en `vistas-verificacion.md`. La técnica vive en el skill `k-vistas`. |
| `reglas-complejas.md` | **Parte del diseño — reglas complejas**: criterios de "regla compleja" y formato de `rules/R-*.md`. |
| `tests-e2e.md` | **Parte del diseño — tests E2E**: reglas de materialización, plantilla de `design/test-e2e-desc.md` y checklist. |
| `tests-unitarios.md` | **Parte del diseño — tests unitarios**: qué clases Java testear, mocking del stack, plantilla de `design/test-unit-desc.md`, trazabilidad y checklist. |
| `validacion.md` | **Reglas de verificación**: la validación XML mecánica (`validate.sh`) y las comprobaciones semánticas de coherencia/cobertura/seguridad. |
| `validate.sh` | **Script de validación mecánica** de cada XML del diseño contra su XSD de AOP → `validacion.md` §1. |

El resto de ficheros de la carpeta los carga el fichero que los cita (este README §2–§5 u otro de la tabla), cuando lo indica.

---

## 2. Tareas de los nueve roles

Las rutas de entrada comunes te llegan en tu prompt; el contrato de tokens y la orquestación los fija el skill.

> **Común a los nueve:** reglas comunes → `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes». **MUST NOT** copiar al `design.md` ningún bloque explicativo ni fichero de la plantilla (ni este README ni `validate.sh`).

### 2.0 Perfil del rol y rasero de calidad

**Perfil del rol**:

- diseñador, juez, enriquecedor, verificador y corrector: arquitecto experto en Java y el framework Axelor.
- crítico: crítico de diseño senior en Java y el framework Axelor.
- test-unitarios, verificador-test-unitarios y corrector-test-unitarios: experto en tests unitarios del stack del proyecto (Java sobre Axelor/Guice/JPA).

**Rasero de calidad** (`k-code-quality`):

- diseñador y enriquecedor: `.claude/skills/k-code-quality-disenyo/disenyo.md` (prueba del segundo desarrollador; una ventaja que añade un olor no es ventaja).
- juez: `disenyo.md` y, para las clases y métodos que describan los diseños, las reglas de **clases (SOLID)** y de **métodos** de `k-code-quality-estructura` (`metodos.md`, `clases.md`).
- crítico: el de la fila de su lente (§2.9).

Solo el **diseñador** carga el contexto de §4 y cada **crítico** el rasero de su lente (§2.9); los otros siete trabajan sobre lo que ya está en disco, salvo el **test-unitarios** y su verificador, que pueden consultar el código real de las clases que el diseño *modifica* o de las utilidades a mockear, y las lecturas (solo lectura) del verificador que autoriza `validacion.md` §2.j/§2.l.

### 2.1 Diseñador — crea un diseño

**Tarea:** producir un diseño completo y autosuficiente en `design_<n>/` a partir de `specification.md` (y las guías, si existen).

- **Lee de esta plantilla:** `design-contract.md` y su checklist `checklist-diseno.md`, y `vistas.md` (checklist §2), siempre; `reglas-complejas.md` y `tests-e2e.md` solo cuando aplican (§5).
- **Carga además** el contexto del proyecto de §4.
- **Produce:** `design.md`, `domains/*.xml`, `views/*.xml`, `menus.xml` (§3) y las partes condicionales de §5 que apliquen.
- Checklists antes de terminar y nada inventado fuera del spec → `design-contract.md` §1.1 y §9, `vistas.md` §2.

### 2.2 Juez — elige entre dos diseños

**Tarea:** dadas dos carpetas de diseño, decidir cuál cumple mejor la especificación, las guías y la plantilla, y devolver el ganador con ventajas y defectos concretos de CADA uno (formato y detalle → `../prompts/juez.md`, cárgalo cuando actúes de juez).

- **Lee de esta plantilla:** `design-contract.md` y `vistas.md` como criterios de ventajas y defectos (cobertura, taxonomía, clasificación de campos, reglas arquitectónicas, frontera de confianza, contrato de vistas y calidad del **ASCII Layout**).
- **NO** ejecuta `validacion.md` ni carga el contexto de §4 (su rasero de calidad, §2.0, no cuenta como tal): compara los diseños tal como están en disco.
- **MUST NOT** modificar, completar ni corregir ninguno de los dos; si ambos son deficientes, elige el menos malo.

### 2.3 Verificador — busca problemas en un diseño

**Tarea:** revisar `design/` y reportar todos los fallos (qué falla, en qué fichero, por qué), o declararlo conforme; no corrige (§2.4).

- **Lee de esta plantilla:** `validacion.md` — qué cuenta como fallo:
  - validación XML mecánica con `validate.sh` → `validacion.md` §1;
  - comprobaciones semánticas → `validacion.md` §2; las de vistas, incluida la **auditoría de layout (ASCII Layout)** de cada `<form>` → `vistas-verificacion.md`;
  - qué *debería* existir: `design-contract.md`, `vistas.md`, y `reglas-complejas.md` / `tests-e2e.md` para las partes condicionales que el spec exija.
- **Comprueba** que las partes que **deben** existir (§5) existen y que cada artefacto valida.
- Solo cumplimiento, sin olores; `decisiones.md` y logs no son sobrantes → `../prompts/verificador.md` (cárgalo cuando actúes de verificador).

### 2.4 Corrector — corrige un diseño

**Tarea:** aplicar en sitio sobre `design/` (`Edit`/`Write`) la lista de fallos del verificador (§2.3), de mejoras del enriquecedor (§2.5) o de críticas (§2.9), sin regenerar el diseño.

- **Lee de esta plantilla:** `validacion.md` (por qué cada cosa es un fallo y la corrección esperada) y `design-contract.md` (la regla a la que ajustarse); `vistas.md`, `reglas-complejas.md` o `tests-e2e.md` **solo si** el fallo/mejora afecta a una vista, a una `rules/R-*.md` o a `test-e2e-desc.md`.
- **Aplica** exactamente lo reportado, manteniendo la estructura y las decisiones que no estén en falta.
- **Corrige sin complicar:** **MUST NOT** resolver un problema añadiendo entidades, clases, métodos, campos o acciones si se resuelve modificando lo que ya hay.
- Críticas contradictorias → `../prompts/corrector-criticas.md`; no renombrar/mover `design/` ni regenerarlo → `../prompts/comun-correctores.md`.

### 2.5 Enriquecedor — incorpora ventajas de los descartados y sanea los defectos del ganador

**Tarea:** dado el ganador y `log_best.txt`, reportar **(a)** qué ventajas de los descartados incorporar y **(b)** qué defectos del propio ganador persisten (los aplica el corrector, §2.4).

- **Lee de esta plantilla:** `design-contract.md` como criterios (igual que el juez) y `vistas.md` cuando la ventaja/defecto afecta a una vista.
- **Entrada propia:** `{iniciativa}/design` y `{iniciativa}/design/log_best.txt`; los descartados ya no están en disco, su única fuente es el log.
- Cómo filtrar (a) y (b), y no modificar el diseño → `../prompts/enriquecedor.md` (cárgalo cuando actúes de enriquecedor).

### 2.6 test-unitarios — describe los tests unitarios

**Tarea:** describir en `design/test-unit-desc.md` los tests unitarios (JUnit 5 + Mockito) de las clases Java del diseño (el código lo genera `/sdd-implementer`).

- **Lee de esta plantilla:** `tests-unitarios.md` (qué testear, mocking, plantilla, trazabilidad, checklist; clases desde el diseño y sin código Java).
- **Entrada propia:** `{iniciativa}/design` (sobre todo `design.md`: clases Java, métodos y reglas `V`/`R`/`CC`) y `specification.md` (mensajes/semántica exactos).

### 2.7 verificador-test-unitarios — comprueba la coherencia de los tests unitarios

**Tarea:** revisar `design/test-unit-desc.md` y reportar sus incoherencias respecto al diseño, o declararlo conforme → `../prompts/verificador-test-unitarios.md` (cárgalo cuando actúes de verificador-test-unitarios).

- **Lee de esta plantilla:** las comprobaciones de coherencia → `tests-unitarios-coherencia.md`.
- **Entrada propia:** `{iniciativa}/design/test-unit-desc.md` (lo verificado) y `{iniciativa}/design` —sobre todo `design.md`— como fuente de verdad (sin modificar nada → `tests-unitarios.md` §7).

### 2.8 corrector-test-unitarios — corrige los tests unitarios

**Tarea:** aplicar en sitio sobre `design/test-unit-desc.md` (`Edit`/`Write`) la lista de incoherencias de §2.7, sin regenerar el fichero.

- **Lee de esta plantilla:** `tests-unitarios.md` (plantilla/contrato; fuente de verdad, alcance y qué no tocar → §7).

### 2.9 Crítico — critica el diseño con una sola lente

**Tarea:** un crítico por lente de la tabla (orquestación → `../SKILL.md` §10).
Cada crítico mira `design/` solo con su lente, carga **entero** el rasero de su fila y reporta lo que un revisor senior especializado en eso no dejaría pasar: el verificador comprueba que el diseño **cumple**; el crítico, que sea **bueno**.

**Tabla de lentes** (contrato con el skill → `../SKILL.md` §2.2):

| Lente | Rasero que carga | Qué busca |
|---|---|---|
| `solid` | El skill `k-code-quality` **entero**: el paraguas y todos sus hermanos `k-code-quality-*` (su `SKILL.md` los indexa); el peso está en sus reglas de **clases (SOLID)**, de **métodos**, en las **convenciones del proyecto** y en los **olores de diseño**. | En las clases Java que el `design.md` describe (servicios, controladores, colaboradoras, módulos): un `*ServiceImpl` con algo más que el ciclo de vida de su entidad; un método con varios pasos sin descomponer o que mezcla cálculo puro y efectos; una rama por tipo o por valor de enum que habrá que reabrir en el siguiente caso parecido; una clasificación repetida en el servicio, en la vista y en una acción; una regla que decide por dentro si aplica; ramas no complementarias; un retorno defensivo que delega; dos piezas que se conocen entre sí; lógica de negocio en el controlador; una dependencia de un concreto donde cabía una abstracción, o una colaboradora que falta o que sobra. |
| `simplicidad` | **El resto del proyecto**, no el encargo: el código real de §4.2 — los sistemas y subsistemas hermanos de `src/main/java/com/educaflow/system/` y `subsystem/`, `base/infrastructure/` — y, si la spec declara `**Modifica:**`, ese sistema real entero. Más el `CLAUDE.md` del proyecto y `agent_docs/architecture.md`. | Piezas que la especificación **no pide** (entidades, campos, servicios, acciones, pantallas, parámetros o configuración «por si acaso»); **reinvención** de algo que ya existe en `base`, en un subsistema o en el propio sistema que se modifica; **divergencia** — resolver de otra forma lo que los sistemas hermanos ya resuelven, sin declararlo patrón nuevo en `decisiones.md`; **indirección gratuita** (interfaz con una sola implementación que no es un `ModelService`, colaboradora de un solo uso, capas que solo delegan, `Provider` o módulo Guice innecesarios); **ubicación** — una pieza genérica enterrada en el sistema, o una del sistema propuesta para `base` o un subsistema ajeno; en `decisiones.md`, una alternativa más simple descartada por un motivo que no se sostiene. Pregunta final obligatoria: **¿se consigue lo mismo con la mitad de piezas?** Si sí, di cuáles sobran. |
| `skills` | Los skills de §4.1 que apliquen al contenido del diseño, **enteros** (el `SKILL.md` de cada uno indexa sus ficheros): siempre `k-sistemas`, `k-validaciones`, `k-secure-coding` y `k-vistas`; `k-guice` o `k-scheduler` solo si el diseño cablea DI o programa un job; y, aunque §4.1 no lo liste, `k-datainit` si el diseño incluye una carpeta `data-init/`. Más el `CLAUDE.md` del proyecto. | Cada regla `MUST`/`MUST NOT`/`CRITICAL`/`REQUIRED` de esos skills contrastada contra el diseño: un patrón del skill seguido a medias o con pasos cambiados; un nombre, una ubicación o una firma que el skill fija y el diseño altera; un campo `servidor` que el cliente puede dictar o un `AllowProperties` que falta; el usuario autenticado, el multicentro o la i18n resueltos de una forma que `CLAUDE.md` prohíbe. El `origen` **MUST** citar `<skill>/<fichero> § <sección>`. |

- **Lee de esta plantilla:** `design-contract.md` (qué es cada pieza del diseño) y `vistas.md` solo si su crítica toca una vista.
- **Carga el rasero de su fila aunque sea contexto de §4**; el código real es de solo lectura.
- **MUST NOT** añadir piezas que la especificación no pide ni ampliar lo que prohíbe §4.2: una crítica quita, funde, mueve o sustituye.
- No modifica nada, no valida y no reporta cumplimiento ni otras lentes → `../prompts/critico.md` (cárgalo cuando actúes de crítico).

---

## 3. Estructura de salida `design/`

Carpeta `design/` dentro de la de la iniciativa; el detalle de cada fichero en `design-contract.md` §1.

```
.sdd/drafts/YYYY-MM-DD_HH-MM_{resumen}/   ← carpeta de la iniciativa
├── specification.md                      ← índice (type: specification) — input
├── <ficheros que enlace specification.md> ← entidades, pantallas, diagramas… — input
├── design-guidelines.md                  ← opcional (input)
└── design/                               ← salida del skill
    ├── design.md                         ← índice (type: design)
    ├── decisiones.md                     ← decisiones difíciles del diseñador, con alternativas — lo declara el motor (`sdd-designer` §2.5), no esta plantilla
    ├── domains/<Entidad>.xml             ← un fichero por entidad
    ├── views/<Fichero>.xml               ← un fichero por <action-view>
    ├── menus.xml                         ← <menuitem> del subsistema
    ├── test-e2e-desc.md                          ← materializado desde los escenarios del spec (si los hay)
    ├── test-unit-desc.md                            ← descripción de los tests unitarios (si hay clases Java) — lo produce el rol `test-unitarios`
    └── rules/R-<Entidad>-NNN.md          ← solo si hay reglas R complejas
```

**MUST** producirse tal cual.

---

## 4. Contexto del proyecto a cargar

Lo carga el **diseñador** (§2.1) antes de generar; cada **crítico**, solo lo que declare la fila de su lente (§2.9).
Cada uno lo carga él mismo (skills y código real): no se le copia código.

### 4.1 Skills técnicos

- **Siempre** `k-sistemas`, `k-validaciones`, `k-code-quality`, `k-secure-coding` y `k-vistas`.
- **Condicional** `k-guice` — solo si el diseño cablea DI no trivial de un objeto que NO es `ModelService` → `design-contract.md` §6.
- **Condicional** `k-scheduler` — solo si el spec implica una tarea recurrente (job Quartz / `MetaSchedule`).
- **MUST NOT** cargar `k-seguridad` (OBSOLETO); para roles/permisos, leer `src/main/java/com/educaflow/subsystem/security/` y apoyarse en `k-secure-coding`.

Los skills son la fuente de verdad sobre **qué piezas existen y cómo se llaman**, no sobre el código exacto que las implementa.

### 4.2 Código existente a explorar

- `CLAUDE.md` del proyecto — capas, convenciones, tipos de usuario, árbol de subsistemas.
- `src/main/java/com/educaflow/subsystem/` y `system/` — qué reutilizar (FQN, dependencias).
- `src/main/java/com/educaflow/base/infrastructure/` — utilidades reutilizables (PDF, mail, evaluator…).
- Sistema real de `**Modifica:**` → `design-contract.md` §1.3.
- Tests E2E existentes `src/test/e2e/<capa>/<sistema>/` → `tests-e2e.md` §1.
- **MUST NOT** proponer crear ni modificar nada dentro de `subsystem/tramitador` (motor de tramitación, **MUST** mantenerse lo más pequeño posible) ni de `subsystem/expedientes` (dominio del expediente); ver sus `CLAUDE.md`. Un sistema nuevo nunca se implementa ampliando el motor.
- Referencias prohibidas → `design-contract.md` §1.1 (código de `expedientes`/`tramites`).
- **MUST NOT** usar diseños previos de `.sdd/` como plantilla, salvo leer las archivadas que cite `design-guidelines.md`.

---

## 5. Partes condicionales del diseño

Además de dominios, vistas y menús, el diseñador produce dentro de `design_<n>/` estas partes cuando aplican:

| Parte | Cuándo se incluye | Contrato |
|---|---|---|
| `rules/R-<Entidad>-NNN.md` (una por regla compleja) | si alguna regla `R-` cumple los criterios de complejidad | `reglas-complejas.md` |
| `test-e2e-desc.md` (tests E2E) | si el spec tiene escenarios | `tests-e2e.md` |

Si una parte no aplica, no se crea.

`test-unit-desc.md` **NO** lo produce el diseñador: lo genera el rol **`test-unitarios`** después, sobre el ganador `design/`, siempre que el diseño defina clases Java (§2.6).
