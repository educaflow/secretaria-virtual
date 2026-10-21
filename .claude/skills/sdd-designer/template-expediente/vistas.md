# Parte del diseño — las vistas de un tipo de expediente

Define el formato de las vistas de un tipo de expediente y las reglas que el diseño MUST cumplir al materializarlas: el `views.xml` de la raíz de la versión (§2), el de cada fase (§3), las reglas duras verificadas por test (§4), los patrones reutilizables (§5, §6), la materialización en `design/` (§7) y el checklist (§8).

Lo lee, según su rol: el **diseñador** (aplica §1–§7 y pasa §8), el **juez** y el **enriquecedor** (criterios sobre vistas al comparar), el **verificador** (reaplica §4 y §8), el **corrector** (ajusta cada corrección a la regla incumplida) y los roles de tests (qué botón dispara cada evento).

> **REQUIRED — coherencia con `k-tipo-expediente`.** Este fichero resume reglas cuya fuente de verdad es ese skill: si se cambia algo aquí o allí, **MUST** mantenerse sincronizados.

---

## 0. REGLA DE GENERALIDAD

**CRITICAL.** → `README.md` §0: placeholders de `design-contract.md` §0.1, ninguna regla para un número fijo de fases/estados/eventos/paneles/perfiles, y todo ejemplo en un bloque `> **Ejemplo** (ilustrativo, NO normativo):`.

---

## 1. Estas vistas NO siguen las reglas generales de vistas del proyecto

**CRITICAL.** Las vistas de un tipo de expediente van en un formato propio **preprocesado** (`<form state=…>`, `<include-panels>`, `<footer>`), que no es XML Axelor válido por sí solo: el `viewProcessorTask` las convierte en vistas Axelor estándar en `build/resources/main/views`.

- **MUST NOT** aplicarse `k-vistas` ni las reglas `VAR-` de `agent_docs/view-rules.md`: estas vistas están excluidas de ambos.
- **MUST NOT** aplicarse los tests de `com.educaflow.views`.
- **MUST NOT** usarse `buttons-panel` / `btnSave` / `btnDelete` / `remote-validation*` / PI `sv-*`: aquí los botones **son eventos** y el guardado y la validación los conduce el `Tramitador`.
- Aplican las reglas de §4, verificadas por los tests a mano de `src/test/java/com/educaflow/tiposexpedientes/`.
- Única pieza de `k-vistas` que SÍ aplica: el ASCII Layout de `forms.md` sobre los paneles → §2.7.

Las vistas se escriben en **dos sitios**:

| Fichero | Qué contiene |
|---|---|
| `<vN>/views.xml` (raíz de la versión) | **Un** form plantilla `exp-<Entidad>-Templates`: el almacén de paneles con nombre. Más los grids y forms auxiliares de las entidades hija |
| `<vN>/<fase>/views.xml` (una por fase) | Los `<form state=… profile=…>` de los estados **de esa fase**, con sus `<include-panels>` y su `<footer>`. Más las `<action-method>` propias de esa fase |

**MUST NOT** duplicarse el form plantilla en las carpetas de fase; **MUST NOT** ponerse un `<form state=…>` en la raíz de la versión; **MUST NOT** aparecer en un `views.xml` de fase un `<form>` sin `state` ni el form plantilla.

---

## 2. El `views.xml` de la raíz de la versión — el almacén de paneles

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<object-views xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
              xmlns="http://axelor.com/xml/ns/object-views"
              xsi:schemaLocation="http://axelor.com/xml/ns/object-views https://axelor.com/xml/ns/object-views/object-views_8.1.xsd">

    <form name="exp-<Entidad>-Templates" width="large" title="<título del tipo>"
          model="com.educaflow.subsystem.expedientes.db.<Entidad>" groups="admins,users">

        <panel name="<panel>" title="…"> … </panel>
        <panel name="<panel>-readonly" title="…"> … </panel>
        …
    </form>
