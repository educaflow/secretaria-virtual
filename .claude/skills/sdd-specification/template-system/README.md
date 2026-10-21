# Guía de los ficheros de la especificación de un sistema o subsistema

Qué contiene cada fichero de la especificación de un **sistema o subsistema** (entidades, servicios, controladores y pantallas Axelor estándar), cómo se clasifican sus elementos y cómo se numeran.
Dirige la redacción y la revisión de la spec; **MUST NOT** copiarse ninguno de sus bloques explicativos al output.

Es **el único fichero de esta carpeta que el skill `sdd-specification` conoce por nombre**: a través de él descubre y usa el resto.

## Ficheros de esta carpeta de plantillas

| Fichero            | Qué es                                                                                                                                                                                                                                                                                                                                                                               | Cómo se usa                                                                                                                                                      |
|--------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `README.md`        | **Esta guía**.                                                                                                                                                                                                                                                                                                                                                                       | Dirige las preguntas de la Fase 2 y las validaciones de la Fase 3. **MUST NOT** copiarse al output.                                                              |
| `specification.md` | **La plantilla del índice.**                                                                                                                                                                                                                                                                                                                                                         | Se reproduce **literalmente**, sustituyendo los placeholders por contenido real. Produce **un** fichero índice (el único con frontmatter `type: specification`). |
| `entity.md`        | **La plantilla de los ficheros de modelo.**                                                                                                                                                                                                                                                                                                                                          | Se instancia una vez por modelo, como `entity-<Nombre>.md`.                                                                                                      |
| `screen.md`        | **La plantilla de los ficheros de pantalla.**                                                                                                                                                                                                                                                                                                                                        | Se instancia una vez por pantalla, como `screen-<slug>.md`.                                                                                                      |
| `catalogos/`       | **Catálogos de referencia**, uno por barrido: `catalogo-historias-escenarios.md` (`HU-`/`ESC-`), `catalogo-pasos-escenario.md` (pasos), `catalogo-validaciones.md` (`VAL-` + `RES-`, catálogo único), `catalogo-reglas-negocio.md` (`RN-`), `catalogo-campos-calculados.md` (`CC-`), `catalogo-reglas-ui.md` (`RUI-`).                                                                 | Se consultan al rellenar cada apartado y son la referencia de los **barridos de completitud**. **MUST NOT** copiarse al output.                                   |
| `example/`         | **Ejemplo completo** de spec instanciada (índice + un `entity-*.md` por modelo + un `screen-*.md` por pantalla).                                                                                                                                                                                                                                                                     | Referencia del aspecto final. **MUST NOT** copiarse su contenido al output.                                                                                      |

## Exploración del contexto

**La ejecuta el propio skill en su Fase 1** (no los subagentes), antes de preguntar o revisar:

1. **Carga `k-sistemas`**. **MUST NOT** cargar `k-vistas`, `k-validaciones` ni otros skills técnicos.
2. **Lista los subsistemas y sistemas reales** (no de memoria):
   ```bash
   ls src/main/java/com/educaflow/subsystem/ src/main/java/com/educaflow/system/
   ```
   Si la idea/spec menciona algo concreto, lee ese subsistema antes de preguntar.
3. **Revisa `src/main/java/com/educaflow/base/infrastructure/`** para identificar utilidades reutilizables (PDF, mail, criptografía, integración externa…).
4. **Comprueba si la solicitud es divisible**: si cubre varios subsistemas/sistemas independientes (desplegables por separado), propón specs separadas. Cada spec debe producir software funcional por sí solo.
5. **MUST NOT** leer ni tomar como referencia `expedientes` ni `tramites` (otra arquitectura, otra plantilla).

## Ficheros que produce la especificación

| Fichero | Plantilla | Qué contiene                                                                                                                                                                                                                     |
|---|---|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `specification.md` | `specification.md` | El **índice**: objetivo, actores, historias de usuario con sus escenarios, las **tablas de enlaces** a los modelos y a las pantallas, seguridad, recursos y fuera de alcance. El único con frontmatter `type: specification`. |
| `entity-<Nombre>.md` | `entity.md` | Un fichero **por cada modelo**: descripción, campos, estados, `RES-`, `CC-` y, por acción, `VAL-` y `RN-`.                                                                                                                        |
| `screen-<slug>.md` | `screen.md` | Un fichero **por cada pantalla**: identidad, menú, vistas, botones y `RUI-`.                                                                                                                                                      |
| `model.puml` | *(sin plantilla; PlantUML)* | Un **único** fichero por spec: el diagrama de clases → «El diagrama de clases».                                                                                                                                                  |
| `model.png` | *(sin plantilla; imagen)* | Un **único** fichero por spec: la imagen de `model.puml` → «El diagrama de clases».                                                                                                                                              |

- `<Nombre>` en **PascalCase** (`entity-SolicitudCertificado.md`); `<slug>` en **kebab-case** (`screen-mis-certificados.md`). `model.puml` y `model.png` son **nombres fijos**.
- Solo `specification.md` lleva frontmatter. Los `entity-*.md` y `screen-*.md` empiezan por su `# Modelo: …` / `# Pantalla: …`; `model.puml` empieza por `@startuml` y termina por `@enduml`.
- **CRITICAL — `model.puml` y `model.png` son la única excepción a la correspondencia índice ↔ fichero.** Deliberadamente no se enlazan desde el índice, no tienen plantilla y `example/` no los incluye, porque son una vista derivada de los `entity-*.md`, no un elemento de la spec.
  La revisión **MUST NOT** contarlos como huérfanos, reclamar su entrada en el índice ni añadirles fila en «Modelos» o «Pantallas».
  El resto de secundarios (`entity-*.md`, `screen-*.md`) sí cumplen la correspondencia sin excepción.

---

## Reglas transversales

### Identificadores numerados

IDs estables para que el diseño compruebe que **ninguno se pierde** (cada regla del diseño declara de qué IDs proviene; cada test E2E, de qué escenario).

| Elemento | Formato | Ámbito de numeración | Dónde vive |
|---|---|---|---|
| Historias de usuario | `HU-NNN` | Global a la spec | `specification.md` |
| Escenarios | `ESC-NNN` | Global a la spec (no por historia) | `specification.md` |
| Restricciones | `RES-<Entidad>-NNN` | Por entidad | `entity-<Entidad>.md` |
| Validaciones | `VAL-<Entidad>-NNN` | Por entidad (no por acción: la cuenta continúa entre acciones) | `entity-<Entidad>.md` |
| Reglas de negocio | `RN-<Entidad>-NNN` | Por entidad | `entity-<Entidad>.md` |
| Reglas de UI | `RUI-<pantalla>-<vista>-NNN` | **Por vista** (cada vista arranca en `001`) | `screen-<pantalla>.md` |
| Campos calculados | `CC-<Entidad>-NNN` | Por entidad | `entity-<Entidad>.md` |

