# Las vistas del tipo de expediente (`views.xml`)

**CRITICAL**: las vistas de los tipos de expediente **NO siguen `k-vistas` ni `view-rules.md`** (están excluidas): formato propio que el preprocesador de EducaFlowBuildTools (`viewProcessorTask`) convierte en vistas Axelor en el build.
Los ejemplos usan el trámite inventado `MiTramite` (`SKILL.md`).

## 1. Las dos piezas, en dos sitios distintos

1. **Un form plantilla** (Axelor normal) `exp-<Code>-Templates`: **almacén de paneles con nombre**, nunca se muestra tal cual; sus atributos (`model`, `width`, `groups`…) se heredan y sus paneles se copian a las vistas finales.
   Va en el **`views.xml` de la raíz de la versión**, uno por tipo; ahí caben también los grids y forms auxiliares de las entidades hija (§8).
2. **Un form por estado (y opcionalmente perfil)** con los tags custom `<form state=...>`, `<include-panels>` y `<footer>`, en el **`views.xml` de la carpeta de su fase**.

```xml
<!-- <vN>/views.xml -->
<form name="exp-MiTramiteV1-Templates" width="large" title="..."
      model="com.educaflow.subsystem.expedientes.db.MiTramiteV1" groups="admins,users">
    <panel name="datos-solicitud" title="Datos de la solicitud"> ... </panel>
    <panel name="justificante-upload" title="Adjuntar justificante"> ... </panel>
    ...
</form>
```

```xml
<!-- <vN>/entrada/views.xml -->
<form state="ENTRADA_DATOS" profile="CREADOR">
    <include-panels>
        -expedienteresoluble.subsanacion
        -datos-interesado
        datos-solicitud
        justificante-upload
    </include-panels>
    <footer>
        <buttons-left>
            <button name="DELETE" colSpan="3" css="btn-danger" outline="true" icon="trash" title="Borrar el expediente"
                    onClick="subsysTramitador-event-action" prompt="¿Está seguro que desea borrar el expediente?"/>
        </buttons-left>
        <buttons-right>
            <button name="GUARDAR_DATOS" colSpan="3" title="Siguiente" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>
```

## 2. Dos forms por estado y cómo elige el runtime

- En `state` va el **nombre del estado** tal cual (`TipoExpedienteInstance.xml`); la **fase la deduce el preprocesador de la carpeta** y la añade como segmento del `name` de la vista (`SKILL.md` §1.5).
- `<form state="X" profile="Y">` → `exp-<Code>-<FASE>-<X>-<PROFILE>-form` (la del perfil que tiene el turno, editable).
- `<form state="X">` → `exp-<Code>-<FASE>-<X>-form` (la genérica: todo readonly + botón `EXIT` + panel `avisoEstadoExpediente`, §6.1).
- El runtime busca primero la del perfil actuante, si no la genérica, y si no hay ninguna → excepción "No existe la vista en el expediente".
  El build no lo comprueba; los tests sí (`SKILL.md` §3.3): la genérica es obligatoria en todo estado y la del perfil en los estados con `profile` y eventos de usuario (los de `systemEvents` no cuentan).
- El esqueleto genera dos **cáscaras idénticas y vacías** por estado (`<include-panels>` sin paneles y un `<button name="">`), que es lo que caza el test Y1: tú escribes la del perfil editable y la genérica de solo lectura.
  La del perfil solo se genera si el estado declara `profile`.
- El `state` **MUST** ser un estado **de la propia fase**: los forms de un estado van en el `views.xml` de su fase; otro → el build falla diciéndolo.
- El `profile` del form es el del **actor que mira la vista**, no necesariamente el del estado (`<form state="X" profile="Y">` con `Y` distinto del `profile` de `X` es legítimo: hay listados que abren con `TRAMITADOR` estados de `CREADOR`).
  **MUST** estar en la **unión de perfiles del tipo** (los que usa algún estado del `TipoExpedienteInstance.xml`); si no, el build falla ("El perfil '…' no lo usa ningún estado de …").
