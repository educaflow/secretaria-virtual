# Plantilla de diseño de un sistema — guía e índice

Esta carpeta define **todo lo específico de convertir una especificación funcional en un DISEÑO de un sistema/subsistema** de EducaFlow; el skill `sdd-designer` aporta solo el flujo y es agnóstico.

Este `README.md` es **el único fichero que el skill conoce por nombre** y **lo leen los nueve roles de subagente**, cada uno con una tarea distinta sobre el mismo diseño:

- **diseñador** — **crea** un diseño desde cero (§2.1).
- **juez** — **elige** entre dos diseños, detallando ventajas **y defectos** de cada uno (§2.2).
- **enriquecedor** — **detecta** qué ventajas de los descartados incorporar al ganador y qué defectos del propio ganador persisten (§2.5).
- **verificador** — **busca problemas** en un diseño y los reporta (§2.3).
- **corrector** — **corrige** los fallos reportados e **incorpora** las mejoras del enriquecedor (§2.4).
- **test-unitarios** — **describe** los tests unitarios (JUnit + Mockito) de las clases Java del diseño en `test-unit-desc.md` (§2.6).
- **verificador-test-unitarios** — **comprueba** que `test-unit-desc.md` es coherente con el diseño (§2.7).
- **corrector-test-unitarios** — **corrige** en `test-unit-desc.md` las incoherencias reportadas (§2.8).
- **crítico** — **critica** la calidad del ganador con **una sola lente**; uno por lente (§2.9).

Cada subagente lee desde aquí **solo los ficheros de esta carpeta que su tarea necesita** (§2).
**MUST NOT** copiarse ningún bloque explicativo de esta plantilla al `design.md` de salida.

> **Contrato fijo (lo garantiza el skill, no esta plantilla):** entrada `specification.md` (`type: specification`); salida la carpeta `design/` de la iniciativa, con índice `design.md` (`type: design` + `template:` copiada de la spec) → `design-contract.md` §10.
> Todo lo demás lo define esta plantilla.

---

## 1. Ficheros de esta carpeta de plantillas

| Fichero | Qué define | Quién lo lee |
|---|---|---|
| `README.md` | **Esta guía/índice**: contrato fijo, estructura de salida, contexto del proyecto a cargar, y las partes que el diseño incluye. | Todos los subagentes (es el contrato que el skill nombra). **MUST NOT** copiarse al output. |
| `design-contract.md` | **Qué produce el diseño y cómo**: estructura del diseño, conversión spec→V/R/U, clasificación `cliente`/`servidor`, cobertura, mapeo de capas, reglas arquitectónicas, reglas para los pasos y su orden, cómo documentar servicios y campos `servidor`, frontera de confianza `AllowProperties`, el checklist del diseño y la estructura del `design.md`. | El **diseñador** (para producir el diseño); el **juez** (para comparar); el **enriquecedor** (como criterios para decidir si una ventaja procede); el **verificador** (para verificar) y el **corrector** (para saber a qué regla ajustar la corrección). |
| `vistas.md` | **Parte del diseño — vistas**: el contrato de `views/*.xml` + `menus.xml` — reglas de creación (un `<action-view>` por fichero, menús en fichero único, PI `sv-*`, `buttons-panel`, validación remota global, forms modales, maquetación **ASCII Layout**), su checklist y las comprobaciones/detectores de verificación, incluida la **auditoría de layout**. La técnica vive en el skill `k-vistas`. | El **diseñador** (produce las vistas cumpliéndolo); el **juez** y el **enriquecedor** (criterios sobre vistas); el **verificador** (aplica su §3, invocado desde `validacion.md` §2.f); el **corrector** (solo si un fallo/mejora afecta a una vista). |
| `reglas-complejas.md` | **Parte del diseño — reglas complejas**: criterios de "regla compleja" y formato del fichero `rules/R-*.md`. | El **diseñador** (lo produce como parte del diseño); el **verificador** (comprueba el formato); el **corrector** (solo si un fallo reportado afecta a una `rules/R-*.md`). |
| `tests-e2e.md` | **Parte del diseño — tests E2E**: reglas de materialización, plantilla de `design/test-e2e-desc.md` y checklist. | El **diseñador** (lo produce); el **verificador** (comprueba el formato); el **corrector** (solo si un fallo reportado afecta a `test-e2e-desc.md`). |
| `tests-unitarios.md` | **Parte del diseño — tests unitarios**: qué clases Java testear, estrategia de mocking del stack (Axelor/Guice/JPA), plantilla de `design/test-unit-desc.md`, trazabilidad, checklist y las **comprobaciones de coherencia con el diseño**. | El **test-unitarios** (lo produce); el **verificador-test-unitarios** (aplica las comprobaciones de coherencia §7); el **corrector-test-unitarios** (para ajustar la corrección al contrato). |
| `validacion.md` | **Reglas de verificación**: la validación XML mecánica (delegada en `validate.sh`) y las comprobaciones semánticas de coherencia/cobertura/seguridad. | El **verificador** (aplica las comprobaciones semánticas §2); el **corrector** (para entender por qué cada cosa es un fallo y cuál es la corrección esperada). |
| `validate.sh` | **Script de validación mecánica**: valida cada XML del diseño contra su XSD de AOP con `xmllint`; imprime `FAIL: <fichero>` y termina con código `≠0` si algo no valida. | **Lo ejecuta el verificador** con `Bash` (lo prescribe `validacion.md` §1). **MUST NOT** copiarse al output. |

