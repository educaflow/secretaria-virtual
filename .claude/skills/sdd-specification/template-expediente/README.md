# Guía de los ficheros de la especificación de un trámite

Qué contiene cada fichero de la spec de un **trámite y su tipo de expediente**, cómo se clasifican sus elementos y cómo se numeran.
Dirige la redacción (Fase 2) y la revisión (Fase 3) de la spec; **MUST NOT** copiarse al output ninguno de sus bloques explicativos.
Es el único fichero de esta carpeta que el skill conoce por nombre (→ `../SKILL.md` §1.2).

## 0. REGLA DE GENERALIDAD — léela antes que nada

**CRITICAL.** Esta guía y sus plantillas describen **el patrón**, nunca un trámite concreto.

- **MUST NOT** aparecer en la parte normativa el nombre **real** de ningún trámite, fase, estado, acción, dato, perfil ni documento: se usan placeholders (`<FASE>`, `<ESTADO>`, `<ACCION>`, `<PERFIL>`, `<dato>`).
- **MUST NOT** escribirse ninguna regla que solo valga para un número fijo de cosas: el patrón **MUST** funcionar con 1..N fases, N estados por fase, 0..N documentos, firma en el equipo del interesado / del centro / en ambos / en ninguno, 0..N registros de entrada o de salida, estados con y sin perfil, y acciones con y sin ramificación.
- Todo ejemplo va en un bloque que empieza por `> **Ejemplo** (ilustrativo, NO normativo):`, salvo los ✅/❌ de formato.
- `example/` está exento (§10).

---

## 1. Ficheros de esta carpeta de plantillas

| Fichero | Qué es | Cómo se usa |
|---|---|---|
| `README.md` | **Esta guía.** | Dirige las preguntas de la Fase 2 y las validaciones de la Fase 3. **MUST NOT** copiarse al output. |
| `specification.md` | **Plantilla del índice.** | Se reproduce **literalmente**, sustituyendo los placeholders por contenido real. Produce **un** fichero índice, el único con frontmatter `type: specification`. |
| `estados.md` | **Plantilla del ciclo de vida.** | Se instancia **una sola vez** por spec, con el nombre `estados.md`. |
| `pantallas.md` | **Plantilla de las pantallas de una fase.** | Se instancia **una vez por fase**, con el nombre `pantallas-<fase>.md`. |
| `documentos.md` | **Plantilla de los documentos.** | Se instancia **una sola vez** por spec, con el nombre `documentos.md`, **solo si** el trámite genera algún documento (§2). |
| `barridos.md` | **Tabla y reglas de los barridos de completitud** (§9). | La leen el motor del barrido (`../SKILL.md` §6.4) y cada subagente de barrido. **MUST NOT** copiarse al output. |
| `mapeo-spec-diseno.md` | **Tabla de mapeo spec → diseño** (§8). | Se recorre en la comprobación final de completitud. **MUST NOT** copiarse al output. |
| `ejemplos-traduccion.md` | **Ejemplo de traducciones** de enunciado técnico a lenguaje de negocio (§3.3). | Se consulta cuando el enunciado trae vocabulario técnico. **MUST NOT** copiarse al output. |
| `catalogos/` | **Catálogos de referencia**, uno por barrido: `catalogo-cobertura-estados.md`, `catalogo-historias-escenarios.md`, `catalogo-pasos-escenario.md`, `catalogo-validaciones.md`, `catalogo-reglas-negocio.md`, `catalogo-datos-calculados.md` y `catalogo-reglas-ui.md`. | Se consultan al rellenar cada apartado y son la referencia de los barridos (§9). **MUST NOT** copiarse al output. |
| `example/` | **Spec completa** de un trámite **inventado**. | Referencia del aspecto final (§10). |

## Exploración del contexto

Pasos de la Fase 1 (→ `../SKILL.md` §5):

1. **Lista los trámites reales** (no de memoria):
   ```bash
   ls src/main/java/com/educaflow/tramites/
   ```
   Si la iniciativa versiona o modifica un trámite existente, lee su `TramiteInstance.xml` y la carpeta de la versión afectada antes de preguntar.
2. **Lista los subsistemas** (`ls src/main/java/com/educaflow/subsystem/`) solo para conocer las dependencias funcionales que la spec pueda nombrar en lenguaje de negocio (registro de entrada/salida, notificaciones, firmas…).
   **MUST NOT** cargar skills técnicos (`k-tipo-expediente`, `k-tramite`, `k-vistas`…): lo que la spec necesita saber del patrón lo declara esta plantilla.