</object-views>
```

### 2.1 El form plantilla

- **MUST** llamarse exactamente `exp-<Entidad>-Templates`, con `<Entidad>` = `<Code><VN>` (el que interpola `PhaseEventManager.getViewName`).
- **MUST** haber exactamente uno en el `views.xml` de la raíz (dos → error de build; cero → error al preprocesar cualquier fase).
- El `<Entidad>` **MUST** ser el del **propio** tipo (caza el code sin actualizar al duplicar una versión).
- Nunca se muestra tal cual: es un almacén de paneles con nombre.
- El `<Code>` **MUST NOT** llevar guiones ni underscores (el patrón del nombre se evalúa como substring).

### 2.2 Atributos heredados

Los forms de estado heredan `model`, `width`, `groups` y `title` del form plantilla.
Un atributo declarado en blanco lo elimina (`width=""` quita el `width="large"` heredado).
Título por defecto: el `<Entidad>` humanizado.

### 2.3 Regla del almacén (CRITICAL)

**El form plantilla MUST contener TODOS los paneles que CUALQUIER fase incluya**: vive en la raíz porque los paneles se comparten entre fases.

- Todo panel incluible **MUST** tener `name` y ser **hijo directo** del form plantilla.
- Es incluible cualquier tag que empiece por `panel` (`panel`, `panel-related`, `panel-tabs`).
- Panel referenciado desde `<include-panels>` que no existe → el build falla (`"No existe el panel con nombre:…"`).
- Búsqueda del panel, tres escalones en este orden:
  1. Nombre que empieza por `subsysExpedientes` → solo el form `subsysExpedientes-system-templates-form` de `tramites/shared/system-template-views.xml` (paneles globales: cabecera, footer, notas, historial). **MUST NOT** venir cualificado con puntos: el build falla.
  2. Nombre punteado `<carpeta>.….<panel>` → el form `subsysExpedientes-common-templates-form` del `common-template-views.xml` de ESA carpeta bajo `tramites/shared/` (hay uno por carpeta, la raíz incluida); el form plantilla local no participa.
     **MUST**: si esos paneles usan campos de una entidad base, la entidad del diseño **MUST** heredar de ella; si no, el panel pinta campos vacíos sin que falle el build (`k-tipo-expediente/SKILL.md` §1.8).
  3. Nombre simple → primero el form plantilla del propio tipo; si no, el `common-template-views.xml` de la raíz de `tramites/shared/`. **MUST NOT** nombrarse un panel local igual que uno global salvo para sobrescribirlo a propósito: lo tapa en silencio.
- Un panel del almacén que ninguna fase incluye es código muerto: **MUST NOT** declararse.

### 2.4 Panel editable y panel de solo lectura

| Recurso | Cuándo usarlo |
|---|---|
| **Prefijo `-`** en el `<include-panels>` (`-<panel>`) | El layout de lectura es **el mismo** que el de edición y basta con poner los campos a `readonly`. **PREFERENTE** |
| **Panel gemelo `<panel>-readonly`** declarado aparte en la plantilla | La lectura pide **otro layout** (otros `colSpan`, otros `title`, campos que sobran). Se declara ya maquetado para lectura y con sus `<field>` a `readonly="true"` |

- Un gemelo `-readonly` se incluye normalmente también con guion (`-<panel>-readonly`), por si algún `<field>` se quedó sin `readonly`.
- **MUST NOT** declararse un gemelo `-readonly` si el prefijo `-` basta: es duplicación a mantener a mano.

### 2.5 Contenido Axelor normal dentro de los paneles

Los `<field>` admiten los atributos Axelor normales: `colSpan`, `colOffset`, `readonly`, `showTitle`, `title`, `widget` (`RadioSelect` con `x-direction` en todo campo enumerado —`horizontal` hasta 4 valores, `vertical` con 5 o más—, `binary-link` con `x-accept=".pdf"`), `showIf`/`hideIf`, y en referencias `grid-view`/`form-view`/`domain`/`onChange`; también `<help variant="info">` con `showIf`.

**CRITICAL** — `readonly`, `showIf` y `hidden` son UX, nunca defensa → `design-contract.md` §12.3.

### 2.6 Maestro-detalle (entidades hija)

Si el `domains.xml` declara entidades hija (`one-to-many` del expediente):

1. En el form plantilla, un `<panel-related name="<panel>" field="<campo one-to-many>" grid-view="…" form-view="…"/>` **con `name`**.
2. El grid y el form del hijo van en el `views.xml` de la **raíz** como vistas Axelor normales: `exp-<Entidad>-<EntidadHija>-grid` / `exp-<Entidad>-<EntidadHija>-form`.
3. El form del hijo puede usar `<include-panels header="false">` y un `<footer/>` vacío: los hijos no disparan eventos.
4. Validación al confirmar el popup del hijo: `onValidate="subsysTramitador-validate-on-save-child-action"`.
5. Varios `form-view` del mismo hijo → un `panel-related` con `name` distinto por combinación; cada estado incluye el suyo.
6. **CRITICAL** — el prefijo `-` no hace nada sobre un `panel-related`: un maestro-detalle de solo lectura **MUST** controlarse con `canNew`/`canEdit`/`canDelete` del grid del hijo.

### 2.7 Maquetación de los paneles: ASCII Layout

Antes de escribir cada `<panel>` del form plantilla (y de los forms de hijos, §2.6), el diseñador **MUST** maquetarlo con el «Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML» de `k-vistas/forms.md` (léelo antes: `.claude/skills/k-vistas/forms.md`):

1. agrupar los campos por semántica (relacionados en la misma fila);
2. dimensionar cada `colSpan` con la tabla de proporcionalidad, sin inflarlo (un código o número corto son 2–3 columnas, no 6 ni 12);
3. dibujar cada fila en la rejilla de 12 columnas (cada fila suma 12) y alinear los bordes entre filas;
4. con `showIf`, un ASCII Layout por estado; un condicional suelto va al borde de su fila con el `showIf` en el propio campo; **MUST NOT** envolverse un solo campo en un panel anidado (§huecos en el grid de `forms.md`).

Particularidades de un tipo de expediente:

- Un gemelo `<panel>-readonly` (§2.4) es otro layout: lleva su propio ASCII Layout; un panel incluido con `-` no.
- El `<footer>` queda fuera: sus botones no se maquetan (el preprocesador asigna el `colOffset`, §3.4); solo se comprueba que la suma de `colSpan` no pase de 12 (§4).
- Un `<panel-related>` ocupa su fila completa.

**MUST** incluir el ASCII Layout de los paneles no triviales en el resumen estructural del `design.md` (§7). **MUST NOT** poner `colSpan="6"`/`"12"` por defecto ni dejar campos cortos solos en una fila con hueco injustificado.

- ✅ CORRECTO: en el `design.md`, junto al resumen del form plantilla, un bloque ` ```aaa...bbbbbb ← codigo(3)+colOffset(3)+nombre(6)``` ` por panel no trivial, y el `<panel>` con `colSpan`/`colOffset` que coinciden con él.
- ❌ INCORRECTO: un panel con todos los `<field>` a `colSpan="6"` o sin `colSpan`, sin ASCII Layout, con campos cortos ocupando media fila.
- ❌ INCORRECTO: un campo condicional envuelto en un `<panel showIf=…>` propio con `colOffset` «para alinearlo» (campo solo a mitad de pantalla y fila anterior sin completar).

---

## 3. El `views.xml` de cada fase — un form por estado (y perfil)

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<object-views xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
              xmlns="http://axelor.com/xml/ns/object-views"
              xsi:schemaLocation="http://axelor.com/xml/ns/object-views https://axelor.com/xml/ns/object-views/object-views_8.1.xsd">

    <form state="<ESTADO>" profile="<PERFIL>">
        <include-panels>
            -<panel>
            <panel>
        </include-panels>
        <footer>
            <buttons-left>
                <button name="<EVENTO>" colSpan="3" title="…" onClick="subsysTramitador-event-action"/>
            </buttons-left>
            <buttons-right>
                <button name="<EVENTO>" colSpan="3" title="…" onClick="subsysTramitador-event-action"/>
            </buttons-right>
        </footer>
    </form>

    <form state="<ESTADO>">
        <include-panels>
            -<panel>
        </include-panels>
        <footer>
            <buttons-left/>
            <buttons-right>
                <button name="EXIT" colSpan="3" title="Salir" onClick="subsysTramitador-event-action"/>
            </buttons-right>
        </footer>
    </form>
</object-views>
```