---

## 2. Tareas de los nueve roles

Los nueve reciben las mismas rutas de entrada (este `README.md`, `specification.md` y, si existe, `design-guidelines.md`; el **enriquecedor** recibe además `log_best.txt`).
Cada rol hace una tarea distinta y lee un subconjunto distinto de esta carpeta; el contrato de tokens y la orquestación los fija el skill.

> **Común a los nueve:** **MUST** leer este `README.md` y seguir desde él a los ficheros que su tarea necesite. **MUST NOT** copiar ningún bloque explicativo de la plantilla al `design.md`. **MUST NOT** usar `AskUserQuestion`.

**Resumen por rol** (el detalle de cada uno en §2.1–§2.9):

| Rol | Escenario — qué hace | Entrada propia | Lee de esta plantilla | Resultado |
|---|---|---|---|---|
| **Diseñador** (§2.1) | **Crea** un diseño desde cero | spec (+ guías) + contexto del proyecto (§4) | `design-contract.md` + `vistas.md`; `reglas-complejas.md` / `tests-e2e.md` solo si aplican (§5) | la carpeta `design_<n>/` completa |
| **Juez** (§2.2) | **Elige** entre dos diseños, detallando ventajas **y defectos** de cada uno | las dos carpetas `design_<n>/` a comparar | `design-contract.md` + `vistas.md` (como criterios) | el diseño ganador + ventajas/defectos de cada uno (no lo modifica) |
| **Enriquecedor** (§2.5) | **Detecta** qué ventajas de los descartados incorporar al ganador **y qué defectos del propio ganador sanear** | la carpeta `design/` ganadora + `log_best.txt` | `design-contract.md` (+ `vistas.md` si la ventaja/defecto afecta a vistas) | la lista de mejoras a aplicar (no las aplica) |
| **Crítico** (§2.9), uno por lente | **Critica** la calidad con una sola lente | la carpeta `design/` ganadora + el rasero de su lente (§2.9) | `design-contract.md` (+ `vistas.md` si la crítica toca una vista) | la lista de críticas (no las aplica) |
| **Verificador** (§2.3) | **Busca problemas** en un diseño | la carpeta `design/` ganadora | `validacion.md` + `vistas.md` §3; consulta `design-contract.md` / `reglas-complejas.md` / `tests-e2e.md` para saber qué *debería* existir | la lista de fallos, o conforme (no corrige) |
| **Corrector** (§2.4) | **Corrige** los problemas reportados, **incorpora** las mejoras del enriquecedor y **aplica** las críticas | la carpeta `design/` + la lista de fallos/mejoras/críticas | `validacion.md` + `design-contract.md`; `vistas.md` / `reglas-complejas.md` / `tests-e2e.md` solo si un fallo/mejora afecta a esa parte | la carpeta `design/` corregida/enriquecida en sitio |
| **test-unitarios** (§2.6) | **Describe** los tests unitarios de las clases Java del diseño | la carpeta `design/` (sobre todo `design.md`) | `tests-unitarios.md` (qué testear, mocking, plantilla, cobertura) | `design/test-unit-desc.md` (solo descripción, sin código) |
| **verificador-test-unitarios** (§2.7) | **Comprueba** que `test-unit-desc.md` es coherente con el diseño | `design/test-unit-desc.md` + `design.md` (fuente de verdad) | `tests-unitarios.md` §7 (comprobaciones de coherencia) | la lista de incoherencias, o conforme (no corrige) |
| **corrector-test-unitarios** (§2.8) | **Corrige** las incoherencias de `test-unit-desc.md` | `design/test-unit-desc.md` + la lista de incoherencias | `tests-unitarios.md` (plantilla/contrato) | `design/test-unit-desc.md` corregido en sitio |