3. Si la solicitud mezcla más de un trámite, propón una spec por trámite.
4. `subsystem/` y `system/` siguen otra plantilla: citarlos como dependencia de negocio sí, como referencia arquitectónica no.

## 2. Ficheros que produce la especificación

La spec es un conjunto de ficheros dentro de la carpeta de la iniciativa:

| Fichero | Plantilla | Cardinalidad | Qué contiene |
|---|---|---|---|
| `specification.md` | `specification.md` | **exactamente 1** | El **índice** (§4). |
| `estados.md` | `estados.md` | **exactamente 1** (en una **modificación**, §3.8: solo si cambia el ciclo de vida) | El **ciclo de vida completo** (§5). |
| `pantallas-<fase>.md` | `pantallas.md` | **una por fase** (en una **modificación**, §3.8: solo las fases con alguna pantalla nueva o cambiada) | Las **pantallas** de los estados de esa fase (§6). |
| `documentos.md` | `documentos.md` | **0 o 1** (en una **modificación**, §3.8: solo si cambian los documentos) | Los **documentos** que el trámite genera (§7). **No se crea** si el trámite no genera ninguno. |

- `<fase>` es el nombre de la fase **en minúsculas**, con `_` sustituido por `-`. `specification.md`, `estados.md` y `documentos.md` son **nombres fijos**.
- Solo `specification.md` lleva frontmatter; los demás empiezan por su `# …` (→ `../SKILL.md` §8).
- **MUST NOT** producirse ningún otro fichero: ni diagramas, ni ficheros de modelo, ni de entidad, ni un fichero por estado o por documento.

> **Ejemplo** (ilustrativo, NO normativo): un trámite con las fases `PRESENTACION` y `RESOLUCION` que genera dos documentos produce cinco ficheros: `specification.md`, `estados.md`, `pantallas-presentacion.md`, `pantallas-resolucion.md` y `documentos.md`.

---

## 3. Reglas transversales

### 3.1 Vocabulario del trámite — lo que SÍ se nombra

**CRITICAL — los nombres propios del trámite son vocabulario de NEGOCIO**, se usan en toda la spec y **MUST NOT** filtrarse por error junto con las prohibiciones de §3.2:

| Qué | Se nombra así |
|---|---|
| Los **perfiles** | Solo los de la lista cerrada de `specification.md` («Actores y perfiles»); **MUST NOT** inventarse otros. |
| Las **fases** | `<FASE>` en MAYÚSCULAS con guiones bajos, más su **título**, que el usuario ve en la cabecera de todas las pantallas de sus estados. |
| Los **estados** | `<ESTADO>` en MAYÚSCULAS con guiones bajos, más su **título**. |
| Las **acciones** | `<ACCION>` en MAYÚSCULAS con guiones bajos, más el **texto del botón** que el usuario pulsa. |
| Los **datos** del expediente | Por su nombre funcional, en minúsculas y en lenguaje llano. |

- Un estado se identifica **siempre** por la pareja `<FASE> / <ESTADO>` (dos estados de fases distintas pueden llamarse igual); **MUST** escribirse la fase junto al estado cuando haya ambigüedad.
- El perfil `SECRETARIO` (quién actúa en un estado) **no es lo mismo** que el cargo Secretario del centro (cuya firma sella un documento).
- Un perfil solo dice **quién tiene el turno**, no quién puede *ver* el expediente: lo segundo va en «Seguridad».

> **Ejemplo** (ilustrativo, NO normativo): «En el estado `REVISION / PENDIENTE_INFORME`, el perfil `TRAMITADOR` puede lanzar la acción `INFORMAR` con el botón «Emitir el informe»». Los cuatro nombres son inventados.

### 3.2 Lenguaje de negocio y prohibiciones

Regla de oro del supervisor y frontera spec/diseño → `../SKILL.md` §2.1 y §2.3. Aplican a **todos** los ficheros de la spec: índice, `estados.md`, `pantallas-<fase>.md` y `documentos.md`.

**MUST NOT** aparecer en ningún fichero de la spec:

| Familia | ❌ Prohibido | ✅ En su lugar |
|---|---|---|
| Clases y componentes | `PhaseEventManagerImpl`, `StateEventValidatorImpl`, `InitialEventManagerImpl`, `Tramitador`, `TramitadorController`, `FirmaClienteController`, cualquier `*Service`/`*Impl` | «lo que hace el sistema al lanzar la acción», «las comprobaciones de la acción», «lo que se rellena al crear el expediente» |
| Ficheros del árbol | `TramiteInstance.xml`, `TipoExpedienteInstance.xml`, `domains.xml`, `views.xml`, `AceProfile*.xml`, `estados.puml`, `documentospdf/<algo>.xml` | «el trámite», «el ciclo de vida», «la pantalla», «los permisos», «el documento» |
| Atributos y etiquetas XML | `<state name=…>`, `events=""`, `closed="true"`, `profile="…"`, `<acl>`/`<ace>`, `<include-panels>`, `<footer>`, `showIf`, `hideIf`, `readonly`, `colSpan` | «el estado en el que nace el expediente», «el estado cierra el expediente», «quién tiene el turno», «los bloques que se ven», «solo consulta» |
| Campos internos | `codePhase`, `codeState`, `abierto`, `usuarioRegistrador`, `personaSolicitante`, `numeroExpediente`, `MetaFile`, o un nombre de campo tal cual (`importeSolicitado`, `pdfAutorizacion`) | «la fase y el estado en que está», «quién creó el expediente», «el importe que se pide», «el documento de autorización» |
| Identificadores de código | `Profile.CREADOR`, `States.<Fase>.<ESTADO>`, `EXIT`, `DELETE`, `@WhenEvent`, `onEnter…`, `trigger…`, `getForState…` | `CREADOR`, `<FASE> / <ESTADO>`, «el botón «Salir»», «borrar el expediente» |
| Firma | `AutoFirma` como nombre de aplicación o de clase, `FirmaPdf`, `serial:`, `CampoFirma`, `Rectangulo` | «se firma en el equipo del interesado con su certificado digital», «lo firma el centro con la firma del Director», «el recuadro de firma va en la esquina inferior derecha de la última página» |
| Framework y capas | tipos de Axelor (`ActionRequest`, `ActionResponse`, `ModelService`, `@Inject`, `@CallMethod`), nombres técnicos de acciones/vistas (`@Main-action`, `@View-form`), detalles de capa («en el servicio», «en el controlador») | «lo que hace el sistema», «la pantalla», «las comprobaciones de la acción» |
| Tipos y consultas | tipos Java, FQN `com.educaflow.*`, `many-to-one`, `one-to-many`, `enum`, JPQL, SQL, Groovy, `self.<algo>` | «un dato que apunta a otra ficha», «una lista de opciones», «los expedientes de su centro» |
| Códigos de configuración | el código de la categoría del trámite (`PROFESOR`, `ALUMNO`…), el código del tipo de expediente, el nombre de la carpeta de versión | «va dirigido al profesorado», «al alumnado», «la primera versión del trámite» |
| Taxonomías ajenas | cualquier prefijo de identificador distinto de los de §3.4, y en particular `RES-` | los prefijos de §3.4 |

- ✅ CORRECTO: *«Al lanzar la acción, el sistema genera el documento de resolución, lo firma con la firma del Director del centro y deja constancia de su salida.»*
- ❌ INCORRECTO: *«El validador de la fase de presentación exige `+Required()` y `+FirmaPdf(...)` sobre `pdfMatriculaFirmada`.»* (nombres de regla y de campo)
- ❌ INCORRECTO: *«El `trigger*` llama a `GENERAR_PDF`, `FIRMAR_SERVIDOR(cargo=DIRECTOR)` y `createRegistroSalida`.»* (identificadores de código)

- **Excepción — esta plantilla NO usa `AllowProperties`**: **MUST NOT** aparecer; su equivalente es la lista «Datos que el usuario envía al lanzarla» de cada acción (§3.5).
- Pistas técnicas o de diseño del usuario, y las decisiones técnicas que imponga → `design-guidelines.md` (`../SKILL.md` §6.3).

### 3.3 El enunciado inicial del usuario suele venir cargado de vocabulario técnico

**CRITICAL.** Quien pide el trámite cita ficheros, clases, campos y atributos: eso es **material de partida**, no texto de la spec.

- **MUST** traducir cada frase a lenguaje de negocio antes de escribirla; **MUST NOT** copiarla tal cual «porque el usuario lo dijo así».
- **MUST** conservar el **contenido**: se filtra el vocabulario, nunca el requisito.
- Decisión técnica impuesta → §3.2; duda de negocio al traducir → `../SKILL.md` §2.2.

→ `ejemplos-traduccion.md` (cárgalo cuando el enunciado traiga vocabulario técnico que traducir).

### 3.4 Identificadores y numeración

