# Plantilla de diseño de un tipo de expediente — guía e índice

Esta carpeta define todo lo específico de convertir una especificación funcional en el DISEÑO de un trámite y de su tipo de expediente (`tramites/<tramite>/` y su carpeta de versión `<vN>/`); el skill `sdd-designer` aporta solo el flujo y lo lee todo de aquí.

Este `README.md` es el único fichero que el motor conoce por nombre y lo leen los nueve roles de subagente (§2), cada uno para una tarea distinta.
A través de él cada subagente lee solo los ficheros de esta carpeta que su tarea necesita (§1, §2).
**MUST NOT** copiarse ningún bloque explicativo de esta plantilla al `design.md` de salida.

> **Contrato fijo (lo garantiza el motor, no lo cambia esta plantilla):** la entrada es `specification.md` (frontmatter `type: specification`) y la salida es una carpeta `design/` en la carpeta de la iniciativa, cuyo índice es `design.md` con frontmatter `type: design` más la clave `template:` copiada del `specification.md` (→ `sdd-designer/SKILL.md` §1.2/§2.2). Todo lo demás lo define esta plantilla.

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
| `README.md` | Esta guía/índice: contrato fijo, reparto por rol, estructura de salida, contexto del proyecto a cargar y partes condicionales del diseño. | Los nueve roles. |
| `design-contract.md` | Qué produce el diseño y cómo: estructura de `design/` (§1), las 15 secciones del `design.md` (§2), qué se materializa verbatim y qué se describe, máquina de estados y `.puml`, modelo, documentos PDF, tabla de ficheros, orden de pasos, especificación quirúrgica del `InitialEventManagerImpl` y de los `PhaseEventManagerImpl` (notación de acciones de los `trigger*`), DSL del `StateEventValidatorImpl`, reparto de reglas, asignación de perfiles y checklist del diseñador (§17). | Diseñador (produce); juez y enriquecedor (criterio); verificador (qué debería existir); corrector (regla a la que ajustar); los tres roles de tests unitarios (§15.2). |
| `vistas.md` | Las vistas, en formato preprocesado (form plantilla `exp-<Entidad>-Templates`, `<form state= profile=>` por estado, `<include-panels>` y prefijo `-`, `<footer>`, `header`), la maquetación ASCII Layout (§2.7, única pieza de `k-vistas` que aplica), las reglas duras X1–X3/Y1–Y3 (§4), los patrones (visor PDF, firma en cliente) y su checklist (§8). | Diseñador (materializa y pasa §8); juez y enriquecedor (criterio); verificador (§4 y §8); corrector (si el fallo afecta a una vista); roles de tests (qué botón dispara cada evento). |
| `validacion.md` | Validación mecánica de cada XML (§1) y comprobaciones semánticas numeradas (§2), cada una con qué se mira, qué es fallo y la corrección esperada. | Verificador (entera, ejecutando él los comandos con `Bash`); corrector (por qué es fallo y corrección esperada). |
| `tests-e2e.md` | Contrato de `design/test-e2e-desc.md` (escenario por transición y perfil, datos de demo, plantilla, trazabilidad `ESC-NNN → test`, checklist). Contrato fijo hacia abajo: lo consume `/sdd-debug-with-test-e2e-desc`. | Diseñador (produce); verificador (cobertura y formato); corrector (si el fallo afecta a `test-e2e-desc.md`). |
| `tests-unitarios.md` | Contrato de `design/test-unit-desc.md`: en un tipo de expediente, declaración explícita de que no procede (motivo, plantilla literal, criterio de excepción) y las comprobaciones de coherencia de su verificador (§4). | test-unitarios (produce); verificador-test-unitarios (§4); corrector-test-unitarios (plantilla §3). |

**MUST NOT** existir en esta carpeta ningún script de validación: los comandos los escribe `validacion.md` §1 y los ejecuta el verificador.

---

## 2. Tareas de los nueve roles

Los nueve reciben las mismas rutas de entrada (este `README.md`, `specification.md` y, si existe, `design-guidelines.md`) más su entrada propia.