- Ámbito **local**: para añadir un elemento basta mirar su propio ámbito (el fichero de la entidad, o el `### Reglas de UI` de la vista); **MUST NOT** hacer falta rastrear otros ficheros.
- `<Entidad>`: PascalCase, exactamente el del fichero `entity-<Entidad>.md`.
- `<pantalla>`: slug kebab-case del fichero `screen-<pantalla>.md`; `<vista>`: el **Slug** de la ficha de cada vista.
- `HU-`/`ESC-` no llevan ámbito: viven solo en el índice.
- Numeración desde `001`, **tres dígitos**, sin huecos al crear.
- **Los IDs no se renumeran nunca.** Al borrar, el número queda como hueco (trazabilidad con un diseño ya generado). Renombrar una entidad, una pantalla o el slug de una vista cambia sus IDs: el renombrado **MUST** propagarse a toda la spec y al diseño si existe.
- **MUST NOT** usar otra taxonomía ni otros prefijos que los de esta tabla: la conversión a la taxonomía técnica es trabajo del diseño.
- ✅ CORRECTO: `HU-002`, `ESC-001`, `VAL-Adjunto-007`, `RN-Correo-012`, `RUI-correos-centro-formulario-001`
- ❌ INCORRECTO: `VAL-007` (sin entidad), `VAL-adjunto-001` (entidad no en PascalCase), `VAL-Adjunto-1` (sin tres dígitos), `RUI-correos-centro-001` (falta el slug de la vista), `RUI-Correos-Centro-formulario-001` (pantalla no en kebab-case), `HU-Correo-001` (HU/ESC no llevan ámbito), `VALIDACION-Adjunto-001` (prefijo inventado), `ESC_001` (guión bajo), `HU-001-ESC-001` (el escenario no anida el ID de la historia; la pertenencia se expresa agrupándolo bajo ella).

### Lenguaje de negocio

→ `SKILL.md` §2.1 (regla de oro del supervisor) y §2.3 (prohibiciones).
Aplica a los **tres tipos de fichero**: ni índice, ni modelos ni pantallas llevan tipos de dato, FQN, JPQL, atributos XML ni nombres de método.
Única excepción: el término `AllowProperties` dentro de las acciones de cada modelo (→ «Input AllowProperties»); qué propiedad puede enviar la interfaz se expresa en lenguaje de negocio.

### Lo obvio pesa tanto como lo complicado

**CRITICAL — al redactar y al revisar, presta a lo trivial la MISMA atención que a lo sutil.** El mayor riesgo de una spec son las reglas **obvias**: se dan por sobreentendidas y nadie las escribe (un campo que no puede quedar vacío, un borrado en cascada, un estado inicial, un filtro «solo veo lo mío», el camino feliz, el mensaje de error conocido).

- **MUST** declarar una regla aunque sea evidente.
- **MUST NOT** saltarte una candidata trivial por obvia mientras resuelves con detalle las complejas.
- ✅ CORRECTO: junto a las validaciones de permiso del padre de un adjunto, declarar también que su nombre y su contenido son obligatorios.
- ❌ INCORRECTO: resolver las reglas de seguridad del padre y dejar sin escribir que el nombre del fichero no puede quedar vacío «porque es evidente».

### Especificar una modificación de un sistema existente

Se declara con la línea opcional `**Modifica:** <subsystem|system>/<nombre>` bajo `# Objetivo` (el nombre **MUST** existir en `src/main/java/com/educaflow/{subsystem,system}/`). Sin esa línea la iniciativa es greenfield y nada de este apartado aplica.

- **Delta + conservación por defecto.** Un `entity-*.md` marcado `**Modelo existente:** sí` (o un `screen-*.md` marcado `**Pantalla existente:** sí`) declara **SOLO** lo nuevo o cambiado; todo lo no mencionado **MUST** conservarse tal cual. **MUST NOT** copiar en la spec el as-is: el código es su fuente de verdad (el diseñador lo lee de `src/main/...`).
- **Excepción — `Input AllowProperties`.** En cada `## Acción:` de una entidad existente que el delta toque, la línea declara la lista **resultante completa** (whitelist cerrada de seguridad, sin semántica aditiva). Las acciones no declaradas se conservan. Las propiedades **preexistentes** de esa lista no se re-declaran en «Campos»: la regla «las propiedades listadas deben existir en Campos» aplica solo a las **nuevas**.
- **IDs locales a la iniciativa.** La numeración empieza en `001` como siempre; **MUST NOT** referenciar IDs de iniciativas archivadas.
- Los modelos y pantallas **nuevos** de la misma iniciativa se especifican completos, como en greenfield.

---

# El índice — `specification.md`

## Objetivo

**Qué va:** una frase con lo que tiene que hacer; si es un **sistema** o un **subsistema**; las dependencias funcionales de subsistemas existentes, en lenguaje de negocio; la línea `**Modifica:**` si aplica (→ «Especificar una modificación de un sistema existente»).

**Qué NO va:** rutas de código, nombres de paquete.

## Actores

Quiénes intervienen y qué papel juegan. Los **modelos** no se describen aquí: cada uno tiene su `entity-*.md`.

## Historias de usuario

Cada historia es un encabezado `## HU-NNN — Como [Actor] quiero [feature] para [motivo]` y, **debajo, sus escenarios** `ESC-NNN`. No hay apartado de escenarios aparte.

Cada historia tiene **al menos un escenario** y cada escenario pertenece a exactamente una historia. Los escenarios cubren el camino feliz, los alternativos y los errores.

**CRITICAL — claridad, especificidad y explicitud.** Cada escenario nombra los datos concretos (no «un alumno» sino «el alumno Juan Pérez»), el valor exacto de cada campo, la acción precisa de cada paso y la respuesta literal del sistema (texto del mensaje, estado resultante). Quien construya el test E2E no debe adivinar ningún dato, condición ni resultado.

**CRITICAL — formato y autosuficiencia.** Cada `ESC-NNN` se convierte en un test E2E contra una aplicación recién arrancada, **sin estado previo**. Por eso **cada escenario se escribe SIEMPRE como una lista de pasos numerados** (un paso por línea); **MUST NOT** escribirse como frases separadas por «;» en una sola línea, aunque sea simple. La secuencia es **completa, verificable y autosuficiente**:

1. Empieza con el actor **iniciando sesión**.
2. Sigue con la **preparación**: el actor (u otro que también inicia sesión dentro del escenario) crea todos los datos que la prueba necesita. El único estado previo admisible es el de «Recursos y datos iniciales».
3. Realiza la **acción que se prueba**.
4. Termina con la **respuesta del sistema**.

Entre medias puede haber más pasos y **ramas condicionales** (*"si \<condición\> el sistema hace X; si no, hace Y y no hace Z"*). Un escenario con ramas puede dar **más de un test** en el diseño.

**CRITICAL — usuarios y centros reales de los datos de demo.** Cuando un escenario nombre un usuario o un centro, **MUST** usar los de `src/main/resources/data-demo/input/` (`centros-demo.xml` y `usuarios-demo.xml`); **MUST NOT** inventar centros, cuentas, logins ni DNI. Léelos antes de redactar los escenarios:

- **Centros**: `CIPFP Mislata` (código `46019660`) y `CIPFP Batoi` (código `03012165`); para un **segundo centro** (multicentro), usa esos dos.
- **Cuentas** de cada tipo de usuario y cargo: **login = su correo** (`supervisor1@mislata.es`, `alumno1@mislata.es`, `secretario@batoi.es`…), contraseña **`demo1234`**.
- **DNI**: el real de cada cuenta (atributo `documento`; p. ej. `95591733F` para `alumno1@mislata.es`). Un DNI en un escenario **MUST** ser el de una cuenta de demo.

**Única** identidad admitida fuera de esos ficheros: el administrador global `admin` / `admin` (no hay administrador por centro en la demo). Solo se admite inventar valores que **no identifican** a ningún usuario ni centro (p. ej. un correo deliberadamente inválido para forzar un error de envío).

**Formato:**

```
## HU-001 — Como [Actor] quiero [feature] para [motivo]

- ESC-001 — <Nombre corto>:
  1. <El actor inicia sesión.>
  2. <Prepara los datos que necesita la prueba.>
  3. <Realiza la acción que se prueba.>
  4. <El sistema responde.>
- ESC-002 — <Nombre corto>:
  1. <El actor inicia sesión.>
  2. <Prepara los datos que necesita la prueba.>
  3. <Realiza la acción que se prueba.>
  4. Si <condición>: <el sistema hace esto>.
  5. Si no: <el sistema hace esto otro y no hace aquello>.

## HU-002 — Como [Actor] quiero [feature] para [motivo]

- ESC-003 — <Nombre corto>:
  1. …
```

- ✅ CORRECTO (simple, pero igualmente en pasos numerados):
  ```
  - ESC-004 — Rechazo sin motivo:
    1. El secretario inicia sesión.
    2. Crea una solicitud de certificado para un alumno y la envía.
    3. Abre la solicitud recibida y pulsa Rechazar sin indicar motivo.
    4. El sistema muestra «El motivo es obligatorio».
  ```
- ❌ INCORRECTO (varias frases en una línea): *"ESC-004 — Rechazo sin motivo: el secretario inicia sesión; crea una solicitud y la envía; abre la solicitud y pulsa Rechazar sin motivo; el sistema muestra «El motivo es obligatorio»."*
- ❌ Escenario que presupone estado o paso genérico → `catalogos/catalogo-pasos-escenario.md`.

**Qué NO va:** nombres de clase, pantallas técnicas, capas; en los escenarios, además, nombres técnicos de botón/campo/método, comandos de testing y pasos Given/When/Then (eso es del diseño).

## Modelos

Una **tabla índice** con una fila por modelo: enlace a su `entity-<Nombre>.md`, nombre y una línea de qué representa. Debajo, las **relaciones entre modelos** en lenguaje de negocio (padre/hijo, borrado en cascada, referencias opcionales a entidades externas).

- Cada modelo de la tabla **MUST** tener su `entity-<Nombre>.md`, y al revés.
- **Qué NO va:** tipos de campo, anotaciones JPA, FQN.

## Pantallas

Una **tabla índice** con una fila por pantalla: enlace a su `screen-<slug>.md`, nombre y una línea de para qué sirve y a quién.

- Cada pantalla de la tabla **MUST** tener su `screen-<slug>.md`, y al revés.
- **Una fila por pantalla**, no por vista: las vistas van dentro del `screen-*.md` (→ «Una pantalla casi siempre tiene varias vistas»).
- **Qué NO va:** nombres técnicos de acciones o vistas del framework, dominios JPQL.

## Seguridad

Quién puede ver/crear/editar/borrar cada cosa, en lenguaje natural:

- **Declarar solo los roles con algún acceso** (tipos de usuario y cargos de `CLAUDE.md`). Deny by default: **no se listan los roles «sin acceso»**.
- Por cada rol: **qué puede ver/crear/editar/borrar** y su **alcance por centro** (solo su centro, todos los centros o solo sus propios registros). No hay flag global de «multicentro».
- Considerar todos los roles del proyecto para no olvidar **conceder** acceso a uno que lo necesita; las dudas se preguntan (→ `SKILL.md` §2.2).

## Recursos y datos iniciales

Recursos estáticos (plantillas PDF, esquemas XSD, certificados…) y datos que deben precargarse (catálogos, registros iniciales). Si no hay, `*(no aplica)*`.

Es el **único estado previo** que los escenarios pueden presuponer.

## Fuera de alcance

Lo que el negocio decide **no** hacer.

---

# Los ficheros de modelo — `entity-<Nombre>.md`

Un fichero por cada modelo de la tabla «Modelos». Describe el modelo **como concepto del dominio** y aloja sus restricciones, campos calculados, `AllowProperties` por acción, validaciones y reglas de negocio. Título: `# Modelo: <Nombre>`.

## Descripción

Párrafo bajo el título: qué representa, qué papel juega, su ciclo de vida resumido y si extiende o reutiliza algo existente.

## Campos

Los campos **funcionalmente relevantes**, uno por viñeta, con su nombre conceptual y qué representa.

**Un campo NO declara «obligatorio» ni «inmutable»** (son reglas con sección propia):

- **Obligatorio**: en todo evento → restricción (`RES-`); solo en un evento → validación (`VAL-`).
- **Inmutable / no editable**: lo gobierna `AllowProperties`: un campo ausente de la línea de `Modificar` no lo puede cambiar el cliente.
- **Valores** de un campo de estado van en «Estados y transiciones»; los de otro enum, en la descripción.

**Qué NO va:** tipos de campo, campos técnicos (IDs, FKs internas, auditoría, flags, versiones), anotaciones JPA.

## Estados y transiciones

Solo si el modelo tiene ciclo de vida: estado inicial, transiciones (qué acción o circunstancia lleva de un estado a otro) y cuál es terminal. Si no lo tiene, se omite la sección.

## Restricciones

**Qué son:** invariantes de la entidad, que deben cumplirse siempre, independientemente de la acción. Se asocian a la entidad, no a una acción.

**Clasificación:** se cumple en todas las acciones → restricción; solo en una → validación.

**REQUIRED — identificación:** recorre `catalogos/catalogo-validaciones.md` (sobre todo «entre registros» y «de negocio»: unicidad, cardinalidad de hijos, inmutabilidad por estado) campo a campo. Catálogo **no exhaustivo**: declara igualmente lo que el negocio necesite.

**Ejemplo:**

- RES-Expediente-001 — El número de expediente es único en el sistema
- RES-Expediente-002 — La fecha de cierre no puede ser anterior a la fecha de apertura

## Campos calculados

**Qué son:** valores que calcula el servidor, nunca el cliente.

**REQUIRED — identificación:** recorre `catalogos/catalogo-campos-calculados.md` campo a campo. Catálogo **no exhaustivo**.

**Atributos obligatorios:**