| Elemento | Formato | Ámbito de numeración | Dónde vive |
|---|---|---|---|
| Historias de usuario | `HU-NNN` | **Global a la spec** | `specification.md` |
| Escenarios | `ESC-NNN` | **Global a la spec** (no por historia) | `specification.md` |
| Comprobaciones de una acción | `VAL-<FASE>-<ESTADO>-<ACCION>-NNN` | **Por pareja (estado, acción)**, con el estado como `<FASE>-<ESTADO>`: cada pareja arranca su cuenta en `001` | `estados.md` |
| Reglas de negocio | `RN-NNN` | **Global a la spec** | `estados.md` |
| Datos que rellena el sistema | `CC-NNN` | **Global a la spec** | `estados.md` |
| Reglas de pantalla | `RUI-<FASE>-<ESTADO>-<PERFIL>-NNN` | **Por pantalla** (pareja estado + perfil, con el estado como `<FASE>-<ESTADO>`): cada pantalla arranca su cuenta en `001` | `pantallas-<fase>.md` |

Reglas:

- Numeración desde `001`, **tres dígitos**, sin huecos al crear.
- `<FASE>`, `<ESTADO>`, `<ACCION>` y `<PERFIL>` van tal cual, en MAYÚSCULAS con guiones bajos; `<FASE>` es el `name` de la fase. En la pantalla de solo consulta para el resto de perfiles, `<PERFIL>` es la palabra `GENERICA`; en las comprobaciones del borrado del expediente, `<ACCION>` es la palabra `BORRADO`.
- **MUST** llevar la fase todo identificador que nombra un estado: dos fases pueden tener un estado con el mismo nombre y sus identificadores chocarían.
- **Los identificadores no se renumeran nunca.** Al borrar un elemento su número queda como hueco. Si se renombra una fase, un estado, una acción o un perfil, sus identificadores cambian con él y el renombrado **MUST** propagarse a toda la spec.
- **MUST NOT** usarse el prefijo `RES-`: toda obligatoriedad es una `VAL-` de la pareja (estado, acción).
- **MUST NOT** usarse ningún otro prefijo ni taxonomía: la conversión a la taxonomía técnica es trabajo del diseño.
- ✅ CORRECTO: `HU-002`, `ESC-007`, `VAL-INFORME-PENDIENTE_INFORME-INFORMAR-001`, `RN-004`, `CC-002`, `RUI-REVISION-REVISION_DATOS-CREADOR-003`, `RUI-REVISION-REVISION_DATOS-GENERICA-001`
- ❌ INCORRECTO: `VAL-001` (sin estado ni acción), `VAL-PENDIENTE_INFORME-INFORMAR-001` (sin fase: chocaría con un estado homónimo de otra fase), `VAL-Informe-Pendiente_Informe-Informar-001` (no va en mayúsculas con guiones bajos), `RUI-001` (sin fase, estado ni perfil: se duplicaría entre pantallas), `RN-PENDIENTE-001` (`RN-` no lleva ámbito), `VAL_001` (guión bajo como separador de prefijo), `HU-001-ESC-001` (el escenario no anida el identificador de la historia)

### 3.5 La lista de datos por acción es una lista de permisos

**CRITICAL — es la regla de seguridad de esta plantilla.** Cada acción declara, en `estados.md`, la lista **cerrada** de «Datos que el usuario envía al lanzarla»:

- Un dato que **falta** en la lista **no se guarda** (se pierde en silencio). **MUST** figurar **todo** dato que la pantalla de ese estado deje rellenar.
- Un dato que **sobra** queda a merced de quien use el expediente. **MUST NOT** figurar ningún dato que el sistema rellena solo (`CC-`) —salvo uno con `sobreescribible: <PERFIL>`, y solo en las acciones que lanzan esos perfiles (§5.6)—, ni el estado del expediente, ni quién lo creó, ni su centro, ni ningún documento generado.
- **MUST** escribirse la lista en **todas** las acciones, aunque sea `*(ninguno)*`.
- **MUST** cuadrar, dato a dato, con el «Qué puede rellenar» de la pantalla del perfil que lanza la acción: son la misma lista.
- **MUST NOT** escribirse `todos` ni `todos los datos del estado`: la lista es siempre explícita.
- Que la pantalla oculte o bloquee un dato nunca es una defensa (§6.3).
- **Excepción — el documento que el interesado firma en su propio equipo** sí entra en la lista de la acción que lo presenta, aunque lo produzca el sistema: es el único sitio donde se puede comprobar la firma. **MUST** decirse explícitamente que es una excepción. No figura en «Qué puede rellenar» (llega de la firma, no se rellena en pantalla): es la única excepción al cuadre dato a dato.

