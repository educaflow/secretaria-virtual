# Guía de los ficheros de la especificación de un sistema o subsistema

Qué contiene cada fichero de la especificación de un **sistema o subsistema** (entidades, servicios, controladores y pantallas Axelor estándar), cómo se clasifican sus elementos y cómo se numeran.
Dirige la redacción y la revisión de la spec; **MUST NOT** copiarse ninguno de sus bloques explicativos al output.

## Ficheros de esta carpeta de plantillas

| Fichero            | Qué es                                                                                                                                                                                                                                                                                                                                                                               | Cómo se usa                                                                                                                                                      |
|--------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `README.md`        | **Esta guía**.                                                                                                                                                                                                                                                                                                                                                                       | Dirige las preguntas de la Fase 2 y las validaciones de la Fase 3. |
| `specification.md` | **La plantilla del índice.**                                                                                                                                                                                                                                                                                                                                                         | Se reproduce **literalmente**, sustituyendo los placeholders por contenido real. Produce **un** fichero índice. |
| `entity.md`        | **La plantilla de los ficheros de modelo.**                                                                                                                                                                                                                                                                                                                                          | Se instancia una vez por modelo, como `entity-<Nombre>.md`.                                                                                                      |
| `screen.md`        | **La plantilla de los ficheros de pantalla.**                                                                                                                                                                                                                                                                                                                                        | Se instancia una vez por pantalla, como `screen-<slug>.md`.                                                                                                      |
| `barridos.md` | **Tabla y reglas de los barridos de completitud** (→ «Barridos de completitud»). | La leen el motor del barrido (`../SKILL.md` §6.4) y cada subagente de barrido. **MUST NOT** copiarse al output. |
| `diagrama-clases.md` | **Contenido, sintaxis, ejemplo y render de `model.puml`/`model.png`** (→ «El diagrama de clases»). | Se lee al crear o regenerar el diagrama. **MUST NOT** copiarse al output. |
| `modificacion.md` | **Cómo se especifica una modificación de un sistema existente** (→ «Especificar una modificación de un sistema existente»). | Se lee cuando la iniciativa lleva la línea `**Modifica:**`. **MUST NOT** copiarse al output. |
| `ejemplos/pantalla-varias-vistas.md` | **Ejemplo de pantalla de seis vistas** maestro-detalle (→ «Ejemplo de pantalla de varias vistas»). | Referencia al redactar o revisar un `screen-*.md` con paneles maestro-detalle. **MUST NOT** copiarse al output. |
| `catalogos/`       | **Catálogos de referencia**, uno por barrido: `catalogo-historias-escenarios.md` (`HU-`/`ESC-`), `catalogo-pasos-escenario.md` (pasos), `catalogo-validaciones.md` (`VAL-` + `RES-`, catálogo único), `catalogo-reglas-negocio.md` (`RN-`), `catalogo-campos-calculados.md` (`CC-`), `catalogo-reglas-ui.md` (`RUI-`).                                                                 | Se consultan al rellenar cada apartado y son la referencia de los **barridos de completitud**. Son **no exhaustivos**: declara igualmente lo que el negocio necesite. |
| `example/`         | **Ejemplo completo** de spec instanciada (índice + un `entity-*.md` por modelo + un `screen-*.md` por pantalla).                                                                                                                                                                                                                                                                     | Referencia del aspecto final. |

## Exploración del contexto

Pasos que ejecuta la Fase 1 (→ `../SKILL.md` §5):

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
| `specification.md` | `specification.md` | El **índice**: objetivo, actores, historias de usuario con sus escenarios, las **tablas de enlaces** a los modelos y a las pantallas, seguridad, recursos y fuera de alcance. |
| `entity-<Nombre>.md` | `entity.md` | Un fichero **por cada modelo**: descripción, campos, estados, `RES-`, `CC-` y, por acción, `VAL-` y `RN-`.                                                                                                                        |
| `screen-<slug>.md` | `screen.md` | Un fichero **por cada pantalla**: identidad, menú, vistas, botones y `RUI-`.                                                                                                                                                      |
| `model.puml` | *(sin plantilla; PlantUML)* | Un **único** fichero por spec: el diagrama de clases → «El diagrama de clases».                                                                                                                                                  |
| `model.png` | *(sin plantilla; imagen)* | Un **único** fichero por spec: la imagen de `model.puml` → «El diagrama de clases».                                                                                                                                              |