Solo el **diseñador** carga el contexto de §4 y cada **crítico** el rasero de su lente (§2.9); los otros siete trabajan sobre lo que ya está en disco, con la excepción del **test-unitarios** y su verificador, que pueden consultar el código real para clases que el diseño *modifica* o utilidades a mockear.

### 2.1 Diseñador — crea un diseño

**Tarea:** producir un diseño completo y autosuficiente en `design_<n>/` a partir de `specification.md` (y las guías, si existen).

- **Lee de esta plantilla:** `design-contract.md` (siempre, con su checklist §9); `vistas.md` (siempre: todo diseño tiene vistas; checklist §2); `reglas-complejas.md` y `tests-e2e.md` solo cuando aplican (§5).
- **Carga además** el contexto del proyecto de §4: es el único rol que lo necesita para producir.
- **Produce:** todos los ficheros de §3 — `design.md`, `domains/*.xml`, `views/*.xml`, `menus.xml` — y las partes condicionales de §5 cuando apliquen.
- **MUST NOT** dar el diseño por terminado sin pasar los checklists → `design-contract.md` §9 y `vistas.md` §2.
- **MUST NOT** inventar elementos que no estén en el spec.

### 2.2 Juez — elige entre dos diseños

**Tarea:** dadas dos carpetas de diseño, decidir cuál cumple mejor la especificación, las guías y la plantilla, y devolver el ganador detallando ventajas y defectos concretos de CADA uno (el formato lo fija el skill).

- **Lee de esta plantilla:** `design-contract.md` y `vistas.md` como criterios (cobertura, taxonomía, clasificación de campos, reglas arquitectónicas, frontera de confianza, contrato de vistas y calidad del **ASCII Layout**), tanto para las ventajas como para los defectos.
- **Detalla los defectos de los DOS diseños, no solo del perdedor**: los del ganador los sanea después el enriquecedor (§2.5). Sé concreto: qué punto del spec/guías/reglas incumple o cubre peor, qué regla/escenario falta.
- **NO** ejecuta `validacion.md` ni carga el contexto de §4 (el rasero `k-code-quality` que le indica el skill no cuenta como tal): compara los dos diseños tal y como están en disco.
- **MUST NOT** modificar, completar ni corregir ninguno de los dos; si ambos son deficientes, elige el menos malo.

### 2.3 Verificador — busca problemas en un diseño

**Tarea:** revisar `design/` y reportar todos los fallos (qué falla, en qué fichero, por qué); si no hay nada, declararlo conforme.

- **Lee de esta plantilla:** `validacion.md` — la lista de qué cuenta como fallo.
  - Validación XML mecánica: ejecuta tú mismo con `Bash` `validate.sh` → `validacion.md` §1.
  - Comprobaciones semánticas de cobertura, coherencia y seguridad: `validacion.md` §2; las de vistas, en `vistas.md` §3, incluida la **auditoría de layout (ASCII Layout)** de cada `<form>`.
  - Para saber qué *debería* existir: `design-contract.md`, `vistas.md`, y `reglas-complejas.md` / `tests-e2e.md` para las partes condicionales que el spec exija.
- **Comprueba** que las partes que **deben** existir (§5) existen y que cada artefacto valida.
- **Solo cumplimiento:** **MUST NOT** reportar olores ni preferencias de diseño; la calidad es de los críticos (§2.9), que pasan antes.
- **MUST NOT** corregir nada: solo detecta y reporta; corregir es del corrector (§2.4).

### 2.4 Corrector — corrige un diseño

**Tarea:** aplicar en sitio sobre `design/` (`Edit`/`Write`) la lista de fallos del verificador (§2.3), de mejoras del enriquecedor (§2.5) o de críticas (§2.9), sin regenerar el diseño.