### 3.1 `<form state= profile=>` y el nombre de la vista generada

| Fuente | Nombre de vista generado |
|---|---|
| `<form state="<ESTADO>" profile="<PERFIL>">` | `exp-<Entidad>-<FASE>-<ESTADO>-<PERFIL>-form` |
| `<form state="<ESTADO>">` | `exp-<Entidad>-<FASE>-<ESTADO>-form` |

- En `state` va solo el nombre del estado, tal cual está en el `TipoExpedienteInstance.xml`; **MUST NOT** meterse la fase: la añade el preprocesador desde el nombre de la carpeta.
- El `state` **MUST** ser un estado de la propia fase; si no, el build falla.
- En runtime se busca primero la vista del perfil actuante y, si no existe, la genérica; sin ninguna, excepción `"No existe la vista en el expediente…"` (de ahí X1).
- El `profile` de un form es el del actor que mira, no necesariamente el del estado; **MUST** estar en la unión de perfiles del tipo (los que usa algún estado del XML maestro) o el build falla con `"El perfil '…' no lo usa ningún estado de …"`.

### 3.2 `<include-panels>` y el prefijo `-`

- Cada línea es el `name` de un panel del form plantilla (o de los globales de `tramites/shared/`).
- Prefijo `-` = el panel se copia con todos sus `<field>` a `readonly="true"`; sin prefijo = editable.
- **CRITICAL — límites del prefijo `-`**: solo afecta a los `<field>` descendientes; NO desactiva los `<button>` del panel ni hace nada sobre un `panel-related`. **MUST NOT** confiarse en él para «desactivar» ninguno de los dos.
- Un panel repetido se incluye una vez y gana el flag readonly de la última aparición, sin aviso.
- El orden de las líneas es el orden de los paneles en la vista final.