- `<Nombre>` en **PascalCase** (`entity-SolicitudCertificado.md`); `<slug>` en **kebab-case** (`screen-mis-certificados.md`). `model.puml` y `model.png` son **nombres fijos**.
- Solo `specification.md` lleva frontmatter. Los `entity-*.md` y `screen-*.md` empiezan por su `# Modelo: …` / `# Pantalla: …`; `model.puml` empieza por `@startuml` y termina por `@enduml`.
- **CRITICAL — `model.puml` y `model.png` son la única excepción a la correspondencia índice ↔ fichero.** No se enlazan desde el índice, no tienen plantilla y `example/` no los incluye: son una vista derivada de los `entity-*.md`.
  La revisión **MUST NOT** contarlos como huérfanos, reclamar su entrada en el índice ni añadirles fila en «Modelos» o «Pantallas».
  El resto de secundarios (`entity-*.md`, `screen-*.md`) sí cumplen la correspondencia sin excepción.

---

## Reglas transversales

### Identificadores numerados

IDs estables para que el diseño compruebe que **ninguno se pierde**.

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
- Otra taxonomía u otros prefijos → «Lenguaje de negocio».
- ✅ CORRECTO: `HU-002`, `ESC-001`, `VAL-Adjunto-007`, `RN-Correo-012`, `RUI-correos-centro-formulario-001`
- ❌ INCORRECTO: `VAL-007` (sin entidad), `VAL-adjunto-001` (entidad no en PascalCase), `VAL-Adjunto-1` (sin tres dígitos), `RUI-correos-centro-001` (falta el slug de la vista), `RUI-Correos-Centro-formulario-001` (pantalla no en kebab-case), `HU-Correo-001` (HU/ESC no llevan ámbito), `VALIDACION-Adjunto-001` (prefijo inventado), `ESC_001` (guión bajo), `HU-001-ESC-001` (el escenario no anida el ID de la historia; la pertenencia se expresa agrupándolo bajo ella).

### Lenguaje de negocio

→ `../SKILL.md` §2.1 (regla de oro del supervisor) y §2.3 (frontera spec/diseño).
Aplica a los **tres tipos de fichero** (índice, modelos y pantallas). **MUST NOT** aparecer:

- Tipos Java (`String`, `LocalDateTime`, `Integer`, `boolean`, `Long`).
- FQN `com.educaflow.*` o nombres de clase y método (`*Service`, `*Controller`, `*Impl`, `validateInsert`).
- Tipos de Axelor (`ActionRequest`, `ActionResponse`, `ModelService`, `@Inject`, `@CallMethod`) y anotaciones JPA.
- Nombres técnicos de acciones/vistas (`@Main-action`, `@All-action`, `@Search-grid`, `@View-form`).
- JPQL, SQL, Groovy, expresiones de dominio (`self.X = :user`, `eval:`).
- Atributos XML (`showIf`, `requiredIf`, `<action-attrs>`, `<action-record>`).
- Detalles de capa (`"en el servicio"`, `"en validateInsert"`, `"en el controlador"`).
- Campos técnicos (IDs, FKs internas, auditoría, versiones, flags).
- Prefijos de ID distintos de los de «Identificadores numerados».

**Excepción de seguridad — `AllowProperties`:** es el único concepto técnico admitido, porque expresa en lenguaje funcional qué propiedades puede enviar la interfaz por acción; va dentro de las acciones de cada modelo (→ «Input AllowProperties»).

