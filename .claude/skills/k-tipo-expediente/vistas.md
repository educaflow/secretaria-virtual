# Las vistas del tipo de expediente (`views.xml`)

**CRITICAL**: las vistas de los tipos de expediente **NO siguen `k-vistas` ni `view-rules.md`** (están excluidas, tampoco sus tests): formato propio que el preprocesador de EducaFlowBuildTools (`viewProcessorTask`) convierte en vistas Axelor en el build (fuente de verdad: `../EducaFlowBuildTools/src/main/java/com/educaflow/common/buildtools/viewprocessor/`, sobre todo `ViewFilePreprocesor.java` y `PanelFinder.java`; léelo en tiempo real).
Los ejemplos usan el trámite inventado `MiTramite` (`SKILL.md`).

## Índice

§1 Form plantilla y forms de estado · §2 Dos forms por estado · §3 `<include-panels>` (§3.1 personas, §3.2 fases comunes) · §4 `<footer>` · §5 Herencia de atributos · §6 Contenido Axelor adicional (§6.1 `avisoEstadoExpediente`, §6.2 campos ocultos, §6.3 `RadioSelect`) · §7 Gemelos `-readonly` · §8 Maestro-detalle · §9 Visor de PDF · §10 Comprobaciones del build · §11 Anti-patrones.

## 1. Las dos piezas, en dos sitios distintos

1. **Un form plantilla** (Axelor normal) `exp-<Code>-Templates`: **almacén de paneles con nombre**, nunca se muestra tal cual; sus atributos (`model`, `width`, `groups`…) se heredan y sus paneles se copian a las vistas finales.
   Va en el **`views.xml` de la raíz de la versión** (**LIMIT**: 1 por tipo; **MUST NOT** duplicarlo en las carpetas de fase).
2. **Un form por estado (y opcionalmente perfil)** con los tags custom `<form state=...>`, `<include-panels>` y `<footer>`, en el **`views.xml` de la carpeta de su fase** (**MUST NOT** en la raíz de la versión).

```xml
<!-- <vN>/views.xml -->
<form name="exp-MiTramiteV1-Templates" width="large" title="..." model="com.educaflow.subsystem.expedientes.db.MiTramiteV1" groups="admins,users">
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
            <button name="DELETE" colSpan="3" css="btn-danger" outline="true" icon="trash" title="Borrar el expediente" onClick="subsysTramitador-event-action" prompt="¿Está seguro que desea borrar el expediente?"/>
        </buttons-left>
        <buttons-right>
            <button name="GUARDAR_DATOS" colSpan="2" title="Siguiente" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>
```

## 2. Dos forms por estado y cómo elige el runtime

- En `state` va el **nombre del estado** tal cual; la fase sale de la carpeta y entra en el `name` de la vista (`SKILL.md` §1.5).
- `<form state="X" profile="Y">` → `exp-<Code>-<FASE>-<X>-<PROFILE>-form` (la del perfil que tiene el turno, editable).
- `<form state="X">` → `exp-<Code>-<FASE>-<X>-form` (la genérica: todo readonly + botón `EXIT` + `avisoEstadoExpediente`, §6.1).
- El runtime usa la del perfil actuante, si no la genérica; sin ninguna → excepción "No existe la vista en el expediente".
  El build no lo comprueba; los tests sí (`tests.md`): la genérica es obligatoria en todo estado y la del perfil en los estados con `profile` y eventos de usuario (los de `systemEvents` no cuentan).
- El esqueleto genera dos **cáscaras idénticas y vacías** por estado (`<include-panels>` vacío y `<button name="">`, que caza el test Y1): escribes la del perfil editable y la genérica de solo lectura.
  La del perfil solo se genera si el estado declara `profile`.
- El `state` **MUST** ser un estado **de la propia fase**; otro → el build falla.
- El `profile` del form es el del **actor que mira la vista**, no necesariamente el del estado (`Y` distinto del `profile` de `X` es legítimo: hay listados que abren con `TRAMITADOR` estados de `CREADOR`).
  **MUST** estar en la **unión de perfiles del tipo**; si no, el build falla ("El perfil '…' no lo usa ningún estado de …").
- **MUST NOT** haber dos forms de la misma fase con el mismo `(state, profile)`: el segundo tapa al primero en silencio (test X3).

## 3. `<include-panels>`