### 3.6 Lo obvio pesa tanto como lo complicado

**CRITICAL — al redactar y al revisar, presta a lo trivial la MISMA atención que a lo sutil**: lo que más se olvida son las reglas obvias (un dato que no puede quedar vacío, la pantalla de solo consulta de un estado cerrado, el botón «Salir», el estado en el que nace el expediente, el camino feliz, la confirmación antes de algo irreversible).

- **MUST** declarar una regla aunque sea evidente; **MUST NOT** saltarse una candidata por trivial.

### 3.7 Una versión nueva de un trámite que ya existe

Se declara en la línea **Versión** del apartado «El trámite», diciendo de qué trámite es versión y **qué cambia** respecto a la anterior.

- La versión nueva se especifica **completa** (fases, estados, acciones, pantallas y documentos). **MUST NOT** escribirse como un delta: una versión es un ciclo de vida independiente del de la anterior.
- **MUST** declararse explícitamente qué **no** cambia, en «Fuera de alcance» (también en §3.8).
- La numeración empieza en `001` y es **local** a esta spec: **MUST NOT** referenciarse identificadores de iniciativas anteriores (también en §3.8).

### 3.8 Una modificación de una versión que ya existe

Se declara en la línea **Versión** del apartado «El trámite», diciendo qué trámite y qué versión se modifican y **qué cambia**.

- **Cuándo modificar y cuándo versionar:** modificar solo vale si el cambio es **compatible con los expedientes ya abiertos** (no elimina ni renombra fases, estados ni datos por los que un expediente pueda estar pasando, ni reinterpreta datos ya guardados). Si no → **versión nueva** (§3.7). Ante la duda, pregúntalo al usuario.
- **Delta + conservación por defecto:** la spec declara **SOLO** lo nuevo o cambiado; lo no mencionado **MUST** conservarse tal cual. **MUST NOT** copiarse el as-is: su fuente de verdad es la carpeta de versión en `src/main/java/com/educaflow/tramites/…`.
- **Ficheros:** solo se crean los ficheros con algo cambiado (cardinalidades de modificación en la tabla de §2). En las tablas del índice, la fila sin cambios dice `*(sin cambios)*` en vez de enlazar un fichero.
- Cada estado, pantalla, acción o documento que se toque se describe **completo en lo que cambia** y marca el resto como conservado; los elementos **nuevos** se especifican completos, como en greenfield.
- Historias y escenarios cubren **lo cambiado** (camino feliz y errores del cambio); **MUST NOT** re-especificarse escenarios del comportamiento que no se toca.
- «Fuera de alcance» y numeración: como en §3.7.

---

## 4. El índice — `specification.md`

Apartados en el orden de la plantilla, sin inventar ni omitir (→ `../SKILL.md` §6.2):

- **`# Objetivo`** — una frase con lo que permite hacer el trámite y a quién. Sin rutas, paquetes ni nombres de carpeta.
- **`# El trámite`** — nombre visible, colectivo al que va dirigido, quién puede iniciarlo, para qué sirve, el **texto de ayuda literal** escrito **tal cual lo verá el usuario** (es contenido, no una nota al desarrollador), y si es la primera versión, una versión nueva (§3.7) o una modificación (§3.8).
- **`# Actores y perfiles`** — una fila por cada perfil que use algún estado: qué papel juega **en este trámite** y **quién lo ostenta** (un tipo de usuario o un cargo del centro). **MUST** quedar asignado todo perfil que use algún estado (si no, su estado es inalcanzable); **MUST NOT** declararse un perfil que ningún estado use.
- **`# Historias de usuario`** — una sección `## HU-NNN — Como [Actor] quiero [feature] para [motivo]` y, **debajo de cada una**, sus escenarios `ESC-NNN`; no hay apartado de escenarios aparte. Reglas en §4.1.
- **`# Fases y estados`** — el resumen (§5.1) y la tabla de fases con enlace a su fichero de pantallas; el detalle vive en `estados.md`.
- **`# Pantallas`** — una fila por fase con enlace a su `pantallas-<fase>.md`. **MUST** haber una fila por cada fase y un fichero por cada fila.
- **`# Documentos`** — una frase con cuántos documentos genera y el enlace a `documentos.md`; si no genera ninguno, se dice y **no** se crea el fichero (§2).
- **`# Registros de entrada y salida, y notificaciones`** — en qué momento queda constancia oficial de que algo entró o salió del centro, con qué documento principal y qué anexos; qué avisos se envían, a quién y cuándo. Si no hay, `*(ninguno)*`.
- **`# Seguridad`** — por cada rol con acceso, qué puede hacer y su alcance por centro (solo los suyos / los de su centro / todos los centros) (→ `../SKILL.md` §6.1).
- **`# Datos iniciales`** — qué debe existir precargado: la asignación de perfiles (a qué tipo de usuario o cargo, y si vale para todo el trámite o solo para esta versión), la categoría del trámite y cualquier otro dato maestro. Es el **único estado previo** que los escenarios pueden presuponer, junto con los datos de demo.
- **`# Fuera de alcance`** — lo que el negocio decide **no** hacer.