- ✅ CORRECTO: *"Al rechazar una solicitud sin motivo, el sistema muestra el error «El motivo es obligatorio»."*
- ❌ INCORRECTO: *"El servicio SolicitudService rechaza en validateInsert."* (clase y método)

### Lo obvio pesa tanto como lo complicado

**CRITICAL — al redactar y al revisar, presta a lo trivial la MISMA atención que a lo sutil** (un campo que no puede quedar vacío, un borrado en cascada, un estado inicial, un filtro «solo veo lo mío», el camino feliz, el mensaje de error conocido).

- **MUST** declarar una regla aunque sea evidente.
- **MUST NOT** saltarte una candidata trivial por obvia mientras resuelves con detalle las complejas.
- ✅ CORRECTO: junto a las validaciones de permiso del padre de un adjunto, declarar también que su nombre y su contenido son obligatorios.
- ❌ INCORRECTO: resolver las reglas de seguridad del padre y dejar sin escribir que el nombre del fichero no puede quedar vacío «porque es evidente».

### Especificar una modificación de un sistema existente
→ `modificacion.md` (cárgalo cuando el índice lleve, o vaya a llevar, la línea `**Modifica:**` o el usuario pida modificar un sistema o subsistema existente): cómo se declara y especifica el delta.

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

**CRITICAL — claridad, especificidad y explicitud.** Quien construya el test E2E no debe adivinar ningún dato, condición ni resultado; cada escenario nombra:

- los datos concretos (no «un alumno» sino «el alumno «alumno1@mislata.es»», una cuenta de los datos de demo);
- el valor exacto de cada campo;
- la acción precisa de cada paso;
- la respuesta literal del sistema (texto del mensaje, estado resultante).

**CRITICAL — formato y autosuficiencia.**

- Cada `ESC-NNN` se convierte en un test E2E contra una aplicación recién arrancada, **sin estado previo**.
- Por eso **cada escenario se escribe SIEMPRE como una lista de pasos numerados** (un paso por línea; qué es un paso → `catalogos/catalogo-pasos-escenario.md` §«Qué es un paso»).
- **MUST NOT** escribirse como frases separadas por «;» en una sola línea, aunque sea simple.
- La secuencia es **completa, verificable y autosuficiente**:
  1. Empieza con el actor **iniciando sesión**.
  2. Sigue con la **preparación**: el actor (u otro que también inicia sesión dentro del escenario) crea todos los datos que la prueba necesita (único estado previo admisible → «Recursos y datos iniciales»).
  3. Realiza la **acción que se prueba**.
  4. Termina con la **respuesta del sistema**.

Entre medias puede haber más pasos y **ramas condicionales** (*"si \<condición\> el sistema hace X; si no, hace Y y no hace Z"*).

**CRITICAL — usuarios y centros reales de los datos de demo.** Cuando un escenario nombre un usuario o un centro, **MUST** usar los de `src/main/resources/data-demo/input/` (`centros-demo.xml` y `usuarios-demo.xml`); **MUST NOT** inventar centros, cuentas, logins ni DNI. Léelos antes de redactar los escenarios:

- **Centros**: `CIPFP Mislata` (código `46019660`) y `CIPFP Batoi` (código `03012165`); para un **segundo centro** (multicentro), usa esos dos.
- **Cuentas** de cada tipo de usuario y cargo: **login = su correo** (`supervisor1@mislata.es`, `alumno1@mislata.es`, `secretario@batoi.es`…), contraseña **`demo1234`**.
- **DNI**: el real de cada cuenta (atributo `documento`; p. ej. `95591733F` para `alumno1@mislata.es`). Un DNI en un escenario **MUST** ser el de una cuenta de demo.

**Única** identidad admitida fuera de esos ficheros: el administrador global `admin` / `admin` (no hay administrador por centro en la demo). Solo se admite inventar valores que **no identifican** a ningún usuario ni centro (p. ej. un correo deliberadamente inválido para forzar un error de envío).

**Formato** → `specification.md` «Historias de usuario».