> **Común a los nueve:** **MUST** leer este `README.md` y seguir desde él a los ficheros que su tarea necesite. **MUST NOT** usar `AskUserQuestion`. **MUST NOT** escribir, editar ni borrar nada fuera de su carpeta de trabajo (`design_<n>/` o `design/`): el diseño es un plan y todo cambio en el árbol real se describe, nunca se aplica; en particular **MUST NOT** tocarse `src/**`, `build.gradle` ni `axelor-config.properties`.

| Rol | Qué hace | Entrada propia | Lee de esta plantilla | Produce | Token de salida |
|---|---|---|---|---|---|
| **diseñador** (§2.1) | **Crea** un diseño completo | spec (+ guías) + el contexto del proyecto de §4 | `design-contract.md`, `vistas.md`, `tests-e2e.md`; `tests-unitarios.md` **no** le aplica | la carpeta `design_<n>/` entera | `ESCRITO: design_<n>` |
| **juez** (§2.2) | **Elige** entre dos diseños | las dos carpetas `design_<n>/` | `design-contract.md` + `vistas.md` (como rasero) | el ganador + ventajas y defectos de **ambos** | `GANADOR: design_<n>` + los cinco bloques `=== … ===` |
| **verificador** (§2.3) | **Busca problemas** | la carpeta `design/` | `validacion.md` (entera) + `vistas.md` §4/§8; consulta `design-contract.md` y `tests-e2e.md` | la lista de fallos, o conforme | `OK-CORRECTO` o líneas JSONL `P-NNN` |
| **corrector** (§2.4) | **Corrige / incorpora** | `design/` + las líneas JSONL | `validacion.md` + `design-contract.md`; `vistas.md` / `tests-e2e.md` solo si el fallo les afecta | `design/` corregida en sitio | informe de lo corregido |
| **enriquecedor** (§2.5) | **Detecta** ventajas a incorporar y defectos del ganador que persisten | `design/` + `design/log_best.txt` | `design-contract.md` (+ `vistas.md` si aplica) | la lista de mejoras (no las aplica) | `OK-SIN-MEJORAS` o líneas JSONL `M-NNN` |
| **test-unitarios** (§2.6) | **Escribe** la declaración de tests unitarios | `design/` (sobre todo `design.md`) | `tests-unitarios.md` | `design/test-unit-desc.md` | `ESCRITO: test-unit-desc.md` |
| **verificador-test-unitarios** (§2.7) | **Comprueba** la coherencia de `test-unit-desc.md` | `design/test-unit-desc.md` + `design.md` | `tests-unitarios.md` §4 | la lista de incoherencias, o conforme | `OK-CORRECTO` o líneas JSONL `P-NNN` |
| **corrector-test-unitarios** (§2.8) | **Corrige** `test-unit-desc.md` | `design/test-unit-desc.md` + las líneas JSONL | `tests-unitarios.md` (plantilla §3) | `test-unit-desc.md` corregido en sitio | informe de lo corregido |
| **crítico** (§2.9), uno por lente | **Critica** la calidad con una sola lente | `design/` + el rasero de su lente (§2.9) | `design-contract.md` (+ `vistas.md` si la crítica toca una vista) | la lista de críticas (no las aplica) | `OK-SIN-CRITICAS` o líneas JSONL `C-<lente>-NNN` |

Solo el diseñador carga el contexto del proyecto de §4 y cada crítico el rasero de su lente (§2.9); los otros siete trabajan sobre lo que ya está en disco, salvo las lecturas del verificador que §4.3 autoriza.

### 2.1 Diseñador — crea el diseño

Produce en `design_<n>/` un diseño completo y autosuficiente del trámite y de su tipo de expediente a partir del `specification.md` (y las guías, si existen).