### 4.1 Historias de usuario y escenarios

- Cada historia tiene **al menos un escenario** y cada escenario pertenece a exactamente una historia (la que lo contiene). Los escenarios cubren el camino feliz, los alternativos y los errores.
- **CRITICAL — claridad, especificidad y explicitud.** Cada escenario nombra los datos concretos que usa, el valor exacto de cada dato, el botón exacto que se pulsa y la respuesta literal del sistema (texto del mensaje, estado resultante). Nada se deja implícito.
  Un valor que depende del día en que se ejecuta el escenario (una fecha, un curso) se da como valor concreto relativo («el 30 de junio del curso académico en vigor»), nunca como una fecha fija, que caduca.
- **CRITICAL — formato y autosuficiencia.** Cada `ESC-NNN` acaba siendo un test contra una aplicación recién arrancada, **sin estado previo**, así que **se escribe SIEMPRE como lista de pasos numerados** (un paso por línea, y qué es un paso → `catalogos/catalogo-pasos-escenario.md` §«Qué es un paso»); **MUST NOT** escribirse como frases separadas por «;». La secuencia:
  1. Empieza con el actor **iniciando sesión**.
  2. Sigue con la **preparación**: crear el expediente y **recorrer, uno a uno, todos los estados intermedios** hasta el que se prueba, cerrando e iniciando sesión cada vez que cambia el actor. El único estado previo admisible es el de «Datos iniciales».
  3. Realiza la **acción que se prueba**, con sus valores concretos y el botón exacto.
  4. Termina con la **respuesta del sistema**.
- Entre medias puede haber **ramas condicionales** (*«si <condición> el sistema hace X; si no, hace Y y no hace Z»*); un escenario con ramas puede dar más de un test.
- **CRITICAL — usuarios y centros reales de los datos de demo.** **MUST** usar los de `src/main/resources/data-demo/input/` (`centros-demo.xml` y `usuarios-demo.xml`); léelos antes de redactar. **MUST NOT** inventar centros, cuentas, logins ni documentos de identidad. De ahí salen los centros `CIPFP Mislata` (código `46019660`) y `CIPFP Batoi` (código `03012165`) y las cuentas de cada tipo de usuario y cargo (login = su correo, p. ej. `alumno1@mislata.es`, `jefeestudios1@mislata.es`, `secretario@mislata.es`), todas con contraseña **`demo1234`** y con documento de identidad real. La única identidad admitida que no está ahí es `admin` / `admin`. Solo se inventan valores que **no identifican** a nadie.

- ✅ CORRECTO:
  ```
  - ESC-004 — Se intenta resolver sin indicar el motivo:
    1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
    2. Abre la lista de trámites disponibles.
    3. Elige «<nombre del trámite>».
    4. Pulsa crear un expediente nuevo.
    5. Rellena <dato> con «<valor>» y <dato> con «<valor>».
    6. Pulsa «<texto del botón>».
    7. …
  ```
- ❌ INCORRECTO (presupone estado; varias interacciones en un paso) → `catalogos/catalogo-pasos-escenario.md`.

**Qué NO va:** nombres de clase, capas, comandos de prueba, pasos Given/When/Then (eso es del diseño).

---

## 5. El ciclo de vida — `estados.md`

Un único fichero, con las secciones de la plantilla en su orden.

### 5.1 Resumen

**MUST** declarar: las fases con su título, el estado en el que nace el expediente (**exactamente uno en todo el trámite**, no uno por fase), los estados que lo cierran y desde qué estado se puede borrar (o que no se puede desde ninguno).

### 5.2 Al crear el expediente

**MUST** estar siempre, aunque no se rellene nada: lo que el sistema pone solo entre que el usuario pide crear el expediente y la primera pantalla, y en qué estado nace.