### 3.3 La cabecera gratis y `header`

- Por defecto se antepone el panel global `subsysExpedientes-template-header-panel` ("Creado por", fase, estado, fecha y botón del historial): no hay que declarar nada.
- El texto de la fase que ve el usuario es el `title` de la `<fase>` del XML maestro (o su `name` humanizado): ese `title` no es documental.
- `header="false"` la quita (`<include-panels header="false">`); listarla explícitamente permite reconfigurarla (p.ej. en readonly).
- **CRITICAL — el atributo es `header`, NO `includeHeader`** (ignorado en silencio); solo admite `true`/`false`, otro valor → `"Valor fuera de rango"`.

### 3.4 `<footer>` y los botones

- El `<footer>` se sustituye por el panel global `subsysExpedientes-template-footer-panel`, que además pinta los errores de validación; los botones van dentro de `<buttons-left>` / `<buttons-right>`.
- **CRITICAL — el `name` de cada botón ES el evento que dispara** → §4 (Y1).
- Los botones admiten `title`, `colSpan`, `colOffset`, `prompt`, `css`, `outline`, `icon`.
- `colSpan` por defecto: el `itemSpan` del panel footer (default `1`).
- Al primer botón de `<buttons-right>` se le asigna siempre `colOffset = 12 − suma de colSpan` de todos los botones, sobrescribiendo cualquier valor manual; si la suma pasa de 12 el offset sale negativo sin aviso: la suma de los `colSpan` del footer **MUST NOT** pasar de 12.
- Todo botón de `<buttons-left>`/`<buttons-right>` **MUST** llevar `colSpan="3"` (`k-tipo-expediente/vistas.md` §4): como mucho 4 huecos por footer (una pareja `showIf="x"`/`showIf="!x"` ocupa uno). Lo comprueba el test Y4 (§4).
- Un bloque sin botones se escribe `<buttons-left/>` (vacío), no se omite.
- `EXIT` y `DELETE` responden con `refresh-app` (recargan la aplicación, no navegan): no hay que diseñar ninguna navegación tras ellos.