| Atributo | Valores | Descripción |
|---|---|---|
| `momento` | `lectura` \| `escritura` | Cuándo se calcula |
| `sobreescribible` | `nunca` \| lista de roles | Quién puede forzar un valor manual |
| `cálculo` | descripción en lenguaje de negocio | Cómo se obtiene el valor |

- `momento: lectura` → se deriva en memoria al leer; no se persiste.
- `momento: escritura` → se calcula antes de persistir y se guarda.

**Convención global:** un valor enviado por el cliente para un campo calculado se ignora, salvo que el rol del usuario esté en `sobreescribible`.

**Ejemplo:**

- CC-Pedido-001 — total
  - momento: escritura
  - sobreescribible: nunca
  - cálculo: suma de (cantidad × precio_unitario) de todas las líneas
- CC-Pedido-002 — descuento_especial
  - momento: escritura
  - sobreescribible: [ADMIN]
  - cálculo: 0 por defecto; el administrador puede indicar un valor distinto

## Acción: `<NombreAcción>`

Un encabezado `## Acción: <Nombre>` por cada acción (Crear, Modificar, Emitir, Rechazar, …) que tenga algo que declarar. Dentro, en este orden, `**Input AllowProperties:**`, `**Validaciones:**` y `**Reglas de negocio:**` (omite la que no aplique). Cada validación o regla lleva una viñeta y sus atributos como **sub-viñetas** (`key: valor`).

**Cuándo existe una acción:** cuándo se declaran Crear, Modificar y las demás → «Input AllowProperties».

### Input AllowProperties

**Qué es:** la lista de propiedades que la interfaz puede enviar al servidor en esa acción, en una línea `**Input AllowProperties:** <propiedades>` o `(ninguna — <motivo>)`. Es el único término técnico de la spec.

**Por qué:** es la defensa **anti mass-assignment**: toda propiedad que llegue y no esté en la lista se ignora, así que los campos calculados, de estado, de auditoría y los inmutables solo los fija el servidor.

**Reglas de redacción:**

- **Crear (alta)** y **Modificar** llevan su línea **SIEMPRE**, aunque sea `(ninguna — <motivo>)`. **CRITICAL**: no omitir ninguna de las dos.
- El resto de acciones la lleva **solo si recibe datos** del formulario; una acción sin datos (p. ej. Emitir) **MUST NOT** incluir la línea.
- Un campo **inmutable** va en **Crear** pero **MUST NOT** ir en **Modificar**; un `CC` con `sobreescribible: nunca` **MUST NOT** ir en ninguna acción.
- Las propiedades listadas **MUST** existir en «Campos» o «Campos calculados».
- Nombres funcionales de propiedad, no tipos ni atributos técnicos.
- **MUST NOT** usar `todas`: la lista es siempre cerrada.
- **CRITICAL — referencia al padre en un alta dentro de un formulario hijo maestro-detalle.** Si la entidad se da de alta **dentro del formulario de su padre** (panel maestro-detalle → «Una pantalla casi siempre tiene varias vistas»), la **referencia al padre SÍ va en `AllowProperties` de Crear**: la interfaz la rellena y la envía, porque el servidor no puede deducir el padre. Como es un dato que dicta el cliente, **MUST** acompañarse **siempre** de (a) una **regla de UI** que fije esa referencia desde el padre (→ «Reglas de UI») y (b) una **validación** que compruebe el padre recibido (→ «Validaciones»). La regla de UI **no es la defensa**; la defensa es la validación.

### Validaciones

**Qué son:** comprobaciones bloqueantes de una acción concreta. Si fallan, la acción se cancela y nada cambia. Se asocian a una acción de una entidad.

**REQUIRED — identificación:** recorre `catalogos/catalogo-validaciones.md` (campo propio, entre campos del mismo registro, entre registros, de negocio); sus columnas de mensaje guían el `mensaje`. Catálogo **no exhaustivo**.

**CRITICAL — empieza SIEMPRE por la obligatoriedad, campo a campo** → `catalogos/catalogo-validaciones.md` §"REQUIRED — empieza por la obligatoriedad". Si un campo no puede quedar vacío: `RES-` si siempre, `VAL-` si solo en esa acción; **MUST NOT** darla por sobreentendida.

**REQUIRED — referencia al padre recibida del cliente:** si la referencia al padre está en `AllowProperties` de Crear (regla anterior), declara validaciones de que **está indicado**, de que el usuario **tiene permiso sobre él** (su centro o su alcance) y de que el **estado del padre admite** la operación. Sin ellas, un cliente manipulado podría apuntar a un padre ajeno o cerrado.

**REQUIRED — reflejo en la UI del hijo maestro-detalle** → «Reglas de UI» (reflejar como `RUI-` las validaciones factibles en el cliente).

**El texto es la aserción; `condición` es la guardia.** El texto es *lo que debe cumplirse*; `condición` es *cuándo* se evalúa. Si la guardia repite el texto, la validación nunca falla y sobra. Una precondición de estado pura («la solicitud está en estado PENDIENTE») va como **texto**, no como `condición`.

**Atributos opcionales:**

- `condición`: cuándo aplica la validación (un estado u otra circunstancia). Si no se cumple, no se evalúa.
- `mensaje`: el error devuelto al cliente si falla.
- `actor`: el rol que dispara la acción (las validaciones pueden diferir por actor).

### Reglas de negocio

**Qué son:** operaciones que el sistema ejecuta automáticamente tras una acción ya confirmada. No bloquean ni deciden si la acción ocurre.

**REQUIRED — identificación:** recorre `catalogos/catalogo-reglas-negocio.md` acción a acción y transición a transición. Catálogo **no exhaustivo**.

**Atributo obligatorio** — `fase`:

- `antes_de_commit` → misma transacción; si falla, rollback.
- `después_de_commit` → tras confirmar la transacción; un fallo no revierte la acción principal.

**Atributos opcionales:**

- `estado`: el estado de la entidad para que la regla aplique.
- `condición`: cualquier otra condición adicional.

**Ejemplo completo** (una acción con las tres etiquetas, de SolicitudCertificado):

```
## Acción: Rechazar

**Input AllowProperties:** motivo de rechazo

**Validaciones:**

- VAL-SolicitudCertificado-004 — La solicitud está en estado PENDIENTE
  - mensaje: "Solo se pueden rechazar solicitudes pendientes"
- VAL-SolicitudCertificado-005 — El motivo de rechazo está indicado
  - mensaje: "El motivo es obligatorio"

**Reglas de negocio:**

- RN-SolicitudCertificado-005 — Enviar al alumno un correo con el motivo del rechazo
  - fase: después_de_commit
```

(`fecha de solicitud` es `CC` → nunca editable; `estado`, `fecha de resolución` y `documento emitido` los fija el servidor → fuera de toda línea de `AllowProperties`. `Emitir` no recibe datos → sin línea de `AllowProperties`.)

---

# El diagrama de clases — `model.puml` y `model.png`