- Lee **siempre y entero** `design-contract.md` (incluido el checklist §17), `vistas.md` (incluido el checklist §8) y `tests-e2e.md` (`test-e2e-desc.md` lo escribe él).
- Carga además el contexto del proyecto de §4.
- Produce todos los ficheros de `design-contract.md` §1 más las partes condicionales de §5 cuando apliquen.
- **MUST NOT** materializar `.java`/`.kt` (única excepción: el DSL del validador) → `design-contract.md` §1.1/§1.2.
- **MUST NOT** escribir `design/test-unit-desc.md` (§3).
- **MUST NOT** inventar fases, estados, eventos, campos, perfiles ni documentos → `design-contract.md` §1.2.
- **MUST NOT** dar el diseño por terminado sin pasar los checklists de `design-contract.md` §17 y `vistas.md` §8 (**LIMIT** 5 pasadas → `design-contract.md` §17; lo que quede se anota en «Notas y supuestos»).

### 2.2 Juez — elige entre dos diseños

Dadas dos carpetas de diseño completas, decide cuál cumple mejor la especificación, las guías y esta plantilla, detallando ventajas y defectos concretos de CADA uno (formato de respuesta: lo fija el motor).

- Rasero: `design-contract.md` y `vistas.md` — cobertura de la máquina de estados, coherencia XML ↔ `.puml` ↔ vistas ↔ métodos descritos, clasificación `usuario`/`servidor`, frontera de confianza del validador, calidad de vistas y pasos.
- Detalla los defectos de los DOS, concretos (qué punto de spec/guías/reglas incumple, qué estado o evento queda sin método, qué transición no cuadra con el `.puml`): los del ganador se auditan después (§2.5).
- **MUST NOT** modificar, completar ni corregir ninguno. **MUST NOT** ejecutar `validacion.md` ni cargar el contexto de §4 (el rasero de `k-code-quality` que le indica el motor no cuenta como tal). Si ambos son deficientes, elige el menos malo.

### 2.3 Verificador — busca problemas en el diseño

Revisa `design/` y reporta todos los fallos, o lo declara conforme.

- `validacion.md` es la lista de qué cuenta como fallo: ejecuta él mismo, con `Bash`, los comandos de §1 (el motor **NUNCA**) y aplica después todas las comprobaciones de §2. Las de vistas están delegadas en `vistas.md` §4 y §8. Qué debería existir: `design-contract.md` y, para los tests E2E, `tests-e2e.md`.
- Comprueba que lo obligatorio (§5) existe y que lo condicional existe si y solo si su condición se cumple.
- Puede leer (nunca escribir) los ficheros reales que §4.3 autoriza.
- Solo cumplimiento: **MUST NOT** reportar olores ni preferencias de diseño (es de los críticos, §2.9).
- **MUST NOT** corregir nada. **MUST NOT** compilar ni arrancar la aplicación.

### 2.4 Corrector — corrige el diseño

Aplica en sitio sobre `design/` (`Edit`/`Write`) la lista JSONL del verificador (§2.3), del enriquecedor (§2.5) o de los críticos (§2.9), sin regenerar el diseño.

- Lee `validacion.md` (por qué es fallo y corrección esperada) y `design-contract.md` (regla a la que ajustar); `vistas.md` o `tests-e2e.md` solo si el fallo afecta a un `views.xml` o a `test-e2e-desc.md`.
- Coherencia transversal: un cambio en la máquina de estados arrastra la tabla de transiciones, el `TipoExpedienteInstance.xml`, el `estados.puml`, los `trigger*`/`onEnter*`, los métodos del validador, las vistas de la fase y `test-e2e-desc.md`.
- **MUST NOT** resolver añadiendo clases, métodos, campos, estados o reglas si se resuelve modificando lo que ya hay. Si dos críticas se contradicen, aplica la que deja menos que recordar.
- **MUST NOT** renombrar ni mover `design/`. **MUST NOT** regenerar el diseño ni reconstruirlo desde la spec.

### 2.5 Enriquecedor — incorpora ventajas y sanea defectos del ganador

Dado el ganador y `design/log_best.txt`, reporta (a) qué ventajas de los descartados conviene incorporar y (b) qué defectos que el juez atribuyó al ganador siguen presentes; las aplica el corrector.