### 3.5 Contenido Axelor adicional en un form de estado

Un form de estado puede llevar, fuera del `<include-panels>`, paneles Axelor normales propios de ese estado (típicamente un `<panel showFrame="false">` con un `<help variant="info">`). **MUST NOT** convertirse en panel del almacén si solo lo usa ese estado.

### 3.6 Acciones globales disponibles

| Acción | Llama a | Se usa en |
|---|---|---|
| `subsysTramitador-event-action` | `TramitadorController.triggerEvent` | el `onClick` de **todos** los botones del footer |
| `subsysTramitador-validate-on-save-child-action` | `TramitadorController.validateChild` | el `onValidate` del form de una entidad hija |
| `subsysTramitador-event-view-action` | `viewExpediente` | la usan las bandejas; **MUST NOT** referenciarse desde un `views.xml` de tipo |

Las `<action-method>` propias de una fase se declaran en el `views.xml` de **esa** fase, junto a su botón (los nombres de acción son globales, y así copiar la fase se lleva todo).

---

## 4. Reglas duras (verificadas por test)

| ID | Regla |
|---|---|
| **X1** | **MUST** existir un `<form state="<ESTADO>">` **sin `profile`** por **CADA** estado de la fase. Es la red de seguridad: el perfil actuante puede ser cualquiera de los del tipo, y sin ella navegar al estado lanza `"No existe la vista en el expediente"`. Es la vista de **solo lectura**, con botón `EXIT` |
| **X2** | **MUST** existir `<form state="<ESTADO>" profile="<PERFIL>">` en **todo estado que tenga `profile` Y al menos un evento**. Sin ella, ese usuario caería en la vista genérica de solo lectura y **el expediente se quedaría atascado sin ningún error**. Es la vista **editable**, la del actor que "tiene el turno" |
| **X3** | **MUST NOT** haber dos forms de la misma fase con el mismo `(state, profile)`: producen el mismo nombre de vista y **Axelor se queda con la última**; las demás no se pintan nunca |
| **Y1** | El `name` de **todo** `<button>` del `<footer>` **MUST** ser un evento declarado en **ese** estado, o uno de los comunes (`DELETE`, `EXIT`). Un `<button name="">` — el esqueleto sin rellenar — es **violación** |
| **Y2** | **Todo** evento declarado en un `<state>` **MUST** tener un botón que lo dispare en **alguno** de los forms de ese estado (se mira la **unión** genérico + perfil, no form a form). Si no, el usuario no puede llegar a él aunque su `trigger*` exista |
| **Y3** | El `onClick` de **todo** botón del footer **MUST** incluir `subsysTramitador-event-action` |
| **Y4** | **Todo** botón del `<footer>` **MUST** llevar `colSpan="3"` (§3.4; `k-tipo-expediente/SKILL.md`, tabla de tests) |

**Exenciones**: X2 exime los estados sin `profile` y los estados sin eventos. Y2 exime los estados sin ningún form (eso ya lo reporta X1).

Reglas adicionales sin test que rompen en runtime o en build:

- `EXIT` **MUST NOT** ir en `events` pero su botón **MUST** estar en la genérica de cada estado; `DELETE` **MUST** declararse en `events`, con botón y `triggerDelete` → `design-contract.md` §5.1.
- **CRITICAL — un `<object-views>` sin ningún elemento hijo tumba el arranque y el build NO lo detecta**: el `ViewLoader` falla al arrancar con `"The content of element 'object-views' is not complete"` y la aplicación queda sin vistas, sin menús y sin data-init. Los comentarios XML no cuentan como contenido. **MUST NOT** dejarse un `views.xml` de fase vacío ni con todos sus forms comentados: o tiene al menos un elemento válido, o se omite el fichero entero.
  - En la práctica, como toda fase tiene al menos un estado y X1 exige su form genérico, el `views.xml` de toda fase declarada existe y no está vacío.
- Ningún `<form>` sin `state` ni el form plantilla en un `views.xml` de fase → §1.
- Todos los XML con raíz `object-views` **MUST** ser parseables.

- ✅ CORRECTO: un estado con `profile="<PERFIL>"` y `events="<EVENTO>"` tiene **dos** forms: el de `<PERFIL>` con los paneles editables y el botón `<EVENTO>`, y el genérico con los mismos paneles en `-` y el botón `EXIT`; un estado `closed` con `events=""` tiene **solo** el genérico, con `EXIT`.
- ❌ INCORRECTO: un estado con `events="<EVENTO>"` cuyo único form es el genérico con botón `EXIT` (X2/Y2: el evento no tiene botón, el expediente se atasca sin error).
- ❌ INCORRECTO: dejar la cáscara que genera `CreateFilesTask` con `<button name=""/>` (Y1).

---

## 5. Patrón: visor de PDF embebido

Para mostrar un campo `many-to-one` a `MetaFile` dentro de un panel: un panel con nombre por cada PDF, para incluirlo estado a estado. El `name` del campo dummy es libre (no tiene por qué existir en la entidad); el campo real va en el `depends` del `<viewer>`:

```xml
<panel name="<panel>" title="…">
    <field name="<dummy>" showTitle="false" readonly="true" colSpan="12">
        <viewer depends="<campoPdf>"><![CDATA[
            <>
            <Box as="iframe" height="900" border="0"
                 src={`ws/rest/com.axelor.meta.db.MetaFile/${<campoPdf>.id}/content/download?inline=true&name=${<campoPdf>.fileName}`}></Box>
            </>
        ]]></viewer>
    </field>
</panel>
```

- El `depends` **MUST** ser el nombre del campo `MetaFile` real de la entidad.
- La `height` del iframe se ajusta al uso: alta para el documento principal, más baja para uno de apoyo.
- El panel **MUST** ir en el form plantilla de la raíz.

---

## 6. Patrón: firma en cliente (AutoFirma) desde la vista

Es la firma del ciudadano, con su certificado, en su máquina. Se reparte en tres ficheros y no hay código de AutoFirma en el `PhaseEventManagerImpl`:

| Pieza | Fichero | Qué se escribe |
|---|---|---|
| 1. Modelo | `domains.xml` | El **par** de campos `MetaFile`: `<campoOrigen>` y `<campoDestino>` |
| 2. Vista | `views.xml` de **la fase** | Una `<action-method>` al `FirmaClienteController` + el botón encadenado con `serial:` |
| 3. Validación | `StateEventValidatorImpl.kt` | `+Required()` y `+FirmaPdf(model::get<CampoOrigen>)` sobre el campo **destino** |

La pieza 2:

```xml
<action-method name="exp-<Entidad>-<accion>-action">
    <call class="com.educaflow.tramites.shared.firma.FirmaClienteController"
          method='firmarDocumentoEnCampo(id,"<campoOrigen>","<campoDestino>","<campoFirma>")'/>
</action-method>

<button name="<EVENTO>" colSpan="3" title="…"
        onClick="serial:exp-<Entidad>-<accion>-action,subsysTramitador-event-action"/>
```