- **Lee de esta plantilla:** `validacion.md` (por qué cada cosa es un fallo y cuál es la corrección esperada) y `design-contract.md` (la regla a la que ajustar la corrección); `vistas.md`, `reglas-complejas.md` o `tests-e2e.md` **solo si** el fallo/mejora afecta a una vista, a una `rules/R-*.md` o a `test-e2e-desc.md`.
- **Aplica** exactamente lo reportado, manteniendo la estructura y las decisiones del diseño que no estén en falta.
- **Corrige sin complicar:** **MUST NOT** resolver un problema añadiendo entidades, clases, métodos, campos o acciones si se resuelve modificando lo que ya hay; si dos críticas se contradicen, aplica la que deja menos cosas que recordar.
- **MUST NOT** renombrar ni mover `design/`; **MUST NOT** regenerar el diseño ni reconstruirlo desde el spec.

### 2.5 Enriquecedor — incorpora ventajas de los descartados y sanea los defectos del ganador

**Tarea:** dado el ganador y `log_best.txt` (ventajas y defectos que el juez atribuyó a cada diseño comparado), reportar **(a)** qué ventajas de los descartados incorporar y **(b)** qué defectos del propio ganador persisten; no los aplica (los aplica el corrector, §2.4).

- **Lee de esta plantilla:** `design-contract.md` como criterios (igual que el juez) y `vistas.md` cuando la ventaja/defecto afecta a una vista.
- **Entrada propia:** `{iniciativa}/design` y `{iniciativa}/design/log_best.txt`; los descartados ya no están en disco, su única fuente es el log.
- **(a) Ventajas de los descartados:** por cada ventaja de un descartado, comprueba si ya existe en el ganador y si tiene sentido aplicarla (coherente con spec/guías/reglas y con las decisiones del ganador); reporta solo las que faltan **y** procede incorporar.
- **(b) Defectos del propio ganador:** por cada defecto de los bloques `=== DEFECTOS <ganador> ===`, comprueba en `design/` si sigue presente; reporta solo los que persisten. **Ignora** los defectos de los descartados y los `Ninguno detectado`.
- **MUST NOT** modificar el diseño ni cargar el contexto de §4: solo detecta y reporta sobre lo que hay en disco.

### 2.6 test-unitarios — describe los tests unitarios

**Tarea:** describir en `design/test-unit-desc.md` los tests unitarios (JUnit 5 + Mockito) de las clases Java del diseño; solo descripción, sin código (el código lo genera `/sdd-implementer`).

- **Lee de esta plantilla:** `tests-unitarios.md` (qué testear, estrategia de mocking, plantilla, trazabilidad, checklist).
- **Entrada propia:** `{iniciativa}/design` (sobre todo `design.md`: inventario de clases Java, métodos y reglas `V`/`R`/`CC`) y `specification.md` (mensajes/semántica exactos).
- **CRITICAL:** aún no existe el código Java del sistema; enumera las clases desde el diseño → `tests-unitarios.md`.
- **MUST NOT** escribir código Java: solo la descripción de cada test → `tests-unitarios.md`.

### 2.7 verificador-test-unitarios — comprueba la coherencia de los tests unitarios

**Tarea:** revisar `design/test-unit-desc.md` y reportar todas las incoherencias respecto al diseño; si todo cuadra, declararlo conforme. **MUST NOT** regenerar ni completar los tests.

- **Lee de esta plantilla:** las comprobaciones de coherencia → `tests-unitarios.md` §7.
- **Entrada propia:** `{iniciativa}/design/test-unit-desc.md` (lo verificado) y `{iniciativa}/design` —sobre todo `design.md`— como fuente de verdad.
- **MUST NOT** modificar nada (corrige el corrector-test-unitarios, §2.8); **MUST NOT** modificar el diseño para que cuadre con los tests.

### 2.8 corrector-test-unitarios — corrige los tests unitarios

**Tarea:** aplicar en sitio sobre `design/test-unit-desc.md` (`Edit`/`Write`) la lista de incoherencias de §2.7, sin regenerar el fichero.

- **Lee de esta plantilla:** `tests-unitarios.md` (plantilla/contrato) → §7.
- **Fuente de verdad:** `design.md`; **MUST NOT** modificar el diseño para que cuadre con los tests.
- **Aplica** exactamente lo reportado, manteniendo lo correcto; **MUST NOT** tocar otros ficheros del diseño.

### 2.9 Crítico — critica el diseño con una sola lente

**Tarea:** el skill lanza un crítico por cada lente de la tabla, en paralelo, antes del verificador.
Cada crítico mira `design/` con su lente y solo la suya, carga **entero** el rasero de su fila y reporta lo que un revisor senior especializado en eso no dejaría pasar: el verificador comprueba que el diseño **cumple**; el crítico, que sea **bueno**.