- Criterio: `design-contract.md` (si una ventaja ya está cubierta y procede, si un defecto es real y persiste); `vistas.md` si afecta a una vista.
- Ignora los defectos de los descartados y los marcados `Ninguno detectado`.
- **MUST NOT** modificar el diseño ni cargar el contexto de §4.

### 2.6 test-unitarios — escribe `test-unit-desc.md`

Escribe `design/test-unit-desc.md` según `tests-unitarios.md`.

- **CRITICAL:** en un tipo de expediente no se describen tests unitarios de clases; `tests-unitarios.md` da el motivo y la plantilla literal (declaración breve de que no procede, motivo y remisión a los tests existentes y a `test-e2e-desc.md`).
- Lee `tests-unitarios.md` entero. Puede consultar `design.md` para nombrar el tipo y sus fases y para detectar la excepción de su §2 (clase auxiliar propia con lógica aislable).
- **MUST NOT** escribir código Java ni inventar clases o métodos. **MUST NOT** proponer tests bajo `src/test/java/com/educaflow/tiposexpedientes/` ni tocarlos. **MUST NOT** modificar ningún otro fichero del diseño.

### 2.7 verificador-test-unitarios — comprueba la coherencia

Revisa `design/test-unit-desc.md` y reporta toda incoherencia con el diseño y el contrato, o lo declara conforme.

- Aplica `tests-unitarios.md` §4 (existe, declara «no aplica» con motivo, sin código Java, sin clases ni métodos inventados, no propone tocar los tests de `tiposexpedientes`, la excepción de §2 —si se usó— corresponde a una clase que el diseño define).
- Fuente de verdad: `design.md`. **MUST NOT** modificar nada.

### 2.8 corrector-test-unitarios — corrige `test-unit-desc.md`

Aplica en sitio cada incoherencia reportada, ajustándose a la plantilla de `tests-unitarios.md` §3.

- Fuente de verdad: `design.md`. **MUST NOT** modificar el diseño para que cuadre con los tests. **MUST NOT** tocar ningún otro fichero del diseño.

### 2.9 Crítico — critica el diseño con una sola lente

El motor lanza un crítico por cada lente de la tabla, en paralelo, antes del verificador. Cada crítico mira `design/` con su lente y solo la suya, carga entero el rasero de su fila y reporta lo que un revisor senior especializado no dejaría pasar. El verificador comprueba que el diseño cumple; el crítico, que sea bueno.

**Tabla de lentes** (contrato con el motor, que extrae de aquí los nombres; **MUST** conservar la primera columna `Lente`):