- **MUST NOT** haber dos forms de la misma fase con el mismo `(state, profile)`: mismo `name` de vista, el segundo tapa al primero en silencio (test X3).

## 3. `<include-panels>`

- Cada línea es el `name` de un panel; prefijo `-` = copia con todos sus `<field>` a `readonly="true"`.
- Es incluible **cualquier elemento cuyo tag empiece por `panel`** (`panel`, `panel-related`, `panel-tabs`), hijo directo del form plantilla y con `name`.
- **CRITICAL — el prefijo `-` solo afecta a los `<field>`**: **NO desactiva los `<button>`** del panel ni hace nada sobre un **`panel-related`** (el grid de hijos sigue lo que digan sus `canNew`/`canEdit`/`canDelete`; para un maestro-detalle de solo lectura, controla esos flags en el grid del hijo, §8).
- Búsqueda — **tres escalones**, en este orden:
  1. Nombre que **empieza por `subsysExpedientes`** → SOLO el form `subsysExpedientes-system-templates-form` de `tramites/shared/system-template-views.xml` (paneles globales `subsysExpedientes-template-header-panel`, `-footer-panel`, `-notas-panel` y las action-views/forms del historial de estados).
     **MUST NOT** venir cualificado con puntos: el build falla.
  2. Nombre **punteado** `bbb.ccc.<panel>` (último segmento el panel, el resto la carpeta bajo `tramites/shared`) → el form `subsysExpedientes-common-templates-form` del `common-template-views.xml` de ESA subcarpeta (`tramites/shared/bbb/ccc/common-template-views.xml`); si no existe, el build falla.
     Hay un `common-template-views.xml` por carpeta bajo `shared` (la raíz incluida); el form plantilla local **NO participa** en los nombres punteados.
     - **MUST**: si los paneles de esa subcarpeta usan campos de una entidad base, el tipo **MUST** heredar de ella (`expedienteresoluble.*` exige `extends="ExpedienteResoluble"`); si no, pinta campos vacíos y el build no avisa.
       Cómo se organiza `shared`: `SKILL.md` §1.8.
  3. Nombre **simple** → primero el form plantilla local (`exp-<Code>-Templates`); si no está, el `common-template-views.xml` de la RAÍZ de `tramites/shared`.
     Un panel local con el mismo nombre que uno global lo **sobreescribe en silencio** (cabecera y footer incluidos).
- Por defecto se antepone la cabecera global `subsysExpedientes-template-header-panel`: "Creado por", **fase** y **estado**, fecha del último estado, a quién le toca y el botón "Ver el historial de estados" (con los registros de entrada/salida de cada estado), sin declarar nada.
  - `header="false"` en `<include-panels>` la quita.
  - **CRITICAL**: el atributo es `header`, NO `includeHeader` (se **ignora en silencio**); solo `true`/`false`.
- Un panel que no existe → el build falla ("No existe el panel con nombre:...").
- Un panel repetido en la lista se incluye una vez (gana el flag readonly de la última aparición), sin aviso.
- `<include-panels>` y `<footer>` se expanden **en cualquier punto del documento**, no solo en forms con `state`.

### 3.1 Paneles comunes de las personas

`tramites/shared/solicitanteinteresada/common-template-views.xml` trae estos paneles (nombre punteado); sus dos acciones están en `tramites/shared/system-template-views.xml`:

| Panel / acción | Qué es |
|---|---|
| `solicitanteinteresada.persona-solicitante-readonly` | Nombre, apellidos, DNI, email y teléfono de quien presenta, de solo lectura; solo se ve si `presentadoEnRepresentacion` |
| `solicitanteinteresada.persona-solicitante` | Lo mismo en un `<editor>`, para el estado en que se teclea: en papel y en representación nadie más lo rellena |
| `solicitanteinteresada.persona-interesada` | Un `<editor>` sobre `personaInteresada` con su identificación y sus datos de contacto (email, teléfono, dirección, municipio, CP) |
| `subsysExpedientes-persona-interesada-onLoad-action` | Pone de solo lectura nombre, apellidos y DNI del interesado salvo en representación o en papel |
| `subsysExpedientes-persona-solicitante-onLoad-action` | Pone de solo lectura nombre, apellidos, DNI, email y teléfono del solicitante salvo en papel |

