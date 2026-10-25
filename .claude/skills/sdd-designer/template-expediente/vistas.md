# Parte del diseño — las vistas de un tipo de expediente

Formato de las vistas de un tipo de expediente y reglas que el diseño MUST cumplir.

Lectores: **diseñador** (§1–§7 y pasa §8), **juez** y **enriquecedor** (criterio al comparar), **verificador** (reaplica §4 y §8), **corrector** (ajusta cada corrección a la regla incumplida) y roles de tests (qué botón dispara cada evento).

> **REQUIRED — coherencia con `k-tipo-expediente`.** Este fichero resume reglas cuya fuente de verdad es ese skill: si se cambia algo aquí o allí, **MUST** mantenerse sincronizados.

---

## 0. REGLA DE GENERALIDAD

**CRITICAL.** → `README.md` §0: placeholders de `design-contract.md` §0.1, ninguna regla para un número fijo de fases/estados/eventos/paneles/perfiles, y todo ejemplo en un bloque `> **Ejemplo** (ilustrativo, NO normativo):`.

---

## 1. Estas vistas NO siguen las reglas generales de vistas del proyecto

**CRITICAL.** Van en un formato propio **preprocesado** (`<form state=…>`, `<include-panels>`, `<footer>`), no en XML Axelor estándar.

- **MUST NOT** aplicarse `k-vistas` ni las reglas `VAR-` de `agent_docs/view-rules.md`.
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

- **MUST** llamarse exactamente `exp-<Entidad>-Templates`, con `<Entidad>` = `<Code><VN>`.
- **MUST** haber exactamente uno en el `views.xml` de la raíz.
- El `<Entidad>` **MUST** ser el del **propio** tipo (cuidado al duplicar una versión).
- Nunca se muestra tal cual: es un almacén de paneles con nombre.
- `<Code>` sin guiones ni underscores → `design-contract.md` §4.

### 2.2 Atributos heredados

Los forms de estado heredan `model`, `width`, `groups` y `title` del form plantilla; un atributo en blanco lo elimina (`width=""`); título por defecto: el `<Entidad>` humanizado.

### 2.3 Regla del almacén (CRITICAL)

**El form plantilla MUST contener TODOS los paneles que CUALQUIER fase incluya.**

- Todo panel incluible **MUST** tener `name` y ser **hijo directo** del form plantilla.
- Es incluible cualquier tag que empiece por `panel` (`panel`, `panel-related`, `panel-tabs`).
- Panel referenciado desde `<include-panels>` que no existe → el build falla (`"No existe el panel con nombre:…"`).
- Búsqueda del panel, en este orden:
  1. Nombre que empieza por `subsysExpedientes` → solo `subsysExpedientes-system-templates-form` de `tramites/shared/system-template-views.xml` (cabecera, footer, notas, historial); **MUST NOT** cualificarse con puntos.
  2. Nombre punteado `<carpeta>.….<panel>` → `subsysExpedientes-common-templates-form` del `common-template-views.xml` de esa carpeta bajo `tramites/shared/`; la plantilla local no participa.
     Si esos paneles usan campos de una entidad base, la entidad del diseño **MUST** heredar de ella: si no, pinta campos vacíos sin fallar el build (`k-tipo-expediente/SKILL.md` §1.8).
  3. Nombre simple → la plantilla propia y, si no, el `common-template-views.xml` de la raíz de `tramites/shared/`; **MUST NOT** nombrarse un panel local igual que uno global salvo para sobrescribirlo a propósito.
- Un panel del almacén que ninguna fase incluye es código muerto: **MUST NOT** declararse.

### 2.4 Panel editable y panel de solo lectura

| Recurso | Cuándo usarlo |
|---|---|
| **Prefijo `-`** en el `<include-panels>` (`-<panel>`) | El layout de lectura es **el mismo** que el de edición y basta con poner los campos a `readonly`. **PREFERENTE** |
| **Panel gemelo `<panel>-readonly`** declarado aparte en la plantilla | La lectura pide **otro layout** (otros `colSpan`, otros `title`, campos que sobran). Se declara ya maquetado para lectura y con sus `<field>` a `readonly="true"` |