- ✅ CORRECTO (simple, pero igualmente en pasos numerados):
  ```
  - ESC-004 — Rechazo sin motivo:
    1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
    2. Abre «Mis certificados».
    3. Pulsa «Nueva solicitud».
    4. Elige el centro «CIPFP Mislata» y el tipo de certificado «Certificado de matrícula».
    5. Pulsa «Enviar».
    6. El alumno cierra sesión.
    7. El secretario «secretario@mislata.es» inicia sesión con la contraseña «demo1234».
    8. Abre «Solicitudes de certificado».
    9. Abre la solicitud pendiente de «alumno1@mislata.es».
    10. Pulsa «Rechazar» sin indicar motivo.
    11. El sistema muestra «El motivo es obligatorio».
  ```
- ❌ INCORRECTO (varias frases en una línea): *"ESC-004 — Rechazo sin motivo: el secretario inicia sesión; crea una solicitud y la envía; abre la solicitud y pulsa Rechazar sin motivo; el sistema muestra «El motivo es obligatorio»."*
- Escenarios que presuponen estado o tienen pasos genéricos → `catalogos/catalogo-pasos-escenario.md`.

**Qué NO va** (además de «Lenguaje de negocio»): en los escenarios, nombres técnicos de botón/campo/método, comandos de testing y pasos Given/When/Then.

## Modelos

Una **tabla índice** con una fila por modelo: enlace a su `entity-<Nombre>.md`, nombre y una línea de qué representa. Debajo, las **relaciones entre modelos** en lenguaje de negocio (padre/hijo, borrado en cascada, referencias opcionales a entidades externas).

- Correspondencia tabla ↔ `entity-*.md` → `../SKILL.md` §6.2.
- **Qué NO va:** anotaciones JPA (resto → «Lenguaje de negocio»).

## Pantallas

Una **tabla índice** con una fila por pantalla: enlace a su `screen-<slug>.md`, nombre y una línea de para qué sirve y a quién.

- Correspondencia tabla ↔ `screen-*.md` → `../SKILL.md` §6.2.
- **Una fila por pantalla**, no por vista: las vistas van dentro del `screen-*.md` (→ «Una pantalla casi siempre tiene varias vistas»).

## Seguridad

Por cada rol con algún acceso, en lenguaje natural: **qué puede ver/crear/editar/borrar** y su **alcance por centro** (solo su centro, todos los centros o solo sus propios registros).
Roles a considerar, deny by default y dudas → `../SKILL.md` §6.1.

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

**Qué NO va:** anotaciones JPA (tipos de campo y campos técnicos → «Lenguaje de negocio»).

## Estados y transiciones

Solo si el modelo tiene ciclo de vida: estado inicial, transiciones (qué acción o circunstancia lleva de un estado a otro) y cuál es terminal. Si no lo tiene, se omite la sección.

## Restricciones

**Qué son:** invariantes de la entidad, asociadas a ella y no a una acción: se cumplen en todas sus acciones (si solo en una → validación).

**REQUIRED — identificación:** recorre `catalogos/catalogo-validaciones.md` (sobre todo «entre registros» y «de negocio»: unicidad, cardinalidad de hijos, inmutabilidad por estado) campo a campo.

**Ejemplo:**

- RES-Curso-001 — El código del curso es único dentro de su ciclo

## Campos calculados

**Qué son:** valores que calcula el servidor, nunca el cliente.

**REQUIRED — identificación:** recorre `catalogos/catalogo-campos-calculados.md` campo a campo.

**Atributos obligatorios:**

| Atributo | Valores | Descripción |
|---|---|---|
| `momento` | `lectura` \| `escritura` | Cuándo se calcula |
| `sobreescribible` | `nunca` \| lista de roles | Quién puede forzar un valor manual |
| `cálculo` | descripción en lenguaje de negocio | Cómo se obtiene el valor |

- `momento: escritura` → se calcula antes de persistir y se guarda; úsalo cuando el valor debe quedar tal como estaba en ese instante aunque después cambien sus datos de origen.
- `momento: lectura` → se deriva en memoria en cada lectura, sin persistirse; úsalo cuando debe reflejar siempre el estado actual de sus datos de origen.