Un **único** `model.puml` por spec: diagrama de clases **PlantUML** de los modelos de los `entity-<Nombre>.md` y sus relaciones, más su imagen `model.png`.

**No añade información nueva.** Si el diagrama y el texto discrepan, **manda el texto**. Se **regeneran** al crear la spec y cada vez que cambia **cualquier entidad o relación** (campo, estado, entidad nueva o borrada, multiplicidad). En «refinar», si nada cambió, **MUST NOT** tocarlos.

## Qué contiene

- Una **clase** por cada modelo de la tabla «Modelos» (una por `entity-*.md`).
- Dentro, sus **campos** de la sección «Campos», uno por línea.
- Un **enum** por cada campo de estado con ciclo de vida, con los valores de «Estados y transiciones», enlazado a su clase.
- Las **relaciones** descritas bajo la tabla «Modelos»: **composición** para maestro-detalle con borrado en cascada, **asociación** para una referencia, con su **multiplicidad**.

## Qué NO va

- Tipos de dato, FQN, anotaciones JPA, visibilidad técnica: los campos van **sin tipo** (`+ tipo de certificado`).
- Campos técnicos (IDs, FKs internas, auditoría, versiones).
- Métodos.

## Sintaxis y convenciones

- Empieza por `@startuml` y termina por `@enduml`.
- Nombre de clase en **PascalCase**, idéntico al `<Nombre>` de su `entity-*.md`.
- Relaciones (la flecha sale del padre):
  - `*--` **composición** (maestro-detalle con borrado en cascada);
  - `-->` **asociación** (referencia a otra entidad independiente);
  - **multiplicidad** entre comillas en los extremos (`"1"`, `"0..*"`, `"many"`).
- Un enum se declara con `enum <Nombre>` y se enlaza con `-->` a la clase que lo usa.

**Ejemplo** (coherente con los `entity-*.md` del `example/`):

```plantuml
@startuml

class SolicitudCertificado {
  + alumno solicitante
  + tipo de certificado
  + fecha de solicitud
  + estado
  + motivo de rechazo
  + fecha de resolución
  + documento emitido
}

enum EstadoSolicitud {
  PENDIENTE
  EMITIDA
  RECHAZADA
}

class AdjuntoSolicitud {
  + documento
}

class TipoCertificado {
  + nombre
  + descripción
}

SolicitudCertificado --> EstadoSolicitud
SolicitudCertificado "1" *-- "0..*" AdjuntoSolicitud : adjuntos
SolicitudCertificado "many" --> "1" TipoCertificado : tipo
@enduml
```

## Render a `model.png`

`model.png` **MUST** obtenerse **siempre** renderizando `model.puml` con PlantUML, **nunca** a mano; se re-renderiza cada vez que `model.puml` se crea o cambia.

- En la **carpeta de la iniciativa**, con la **última** versión del jar de PlantUML del repositorio Maven local (`~/.m2`, presente porque `EducaFlowBuildTools` lo usa):
  ```bash
  PLANTUML_JAR=$(find ~/.m2/repository/net/sourceforge/plantuml/plantuml \
    -name 'plantuml-*.jar' ! -name '*-sources.jar' ! -name '*-javadoc.jar' | sort -V | tail -1)
  java -Djava.awt.headless=true -Djava.io.tmpdir="${TMPDIR:-/tmp}" \
    -jar "$PLANTUML_JAR" -tpng model.puml
  ```
  - **CRITICAL — `-Djava.awt.headless=true`** obligatorio: sin él PlantUML aborta buscando X11 (`Can't connect to X11 window server`).
  - **CRITICAL — `-Djava.io.tmpdir="${TMPDIR:-/tmp}"`** obligatorio: `/tmp` puede ser de solo lectura en el sandbox (`Can't create cache file!`).
- Si no hay jar (`PLANTUML_JAR` vacío) o el render falla, **MUST NOT** fallar en silencio: conserva `model.puml` y **avisa al usuario** de que falta `model.png`.

---

# Los ficheros de pantalla — `screen-<slug>.md`

Un fichero por cada pantalla de la tabla «Pantallas». Describe la pantalla en lenguaje de negocio y aloja sus reglas de UI. Título: `# Pantalla: <Nombre>`.

## Una pantalla casi siempre tiene varias vistas

- Lo **mínimo habitual** es un **listado** y el **formulario** que abre; las vistas se abren unas a otras: un listado abre un formulario (fila o «Nuevo»); un formulario con un panel **maestro-detalle** contiene un **listado** de hijos que abre el **formulario del hijo** (fila o «Añadir»); un botón abre otra vista.
- Al bajar por la jerarquía las vistas **alternan listado y formulario** (**grid → formulario → grid → formulario → …**).
- Todas las vistas alcanzables **en línea** desde un mismo punto de entrada van en **un único** `screen-*.md`.
  Si distintos puntos de entrada abren el **mismo** formulario, ese formulario es una pantalla compartida con su propio `screen-*.md`.
- **CRITICAL — un nodo del árbol es un hijo maestro-detalle, NO un selector de campo.**
  - **SÍ es nodo**: un panel **maestro-detalle** (lista los hijos que pertenecen al registro y abre su formulario). En «Ciclo», los paneles «Cursos» y «Módulos».
  - **NO es nodo**: el **selector de un campo que referencia otra entidad** (el usuario **elige** un registro existente de *otra* entidad, que tiene su propia pantalla). Aquí es **un campo más** de su panel, sin `## Vista` propia. En «Ciclo», `familia profesional`, `grado` y `nivel`.
- Un `screen-*.md` describe **siempre** sus vistas igual, haya una o varias: tras `Identidad` y `Menú`, `## Estructura jerárquica de las vistas` y luego una `## Vista: <Nombre>` por vista con su ficha y sus `### Paneles`, `### Botones` y `### Reglas de UI` (ver `example/screen-mis-solicitudes.md` y `example/screen-solicitudes-centro.md`). **No hay formato aparte para una sola vista**: el árbol es un único nodo y hay una sola `## Vista`.

## Modelo CRUD de una pantalla de mantenimiento

**CRITICAL — la spec MUST NOT describir botones que contradigan el modelo CRUD de `/k-vistas`.** Cada operación tiene un hogar **fijo**:

| Operación | Dónde vive (fijo en `/k-vistas`) | Cómo se describe en la spec |
|---|---|---|
| **Crear (alta)** | Botón **«Nuevo»** de la barra superior del listado (en un hijo maestro-detalle, **«Añadir»**) | Un botón de barra superior en `### Botones` del listado |
| **Consultar (lista)** | El propio listado | La ficha y las `### Propiedades` del listado |
| **Consultar (detalle) / Modificar** | El **formulario**, que se abre al pulsar una fila del listado | `Al pulsar una fila abre` (listado) + `Modo` (formulario) |
| **Borrar** | Botón **«Borrar» del formulario** — **nunca** del listado | Estándar implícito; solo se menciona la **desviación** (que NO se pueda borrar) |
| **Cancelar** / **Guardar** | Botones **del formulario** | Estándar implícito |