**Tabla de lentes** (contrato con el skill, que extrae de aquí los nombres; **MUST** conservar la primera columna `Lente`):

| Lente | Rasero que carga | Qué busca |
|---|---|---|
| `solid` | El skill `k-code-quality` **entero** (su `SKILL.md` indexa los ficheros); el peso está en sus reglas de **clases (SOLID)**, de **métodos**, en las **convenciones del proyecto** y en los **olores de diseño**. | En las clases Java que el `design.md` describe (servicios, controladores, colaboradoras, módulos): un `*ServiceImpl` con algo más que el ciclo de vida de su entidad; un método con varios pasos sin descomponer o que mezcla cálculo puro y efectos; una rama por tipo o por valor de enum que habrá que reabrir en el siguiente caso parecido; una clasificación repetida en el servicio, en la vista y en una acción; una regla que decide por dentro si aplica; ramas no complementarias; un retorno defensivo que delega; dos piezas que se conocen entre sí; lógica de negocio en el controlador; una dependencia de un concreto donde cabía una abstracción, o una colaboradora que falta o que sobra. |
| `simplicidad` | **El resto del proyecto**, no el encargo: el código real de §4.2 — los sistemas y subsistemas hermanos de `src/main/java/com/educaflow/system/` y `subsystem/`, `base/infrastructure/` — y, si la spec declara `**Modifica:**`, ese sistema real entero. Más el `CLAUDE.md` del proyecto y `agent_docs/architecture.md`. | Piezas que la especificación **no pide** (entidades, campos, servicios, acciones, pantallas, parámetros o configuración «por si acaso»); **reinvención** de algo que ya existe en `base`, en un subsistema o en el propio sistema que se modifica; **divergencia** — resolver de otra forma lo que los sistemas hermanos ya resuelven, sin declararlo patrón nuevo en `decisiones.md`; **indirección gratuita** (interfaz con una sola implementación que no es un `ModelService`, colaboradora de un solo uso, capas que solo delegan, `Provider` o módulo Guice innecesarios); **ubicación** — una pieza genérica enterrada en el sistema, o una del sistema propuesta para `base` o un subsistema ajeno; en `decisiones.md`, una alternativa más simple descartada por un motivo que no se sostiene. Pregunta final obligatoria: **¿se consigue lo mismo con la mitad de piezas?** Si sí, di cuáles sobran. |
| `skills` | Los skills de §4.1 que apliquen al contenido del diseño, **enteros** (el `SKILL.md` de cada uno indexa sus ficheros): siempre `k-sistemas`, `k-validaciones`, `k-secure-coding` y `k-vistas`; `k-guice` o `k-scheduler` solo si el diseño cablea DI o programa un job; y, aunque §4.1 no lo liste, `k-datainit` si el diseño incluye una carpeta `data-init/`. Más el `CLAUDE.md` del proyecto. | Cada regla `MUST`/`MUST NOT`/`CRITICAL`/`REQUIRED` de esos skills contrastada contra el diseño: un patrón del skill seguido a medias o con pasos cambiados; un nombre, una ubicación o una firma que el skill fija y el diseño altera; un campo `servidor` que el cliente puede dictar o un `AllowProperties` que falta; el usuario autenticado, el multicentro o la i18n resueltos de una forma que `CLAUDE.md` prohíbe. El `origen` **MUST** citar `<skill>/<fichero> § <sección>`. |

- **Lee de esta plantilla:** `design-contract.md` (qué es cada pieza del diseño) y `vistas.md` solo si su crítica toca una vista. **MUST NOT** ejecutar `validacion.md` ni `validate.sh`: son del verificador.
- **Carga el rasero de su fila aunque sea contexto de §4** (única excepción, junto al diseñador, a «trabajar sobre lo que hay en disco»); el código real es de solo lectura.
- **MUST NOT** reportar fallos de cobertura de la especificación ni de formato del contrato (son del verificador), ni el trabajo de otra lente.
- **MUST NOT** proponer ampliar `subsystem/tramitador` ni `subsystem/expedientes` (§4.2), ni añadir piezas que la especificación no pide: una crítica quita, funde, mueve o sustituye.
- **MUST NOT** modificar nada: solo detecta y reporta (aplica el corrector, §2.4).

---

## 3. Estructura de salida `design/`