| Lente | Rasero que carga | Qué busca |
|---|---|---|
| `solid` | El skill `k-code-quality` **entero** (su `SKILL.md` indexa los ficheros); el peso está en sus reglas de **clases (SOLID)**, de **métodos** y en los **olores de diseño**. | En las clases que el `design.md` describe (el `InitialEventManagerImpl`, cada `PhaseEventManagerImpl`, el `<Code>Util`, el DSL de cada `StateEventValidatorImpl` y cualquier auxiliar): una clase con más de una razón para cambiar; un `trigger*`/`onEnter*` que valida, muta, firma y notifica en un solo método sin descomponer; una rama por tipo o por valor de enum que habrá que reabrir en el siguiente caso parecido; una clasificación repetida en el validador, en la vista y en un `trigger*`; una regla del DSL que decide por dentro si aplica; ramas no complementarias; un retorno defensivo que delega; dos piezas que se conocen entre sí; una dependencia de un concreto donde el proyecto ya ofrece la abstracción. |
| `simplicidad` | **El resto del proyecto**, no el encargo: el código real de §4.2 — los trámites hermanos de `src/main/java/com/educaflow/tramites/`, el común `tramites/shared/`, `base/infrastructure/`, la API de `subsystem/tramitador` — más los tres `CLAUDE.md` que §4.2 manda leer y el skill `k-tipo-expediente` (para saber qué recetas existen). | Piezas que la especificación **no pide** (campos, estados, eventos, clases, parámetros o configuración «por si acaso»); **reinvención** de algo que ya existe en el común, en `base`, en el motor o en una receta; **divergencia** — resolver de otra forma lo que los trámites hermanos ya resuelven, sin declararlo patrón nuevo en `decisiones.md`; **indirección gratuita** (interfaz con una sola implementación, auxiliar de un solo uso, métodos que solo delegan); **ubicación** — una pieza que compartirán varios tipos enterrada en la carpeta de versión, o una propia del trámite propuesta para el común o el motor; en `decisiones.md`, una alternativa más simple descartada por un motivo que no se sostiene. Pregunta final obligatoria: **¿se consigue lo mismo con la mitad de piezas?** Si sí, di cuáles sobran. |
| `skills` | Los skills de §4.1 que apliquen al contenido del diseño, **enteros** (el `SKILL.md` de cada uno indexa sus ficheros): siempre `k-tipo-expediente`, `k-tramite`, `k-validaciones`, `k-secure-coding`, `k-datainit` y `k-i18n`; `k-guice` solo si el diseño cablea DI. Más el `CLAUDE.md` del proyecto. | Cada regla `MUST`/`MUST NOT`/`CRITICAL`/`REQUIRED` de esos skills contrastada contra el diseño: una receta seguida a medias o con pasos cambiados; un nombre, una ubicación o una firma que el skill fija y el diseño altera; un campo `servidor` que el cliente puede dictar; el usuario autenticado, el centro o la i18n resueltos de una forma que `CLAUDE.md` prohíbe. El `origen` **MUST** citar `<skill>/<fichero> § <sección>`. **MUST NOT** aplicar `k-vistas` ni ninguna regla `VAR-` (§4.3). |

- Lee `design-contract.md` (qué es cada pieza del diseño) y `vistas.md` solo si su crítica toca una vista. **MUST NOT** ejecutar `validacion.md`.
- Carga el rasero de su fila aunque sea contexto de §4 (única excepción, junto al diseñador, a «trabajar sobre lo que hay en disco»); el código real es de solo lectura.
- **MUST NOT** reportar cobertura de la especificación ni formato del contrato (son del verificador), ni el trabajo de otra lente.
- **MUST NOT** proponer ampliar `subsystem/tramitador` ni `subsystem/expedientes` (§4.2) ni añadir piezas no pedidas: una crítica quita, funde, mueve o sustituye.
- **MUST NOT** modificar nada (aplica el corrector, §2.4).

---

## 3. Estructura de salida `design/`

La estructura exacta, fichero a fichero, la define `design-contract.md` §1: el diseñador la produce tal cual y el verificador comprueba que no falta ni sobra nada. Este README fija solo lo que es contrato con el motor y con los skills de aguas abajo:

- El índice `design.md` con frontmatter `type: design` + `template:` copiada de la spec (contrato fijo de la cabecera); lo consume `/sdd-implementer`.
- `test-e2e-desc.md` lo escribe el **diseñador**; `test-unit-desc.md` lo escribe el rol **test-unitarios** en una fase posterior: el diseñador **MUST NOT** escribirlo.
- `decisiones.md` lo declara el **motor** (`sdd-designer` §2.5), no esta plantilla: el verificador **MUST NOT** reportarlo como sobrante. `log_best.txt`, `log_critica.txt`, `log_revision.txt` y `log_revision_unit-test.txt` son logs del motor: el verificador **MUST** ignorarlos.

---

## 4. Contexto del proyecto a cargar

Lo carga el **diseñador** (§2.1) antes de generar; cada **crítico** solo lo que declare la fila de su lente (§2.9).

### 4.1 Skills técnicos