- La acción de cada persona editable **MUST** estar en el `onLoad` del form en el que se edita (en un `<action-group>` si el form ya tenía `onLoad`).
- Qué persona nace vacía en cada modo y qué hay que pedir: `modelo.md` §2.1.

Si el tipo necesita otros datos (p. ej. el NIA), declara en su form plantilla **su propio** panel con el mismo patrón y usa la misma acción:

```xml
<panel name="datos-interesado" title="Datos del interesado" colSpan="12">
    <field name="personaInteresada" showTitle="false" colSpan="12"
           canNew="false" canSelect="false" canRemove="false">
        <editor x-show-titles="true">
            <field name="nombre" colSpan="6" required="true"/>
            <field name="nia" colSpan="6" required="true"/>
        </editor>
    </field>
    <field name="presentadoEnRepresentacion" hidden="true"/>
    <field name="presentadoEnPapel" hidden="true"/>
</panel>
```

- **CRITICAL**: Axelor pinta **siempre** de solo lectura un campo con punto (`personaInteresada.nia`): lo editable de una persona **MUST** ir dentro de un `<editor>` sobre la relación.
- **MUST NOT** poner en el mismo form un campo con punto `personaInteresada.<campo>` y un `<editor>` con ese `<campo>`: el cliente pasa al campo del editor los atributos (`hidden`, `readonly`) del campo con punto.
- **MUST NOT** usar `_parent` en un `showIf`/`readonlyIf` de un campo del editor (no se evalúa): lo que depende del expediente va en una `<action-attrs for="personaInteresada.<campo>">` del form.
- **MUST** haber como máximo **un** `<editor>` sobre `personaInteresada` por form: el panel común o el propio, no los dos.
- **MUST** poner `canSelect="false"`, `canNew="false"` y `canRemove="false"` en el campo del editor (si no, ofrece buscar, crear o quitar la `Persona`); **MUST NOT** poner `canEdit="false"` ni `canView="false"` (el editor deja de pintarse).
- **MUST** incluir `<field name="presentadoEnRepresentacion" hidden="true"/>` y `<field name="presentadoEnPapel" hidden="true"/>` **al final** del panel: las acciones de `onLoad` los evalúan y sin ellos el cliente no los recibe; al principio ocuparían su hueco en la rejilla.

### 3.2 Paneles comunes de las fases `ENTRADA` y `VERIFICACION`

Los paneles de las dos fases comunes (`SKILL.md` §1.2) se incluyen con nombre punteado desde `tramites/shared`:

- `presentadoenpapel/common-template-views.xml`: la solicitud escaneada (tabla de abajo).
- `expedienteresoluble/common-template-views.xml`: la verificación y los visores/descargas de los PDF (§9); **solo** desde un tipo con `extends="ExpedienteResoluble"` (§3).
- `firma/common-template-views.xml`: la firma de la solicitud.

**MUST** incluirlos desde ahí: **MUST NOT** redeclararlos en el form plantilla del tipo.

| Panel | Qué pinta | Campos del tipo que necesita | Se incluye |
|---|---|---|---|
| `presentadoenpapel.solicitud-escaneada-upload` | Subida del PDF de la solicitud entregada en papel (`binary-link`, solo `.pdf`) | `pdfSolicitudFirmada` | sin guion, en `PENDIENTE_DOCUMENTO_ESCANEADO` |
| `presentadoenpapel.solicitud-escaneada-readonly` | Descarga de esa solicitud escaneada; solo se ve si `presentadoEnPapel` | `pdfSolicitudFirmada` | con `-`, en el form `profile="TRAMITADOR"` de `ENTRADA_DATOS` |