Los **4 argumentos**, en orden:

| Pos | Parámetro | Significado |
|---|---|---|
| 1 | `id` | id del expediente, del contexto de la vista. Se resuelve comprobando `CAN_READ` sobre la clase **obtenida de BD**, no la que diga el cliente. Se escribe literalmente `id` |
| 2 | `"<campoOrigen>"` | nombre del campo `MetaFile` **origen** (el PDF a firmar), entre comillas dobles |
| 3 | `"<campoDestino>"` | nombre del campo `MetaFile` **destino** donde AutoFirma deja el firmado, entre comillas dobles |
| 4 | `"<campoFirma>"` | el valor del atributo `campoFirma` del hueco de esa firma en `documentospdf/<doc>.xml` (`design-contract.md` §7), entre comillas dobles |

Reglas:

- El atributo `method` **MUST** ir entre comillas simples, porque su contenido lleva comillas dobles.
- **MUST NOT** situarse la firma con coordenadas (`firmarDocumento(…,<x>,<y>,<ancho>,<alto>,<pagina>)`): el contenido se desplaza con los datos y la firma se sale de su hueco.
- La `<action-method>` **MUST** declararse en el `views.xml` de **la fase** que la usa, no en la raíz.
- El `onClick` **MUST** ser `serial:<action-method propia>,subsysTramitador-event-action`, terminando siempre en esta última (Y3, §4).
- Quien firma es siempre el usuario autenticado: el controlador lee su DNI de él (`RuntimeException` si es `null`, blanco o no pasa `DniUtil.isValid`); el `triggerInitialEvent` no rellena nada para la firma.
- El campo destino es `servidor` a efectos del modelo pero **sí** aparece en el validador (`+Required()` + `+FirmaPdf(...)`): única excepción a «solo campos `usuario` en el validador», y **MUST** documentarse como tal en el `design.md` (`design-contract.md` §12.4).
- `serial:` sirve para encadenar cualquier acción propia antes del evento; la firma en cliente es solo su uso más común.
- La firma en servidor por cargo no toca la vista: vive entera en el `trigger*` (`design-contract.md`, «Especificación de los PhaseEventManagerImpl»).

---

## 7. Cómo se materializan las vistas en el diseño

- `design/views.xml` → se copia verbatim a `<vN>/views.xml`.
- `design/fases/<fase>/views.xml` → se copia verbatim a `<vN>/<fase>/views.xml`; **MUST** haber uno por cada fase declarada, con la carpeta en minúsculas.
- Ambos sobrescriben la cáscara que dejó `CreateFilesTask`.
- El `design.md` **MUST** llevar, en el paso correspondiente, un resumen estructural corto de cada `views.xml`: paneles de la plantilla —con el ASCII Layout de cada panel no trivial y de cada gemelo `-readonly` (§2.7)— y, por fase, la lista de `(estado, perfil)` con sus paneles incluidos y sus botones. **MUST NOT** volcar el XML inline.
- **MUST NOT** materializarse ningún `menus.xml`: un tipo de expediente no declara menús propios (se llega por el árbol de trámites).

> **Ejemplo** (ilustrativo, NO normativo) de resumen estructural de una fase en el `design.md`:
>
> | estado | profile | paneles incluidos | botones (izq / der) |
> |---|---|---|---|
> | `<ESTADO>` | `<PERFIL>` | `-<panelA>`, `<panelB>` | `DELETE` / `<EVENTO>` |
> | `<ESTADO>` | — | `-<panelA>`, `-<panelB>-readonly` | — / `EXIT` |

---

## 8. Checklist de vistas

El diseñador lo aplica antes de dar el diseño por terminado (**MUST NOT** terminarlo con algún punto sin cumplir); el verificador lo reaplica.

**Raíz de la versión**