**Reglas duras:**

- **El borrado y la edición son SIEMPRE del formulario, NUNCA del listado.** **MUST NOT** describir un botón de fila «Eliminar», «Borrar» o «Editar» en un listado.
- **«Guardar + Cancelar + Borrar» es el estándar** que el diseño añade siempre al formulario: **no se enumera**; solo se enumeran los botones de **dominio** (Enviar, Emitir, Rechazar…) y las **desviaciones** (no se puede borrar; formulario de solo lectura).
- **Los botones de grid son EXCEPCIONALES.** El único normal es «Nuevo». Cualquier **otro** botón de barra superior y **cualquier** botón de fila/columna (Descargar, Imprimir, Ver…) **solo** se incluye si el usuario lo **pide explícitamente** o se le **pregunta explícitamente y lo acepta**. **MUST NOT** inventarlos.

## Identidad

- **Quién la usa:** los roles que ven o usan la pantalla y en qué modo cada uno.
- **Qué muestra:** qué presenta el conjunto, sobre qué modelo(s), con qué filtro en lenguaje natural y en qué modo (lectura/edición), incluidas las relaciones maestro-detalle inline.

## Menú

Dónde cuelga en la jerarquía y quién lo ve. Lleva a la **vista de entrada** (la raíz del árbol). Si la pantalla no cuelga de ningún menú (p. ej. un formulario compartido), indícalo.

## Estructura jerárquica de las vistas

Siempre presente. Un árbol con las vistas y, **entre paréntesis, cómo se llega de cada vista padre a su hija** (fila o «Nuevo», panel maestro-detalle concreto, botón). La raíz es la vista de entrada; con una sola vista, el árbol es ese nodo. Un panel maestro-detalle es a la vez nodo (un **listado** de hijos) y panel de la vista padre.

```
Listado de ciclos
└── Formulario de ciclo   (se abre al pulsar una fila o con «Nuevo»)
    └── Listado de cursos   (panel maestro-detalle «Cursos» del formulario de ciclo)
        └── Formulario de curso   (se abre al pulsar una fila del listado de cursos o con «Añadir»)
            └── Listado de módulos   (panel maestro-detalle «Módulos» del formulario de curso)
                └── Formulario de módulo   (se abre al pulsar una fila del listado de módulos o con «Añadir»)
```

## Vista: `<Nombre>`

Una `## Vista: <Nombre>` por cada vista del árbol, en el mismo orden (al menos una). Toda vista empieza por la **misma ficha** y trae **solo las subsecciones de su tipo** (un listado no tiene paneles; un formulario no tiene columnas). La ficha:

- **Slug:** identificador en **kebab-case**, **único dentro de la pantalla** (convención: `listado`, `formulario`; `listado-<hijos>`, `formulario-<hijo>` para un maestro-detalle). Forma parte del ID de sus reglas de UI: `RUI-<pantalla>-<slug>-NNN`.
- **Tipo:** `listado` | `formulario` | `gráfica` | …
- **Qué muestra:** sobre qué modelo, con qué filtro en lenguaje natural y en qué modo (lectura/edición).
- **Se abre desde:**
  - un **formulario**, desde su listado: «el listado de cursos, al pulsar una fila o «Añadir»»;
  - un **listado embebido** (panel maestro-detalle) no se abre: «embebido como panel «Cursos» en el formulario de ciclo»;
  - la **raíz**: «es la vista de entrada de la pantalla».

`### Reglas de UI` es común a cualquier tipo y va siempre la última.

### Subsecciones de un listado (grid)

Un listado **no tiene paneles**. Lleva `### Propiedades`, una viñeta por punto, en lenguaje de negocio:

- **Columnas (en orden):** los campos visibles como columnas, en orden.
- **Ordenación por defecto:** campo y sentido (o «sin orden definido»).
- **Búsqueda / filtros:** si puede filtrar y por qué campos (o «no»).
- **Al pulsar una fila abre:** qué formulario abre (o «no abre detalle»). Es la arista del árbol que sale de este listado.
- **Mensaje de ayuda (opcional):** texto de ayuda del listado; si no hay, se omite la viñeta.

Y `### Botones` → «Modelo CRUD de una pantalla de mantenimiento»: el único normal es **«Nuevo»** (**«Añadir»** en un hijo) en la **barra superior**; cualquier otro, excepcional, se marca `(barra superior)` o `(acción de fila)`.
Si el listado solo permite crear, lista solo «Nuevo». Si tampoco, `*(sin botones)*`.

### Subsecciones de un formulario

Un formulario lleva `### Propiedades`, `### Paneles` y `### Botones`.

`### Propiedades`:

- **Modo:** cuándo es editable y cuándo de solo lectura (p. ej. «editable en el alta; en detalle, solo lectura»); si siempre lo uno o lo otro, dilo.
- **Mensaje de ayuda (opcional):** texto de ayuda del formulario; si no hay, se omite la viñeta.

`### Paneles` — uno por viñeta: el **título** en negrita, su **tipo** entre paréntesis y, tras `—`, qué campos o contenido agrupa. Tipos:

- **normal** — campos del propio modelo;
- **maestro-detalle → «<vista listado hija>»** — lista los hijos y abre su formulario; es a la vez un nodo del árbol;
- **botonera** — solo botones (enumerados igualmente en `### Botones`).

Un campo que **referencia otra entidad** es **un campo más** del panel, no una vista (→ «Una pantalla casi siempre tiene varias vistas»). **Solo si** necesita una vista de selección distinta de la por defecto, anótalo entre paréntesis en lenguaje de negocio (`nivel (se elige del catálogo de niveles de grado superior)`).

`### Botones` — una por viñeta: etiqueta en negrita y, tras `—`, qué acción de negocio dispara y cuándo es visible. El trío estándar no se enumera (→ «Modelo CRUD de una pantalla de mantenimiento»); solo (a) botones de **dominio** y (b) **desviaciones** (sin Borrar; solo lectura → sin Guardar/Borrar, reflejado también en `Modo`). Si solo lleva el estándar: `*(solo los botones estándar: Guardar, Cancelar, Borrar)*`.

### Subsecciones de una gráfica u otra vista no-formulario

Solo `### Propiedades` con sus **parámetros de entrada** y qué **representa** (qué datos agrega y cómo).

**Qué NO va (en cualquier tipo):** nombres técnicos de vista, de campo o de acción del framework, atributos XML, dominios JPQL.

### Reglas de UI

**Qué son:** condiciones que cambian el aspecto o el estado de una vista en función de uno o varios campos, del usuario actual, del registro padre o de un evento (al crear, al cargar, al cambiar un campo). Solo afectan a lo que **ve** y puede editar el usuario — **no bloquean operaciones ni modifican el estado del sistema**.

**Cómo se asocian:** a una **vista**, no a una entidad: viven en el `### Reglas de UI` de esa vista del `screen-*.md`. La misma conducta en otra vista es otra regla con su ID. ID y numeración → «Identificadores numerados».