- Cada línea es el `name` de un panel; prefijo `-` = copia con todos sus `<field>` a `readonly="true"`.
- Es incluible **cualquier elemento cuyo tag empiece por `panel`** (`panel`, `panel-related`, `panel-tabs`), hijo directo del form plantilla y con `name`.
- **CRITICAL — el prefijo `-` solo afecta a los `<field>`**: **NO desactiva los `<button>`** ni afecta a un **`panel-related`** (para un maestro-detalle de solo lectura, controla `canNew`/`canEdit`/`canDelete` en el grid del hijo, §8).
- Búsqueda — **tres escalones**, en este orden:
  1. Nombre que **empieza por `subsysExpedientes`** → SOLO el form `subsysExpedientes-system-templates-form` de `tramites/shared/system-template-views.xml` (cabecera, footer, notas, historial de estados).
     **MUST NOT** venir cualificado con puntos: el build falla.
  2. Nombre **punteado** `bbb.ccc.<panel>` → el form `subsysExpedientes-common-templates-form` de `tramites/shared/bbb/ccc/common-template-views.xml`; si no existe, el build falla.
     Hay un `common-template-views.xml` por carpeta bajo `shared` (la raíz incluida); el form plantilla local **NO participa** en los nombres punteados.
     - **MUST**: si los paneles de esa subcarpeta usan campos de una entidad base, el tipo **MUST** heredar de ella (`expedienteresoluble.*` exige `extends="ExpedienteResoluble"`); si no, pinta campos vacíos y el build no avisa.
       Cómo se organiza `shared`: `SKILL.md` §1.8.
  3. Nombre **simple** → primero el form plantilla local; si no está, el `common-template-views.xml` de la RAÍZ de `tramites/shared`.
     Un panel local con el mismo nombre que uno del `common-template-views.xml` de la raíz lo **sobreescribe en silencio**: **MUST NOT** hacerlo salvo a propósito (los `subsysExpedientes*` y los punteados, como los de las fases comunes, no se pueden sobreescribir).
- Por defecto se antepone la cabecera global `subsysExpedientes-template-header-panel` (fase, estado, a quién le toca, historial), sin declarar nada.
  - `header="false"` en `<include-panels>` la quita.
  - **CRITICAL**: el atributo es `header`, NO `includeHeader` (se **ignora en silencio**); solo `true`/`false`.
- Un panel que no existe → el build falla ("No existe el panel con nombre:...").
- Un panel repetido en la lista se incluye una vez (gana el flag readonly de la última aparición), sin aviso.
- `<include-panels>` y `<footer>` se expanden **en cualquier punto del documento**, no solo en forms con `state`.

### 3.1 Paneles comunes de las personas

→ `vistas-personas.md` (cárgalo cuando el form incluya o declare paneles de la persona solicitante o interesada).

### 3.2 Paneles comunes de las fases `ENTRADA` y `VERIFICACION`

→ `vistas-fases-comunes.md` (cárgalo cuando escribas los forms de `entrada/` o de `verificacion/`).

## 4. `<footer>`

- Se sustituye por el panel global `subsysExpedientes-template-footer-panel` (pinta los errores de validación) con tus botones dentro de `<buttons-left>`/`<buttons-right>`.
- **El `name` de cada botón es el evento que dispara**; todos usan `onClick="subsysTramitador-event-action"` (test Y3).
  Solo llevan botón los eventos de `events` del estado y los comunes: un evento de `systemEvents` **MUST NOT** tenerlo (test Y1).
  Cada evento de `events` **MUST** tener botón en alguno de los forms del estado (test Y2); a los de `systemEvents` no se les exige.
  Admiten atributos Axelor normales (`title`, `colSpan`, `prompt`, `css`, `outline`, `icon`).
- **MUST**: el `colSpan` de todo botón de `<buttons-left>` y `<buttons-right>` sale de su `title` en castellano sin el sufijo `__!!` (test Y4):
  `colSpan="2"` si tiene ≤ 15 caracteres; `colSpan="3"` si tiene más.
  - ✅ CORRECTO: `<button name="EXIT" colSpan="2" title="Salir" .../>` (5 caracteres) y `<button name="PRESENTAR" colSpan="3" title="Presentar la solicitud" .../>` (22)
  - ❌ INCORRECTO: `<button name="EXIT" colSpan="3" title="Salir" .../>`, `colSpan="2"` con `title="Borrar el expediente"` (20) o sin `colSpan` (falla el test Y4)
  - Al cambiar el `title` de un botón, revisa su `colSpan`.