- Un gemelo `-readonly` se incluye normalmente también con guion (`-<panel>-readonly`), por si algún `<field>` se quedó sin `readonly`.
- **MUST NOT** declararse un gemelo `-readonly` si el prefijo `-` basta: es duplicación a mantener a mano.

### 2.5 Contenido Axelor normal dentro de los paneles

Los `<field>` admiten los atributos Axelor normales y `<help variant="info">` con `showIf`, con estas reglas:

- `widget="RadioSelect"` con `x-direction` en todo campo enumerado: `horizontal` hasta 4 valores, `vertical` con 5 o más.
- `widget="binary-link"` con `x-accept=".pdf"`.

**CRITICAL** — `readonly`, `showIf` y `hidden` son UX, nunca defensa → `design-contract.md` §12.3.

### 2.6 Maestro-detalle (entidades hija)

Si el `domains.xml` declara entidades hija (`one-to-many` del expediente):

1. En el form plantilla, un `<panel-related name="<panel>" field="<campo one-to-many>" grid-view="…" form-view="…"/>` **con `name`**.
2. El grid y el form del hijo van en el `views.xml` de la **raíz** como vistas Axelor normales: `exp-<Entidad>-<EntidadHija>-grid` / `exp-<Entidad>-<EntidadHija>-form`.
3. El form del hijo puede usar `<include-panels header="false">` y un `<footer/>` vacío: los hijos no disparan eventos.
4. Validación al confirmar el popup del hijo: `onValidate="subsysTramitador-validate-on-save-child-action"`.
5. Varios `form-view` del mismo hijo → un `panel-related` con `name` distinto por combinación; cada estado incluye el suyo.
6. **CRITICAL** — un maestro-detalle de solo lectura **MUST** controlarse con `canNew`/`canEdit`/`canDelete` del grid del hijo (el prefijo `-` no actúa sobre `panel-related`, §3.2).

### 2.7 Maquetación de los paneles: ASCII Layout

Antes de escribir cada `<panel>` del form plantilla (y de los forms de hijos, §2.6), el diseñador **MUST** leer `.claude/skills/k-vistas/forms.md` y maquetarlo con su «Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML»:

1. agrupar los campos relacionados en la misma fila;
2. dimensionar cada `colSpan` con la tabla de proporcionalidad, sin inflarlo (un código o número corto son 2–3 columnas, no 6 ni 12);
3. cada fila suma 12 en la rejilla de 12 columnas, con los bordes alineados entre filas;
4. con `showIf`, un ASCII Layout por estado; un condicional suelto va al borde de su fila con el `showIf` en el propio campo; **MUST NOT** envolverse un solo campo en un panel anidado (§huecos en el grid de `forms.md`).

Particularidades de un tipo de expediente:

- Un gemelo `<panel>-readonly` (§2.4) es otro layout: lleva su propio ASCII Layout; un panel incluido con `-` no.
- El `<footer>` no se maqueta (su suma de `colSpan` → §3.4).
- Un `<panel-related>` ocupa su fila completa.

El ASCII Layout de los paneles no triviales va en el `design.md` → §7. **MUST NOT** poner `colSpan="6"`/`"12"` por defecto ni dejar campos cortos solos en una fila con hueco injustificado.

- ✅ CORRECTO: en el `design.md`, junto al resumen del form plantilla, un bloque ` ```aaa...bbbbbb ← codigo(3)+colOffset(3)+nombre(6)``` ` por panel no trivial, y el `<panel>` con `colSpan`/`colOffset` que coinciden con él.
- ❌ INCORRECTO: un panel con todos los `<field>` a `colSpan="6"` o sin `colSpan`, sin ASCII Layout, con campos cortos ocupando media fila (`colSpan` inflado y huecos injustificados).
- ❌ INCORRECTO: un campo condicional envuelto en un `<panel showIf=…>` propio con `colOffset` «para alinearlo» (queda solo a mitad de pantalla y la fila anterior sin completar).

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
                <button name="<EVENTO>" colSpan="<2|3>" title="…" onClick="subsysTramitador-event-action"/>
            </buttons-left>
            <buttons-right>
                <button name="<EVENTO>" colSpan="<2|3>" title="…" onClick="subsysTramitador-event-action"/>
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
                <button name="EXIT" colSpan="2" title="Salir" onClick="subsysTramitador-event-action"/>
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
- En runtime se busca la vista del perfil actuante y, si no existe, la genérica; sin ninguna, excepción (de ahí X1).
- El `profile` de un form es el del actor que mira, no necesariamente el del estado; **MUST** estar en la unión de perfiles del tipo (los que usa algún estado del XML maestro) o el build falla.