**REQUIRED — identificación:** recorre `catalogos/catalogo-reglas-ui.md` vista a vista (campos, paneles y botones, considerando roles y estados). Catálogo **no exhaustivo**.

**Regla mnemotécnica:**

- Validación → «no puedes» (bloquea; va en el `entity-*.md`).
- Regla de negocio → «ahora hago esto» (escribe en BD o produce efectos colaterales; va en el `entity-*.md`).
- Regla de UI → «ahora ves esto» (solo cambia la vista).

**Atributos opcionales:**

- `disparador`: un evento (al crear, al cargar, al cambiar un campo concreto) o `continuo`.
- `condición`: la expresión que decide si se aplica; `Siempre` = sin condición.
- `actor`: el rol del usuario, cuando el efecto depende de quién mira.

**Efectos típicos:** mostrar/ocultar un campo o panel, solo lectura u obligatorio, valor por defecto al crear, filtrar las opciones de un campo relacional, cambiar el título de un campo.

**Convención de redacción:** describir qué **ve** el usuario, no cómo se implementa. Un valor por defecto al crear es regla de UI, no de negocio (no se escribe nada hasta Guardar). Varios efectos sobre campos distintos → varias reglas.

**CRITICAL — fijar el padre en el alta de un formulario hijo maestro-detalle.** En el alta de un hijo embebido en el formulario de su padre, declara **siempre** una regla de UI que **fije la referencia al padre** con el registro desde el que se abre (valor por defecto al crear). Es el origen del dato que viaja en `AllowProperties` de Crear del hijo (→ «Input AllowProperties»); **no es defensa**: la garantiza la **validación** del hijo (→ «Validaciones»). Si el hijo cuelga de varios niveles (padre, abuelo…), una regla por cada referencia que el formulario deba fijar.

**CRITICAL — reflejar como reglas de UI las validaciones factibles del alta de un hijo maestro-detalle.** Las validaciones del hijo (`VAL-`/`RES-` de su `entity-*.md`) **no se comprueban al confirmar el formulario del hijo, sino al guardar el padre**. Por eso las **factibles en el cliente** (obligatoriedad, formato, longitud, rango) **MUST** declararse **además** como reglas de UI en el formulario del hijo (marcar obligatorio, avisar del formato…).

- La regla de UI **no es la defensa**: toda regla espejo **MUST** tener detrás su `VAL-`/`RES-` en el `entity-*.md` del hijo.
- Las que miran otros registros (unicidad, cardinalidad, existencia) **MUST NOT** declararse como regla de UI: se quedan solo como `VAL-`/`RES-`.
- ✅ CORRECTO: el adjunto exige nombre de fichero (`RES-`) → en el formulario del adjunto, una regla de UI que lo marca obligatorio al añadirlo.
- ❌ INCORRECTO: reflejar «no puede haber dos adjuntos con el mismo nombre» como regla de UI (unicidad entre registros).

**Ejemplo** (en `screen-expedientes.md`, vista con `Slug: formulario`):

- RUI-expedientes-formulario-001 — El campo motivo de rechazo solo se muestra cuando el estado es RECHAZADO
  - disparador: continuo
  - condición: estado == RECHAZADO
- RUI-expedientes-formulario-002 — Al crear un expediente, el centro se rellena con el centro del usuario actual
  - disparador: al crear
  - condición: Siempre
- RUI-expedientes-formulario-003 — El botón Publicar solo lo ve el administrador
  - disparador: al cargar
  - condición: Siempre
  - actor: [ADMIN]

---

## Ejemplo de pantalla de varias vistas

Esqueleto de un `screen-*.md` con seis vistas que **alternan listado y formulario** (maestro-detalle de dos niveles, como `Ciclo.xml`), abreviado. El árbol va, en el fichero real, en su propio bloque de código:

````
# Pantalla: Ciclo

## Identidad
- **Quién la usa:** Administrador, en edición.
- **Qué muestra:** el listado de ciclos formativos y, al entrar en uno, su configuración con los cursos y, dentro de cada curso, sus módulos.

## Menú
- Configuración → Ciclos — lo ve el Administrador; lleva a esta pantalla.

## Estructura jerárquica de las vistas
Listado de ciclos
└── Formulario de ciclo   (se abre al pulsar una fila o con «Nuevo»)
    └── Listado de cursos   (panel maestro-detalle «Cursos» del formulario de ciclo)
        └── Formulario de curso   (se abre al pulsar una fila del listado de cursos o con «Añadir»)
            └── Listado de módulos   (panel maestro-detalle «Módulos» del formulario de curso)
                └── Formulario de módulo   (se abre al pulsar una fila del listado de módulos o con «Añadir»)

## Vista: Listado de ciclos
- **Slug:** listado
- **Tipo:** listado
- **Qué muestra:** los ciclos formativos, en lectura.
- **Se abre desde:** es la vista de entrada de la pantalla.
### Propiedades
- **Columnas (en orden):** código, nombre, familia profesional
- **Ordenación por defecto:** por nombre, ascendente
- **Búsqueda / filtros:** no
- **Al pulsar una fila abre:** el formulario de ciclo
- **Mensaje de ayuda (opcional):** «Aquí se listan todos los ciclos que hay en el sistema»
### Botones
- **Nuevo ciclo** (barra superior) — Abre el formulario de alta de un ciclo.

## Vista: Formulario de ciclo
- **Slug:** formulario
- **Tipo:** formulario
- **Qué muestra:** los datos del ciclo, en edición.
- **Se abre desde:** el listado de ciclos, al pulsar una fila o «Nuevo».
### Propiedades
- **Modo:** editable.
### Paneles
- **Ciclo** (normal) — código, nombre, familia profesional, grado, nivel
- **Cursos** (maestro-detalle → «Listado de cursos») — los cursos del ciclo
### Botones
*(solo los botones estándar: Guardar, Cancelar, Borrar)*

## Vista: Listado de cursos
- **Slug:** listado-cursos
- **Tipo:** listado
- **Qué muestra:** los cursos del ciclo, en lectura.
- **Se abre desde:** embebido como panel «Cursos» en el formulario de ciclo.
### Propiedades
- **Columnas (en orden):** código, nombre, ley educativa
- **Ordenación por defecto:** por nombre, ascendente
- **Búsqueda / filtros:** no
- **Al pulsar una fila abre:** el formulario de curso
### Botones
- **Añadir un nuevo curso** (barra superior) — Abre el formulario de alta de un curso.

## Vista: Formulario de curso
- **Slug:** formulario-curso
- **Tipo:** formulario
- **Qué muestra:** los datos de un curso del ciclo, en edición.
- **Se abre desde:** el listado de cursos, al pulsar una fila o «Añadir un nuevo curso».
### Propiedades
- **Modo:** editable.
### Paneles
- **Curso** (normal) — código, nombre, ley educativa
- **Módulos** (maestro-detalle → «Listado de módulos») — los módulos del curso
### Botones
*(solo los botones estándar: Guardar, Cancelar, Borrar)*