- [ ] ¿`design/views.xml` tiene exactamente un `<form name="exp-<Entidad>-Templates">`, con el `<Entidad>` del propio tipo? (§2.1)
- [ ] ¿Declara `model="com.educaflow.subsystem.expedientes.db.<Entidad>"` y los atributos heredables (`width`, `groups`, `title`)? (§2.2)
- [ ] ¿Contiene todos los paneles que alguna fase incluye, cada uno con `name` y como hijo directo, y ninguno sin incluir por ninguna fase? (§2.3)
- [ ] ¿Cada gemelo `-readonly` existe solo porque el layout de lectura es distinto? (§2.4)
- [ ] ¿Cada `<panel>` (y los de los forms de hijos) está maquetado según el ASCII Layout de §2.7, y el `design.md` incluye el de los no triviales, coherente con los `colSpan`/`colOffset` del XML?
- [ ] ¿Los `<panel-related>` tienen `name`, y los grids/forms del hijo están en la raíz con la convención `exp-<Entidad>-<EntidadHija>-grid` / `-form`? (§2.6)
- [ ] ¿Ningún `<form state=…>` en el `views.xml` de la raíz? (§1)

**Por cada fase**

- [ ] ¿Existe `design/fases/<fase>/views.xml`, con la fase en minúsculas, para cada fase declarada? (§7)
- [ ] **X1** — ¿un `<form state="<ESTADO>">` sin `profile` por cada estado, incluidos los `closed` y los sin eventos?
- [ ] **X2** — ¿un `<form state="<ESTADO>" profile="<PERFIL>">` en todo estado con `profile` y al menos un evento?
- [ ] **X3** — ¿ningún `(state, profile)` duplicado?
- [ ] ¿Todo `state` es de esa fase, sin la fase dentro del atributo, y todo `profile` está en la unión de perfiles del tipo? (§3.1)
- [ ] **Y1** — ¿el `name` de todo botón es un evento del propio estado, `DELETE` o `EXIT`, y no hay `<button name="">`?
- [ ] **Y2** — ¿todo evento declarado tiene botón en alguno de sus forms (unión genérico + perfil)?
- [ ] **Y3** — ¿todo `onClick` incluye `subsysTramitador-event-action` (y las cadenas `serial:` terminan en ella)?
- [ ] **Y4** — ¿todo botón del footer lleva `colSpan="3"` y la suma por footer no pasa de 12? (§3.4)
- [ ] ¿La genérica de cada estado lleva botón `EXIT` con sus paneles en solo lectura, y `EXIT` no aparece en ningún `events`? (§4)
- [ ] ¿Cada bloque sin botones se escribe `<buttons-left/>`? (§3.4)
- [ ] ¿Todos los paneles de `<include-panels>` existen (plantilla propia o globales de `tramites/shared/` según los escalones de §2.3), sin repeticiones?
- [ ] ¿Se usa `header` y nunca `includeHeader`? (§3.3)
- [ ] ¿Ningún `views.xml` de fase queda vacío ni con todos sus forms comentados? (§4)
- [ ] ¿Cada `<action-method>` propia está en el `views.xml` de su fase, junto al botón que la usa? (§3.6)

**Coherencia y patrones**

- [ ] ¿Cada campo editable en la vista de un estado aparece en el `field(...)` del validador del evento que se dispara desde ella, y ningún campo `servidor` (salvo el destino de una firma en cliente) es editable? (§2.5)
- [ ] ¿Cada visor de PDF sigue §5, con el campo real en `depends`?
- [ ] ¿Cada firma en cliente tiene sus tres piezas (§6) y sus **4** argumentos completos?
- [ ] ¿El `design.md` lleva el resumen estructural de la plantilla y, por fase, la tabla `(estado, perfil) → paneles → botones`, coherente con el XML? (§7)
- [ ] ¿No se ha aplicado ninguna regla de `k-vistas` / `view-rules.md` / `buttons-panel` / PI `sv-*` / `remote-validation*`? (§1)
- [ ] ¿No se ha materializado ningún `menus.xml`? (§7)