### 3.2 `<include-panels>` y el prefijo `-`

- Cada línea es el `name` de un panel del form plantilla (o de los globales de `tramites/shared/`).
- Prefijo `-` = el panel se copia con todos sus `<field>` a `readonly="true"`; sin prefijo = editable.
- **CRITICAL — límites del prefijo `-`**: solo afecta a los `<field>`; **MUST NOT** confiarse en él para desactivar los `<button>` del panel ni un `panel-related` (→ §2.6).
- Un panel repetido se incluye una vez y gana el flag readonly de la última aparición, sin aviso.
- El orden de las líneas es el orden de los paneles en la vista final.

### 3.3 La cabecera gratis y `header`

- Por defecto se antepone el panel global `subsysExpedientes-template-header-panel`: no hay que declarar nada.
- La cabecera muestra el `title` de la `<fase>` del XML maestro (o su `name` humanizado): ese `title` no es documental.
- `<include-panels header="false">` la quita; listarla explícitamente permite reconfigurarla (p.ej. en readonly).
- **CRITICAL — el atributo es `header`, NO `includeHeader`** (ignorado en silencio); solo admite `true`/`false`.

### 3.4 `<footer>` y los botones

- El `<footer>` se sustituye por el panel global `subsysExpedientes-template-footer-panel` (pinta los errores de validación); los botones van en `<buttons-left>` / `<buttons-right>`.
- **CRITICAL — el `name` de cada botón ES el evento que dispara** → §4 (Y1).
- Los botones admiten `title`, `colSpan`, `colOffset`, `prompt`, `css`, `outline`, `icon`.
- `colSpan` por defecto: el `itemSpan` del panel footer (default `1`).
- Cada lado del footer es un panel de 6 columnas: a cada botón de `<buttons-right>` se le asigna siempre `colOffset = 6 − su colSpan` (pisa el manual; `Footer.java` de EFBT, `k-tipo-expediente/vistas.md` §4), así que **MUST NOT** escribirse `colOffset` a mano.
- Todo botón de `<buttons-left>`/`<buttons-right>` **MUST** llevar `colSpan="2"` si su `title` en castellano, sin el sufijo `__!!`, tiene ≤ 15 caracteres, y `colSpan="3"` si tiene más (Y4, §4; `k-tipo-expediente/vistas.md` §4); una pareja `showIf="x"`/`showIf="!x"` ocupa un solo hueco.
- Un bloque sin botones se escribe `<buttons-left/>` (vacío), no se omite.
- **MUST NOT** diseñarse navegación tras `EXIT` y `DELETE` (recargan la aplicación).

### 3.5 Contenido Axelor adicional en un form de estado

Un form de estado puede llevar, fuera del `<include-panels>`, paneles Axelor propios (típicamente un `<panel showFrame="false">` con un `<help variant="info">`). **MUST NOT** convertirse en panel del almacén si solo lo usa ese estado.

### 3.6 Acciones globales disponibles

| Acción | Llama a | Se usa en |
|---|---|---|
| `subsysTramitador-event-action` | `TramitadorController.triggerEvent` | el `onClick` de **todos** los botones del footer |
| `subsysTramitador-validate-on-save-child-action` | `TramitadorController.validateChild` | el `onValidate` del form de una entidad hija |
| `subsysTramitador-event-view-action` | `viewExpediente` | la usan las bandejas; **MUST NOT** referenciarse desde un `views.xml` de tipo |