- **MUST NOT** listarse lo que la plataforma rellena sola por crear un expediente (el trámite, el centro, quién lo crea, su número).
- **REQUIRED** — si algún documento se firma **en el equipo del interesado**, **MUST** declararse con qué documento de identidad se firmará.
- **REQUIRED** — si el trámite deja constancia de **entrada** en algún momento, **MUST** declararse quién queda como persona interesada y quién como solicitante.
- Si no aplica ninguna de las dos, **MUST** decirse explícitamente.

### 5.3 Fases y estados

Una sección `## Fase <FASE>` por fase, en el orden en que se recorren, y dentro una `### Estado <ESTADO>` por estado.

- Cada estado **MUST** declarar: quién tiene el turno (un perfil, o ninguno), si cierra el expediente, qué consulta el usuario, qué datos introduce y qué acciones puede lanzar.
- **MUST** declararse **todos** los estados, incluidos los que no tienen acciones y los que cierran el expediente.
- Un estado **sin perfil** es aquel en el que nadie tiene el turno: solo se puede consultar y salir.
- El **borrado** y la **salida** se describen en lenguaje de negocio («borrar el expediente», «salir sin cambiar nada»); **MUST NOT** nombrarse como acciones técnicas.

### 5.4 Acciones

Una subsección `#### Acción <ACCION>` por acción del estado. **MUST** declarar, en este orden: quién la lanza, si pide confirmación (y con qué texto), la lista cerrada de datos que el usuario envía (§3.5), las comprobaciones (`VAL-`), lo que produce (`RN-`, **en orden**) y a qué estado lleva.

**Comprobaciones (`VAL-`).** Son bloqueantes: si fallan, la acción se cancela y **no ocurre nada**. El **texto** es la afirmación que debe cumplirse; la `condición` es la guardia que dice **cuándo** se comprueba. Una `VAL-` cuya guardia repite el texto sobra.

- Atributos: `mensaje` (el error literal que ve el usuario), `condición` (opcional), `actor` (opcional, si cambia según quién la lance).
- El `mensaje` dice cómo debe ser el dato, no cómo no debe ser, sin jerga. Es el texto **deseado**, aunque lo cubra una regla genérica del catálogo.
- Empieza por la obligatoriedad, dato a dato, y recorre `catalogos/catalogo-validaciones.md`.

**Lo que produce (`RN-`).** Efectos automáticos una vez superadas las comprobaciones. **Nunca bloquean** (frontera entre familias → `barridos.md`).

- **CRITICAL — el orden de la lista es normativo**: es el orden en que ocurren y se implementa tal cual. Generar un documento, firmarlo y dejar constancia de su salida son tres reglas en ese orden, no una.
- Atributo opcional: `condición`, si el efecto solo ocurre en algunos casos.
- Recorre `catalogos/catalogo-reglas-negocio.md`.

**A qué estado lleva.** Una acción puede llevar a un estado de **otra fase** sin nada especial, **ramificar** según el valor de un dato (y entonces **MUST** cubrir todos sus valores posibles), **no cambiar de estado** (y entonces **MUST** decirse explícitamente) o **hacer desaparecer** el expediente (el borrado).

### 5.5 Tabla de transiciones

Una fila por cada combinación (estado, acción), más la fila del arranque, más la del borrado si lo hay. Una acción que ramifica produce **varias filas**, una por rama, con su condición.

**MUST** coincidir exactamente con las secciones de estados. Si discrepan, mandan las secciones y se corrige la tabla.

### 5.6 Datos que rellena el sistema

Los valores que **nunca** aporta el usuario. **MUST** declarar `momento` (al crear el expediente / al lanzar una acción concreta / cada vez que se consulta), `sobreescribible` (`nunca` o los perfiles que pueden forzar un valor) y `cálculo` (de dónde sale, en lenguaje de negocio).

En qué listas de datos puede ir → §3.5. Recorre `catalogos/catalogo-datos-calculados.md`.

---

## 6. Las pantallas — `pantallas-<fase>.md`

Un fichero por fase, con una sección `## Estado <ESTADO>` por cada estado de esa fase.

### 6.1 Cuántas pantallas tiene un estado

**CRITICAL — todo estado tiene SIEMPRE, sin excepción, una pantalla de solo consulta para el resto de perfiles**, con un único botón **«Salir»**: sin ella, quien tenga acceso al expediente no podría ni verlo.

- Un estado **con perfil y con al menos una acción** tiene **además** la pantalla de ese perfil: la editable, con los botones de las acciones. Sin ella, quien tiene el turno cae en la de solo consulta y **el expediente se queda atascado sin aviso**.
- Un estado **sin perfil**, o **sin acciones**, o que **cierra el expediente**, tiene **solo** la de solo consulta.
- Si un estado se presenta de forma distinta a más de un perfil, hay una pantalla por perfil.
- **MUST NOT** haber dos pantallas del mismo estado para el mismo perfil.