**Convención global:** un valor enviado por el cliente para un campo calculado se ignora, salvo que el rol del usuario esté en `sobreescribible`.

**Ejemplo:**

- CC-Pedido-001 — total
  - momento: escritura
  - sobreescribible: nunca
  - cálculo: suma de (cantidad × precio_unitario) de todas las líneas
- CC-Pedido-002 — descuento_especial
  - momento: escritura
  - sobreescribible: [ADMINISTRADOR]
  - cálculo: 0 por defecto; el administrador puede indicar un valor distinto

## Acción: `<NombreAcción>`

Un encabezado `## Acción: <Nombre>` por cada acción (Crear, Modificar, Emitir, Rechazar, …) que tenga algo que declarar. Dentro, en este orden, `**Input AllowProperties:**`, `**Validaciones:**` y `**Reglas de negocio:**` (omite la que no aplique). Cada validación o regla lleva una viñeta y sus atributos como **sub-viñetas** (`key: valor`).

**Cuándo existe una acción:** cuándo se declaran Crear, Modificar y las demás → «Input AllowProperties».

### Input AllowProperties

**Qué es:** la lista de propiedades que la interfaz puede enviar al servidor en esa acción, en una línea `**Input AllowProperties:** <propiedades>` o `(ninguna — <motivo>)`.
Lo que no esté en la lista se ignora: calculados, estado, auditoría e inmutables solo los fija el servidor.

**Reglas de redacción:**

- **Crear (alta)** y **Modificar** llevan su línea **SIEMPRE**, aunque sea `(ninguna — <motivo>)`. **CRITICAL**: no omitir ninguna de las dos.
- El resto de acciones la lleva **solo si recibe datos** del formulario; una acción sin datos (p. ej. Emitir) **MUST NOT** incluir la línea.
- Un campo **inmutable** va en **Crear** pero **MUST NOT** ir en **Modificar**; un `CC` con `sobreescribible: nunca` **MUST NOT** ir en ninguna acción.
- Las propiedades listadas **MUST** existir en «Campos» o «Campos calculados».
- Nombres funcionales de propiedad, no tipos ni atributos técnicos.
- **MUST NOT** usar `todas`: la lista es siempre cerrada.
- **CRITICAL — referencia al padre en un alta dentro de un formulario hijo maestro-detalle.** Si la entidad se da de alta **dentro del formulario de su padre** (panel maestro-detalle → «Una pantalla casi siempre tiene varias vistas»), la **referencia al padre SÍ va en `AllowProperties` de Crear**: la interfaz la rellena y la envía, porque el servidor no puede deducir el padre.
  Como es un dato que dicta el cliente, **MUST** acompañarse **siempre** de:
  - una **regla de UI** que fije esa referencia desde el padre (→ «Reglas de UI»);
  - una **validación** que compruebe el padre recibido (→ «Validaciones»).

  La regla de UI **no es la defensa**; la defensa es la validación.

### Validaciones

**Qué son:** comprobaciones bloqueantes de una acción concreta. Si fallan, la acción se cancela y nada cambia.

**REQUIRED — identificación:** recorre `catalogos/catalogo-validaciones.md` (campo propio, entre campos del mismo registro, entre registros, de negocio); sus columnas de mensaje guían el `mensaje`.

**CRITICAL — empieza SIEMPRE por la obligatoriedad, campo a campo** → `catalogos/catalogo-validaciones.md` §"REQUIRED — empieza por la obligatoriedad"; **MUST NOT** darla por sobreentendida (`RES-` o `VAL-` → «Campos»).

**REQUIRED — referencia al padre recibida del cliente:** si la referencia al padre está en `AllowProperties` de Crear (regla anterior), declara validaciones de que **está indicado**, de que el usuario **tiene permiso sobre él** (su centro o su alcance) y de que el **estado del padre admite** la operación. Sin ellas, un cliente manipulado podría apuntar a un padre ajeno o cerrado.