- **Siempre** `k-tipo-expediente` — el skill central: carpeta de versión, `TipoExpedienteInstance.xml` con fases y máquina de estados, y todos sus ficheros (modelo, `PhaseEventManager` e `InitialEventManager`, validator, vistas preprocesadas, `documentospdf/`, recetas); su `SKILL.md` los indexa.
- **Siempre** `k-tramite` — la carpeta `tramites/<tramite>/`, el `TramiteInstance.xml`, la i18n del nombre y los permisos para crear expedientes.
- **Siempre** `k-validaciones` — en qué capa vive cada tipo de regla (`VAL-`, `RN-`, `RUI-`, `CC-`); referencia del reparto de reglas (`design-contract.md` §13). En un tipo de expediente no existe `RES-`: cada dato se exige solo en la pareja (estado, acción) en que se pide, así que toda obligatoriedad llega como `VAL-` y **MUST NOT** buscarse ni inventarse restricciones de entidad → `design-contract.md` §6.3.
- **Siempre** `k-secure-coding` — determina la columna «quién lo rellena» de la tabla de campos y qué campos pueden ir en un `field(...)` del validador → `design-contract.md` §6.1 y §12.3; incluye la advertencia del endpoint REST automático `POST /ws/rest/<FQN>`, que no pasa por el `Tramitador`.
- **Siempre** `k-datainit` — cómo se cargan los perfiles de security (`AceProfileGlobal.xml`, `AceProfileTipoUsuarioTramite.xml`) y los que el build genera de los `<acl>` de los ficheros maestros.
- **Siempre** `k-i18n` — `title`, `help`, `name`, el marcador `__!!`; **MUST NOT** escribirse ningún `i18n_*.csv`.
- **Siempre** `k-code-quality` — calidad del Java/Kotlin que el diseño especifica.
- **Condicional** `k-guice` — solo si el diseño cablea DI no trivial (dependencias de configuración o runtime, `Provider`, binding explícito). Inyectar el `<Entidad>Repository`, el `AlmacenClaveResolver` o el `ModelServiceFactory` en un `PhaseEventManagerImpl` **NO** lo necesita.
- **CRITICAL — MUST NOT** cargar `k-seguridad` (OBSOLETO). Para roles y permisos: `src/main/java/com/educaflow/subsystem/security/` y `k-secure-coding`.

Los skills son la fuente de verdad sobre qué piezas existen y cómo se llaman, no sobre el código exacto.

### 4.2 Código existente a explorar

- `CLAUDE.md` del proyecto — convenciones, tipos de usuario y cargos, multicentro, y el apartado **PENDIENTE** sobre el endpoint REST automático.
- **CRITICAL — el código real de `src/main/java/com/educaflow/tramites/` SÍ es referencia legítima**: los trámites existentes siguen esta misma arquitectura, así que el diseñador **SHOULD** leer uno o varios como referencia de forma (`TipoExpedienteInstance.xml`, reparto de `trigger*`, `views.xml` de fase, `documentospdf/<doc>.xml`). **MUST NOT** copiar sus nombres, estados, campos ni documentos: el diseño lo dicta la especificación.
- **CRITICAL — iniciativa de MODIFICACIÓN de una versión existente** (la línea «Versión» de la spec declara una modificación; la spec es un delta): la carpeta de versión es el as-is y **MUST** leerse entera; el diseño es «as-is + delta» → `design-contract.md` §8.
- Iniciativa de MODIFICACIÓN — la carpeta espejo `src/test/e2e/tramites/…/<vN>/` con los tests E2E ya persistidos: el diseñador **MUST** leerla (nunca escribirla) → `tests-e2e.md` §2.1.
- `src/main/java/com/educaflow/subsystem/tramitador/` — `Tramitador`, `EventContext`, `ExpedienteLocator`, `TramitadorController`, `ExpedienteUtil`, las acciones globales de `controller/actions-tramitador.xml` y los paneles globales de `tramites/shared/`: donde se comprueba qué API existe realmente.
- `src/main/java/com/educaflow/subsystem/expedientes/` — el dominio del expediente (`domains/`, persistencia, datos iniciales); **MUST NOT** depender del tramitador (regla C25).
  **CRITICAL — para el diseño los dos son de SOLO LECTURA.** El motor **MUST** mantenerse lo más pequeño posible porque todo lo que se le añade lo heredan todos los tipos de expediente. El diseño **MUST NOT** proponer crear ni modificar nada en `subsystem/tramitador` ni `subsystem/expedientes`: lo que el trámite necesita vive en su carpeta de versión, o en `tramites/shared/<propósito>/` si lo comparten varios tipos. **MUST** leerse `subsystem/tramitador/CLAUDE.md`, `subsystem/expedientes/CLAUDE.md` y `tramites/shared/CLAUDE.md` antes de decidir dónde vive cada pieza nueva. Si ampliar el motor parece inevitable, **MUST NOT** darse por hecho: se deja explícito en el `design.md` como decisión de arquitectura pendiente de aprobar.