## Vista: Listado de módulos
- **Slug:** listado-modulos
- **Tipo:** listado
- **Qué muestra:** los módulos del curso, en lectura.
- **Se abre desde:** embebido como panel «Módulos» en el formulario de curso.
### Propiedades
- **Columnas (en orden):** módulo
- **Ordenación por defecto:** por nombre del módulo, ascendente
- **Búsqueda / filtros:** no
- **Al pulsar una fila abre:** el formulario de módulo
### Botones
- **Añadir un nuevo módulo** (barra superior) — Abre el formulario de alta de un módulo.

## Vista: Formulario de módulo
- **Slug:** formulario-modulo
- **Tipo:** formulario
- **Qué muestra:** el módulo asociado al curso, en edición.
- **Se abre desde:** el listado de módulos, al pulsar una fila o «Añadir un nuevo módulo».
### Propiedades
- **Modo:** editable.
### Paneles
- **Módulo** (normal) — módulo
### Botones
*(solo los botones estándar: Guardar, Cancelar, Borrar)*
````

(Las reglas de UI de cada vista se numeran desde 001 con su propio slug → «Identificadores numerados».)

---

# Barridos de completitud (subagentes)

Tras (re)generar el borrador, el skill lanza **subagentes de barrido** que buscan **candidatas que falten** (historias, escenarios, pasos y reglas), cada uno con su catálogo. Esta tabla **declara** los barridos de esta plantilla; el skill lanza los que aquí figuren.

Se ejecutan por **etapas en orden** (lo aceptado en una etapa lo leen las siguientes); dentro de una etapa, todos en paralelo:

- **Etapa A — cobertura**: primero, porque una HU o un ESC aceptados dan material nuevo al resto.
- **Etapa B — calidad y reglas**: sobre la spec ya completada con lo aceptado en A.

| Etapa | Barrido | Una instancia por cada… | Sobre qué piensa (iteración interna del subagente) | Catálogo | Contrato de salida |
|---|---|---|---|---|---|
| A | **historias-escenarios** | toda la spec (**instancia única**) | Cruza Actores, Pantallas, acciones y estados de los `entity-*.md`, Seguridad y `VAL-`/`RUI-` contra las HU/ESC existentes: qué declarado no lo ejercita ningún escenario. Propone la HU o el ESC que falta **con sus pasos redactados** conforme a «Historias de usuario». | `catalogos/catalogo-historias-escenarios.md` | historias-escenarios |
| B | **pasos-escenarios** | historia de usuario (`HU-NNN`) del índice | ESC a ESC y paso a paso: (1) **granularidad**; (2) **pasos que faltan** (inicio de sesión, preparación, valores concretos, pulsación, respuesta literal); (3) **autosuficiencia** (nada presupone estado fuera de «Recursos y datos iniciales» y los datos de demo). Propone los pasos que sustituyen o se insertan. | `catalogos/catalogo-pasos-escenario.md` | pasos-escenarios |
| B | **validaciones-restricciones** | fichero `entity-*.md` | **Primero** la obligatoriedad campo a campo de cada `AllowProperties` (→ catálogo); **después**, campo a campo × acción a acción, las cuatro tablas del catálogo. Clasifica: siempre → `RES-`; anclada a una acción → `VAL-`. Propone `condición`/`mensaje`/`actor` cuando apliquen. | `catalogos/catalogo-validaciones.md` | reglas |
| B | **reglas-negocio** | fichero `entity-*.md` | Acción a acción y transición a transición (→ «Reglas de negocio»). Propone la `fase` y, si aplican, `estado`/`condición`. | `catalogos/catalogo-reglas-negocio.md` | reglas |
| B | **campos-calculados** | fichero `entity-*.md` | Campo a campo (→ «Campos calculados»): un campo que nadie envía en `Input AllowProperties` pero aparece en pantallas/escenarios es candidato. Propone `momento`/`sobreescribible`/`cálculo`. | `catalogos/catalogo-campos-calculados.md` | reglas |
| B | **reglas-ui** | fichero `screen-*.md` | Vista a vista del árbol y, dentro, sus campos, paneles y botones, considerando roles y estados (→ «Reglas de UI»). Propone el `disparador` y, si aplican, `condición`/`actor`. | `catalogos/catalogo-reglas-ui.md` | reglas |

Reglas de los barridos:

- Cada subagente **propone candidatas, no escribe la spec**: entran solo cuando el usuario las acepta en la conversación.
- Cada subagente recibe su **elemento asignado**, su catálogo y la carpeta completa de la spec. **MUST** leer lo ya declarado en toda la spec y **MUST NOT** proponer una candidata que duplique algo existente (mismo efecto sobre el mismo campo/acción/vista/escenario, aunque esté redactado distinto).
- El catálogo es **no exhaustivo**: el subagente **puede y debe** proponer también candidatas fuera de él si el negocio de la spec las sugiere, indicando `(fuera de catálogo)` como fila de origen.
- **CRITICAL — lo obvio cuenta igual que lo complejo** → «Lo obvio pesa tanto como lo complicado». **MUST** proponer también las candidatas **obvias** (un campo obligatorio, un borrado en cascada, un estado inicial, el camino feliz, un filtro «solo veo lo mío»).
- Toda candidata va en **lenguaje de negocio** (→ «Lenguaje de negocio»). Los pasos de escenario propuestos cumplen «Historias de usuario», incluidos los **usuarios y centros de demo** (**MUST NOT** inventar cuentas, logins ni DNI).
- Una candidata **se deduce de lo que la spec ya cuenta**: el subagente **MUST NOT** inventar funcionalidad nueva (campos, acciones o pantallas). **historias-escenarios** propone HU/ESC nuevos solo para **cubrir lo ya declarado** (una pantalla sin escenario, un actor con acceso sin historia, una validación sin escenario de error…).
- Frontera entre familias → «Reglas de UI» (mnemotecnia): bloquea → validaciones-restricciones; actúa/escribe → reglas-negocio; solo cambia lo que se ve → reglas-ui; valor que fija el servidor → campos-calculados. Ante la duda, una sola vez, en la familia de su **efecto real**.
- **Iniciativas que modifican** (línea `**Modifica:**`): sobre un fichero `**Modelo existente:** sí` / `**Pantalla existente:** sí`, candidatas **solo del delta declarado**; **MUST NOT** re-especificar comportamiento preexistente. Excepción: **historias-escenarios** SÍ **MUST** proponer al menos un `ESC-` de **no-regresión** por cada pantalla/flujo existente que el delta roce (p. ej. «el flujo principal de la pantalla modificada sigue funcionando con el campo nuevo vacío»).
- La columna **«Contrato de salida»** dice qué contrato JSONL del skill usa cada barrido (`reglas`, `historias-escenarios` o `pasos-escenarios`). El motor **MUST** leerla en vez de deducirlo del nombre. Los campos de cada contrato y el token de «sin candidatas» los fija el skill `sdd-specification`, no esta guía.