**REQUIRED — reflejo en la UI del hijo maestro-detalle** → «Reglas de UI» (reflejar como `RUI-` las validaciones factibles en el cliente).

**El texto es la aserción; `condición` es la guardia.** El texto es *lo que debe cumplirse*; `condición` es *cuándo* se evalúa. Si la guardia repite el texto, la validación nunca falla y sobra. Una precondición de estado pura («la solicitud está en estado PENDIENTE») va como **texto**, no como `condición`.

**Atributos opcionales:**

- `condición`: cuándo aplica la validación (un estado u otra circunstancia). Si no se cumple, no se evalúa.
- `mensaje`: el error devuelto al cliente si falla.
- `actor`: el rol que dispara la acción (las validaciones pueden diferir por actor).

### Reglas de negocio

**Qué son:** operaciones que el sistema ejecuta automáticamente tras una acción ya confirmada. No bloquean ni deciden si la acción ocurre.

**REQUIRED — identificación:** recorre `catalogos/catalogo-reglas-negocio.md` acción a acción y transición a transición.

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
- VAL-SolicitudCertificado-007 — El usuario pertenece a la secretaría del centro de la solicitud
  - actor: [SECRETARIO, VICESECRETARIO]
  - mensaje: "No tiene permisos para rechazar solicitudes"

**Reglas de negocio:**

- RN-SolicitudCertificado-005 — Enviar al alumno un correo con el motivo del rechazo
  - fase: después_de_commit
```

(`alumno solicitante`, `fecha de solicitud` y `fecha de resolución` son `CC` → nunca editables; `estado` y `documento emitido` los fija el servidor → fuera de toda línea de `AllowProperties`. `Emitir` no recibe datos → sin línea de `AllowProperties`.)

---

# El diagrama de clases — `model.puml` y `model.png`
→ `diagrama-clases.md` (cárgalo cuando crees o regeneres `model.puml`/`model.png`: spec nueva o cambio de cualquier entidad o relación): contenido, sintaxis, ejemplo y render del diagrama.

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

Siempre presente. Un árbol con las vistas y, **entre paréntesis, cómo se llega de cada vista padre a su hija** (fila o «Nuevo», panel maestro-detalle concreto, botón). La raíz es la vista de entrada. Un panel maestro-detalle es a la vez nodo (un **listado** de hijos) y panel de la vista padre.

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
- **maestro-detalle → «<vista listado hija>»** — lista los hijos y abre su formulario (→ «Estructura jerárquica de las vistas»);
- **botonera** — solo botones (enumerados igualmente en `### Botones`).

Un campo que **referencia otra entidad** es **un campo más** del panel (→ «Una pantalla casi siempre tiene varias vistas»). **Solo si** necesita una vista de selección distinta de la por defecto, anótalo entre paréntesis en lenguaje de negocio (`nivel (se elige del catálogo de niveles de grado superior)`).

`### Botones` — una por viñeta: etiqueta en negrita y, tras `—`, qué acción de negocio dispara y cuándo es visible.

- El trío estándar no se enumera (→ «Modelo CRUD de una pantalla de mantenimiento»).
- Solo se enumeran:
  - los botones de **dominio**;
  - las **desviaciones** del estándar (sin Borrar; solo lectura → sin Guardar/Borrar, reflejado también en `Modo`).
- Si solo lleva el estándar: `*(solo los botones estándar: Guardar, Cancelar, Borrar)*`.

### Subsecciones de una gráfica u otra vista no-formulario

Solo `### Propiedades` con sus **parámetros de entrada** y qué **representa** (qué datos agrega y cómo).

### Reglas de UI

**Qué son:** condiciones que cambian el aspecto o el estado de una vista según sus campos, el usuario, el registro padre o un evento. Solo afectan a lo que **ve** y puede editar el usuario — **no bloquean operaciones ni modifican el estado del sistema**.