- Estos paneles nombran campos que **no son de `Expediente`**: el tipo los declara con ese mismo nombre salvo que los herede → `modelo.md` §4.1 (si falta el campo, el build no falla: el panel pinta un campo vacío).
- Los tres paneles de la **verificación**:
  - `expedienteresoluble.verificacion` (**sin guion**, en `PENDIENTE_VERIFICACION`): `resultadoVerificacion` (`RadioSelect`) y, si vale `SUBSANAR`, `textoSubsanacion`.
  - `-expedienteresoluble.subsanacion` (el primero, en los forms de `ENTRADA` en los que se corrige la solicitud): lo que hay que subsanar; solo se ve mientras `textoSubsanacion` tiene valor.
  - `-expedienteresoluble.verificacion-readonly` (donde haga falta consultar la verificación hecha): `resultadoVerificacion`, `fechaVerificacion` y, si es `SUBSANAR`, `textoSubsanacion`.
  - Comparan `resultadoVerificacion=='SUBSANAR'`: el ítem del enum → `modelo.md` §4.1.
- El panel de la firma `firma.firma-solicitud` (sin guion, en `PENDIENTE_PRESENTACION`) y las acciones `exp-<Code>-…` que lo acompañan → `recetas/firma.md` §1.3.
- Qué form incluye cada panel, estado a estado: `recetas/presentacion.md`.

## 4. `<footer>`

- Se sustituye por el panel global `subsysExpedientes-template-footer-panel` (de `tramites/shared/system-template-views.xml`; pinta además los errores de validación) con tus botones dentro de `<buttons-left>`/`<buttons-right>`.
- **El `name` de cada botón es el evento que dispara**; todos usan `onClick="subsysTramitador-event-action"`.
  Solo llevan botón los eventos de `events` y los comunes: un evento de `systemEvents` **MUST NOT** tener botón (test Y1, `SKILL.md` §2.1).
  Admiten atributos Axelor normales (`title`, `colSpan`, `prompt`, `css`, `outline`, `icon`).
- **MUST**: todo botón de `<buttons-left>` y `<buttons-right>` lleva `colSpan="3"`, sea cual sea su texto (test Y4).
  - ✅ CORRECTO: `<button name="EXIT" colSpan="3" title="Salir" onClick="subsysTramitador-event-action"/>`
  - ❌ INCORRECTO: `<button name="EXIT" colSpan="2" .../>` o sin `colSpan`
- Cada lado va en su propio panel sin marco de 6 columnas: los botones de un lado no desplazan a los del otro.
- **MUST**: en cada lado solo se ve **un** botón a la vez; varios solo si sus `showIf`/`hideIf` son excluyentes (`showIf="situacionFirma=='SIN_CERTIFICADO'"` y `showIf="firmaEnServidor"`).
- No escribas `colOffset` en los botones de la derecha: se les asigna siempre `6 − colSpan` (alineados al margen derecho); los de la izquierda no llevan cálculo.
- `EXIT` y `DELETE` responden con `refresh-app` (recarga la aplicación entera, no navega a otra vista).
- Tras el footer de un `<form state=...>` el preprocesador añade siempre `subsysExpedientes-template-notas-panel` (las notas `Expediente.notas` y el botón «Añadir nota»); no se declara ni se incluye, y se oculta él mismo al creador (salvo en papel).
  - El `<footer>` de un form que no es de estado (entidad hija, §8) no lo lleva.
  - Desde un `trigger*` una nota se añade con `ExpedienteNotasUtil.addNote(expediente, mensaje)` (`subsystem/expedientes/util`): es para lo que se dicen quienes tramitan; lo que deba ver el creador va en un campo propio del tipo.

Las dos únicas acciones del motor que usa un `views.xml`:

| Acción | Se usa en |
|---|---|
| `subsysTramitador-event-action` | el `onClick` de **todos** los botones del footer |
| `subsysTramitador-validate-on-save-child-action` | el `onValidate` del form de una entidad hija (§8) |

## 5. Herencia y des-herencia de atributos