La salida es una carpeta `design/` dentro de la carpeta de la iniciativa; el detalle de cada fichero está en `design-contract.md` §1.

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

Esta estructura la consumen `/sdd-implementer`, `/sdd-debug-with-test-e2e-desc` y `/sdd-close`: **MUST** producirse tal cual.
`decisiones.md` y los logs `log_*.txt` los pone el motor: el verificador **MUST NOT** reportarlos como sobrantes.

---

## 4. Contexto del proyecto a cargar (Fase 1)

Lo carga el **diseñador** (§2.1) antes de generar; cada **crítico** carga solo lo que declare la fila de su lente (§2.9).

### 4.1 Skills técnicos

- **Siempre** `k-sistemas` — arquitectura de dominios, servicios, controladores; convenciones de FQN y nombres de clase.
- **Siempre** `k-validaciones` — categorías V/R/U, capa de cada tipo, redacción de mensajes; referencia de la conversión spec → V/R/U (`design-contract.md` §2).
- **Siempre** `k-code-quality` — reglas de calidad de Java/Kotlin.
- **Siempre** `k-secure-coding` — frontera de confianza Axelor, mass-assignment, campos `servidor`, `AllowProperties` por acción, multi-centro/IDOR; determina la clasificación `cliente`/`servidor` (`design-contract.md` §3).
- **Siempre** `k-vistas` — estructura de ficheros XML, nombres de vistas y acciones; el trío de botones estándar del form → `vistas.md` §1.4.
- **Condicional** `k-guice` — solo si el diseño cablea DI no trivial de un objeto que NO es `ModelService` → `design-contract.md` §6.
- **Condicional** `k-scheduler` — solo si el spec implica una tarea recurrente (job Quartz / `MetaSchedule`).
- **MUST NOT** cargar `k-seguridad` (OBSOLETO); para roles/permisos, leer `src/main/java/com/educaflow/subsystem/security/` y apoyarse en `k-secure-coding`.

Los skills son la fuente de verdad sobre **qué piezas existen y cómo se llaman**, no sobre el código exacto que las implementa.

### 4.2 Código existente a explorar

- `CLAUDE.md` del proyecto — capas, convenciones, tipos de usuario, árbol de subsistemas.
- `src/main/java/com/educaflow/subsystem/` y `system/` — qué reutilizar (FQN, dependencias).
- `src/main/java/com/educaflow/base/infrastructure/` — utilidades reutilizables (PDF, mail, evaluator…).
- Si la spec declara `**Modifica:** <capa>/<nombre>`, el diseñador **MUST** explorar a fondo ese sistema real → `design-contract.md` §1.3.
- `src/test/e2e/<capa>/<sistema>/` — el diseñador **MUST** leerlos (nunca escribirlos) para numerar sus `T-NNN` y declarar los supersedidos → `tests-e2e.md` §1 y `design-contract.md` §1.3.
- **MUST NOT** proponer crear ni modificar nada dentro de `subsystem/tramitador` (motor de tramitación, **MUST** mantenerse lo más pequeño posible) ni de `subsystem/expedientes` (dominio del expediente); ver sus `CLAUDE.md`. Un sistema nuevo nunca se implementa ampliando el motor.
- **MUST NOT** usar como referencia el código de `expedientes`/`tramites` ni diseños previos como plantilla, salvo lectura de las archivadas que `design-guidelines.md` cite → `design-contract.md` §1.1.

Cada subagente que necesite este contexto lo carga él mismo leyendo los skills y explorando el código real; no se le copia código, se le indica dónde mirar.

---

## 5. Partes condicionales del diseño

Además de dominios, vistas y menús, el diseñador produce dentro de `design_<n>/` estas partes cuando aplican; el contrato de cada una está en su fichero.

| Parte | Cuándo se incluye | Contrato |
|---|---|---|
| `rules/R-<Entidad>-NNN.md` (una por regla compleja) | si alguna regla `R-` cumple los criterios de complejidad | `reglas-complejas.md` |
| `test-e2e-desc.md` (tests E2E) | si el spec tiene escenarios | `tests-e2e.md` |

Si una parte no aplica, no se crea (sin error); el verificador comprueba que las que **deben** existir, existen.

`test-unit-desc.md` (tests unitarios) **NO** lo produce el diseñador: lo genera el rol **`test-unitarios`** en una fase posterior sobre el ganador `design/`, siempre que el diseño defina clases Java (§2.6 y `tests-unitarios.md`).