### 6.2 Qué declara cada pantalla

Quién la ve, qué ve bloque a bloque, qué puede rellenar, qué solo consulta, qué documentos se le muestran (incrustados o solo como descarga), el aviso permanente si lo hay, y sus botones.

**Botones.** Uno por viñeta: el **texto que ve el usuario**, qué acción lanza y si pide confirmación (con su texto).

- **MUST** haber un botón para **cada** acción declarada en ese estado, repartido entre las pantallas del estado.
- **MUST NOT** aparecer en una pantalla un botón de una acción que ese estado no declara.
- La pantalla de solo consulta: solo «Salir» (§6.1).
- Si desde el estado se puede borrar el expediente, su botón va en la pantalla del perfil que puede borrarlo y **MUST** pedir confirmación.

**Coherencia (CRITICAL).** «Qué puede rellenar» = «Datos que el usuario envía» de la acción lanzada, dato a dato, salvo el documento firmado en el equipo del interesado (§3.5).

### 6.3 Reglas de pantalla (`RUI-`)

Cambian lo que el usuario **ve** o puede editar (frontera entre familias → `barridos.md`).

- Atributos: `disparador` (`continuo`, `al abrir la pantalla`, `al cambiar <dato>`) y `condición` (la que lo activa, o `Siempre`).
- Una regla de pantalla **nunca es una defensa**: toda regla que oculte o bloquee algo importante **MUST** tener detrás su `VAL-` o su exclusión de la lista de datos de la acción.
- Si una regla combina efectos sobre datos distintos, se parte en varias.
- Recorre `catalogos/catalogo-reglas-ui.md`.

---

## 7. Los documentos — `documentos.md`

Solo existe si el trámite genera al menos un documento. Un bloque `## Documento: <Nombre>` por documento, más la tabla resumen y, al final, los trozos comunes a varios documentos.

Cada documento **MUST** declarar:

- **Qué es** y qué acredita, en lenguaje llano.
- **Cuándo se genera:** la acción y el estado exactos, y si solo en algunos casos.
- **Quién lo firma y dónde.** **MUST** elegirse una explícitamente:
  - **el propio interesado, en su equipo, con su certificado digital** — con el documento de identidad declarado en §5.2;
  - **el centro, con la firma institucional de un cargo** — **MUST** decirse **qué cargo** (solo **Director** o **Secretario**); la pone el servidor;
  - **una persona concreta, con el certificado custodiado de su documento de identidad** — **MUST** decirse **quién** (por su papel en el trámite, no por su nombre); la pone el servidor;
  - **no se firma**.
- **Dónde se estampa la firma:** página y zona de la hoja del recuadro; decisión de negocio, no de diseño.
- **Si se registra:** de entrada, de salida o no; con qué documento principal y qué anexos.
- **Qué datos del expediente aparecen en él**, uno a uno, y cómo (etiqueta, casilla que se marca, texto libre).
- **Textos fijos** impresos y los **idiomas** en que se emite.
- **A quién se le muestra y dónde**, que **MUST** cuadrar con los «Documentos que se le muestran» de las pantallas.

Reglas:

- Todo documento **MUST** producirse por alguna acción declarada en `estados.md`, y toda acción que genera un documento **MUST** tener su bloque aquí.
  Quedan fuera los justificantes del registro de entrada y de salida: los genera el registro común, no el trámite, y no son documentos del expediente.
- **MUST NOT** describirse el formato del fichero, su ruta, sus etiquetas ni la anchura de sus columnas: eso es del diseño.
- **MUST NOT** darse por sobreentendido que un documento se registra: si no se dice, no se registra.

---

## 8. Mapeo spec → diseño (test de completitud de la plantilla)

→ `mapeo-spec-diseno.md` (cárgalo en la comprobación final de completitud, al cerrar la Fase 2 o en la Fase 3).

---

## 9. Barridos de completitud

→ `barridos.md` (cárgalo en el barrido de completitud de la Fase 2, `../SKILL.md` §6.4, o si eres un subagente de barrido).

---

## 10. Ejemplo

[`example/`](./example/) es una spec completa de un trámite **inventado**, solo como referencia del aspecto final: **MUST NOT** copiarse su contenido al output, ni tomarse por norma su número de fases, de estados ni de documentos, ni sus nombres, ni su reparto de perfiles.