**Cómo se asocian:** a una **vista**, no a una entidad: viven en el `### Reglas de UI` de esa vista del `screen-*.md`. ID y numeración → «Identificadores numerados».

**REQUIRED — identificación:** recorre `catalogos/catalogo-reglas-ui.md` vista a vista (campos, paneles y botones, considerando roles y estados).

**Criterio:** validación «no puedes» (bloquea) y regla de negocio «ahora hago esto» (escribe en BD o produce efectos colaterales) van en el `entity-*.md`; regla de UI «ahora ves esto» (solo cambia la vista); un valor que fija el servidor es un campo calculado (`CC-`).

**Atributos opcionales:**

- `disparador`: un evento (al crear, al cargar, al cambiar un campo concreto) o `continuo`.
- `condición`: la circunstancia, en lenguaje de negocio, que decide si se aplica; `Siempre` = sin condición.
- `actor`: el rol del usuario, cuando el efecto depende de quién mira.

**Efectos típicos** → `catalogos/catalogo-reglas-ui.md`.

**Convención de redacción:**

- Describe qué **ve** el usuario, no cómo se implementa.
- Un valor por defecto al crear es regla de UI, no de negocio (no se escribe nada hasta Guardar).
- Varios efectos sobre campos distintos → varias reglas.

**CRITICAL — fijar el padre en el alta de un formulario hijo maestro-detalle.**

- En el alta de un hijo embebido en el formulario de su padre, declara **siempre** una regla de UI que **fije la referencia al padre** con el registro desde el que se abre (valor por defecto al crear).
- Es el origen del dato que viaja en `AllowProperties` de Crear del hijo (→ «Input AllowProperties»).
- Si el hijo cuelga de varios niveles (padre, abuelo…), una regla por cada referencia que el formulario deba fijar.

**CRITICAL — reflejar como reglas de UI las validaciones factibles del alta de un hijo maestro-detalle.**

- Las validaciones del hijo (`VAL-`/`RES-` de su `entity-*.md`) **no se comprueban al confirmar el formulario del hijo, sino al guardar el padre**.
- Por eso las **factibles en el cliente** (obligatoriedad, formato, longitud, rango) **MUST** declararse **además** como reglas de UI en el formulario del hijo (marcar obligatorio, avisar del formato…).
- Toda regla espejo **MUST** tener detrás su `VAL-`/`RES-` en el `entity-*.md` del hijo.
- Las que miran otros registros (unicidad, cardinalidad, existencia) **MUST NOT** declararse como regla de UI: se quedan solo como `VAL-`/`RES-`.
- ✅ CORRECTO: el adjunto exige nombre de fichero (`RES-`) → en el formulario del adjunto, una regla de UI que lo marca obligatorio al añadirlo.
- ❌ INCORRECTO: reflejar «no puede haber dos adjuntos con el mismo nombre» como regla de UI (unicidad entre registros).

**Ejemplo** (en `screen-cursos.md`, vista con `Slug: formulario`):

- RUI-cursos-formulario-001 — El campo motivo de baja solo se muestra cuando el estado es BAJA
  - disparador: continuo
  - condición: el estado es BAJA
- RUI-cursos-formulario-002 — Al crear un curso, la fecha de inicio se propone con la fecha de hoy
  - disparador: al crear
  - condición: Siempre
- RUI-cursos-formulario-003 — El botón Publicar solo lo ve el administrador
  - disparador: al cargar
  - condición: Siempre
  - actor: [ADMINISTRADOR]

---

## Ejemplo de pantalla de varias vistas
→ `ejemplos/pantalla-varias-vistas.md` (cárgalo cuando redactes o revises un `screen-*.md` con paneles maestro-detalle): esqueleto de una pantalla de seis vistas que alternan listado y formulario.

---

# Barridos de completitud (subagentes)
→ `barridos.md` (cárgalo cuando se ejecute el barrido de completitud de la Fase 2, `../SKILL.md` §6.4, o lo lea un subagente de barrido): la tabla de barridos de esta plantilla, sus etapas y sus reglas.