- `src/main/java/com/educaflow/tramites/shared/` — el común de los trámites (p. ej. `firma/`, con `FirmaClienteController` —firma con AutoFirma__!! en el equipo del usuario— y `FirmaServidorRules`).
- `src/main/java/com/educaflow/base/infrastructure/` — `DocumentoPdf`, `MetaFileHelper`, `AlmacenClaveResolver`, `CampoFirma` y las reglas del DSL de validación (`validation/rules/`).
- `src/main/java/com/educaflow/subsystem/security/CLAUDE.md` — **MUST** leerse: cómo se calculan los perfiles a partir de las tablas `AceProfile*` (`design-contract.md` §14).
- `AceProfileGlobal.xml` y `AceProfileTipoUsuarioTramite.xml` de `subsystem/security/data-init/input/` — **MUST** leerse para no duplicar perfiles en los `<acl>`; **MUST NOT** modificarse → `design-contract.md` §14.2.
- `src/main/resources/data-demo/input/usuarios-demo.xml` y `centros-demo.xml` — **MUST** leerse para los actores de `test-e2e-desc.md` → `tests-e2e.md` §2.
- `tiposUsuario.xml` (`subsystem/common/data-init/input/`), `UnidadesTramitadoras.xml` (`subsystem/expedientes/data-init/input/`) y `cargos.xml` — **MUST** leerse para comprobar que `<tipoUsuario>`, `<unidadTramitadora>` y el `cargo` de los `<acl>` existen → `design-contract.md` §4.
- `src/test/java/com/educaflow/tiposexpedientes/` — **MUST** leerse para saber qué se va a exigir; **MUST NOT** proponerse tocarlos ni ampliarlos → `tests-unitarios.md` §1.1.

### 4.3 Qué NO aplica a este artefacto

- **CRITICAL — `agent_docs/view-rules.md` y los tests de `com.educaflow.views` NO aplican a estas vistas** (formato propio preprocesado con tags custom): **MUST NOT** aplicárseles ninguna regla `VAR-`, ni `k-vistas`, ni `buttons-panel`/`btnSave`/`btnDelete`, ni las PI `sv-*`, ni `remote-validation*`; aplica `vistas.md` → `vistas.md` §1.
- **MUST NOT** proponerse un `agent_docs/*-rules.md` ni un skill generador para los tests de `tiposexpedientes` → `tests-unitarios.md` §1.1.
- **MUST NOT** usarse `agent_docs/architecture-rules.md` ni `/developer-create-arch-tests`.
- **MUST NOT** usarse ningún `design.md` ni XML de diseños previos de `.sdd/` como plantilla de estructura, salvo lectura de las iniciativas archivadas que `design-guidelines.md` cite, y solo para respetar sus decisiones.

El **verificador** puede leer (nunca escribir) los ficheros reales que `validacion.md` le indica expresamente: `AceProfileGlobal.xml`, `AceProfileTipoUsuarioTramite.xml`, `tiposUsuario.xml`, `cargos.xml`, `UnidadesTramitadoras.xml`, los paneles globales de `tramites/shared/` y el árbol de `tramites/` para comprobar las acciones `Crear`/`Modificar`.

---

## 5. Partes del diseño: siempre vs. condicionales