- Cada lado es un panel sin marco de 6 columnas: un lado no desplaza al otro.
- **LIMIT**: 1 botón visible a la vez en cada lado (**MUST**); varios solo si sus `showIf`/`hideIf` son excluyentes (`showIf="situacionFirma=='SIN_CERTIFICADO'"` y `showIf="firmaEnServidor"`).
- No escribas `colOffset` en los botones de la derecha (se asigna `6 − colSpan`); los de la izquierda no llevan cálculo.
- `EXIT` y `DELETE` responden con `refresh-app`.
- Tras el footer de un `<form state=...>` se añade siempre `subsysExpedientes-template-notas-panel`: no se declara ni se incluye (se oculta al creador salvo en papel).
  - El `<footer>` de un form que no es de estado (entidad hija, §8) no lo lleva.
  - Desde un `trigger*` una nota se añade con `ExpedienteNotasUtil.addNote(expediente, mensaje)` (`subsystem/expedientes/util`): es para quienes tramitan; lo que deba ver el creador va en un campo propio del tipo.

Las dos únicas acciones del motor que usa un `views.xml` (declaradas en `subsystem/tramitador/controller/actions-tramitador.xml`, léelo en tiempo real):

| Acción | Se usa en |
|---|---|
| `subsysTramitador-event-action` | el `onClick` de **todos** los botones del footer |
| `subsysTramitador-validate-on-save-child-action` | el `onValidate` del form de una entidad hija (§8) |

## 5. Herencia y des-herencia de atributos

- Los forms de estado heredan los atributos del form plantilla; un atributo con valor **en blanco** lo **elimina** (`width=""` quita el `width="large"` heredado).
- Título por defecto: el `code` humanizado (`MiTramiteV1` → "Mi tramite v1").

## 6. Contenido Axelor adicional

Un form de estado puede llevar paneles Axelor normales entre `</include-panels>` y `<footer>`.
Caso típico: un `<panel showFrame="false">` con un único `<help variant="info">`: instrucciones en el form del perfil que actúa (nombre libre); `avisoEstadoExpediente` en el de solo `EXIT` (§6.1).

La pantalla del estado en que el usuario firma y presenta (panel `firma.firma-solicitud`, su `onLoad` y los dos botones `PRESENTAR`): `recetas/firma-usuario.md` §1.3.

Los `<field>` de la plantilla admiten los atributos Axelor normales (enumerados: §6.3).
Las `action-record`/`action-method` propias se declaran en el `views.xml` de la fase cuyo form incluye el panel, no en el de la raíz: así copiar la fase se las lleva junto a su botón.

### 6.1 Panel `avisoEstadoExpediente`: obligatorio en todo form de solo `EXIT`

- **MUST** llevar `<panel name="avisoEstadoExpediente" colSpan="12" showFrame="false">` entre `</include-panels>` y `<footer>`, en todo form cuyo único botón es `EXIT` (genéricos y de perfil).
- **LIMIT**: exactamente 1 `<help variant="info">` en el panel (**MUST**).
- El texto **MUST** decir **qué está pendiente y de quién** ("La resolución está pendiente de la firma del director").
  **MUST NOT** repetir el nombre de la fase o del estado: ya los pinta la cabecera (§3).
- En un estado final dice que el expediente está cerrado y con qué resultado ("El expediente está cerrado: la anulación ha sido aceptada").
- El `name` es siempre `avisoEstadoExpediente`; no va en el form plantilla ni por `<include-panels>` (el texto es distinto en cada estado).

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
            <button name="EXIT" colSpan="2" title="Salir" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>