- Los forms de estado heredan los atributos del form plantilla; un atributo con valor **en blanco** lo **elimina** (`width=""` quita el `width="large"` heredado).
- Título por defecto: el `code` humanizado (separa el camelCase, capitaliza la primera palabra, el resto en minúsculas conservando siglas: `MiTramiteV1` → "Mi tramite v1").

## 6. Contenido Axelor adicional

Un form de estado puede llevar paneles Axelor normales fuera de `<include-panels>`, entre `</include-panels>` y `<footer>`.
Caso típico: un `<panel showFrame="false">` con un único `<help variant="info">`: en el form del perfil que actúa, instrucciones de lo que tiene que hacer (nombre libre); en el form de solo `EXIT`, el panel `avisoEstadoExpediente` (§6.1).

### 6.1 Panel `avisoEstadoExpediente`: obligatorio en todo form de solo `EXIT`

- **MUST** llevar `<panel name="avisoEstadoExpediente" colSpan="12" showFrame="false">` con un único `<help variant="info">`, entre `</include-panels>` y `<footer>`.
  Aplica a todo form cuyo único botón es `EXIT`: los genéricos y también los de perfil.
- El texto **MUST** decir **qué está pendiente y de quién** ("La solicitud está pendiente de que la secretaría del centro la verifique", "La resolución está pendiente de la firma del director").
  **MUST NOT** repetir el nombre de la fase o del estado: ya los pinta la cabecera (§3).
- En un estado final dice que el expediente está cerrado y con qué resultado ("El expediente está cerrado: la anulación ha sido aceptada").
- El `name` es siempre `avisoEstadoExpediente` (un panel dentro de un `<form state=...>` es local a esa vista, no colisiona); no va en el form plantilla ni por `<include-panels>`: el texto es distinto en cada estado.

✅ Correcto:

```xml
<form state="PENDIENTE_VERIFICACION">
    <include-panels>
        -datos-solicitud-readonly
        -expedienteresoluble.ver-pdfJustificanteRegistroEntrada
    </include-panels>

    <panel name="avisoEstadoExpediente" colSpan="12" showFrame="false">
        <help variant="info" colSpan="12">La solicitud está pendiente de que la secretaría del centro la verifique</help>
    </panel>

    <footer>
        <buttons-left/>
        <buttons-right>
            <button name="EXIT" colSpan="3" title="Salir" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>
```

❌ Incorrecto: el mismo form sin el panel (el usuario no sabe qué pasa con su solicitud), con `name="avisoPendienteVerificacionGenerica"` (nombre propio en lugar del fijo), o con el texto "Estado: PENDIENTE_VERIFICACION" (repite la cabecera).

La pantalla del estado en que el usuario firma y presenta (panel `firma.firma-solicitud`, su `onLoad` y los dos botones `PRESENTAR`): `recetas/firma.md` §1.3.

Los `<field>` de la plantilla admiten los atributos Axelor normales; los que se ven en los trámites reales: `widget="RadioSelect"` con `x-direction` en los enumerados (§6.3), `showIf`/`hideIf` por valor de otro campo, `widget="binary-link"` con `x-accept=".pdf"`, `<help variant="info">` condicionales con `showIf`, y en campos de referencia `grid-view`/`form-view`/`domain`/`onChange` (las `action-record`/`action-method` propias se declaran en el `views.xml` de la fase cuyo form incluye el panel, no en el de la raíz).

### 6.2 Un campo que solo aparece en una condición necesita su `<field hidden="true"/>`

El cliente solo recibe los campos declarados como `<field>`; uno nombrado solo en un `showIf`/`hideIf`/`readonlyIf`/`requiredIf` llega `undefined` y la condición evalúa a falso **sin ningún aviso**.

- **MUST** declarar `<field name="<campo>" hidden="true"/>` en el **mismo panel** que usa el campo en una condición, si ese panel no lo pinta ya como `<field>` (cada form incluye solo algunos paneles: un panel no puede contar con que otro lo declare).
- Colócalo donde no descuadre la rejilla: un campo oculto ocupa su hueco (§3.1).