El detalle de cada fichero está en `design-contract.md` §1; aquí se fija cuándo existe cada parte. El verificador comprueba las dos direcciones: que lo obligatorio está, y que lo condicional está si y solo si su condición se cumple.

**Iniciativa de MODIFICACIÓN de una versión existente** (§4.2): la tabla §5.1 NO aplica tal cual. Lo obligatorio es `design.md` (15 secciones con `*(sin cambios)*` donde el delta no toque, salvo «Identidad del trámite y del tipo», «Ficheros a crear o modificar» y «Pasos», siempre completas), `test-e2e-desc.md`, `test-unit-desc.md` y exactamente los ficheros que el delta toca (si añade perfiles, el fichero maestro que lleva sus `<ace>`); un fichero de §5.1 ausente porque el delta no lo toca no es fallo → `design-contract.md` §8.
La subsección `### Tests E2E supersedidos` de `## 13. Tests` existe si y solo si el delta invalida a propósito algún test E2E ya persistido → `design-contract.md` §15.3.

### 5.1 Siempre

| Parte | Nota |
|---|---|
| `design.md` | El índice, con las 15 secciones de `design-contract.md` §2 |
| `TramiteInstance.xml` | Uno por trámite, con su `<acl>` (`design-contract.md` §14): un tipo de expediente sin perfiles asignados es inalcanzable |
| `TipoExpedienteInstance.xml` | Uno por versión, con **todas** sus fases |
| `domains.xml` | Con la entidad del tipo como **primera** `<entity>` |
| `views.xml` (raíz de la versión) | El form plantilla `exp-<Entidad>-Templates` |
| `estados.puml` | La proyección de la máquina de estados |
| `fases/<fase>/views.xml` | **Uno por CADA fase declarada**, con la fase en minúsculas |
| `test-e2e-desc.md` | Siempre; el contrato está en `tests-e2e.md` |
| `test-unit-desc.md` | Siempre, pero lo escribe el rol **test-unitarios**, no el diseñador |

### 5.2 Condicionales

| Parte | Se incluye **solo si** | Si no aplica |
|---|---|---|
| `documentospdf/<doc>.xml` | el trámite **genera** al menos un documento PDF | no existe la carpeta `documentospdf/`, y la sección «Documentos PDF» del `design.md` lo dice en una frase, sin tabla |
| `documentospdf/_<fragmento>.xml` | hay un **fragmento compartido** entre dos o más documentos | no se declara ningún fichero con prefijo `_` |
| El bloque `<extra-code-model>` del `domains.xml` | **si y solo si** hay al menos un documento PDF | **MUST NOT** aparecer el bloque |
| La pieza de **firma en cliente** (par de campos + `<action-method>` con botón `serial:` + `FirmaPdf` en el validador) | algún documento se firma con AutoFirma | las tres piezas no existen |
| Las acciones `FIRMAR_SERVIDOR` y sus constantes con el nombre del campo de firma | algún documento se firma en servidor por cargo | no se declaran |
| Las acciones `REGISTRO_ENTRADA` / `REGISTRO_SALIDA` | el trámite registra entrada o salida | el `triggerInitialEvent` **MUST** declarar explícitamente que no hace falta rellenar `personaSolicitante`/`personaInteresada` |
| Paneles gemelos `<panel>-readonly` | la vista de lectura necesita **otro layout**; con el prefijo `-` basta en el caso normal | se usa solo el prefijo `-` |
| `<action-method>` propias de una fase | esa fase encadena una acción antes de un evento | no se declaran |
| Grids y forms auxiliares de entidades hija | el `domains.xml` declara entidades hija (`one-to-many`) | no se declaran |
| Filas de la tabla de ficheros por fase | **una vez por fase** (`PhaseEventManagerImpl`, `StateEventValidatorImpl`, `views.xml`) | — |

Artefactos que **MUST NOT** existir nunca en `design/` (`.java`, `.kt`, `i18n_*.csv`, `estados.png`, `States.java`, data-init generado, `documentospdf/originales/`, `.pdf`) → `design-contract.md` §1.1.