Las `<action-method>` propias de una fase se declaran en el `views.xml` de **esa** fase, junto a su botón (así copiar la fase se lo lleva todo).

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
| **Y4** | **Todo** botón del `<footer>` **MUST** llevar `colSpan="2"` si su `title` en castellano, sin el sufijo `__!!`, tiene ≤ 15 caracteres, y `colSpan="3"` si tiene más (§3.4; `k-tipo-expediente/tests.md`) |

**Exenciones**: X2 exime los estados sin `profile` y los estados sin eventos. Y2 exime los estados sin ningún form (eso ya lo reporta X1).

Reglas adicionales sin test que rompen en runtime o en build:

- `EXIT` (fuera de `events`, botón en la genérica de cada estado) y `DELETE` (en `events`, con botón y `triggerDelete`) → `design-contract.md` §5.1.
- **CRITICAL — un `<object-views>` sin ningún elemento hijo tumba el arranque y el build NO lo detecta** (los comentarios XML no cuentan): **MUST NOT** dejarse un `views.xml` de fase vacío ni con todos sus forms comentados; o tiene al menos un elemento válido, o se omite el fichero.
- Todos los XML con raíz `object-views` **MUST** ser parseables.

- ✅ CORRECTO: un estado con `profile="<PERFIL>"` y `events="<EVENTO>"` tiene **dos** forms: el de `<PERFIL>` con los paneles editables y el botón `<EVENTO>`, y el genérico con los mismos paneles en `-` y el botón `EXIT`; un estado `closed` con `events=""` tiene **solo** el genérico, con `EXIT`.
- ❌ INCORRECTO: un estado con `events="<EVENTO>"` cuyo único form es el genérico con botón `EXIT` (X2/Y2: el evento no tiene botón, el expediente se atasca sin error).

---

## 5. Patrón: visor de PDF embebido

→ `vistas-patrones.md` §5 (cárgalo cuando el diseño muestre un PDF en un panel): el panel con el `<viewer>` y sus reglas.

---

## 6. Patrón: firma en cliente (AutoFirma) desde la vista

→ `vistas-patrones.md` §6 (cárgalo cuando algún documento se firme en cliente): las tres piezas y sus reglas.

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

El diseñador **MUST NOT** dar el diseño por terminado con algún punto sin cumplir.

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
- [ ] **Y4** — ¿todo botón del footer lleva `colSpan="2"` (título ≤ 15 caracteres sin `__!!`) o `colSpan="3"` (más), y la suma por footer no pasa de 12? (§3.4)
- [ ] ¿La genérica de cada estado lleva botón `EXIT` con sus paneles en solo lectura, y `EXIT` no aparece en ningún `events`? (§4)
- [ ] ¿Cada bloque sin botones se escribe `<buttons-left/>`? (§3.4)
- [ ] ¿Todos los paneles de `<include-panels>` existen (plantilla propia o globales de `tramites/shared/` según los escalones de §2.3), sin repeticiones?
- [ ] ¿Se usa `header` y nunca `includeHeader`? (§3.3)
- [ ] ¿Ningún `views.xml` de fase queda vacío ni con todos sus forms comentados? (§4)
- [ ] ¿Cada `<action-method>` propia está en el `views.xml` de su fase, junto al botón que la usa? (§3.6)

**Coherencia y patrones**

- [ ] ¿Cada campo editable en la vista de un estado aparece en el `field(...)` del validador del evento que se dispara desde ella, y ningún campo `servidor` (salvo el destino de una firma en cliente) es editable? (`design-contract.md` §12.3)
- [ ] ¿Cada visor de PDF sigue §5, con el campo real en `depends`?
- [ ] ¿Cada firma en cliente tiene sus tres piezas (§6) y sus **4** argumentos completos?
- [ ] ¿El `design.md` lleva el resumen estructural de la plantilla y, por fase, la tabla `(estado, perfil) → paneles → botones`, coherente con el XML? (§7)
- [ ] ¿No se ha aplicado ninguna regla de `k-vistas` / `view-rules.md` / `buttons-panel` / PI `sv-*` / `remote-validation*`? (§1)
- [ ] ¿No se ha materializado ningún `menus.xml`? (§7)