- ✅ CORRECTO:
  ```xml
  <panel name="resolucion-firmada" title="Resolución" colSpan="12">
      <field name="tipoResolucion" hidden="true" widget="RadioSelect" x-direction="horizontal"/>
      <field name="motivoRechazo" colSpan="12" readonly="true" showIf="tipoResolucion=='RECHAZAR'"/>
  </panel>
  ```
- ❌ INCORRECTO: el mismo panel sin el `<field name="tipoResolucion" hidden="true" …/>` (`motivoRechazo` no se ve nunca, tampoco cuando se rechazó).
- ❌ INCORRECTO: confiar en que `tipoResolucion` ya lo pinta el panel `resolucion` (ese panel no se incluye en los forms de los estados finales, donde va `resolucion-firmada`).

### 6.3 Campos de tipo enumerado: `RadioSelect`

La convención de `k-vistas` (`forms.md`, «Campos de tipo enumerado: `RadioSelect`») **sí** aplica a los forms de los trámites (tests W1–W3, `SKILL.md` §3.3).

- Todo `<field>` de tipo enumerado editable **MUST** llevar `widget="RadioSelect"` y `x-direction` (`horizontal` hasta 4 valores, `vertical` con 5 o más).
- Los de solo lectura quedan libres del `RadioSelect`; si lo llevan, el `x-direction` se exige igual.
  Un campo es de solo lectura si:
  - lleva `readonly="true"` él o un ancestro hasta el `<form>`;
  - o su panel se incluye en algún `<include-panels>` y **siempre** con `-`; basta una inclusión sin guion en cualquier estado (o cualquier tipo, si el panel es común) para contar como editable; un panel nunca incluido no es de solo lectura.
- Cuentan los campos del tipo y los heredados de `Expediente`, en el form plantilla, en los auxiliares y en los paneles comunes; también los ocultos (§6.2) y los de dentro de un `<editor>`.
- No cuentan los `<field>` hijos de un `panel-related`.

## 7. Paneles gemelos `-readonly` para el modo lectura

Cuando la versión de solo lectura de un panel necesita **otro layout** (otros `colSpan`, otros títulos, campos que sobran), el prefijo `-` no basta: declara en la plantilla un **panel gemelo** con sufijo `-readonly`, maquetado para lectura y con sus fields `readonly="true"`, y elige por estado cuál se incluye (`datos-solicitud` en los estados de edición, `datos-solicitud-readonly` en los de lectura).

- `-panel` → mismo layout, fields readonly. `panel-readonly` → layout propio de lectura.
- El gemelo se incluye normalmente también con `-` (`-datos-solicitud-readonly`), por si algún field no lleva el readonly explícito.

## 8. Maestro-detalle: entidades hija

Para las entidades hija (one-to-many del expediente) del `domains.xml`:

1. En el form plantilla, un `<panel-related name="..." field="<campo one-to-many>" grid-view="..." form-view="..."/>` con nombre, incluible por estado como cualquier panel (nunca queda readonly por el prefijo `-`, §3).
2. El grid y el form del hijo van en el `views.xml` de la **raíz de la versión** (son de todo el tipo) como vistas Axelor normales, convención `exp-<Code>-<EntidadHija>-grid` / `-form`.
3. El form del hijo puede usar `<include-panels header="false">` (sin cabecera de expediente) y **`<footer/>` vacío**: los hijos no disparan eventos.
4. Validación del hijo al confirmar su popup: `onValidate="subsysTramitador-validate-on-save-child-action"` en el form del hijo: aplica las reglas anidadas que el validador del estado actual declara sobre el campo one-to-many.
5. Varios form-view del mismo hijo (p. ej. edición y lectura): un `panel-related` con nombre distinto por combinación, y cada estado incluye el suyo.

## 9. Patrón: visor de PDF embebido

Los seis PDF de `ExpedienteResoluble` (`pdfSolicitud`, `pdfSolicitudFirmada`, `pdfJustificanteRegistroEntrada`, `pdfResolucion`, `pdfResolucionFirmada`, `pdfResolucionFirmadaRegistroSalida`) **ya tienen paneles comunes** en `tramites/shared/expedienteresoluble/common-template-views.xml`, dos por PDF, que se incluyen con nombre punteado (§3) y con `-`:

- `expedienteresoluble.ver-<pdf>`: el visor embebido y su `fechaHora<Pdf>`.
- `expedienteresoluble.descargar-<pdf>`: el enlace de descarga (`binary-link`) y su `fechaHora<Pdf>`.
- **MUST NOT** redeclarar en el form plantilla un visor o una descarga de esos seis PDF: se incluye el común.
- Solo los puede incluir un tipo con `extends="ExpedienteResoluble"` (§3); un tipo que extienda de `Expediente` declara sus `pdf*` y sus visores con el patrón de abajo.

- ✅ CORRECTO: `-expedienteresoluble.ver-pdfSolicitudFirmada`
- ❌ INCORRECTO: `-pdfSolicitudFirmada` (ese panel ya no existe: el build falla)

Para un PDF **propio** del tipo, un panel por PDF con un field *dummy* cuyo `<viewer>` pinta un iframe al download inline:

- El `name` del dummy no existe en la entidad; el campo real va en el `depends` del viewer; nombre que diga qué muestra (`visorResolucion`), distinto en cada panel.
- El `title` del panel dice qué documento es, no «Documento» en todos.
- Para descargar sin visor basta el propio campo con `widget="binary-link"`.

```xml
<panel name="pdfResolucion" title="Resolución">
    <field name="visorResolucion" showTitle="false" readonly="true" colSpan="12">
        <viewer depends="pdfResolucion"><![CDATA[
            <>
            <Box as="iframe" height="900" border="0" src={`ws/rest/com.axelor.meta.db.MetaFile/${pdfResolucion.id}/content/download?inline=true&name=${pdfResolucion.fileName}`} ></Box>
            </>
        ]]></viewer>
    </field>
</panel>
```

## 10. Comprobaciones del build y trampas

- **MUST** haber exactamente un form plantilla que case con `exp-<Code>-Templates` en el `views.xml` de la raíz de la versión: dos o más → error claro; **cero** → error al preprocesar el `views.xml` de cualquier fase.
  El patrón se evalúa como substring y el `<Code>` no puede llevar guiones ni underscores.
- El `<Code>` de ese form plantilla **MUST** ser el del **propio tipo**: es lo que caza el `<Code>` sin actualizar al duplicar una versión (`recetas/versionado.md`), que si no seguiría casando y compilando.
- El `profile` de cualquier `<form>` se valida contra la unión de perfiles del tipo, **no** contra el `profile` del estado del form (§2).
- La carpeta de un `views.xml` con `<form state=...>` **MUST** corresponder a una fase declarada en el `TipoExpedienteInstance.xml` (nombre en minúsculas); si no, el build dice qué fases hay (§2).
- Un `views.xml` con `<form state=...>` **MUST NOT** estar en la raíz de la versión: ahí solo va el form plantilla.
- **CRITICAL — un `<object-views>` sin ningún elemento hijo tumba el arranque** y el build **no lo detecta**: la aplicación arranca sin vistas, sin menús y sin data-init ("The content of element 'object-views' is not complete").
  Los comentarios no cuentan como contenido: si una fase se queda sin forms, borra su `views.xml`.

## 11. Anti-patrones

- **MUST NOT** aplicar aquí las reglas VAR de `view-rules.md` ni los tests de vistas: este formato está excluido.
- **MUST NOT** duplicar el form plantilla en las carpetas de fase: es uno solo, en la raíz de la versión.
- **MUST NOT** confiar en `readonly`/`showIf` como seguridad → `validator.md` §"Anti-patrones" (`k-secure-coding`).
- **MUST NOT** nombrar un panel local igual que uno global salvo que quieras sobreescribirlo a propósito; nunca los de las fases comunes (§3.2).
- **MUST NOT** incluir un panel de una subcarpeta de `shared` cuyos campos sean de una entidad base de la que el tipo no hereda (§3): pinta campos vacíos y el build no avisa.