```

❌ Incorrecto: el texto "Estado: PENDIENTE_VERIFICACION" (repite la cabecera y no dice qué está pendiente ni de quién).

### 6.2 Un campo que solo aparece en una condición necesita su `<field hidden="true"/>`

- **MUST** declarar `<field name="<campo>" hidden="true"/>` en **algún panel del form** que nombre el campo en un `showIf`/`hideIf`/`readonlyIf`/`requiredIf`, si ningún panel de ese form lo pinta ya: sin él llega `undefined` y la condición evalúa a falso **sin aviso**.
- Colócalo donde no descuadre la rejilla: un campo oculto ocupa su hueco.

- ✅ CORRECTO:
  ```xml
  <panel name="resolucion-firmada" title="Resolución" colSpan="12">
      <field name="tipoResolucion" hidden="true" widget="RadioSelect" x-direction="horizontal"/>
      <field name="motivoRechazo" colSpan="12" readonly="true" showIf="tipoResolucion=='RECHAZAR'"/>
  </panel>
  ```
- ❌ INCORRECTO: confiar en que `tipoResolucion` ya lo pinta el panel `resolucion` (no se incluye en los forms de los estados finales).

### 6.3 Campos de tipo enumerado: `RadioSelect`

La convención de `k-vistas` (`forms.md`, «Campos de tipo enumerado: `RadioSelect`») **sí** aplica a los forms de los trámites (tests W1–W3, `tests.md`).

- **MUST NOT** usar `widget="SwitchSelect"` en ningún `<field>` de un `<form>`.
- Todo `<field>` de tipo enumerado editable **MUST** llevar `widget="RadioSelect"` y `x-direction` (`horizontal` hasta 4 valores, `vertical` con 5 o más).
- Los de solo lectura quedan libres del `RadioSelect`; si lo llevan, el `x-direction` se exige igual.
  Un campo es de solo lectura si:
  - lleva `readonly="true"` él o un ancestro hasta el `<form>`;
  - o su panel se incluye en algún `<include-panels>` y **siempre** con `-`; basta una inclusión sin guion en cualquier estado (o cualquier tipo, si el panel es común) para contar como editable; un panel nunca incluido no es de solo lectura.
- Cuentan los campos del tipo y los heredados (de `Expediente` o `ExpedienteResoluble`), en el form plantilla, en los auxiliares y en los paneles comunes; también los ocultos (§6.2) y los de dentro de un `<editor>`.
- No cuentan los `<field>` hijos de un `panel-related`.

## 7. Paneles gemelos `-readonly` para el modo lectura

Si la versión de solo lectura de un panel necesita **otro layout**, declara en la plantilla un **panel gemelo** con sufijo `-readonly` y sus fields `readonly="true"`, y elige por estado cuál se incluye (`datos-solicitud` en edición, `datos-solicitud-readonly` en lectura).

- El gemelo se incluye normalmente también con `-` (`-datos-solicitud-readonly`).

## 8. Maestro-detalle: entidades hija

1. En el form plantilla, un `<panel-related name="..." field="<campo one-to-many>" grid-view="..." form-view="..."/>` con nombre, incluible por estado como cualquier panel.
2. El grid y el form del hijo van en el `views.xml` de la **raíz de la versión** como vistas Axelor normales, convención `exp-<Code>-<EntidadHija>-grid` / `-form`:
   - ✅ `exp-PruebaV1-FormacionCentroTrabajo-grid`
   - ❌ `formacionCentroTrabajo-grid` (los nombres de vista de Axelor son globales: chocaría con la del mismo hijo en otra versión o tipo)
3. El form del hijo puede usar `<include-panels header="false">` y **`<footer/>` vacío**: los hijos no disparan eventos.
4. Validación del hijo: `onValidate="subsysTramitador-validate-on-save-child-action"` en el form del hijo (aplica las reglas anidadas del validador del estado actual sobre el one-to-many).
5. Varios form-view del mismo hijo: **LIMIT**: 1 `panel-related` con nombre distinto por combinación de form-view, y cada estado incluye el suyo.

## 9. Patrón: visor de PDF embebido

→ `vistas-visor-pdf.md` (cárgalo cuando el form muestre o descargue un PDF).

## 10. Comprobaciones del build y trampas

- **LIMIT**: exactamente 1 form plantilla (**MUST**) que case con `exp-<Code>-Templates` en el `views.xml` de la raíz de la versión: dos o más → error; **cero** → error al preprocesar cualquier fase.
  El `<Code>` no puede llevar guiones ni underscores.
  - ✅ CORRECTO: `exp-MiTramiteV1-Templates`
  - ❌ INCORRECTO: `exp-Mi_Tramite-V1-Templates` (lleva guiones o underscores en el `<Code>`)
- El `<Code>` de ese form plantilla **MUST** ser el del **propio tipo** (caza el `<Code>` sin actualizar al duplicar una versión, `recetas/versionado.md`).
- La carpeta de un `views.xml` con `<form state=...>` **MUST** corresponder a una fase declarada (nombre en minúsculas); si no, el build dice qué fases hay.
- **CRITICAL — un `<object-views>` sin ningún elemento hijo tumba el arranque** y el build **no lo detecta**; los comentarios no cuentan (el `views.xml` de una fase nunca se queda sin forms: cada estado tiene el suyo, §2).

## 11. Anti-patrones

- **MUST NOT** confiar en `readonly`/`showIf` como seguridad → `validator.md` §"Anti-patrones" (`k-secure-coding`).
- Los demás, en su sitio: formato excluido de `view-rules.md` (cabecera), plantilla duplicada (§1), panel local con el nombre de uno de la raíz de `shared` y panel de entidad base no heredada (§3).
