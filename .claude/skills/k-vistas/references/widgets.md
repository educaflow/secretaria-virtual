# Widgets

## Índice

- [String](#string)
- [Email](#email)
- [Url](#url)
- [Phone](#phone)
- [Password](#password)
- [Integer](#integer)
- [Decimal](#decimal)
- [Slider](#slider)
- [ColorPicker](#colorpicker)
- [Rating](#rating)
- [Date](#date)
- [Time](#time)
- [DateTime](#datetime)
- [RelativeTime](#relativetime)
- [Duration](#duration)
- [Boolean](#boolean)
- [BooleanSelect](#booleanselect)
- [BooleanRadio](#booleanradio)
- [BooleanSwitch](#booleanswitch)
- [Toggle](#toggle)
- [InlineCheckbox](#inlinecheckbox)
- [Text](#text)
- [Label](#label)
- [Help](#help)
- [Static](#static)
- [ManyToOne](#manytoone)
- [OneToOne](#onetoone)
- [OneToMany](#onetomany)
- [ManyToMany](#manytomany)
- [MasterDetail](#masterdetail)
- [Expandable](#expandable)
- [TreeGrid](#treegrid)
- [Binary](#binary)
- [BinaryLink](#binarylink)
- [Image](#image)
- [Drawing](#drawing)
- [Barcode](#barcode)
- [QrCode](#qrcode)
- [Button](#button)
- [Progress](#progress)
- [SelectProgress](#selectprogress)
- [NavSelect](#navselect)
- [Stepper](#stepper)
- [RadioSelect](#radioselect)
- [CheckboxSelect](#checkboxselect)
- [ImageSelect](#imageselect)
- [MultiSelect](#multiselect)
- [SingleSelect](#singleselect)
- [SuggestBox](#suggestbox)
- [Tag](#tag)
- [Tags](#tags)
- [RefSelect](#refselect)
- [RefLink](#reflink)
- [ImageLink](#imagelink)
- [EvalRefSelect](#evalrefselect)
- [RefText](#reftext)
- [CodeEditor](#codeeditor)
- [HTML](#html)
- [InfoButton](#infobutton)
- [Extra Attributes](#extra-attributes)
- [Expressions](#expressions)

---

Every widget can override its field's properties (`min`, `max`, `required`, `readonly`…).
Usage: `<field name="..." widget="<Widget>"/>`; examples below only when they add attributes or structure.

## String

Default for `string` fields.

![](../assets/widgets/string.png)

## Email

`widget="email"` on `string` fields; validated as an email address, the icon opens the email client.

![](../assets/widgets/email.png)

## Url

`widget="url"` on `string` fields; validated as a url, the icon opens it in a new tab.

![](../assets/widgets/url.png)

## Phone

`widget="phone"` on `string` fields. Readonly: phone link; edit: input with a country/region selector.
Default country: user language, else browser locales, else a fallback (`fr` + `fr-CA` → `ca`; `ja` → `jp`).

![](../assets/widgets/phone.png)

Attributes:

- `x-placeholder-number-type`: `FIXED_LINE` (default) or `MOBILE`
- `x-initial-country`: initial two-letter country code (default: user/browser locale)
- `x-preferred-countries`: comma-separated country codes shown at the top (default: user/browser locales)
- `x-only-countries`: comma-separated country codes; the dropdown shows only these

## Password

`widget="password"` on `string` fields; dots, with an eye icon to toggle visibility.

![](../assets/widgets/password.png)

## Integer

`widget="Integer"` on `integer` fields.

![](../assets/widgets/integer.png)

Attributes: `min`, `max`, `x-step` (increment, may be negative; default `1`).

## Decimal

For `decimal` fields; works like `Integer`.

```xml
<field name="decimal" widget="Decimal" x-scale="currency.decimalPlaces" x-precision="18" x-step="2.5" />
```

![](../assets/widgets/decimal.png)

Attributes (besides `min`/`max`):

- `x-scale`: digits in the decimal part: an integer (fixed) or a field name (dynamic).
- `x-precision`: total number of digits.
- `x-step`: increment, may be negative or decimal. Default `1`.

## Slider

For `integer` and `decimal` fields; selects a value within a range.

```xml
<field name="price" widget="Slider" min="1" max="10" x-scale="currency.decimalPlaces" x-slider-show-min-max="true" />
```

![](../assets/widgets/slider.png)
![](../assets/widgets/slider-2.png)

Attributes:

- `x-step`: Default `1` for `integer` and to the scale for `decimal`.
- `x-slider-show-min-max`: show min and max below the slider. Default `false`.

## ColorPicker

`widget="ColorPicker"` on `string` fields; stored as hex `#RRGGBB` (`#RRGGBBAA` with alpha).

![](../assets/widgets/color-picker.png) ![](../assets/widgets/color-picker-2.png)

Attributes:

- `x-lite`: basic palette popper. Default `false`.
- `x-color-picker-show-alpha`: accept alpha. Not supported with `x-lite`. Default `true`.

## Rating

For `integer`/`long`/`decimal` fields.
`star` is yellow and `heart` pink when checked; first icon = `1`, last = `max`; clicking the last checked icon resets to `0`.
Partial rating on decimal fields is display-only (e.g. an average).

```xml
<field name="satisfaction" type="Integer" widget="Rating" x-rating-icon="emoji-angry,emoji-frown,emoji-neutral,emoji-smile,emoji-laughing" x-rating-color="#d32f2f,#d32f2f,#ed6c02,#2e7d32,#2e7d32" x-rating-highlight-selected="true" x-rating-fill="false"/>
```

![](../assets/widgets/rating.png)
![](../assets/widgets/rating-2.png)

Attributes:

- `max`: number of icons. Default `5`.
- `x-rating-icon`: [Bootstrap](https://icons.getbootstrap.com/) icon, or comma-separated list. Default `star`.
- `x-rating-color`: color when checked, or comma-separated list.
- `x-rating-fill`: fill style when checked. Default `true`.
- `x-rating-highlight-selected`: highlight only the selected icon. Default `false`.

## Date

`widget="Date"` on `Date` fields; calendar popper in edit mode.

![](../assets/widgets/date.png)

## Time

`widget="Time"` on `Time` fields. `x-seconds`: show seconds (default false).

![](../assets/widgets/time.png)

## DateTime

`widget="DateTime"` on `DateTime` fields; `Date` plus hours and minutes. `x-seconds` as in `Time`.

![](../assets/widgets/date-time.png)

## RelativeTime

`widget="RelativeTime"` on `Date`/`DateTime` fields; time relative to now.

![](../assets/widgets/relative-time.png)

On `datetime`: from `A few seconds ago` (0–44 s) through minutes/hours/days/months up to `2 years ago ... 20 years ago` (18 months+).
On `date`: `Today`, `Tomorrow`, `Yesterday`, the weekday name within next week, `Last <weekday>` within last week.

## Duration

`widget="Duration"` on `integer`/`long` fields.

![](../assets/widgets/duration.png)

Attributes: `x-big` (over 100 hours, default false), `x-seconds` (default false).

## Boolean

`widget="boolean"` on `boolean` fields.

![](../assets/widgets/boolean.png)

## BooleanSelect

`widget="BooleanSelect"` on `boolean` fields; yes/no combo box.

![](../assets/widgets/boolean-select.png)

Attributes: `x-true-text` (default "Yes"), `x-false-text` (default "No").

## BooleanRadio

`widget="boolean-radio"` on `boolean` fields; two yes/no radio boxes.

![](../assets/widgets/boolean-radio.png)

Attributes: `x-true-text`/`x-false-text` as in `BooleanSelect`; `x-direction="vertical"` (default horizontal).

## BooleanSwitch

`widget="boolean-switch"` on `boolean` fields; switching selector.

![](../assets/widgets/boolean-switch.png)

## Toggle

For `boolean` fields; two-state toggle button. Default icons: `square` unchecked, `square-fill` checked.

```xml
<field name="confirmed" type="Boolean" widget="Toggle" x-icon="star" x-icon-active="star-fill"/>
```

![](../assets/widgets/toggle.png)
![](../assets/widgets/toggle-2.png)

Attributes: `x-icon` (unchecked), `x-icon-hover` (hover), `x-icon-active` (checked).

## InlineCheckbox

`widget="InlineCheckbox"` on `boolean` fields; title on the right.

![](../assets/widgets/inline-checkbox.png)

## Text

`widget="Text"` on multiline `string` fields. `height`: visible lines (default 5).

![](../assets/widgets/text.png)

## Label

Static text: `<label title="..."/>`.

![](../assets/widgets/label.png)

## Help

Static help information in form view.

```xml
<help variant="info"><![CDATA[<>Some help text goes here....</>]]></help>
```

![](../assets/widgets/help.png)
![](../assets/widgets/help-2.png)
![](../assets/widgets/help-3.png)
![](../assets/widgets/help-4.png)

Attributes:

- `variant`: `info` (default), `success`, `warning` or `danger`. Replaces the deprecated `css`.

## Static

Like help without style: `<static><![CDATA[...]]></static>`.

![](../assets/widgets/static.png)

## ManyToOne

For `many-to-one` fields.

```xml
<field name="some" x-type="many-to-one" x-target="com.axelor.contact.db.Contact" x-target-name="fullName" /> <!-- dummy m2o field -->
```

![](../assets/widgets/many-to-one.png)

`viewer` and `editor` refer to the linked record.

```xml
<field name="contact">
  <viewer><![CDATA[<><strong>{fullName}</strong></>]]></viewer>
  <editor>
    <field name="firstName" />
    <field name="lastName" />
  </editor>
</field>
```

![](../assets/widgets/many-to-one-2.png)

## OneToOne

For `one-to-one` fields; same as `many-to-one`.

## OneToMany

For `one-to-many` fields: `<panel-related field="items"/>`; a dummy one adds `x-type="one-to-many" x-target="<FQN>"`.

![](../assets/widgets/one-to-many.png)

Default: a grid of the linked records; the fields to show can be listed as `<field>` children of the `panel-related`.

![](../assets/widgets/one-to-many-2.png)

Or as repeated `viewer`/`editor` with a normal `field`:

```xml
<field name="addresses" colSpan="12">
  <viewer><![CDATA[<><Box>{street}</Box><Box>{city}</Box></>]]></viewer>
  <editor x-show-titles="false">
    <field name="street" colSpan="12" />
    <field name="city" colSpan="4" />
  </editor>
</field>
```

![](../assets/widgets/one-to-many-3.png)

## ManyToMany

For `many-to-many` fields; same as `one-to-many` plus an icon to select existing records.

## MasterDetail

`widget="MasterDetail"` on a `panel-related` of `one-to-many`/`many-to-many` fields; form view below the grid for the selected row.

![](../assets/widgets/master-detail.png)

Attributes:

- `summary-view`: (optional) form view shown below the grid; default: the `form-view`. Readonly if the grid is editable.

## Expandable

`widget="Expandable"` on `one-to-many` fields and top-level grids; an expandable form view below each row.

![](../assets/widgets/expandable.png)

Attributes:

- `summary-view`: (optional) expandable form view; default: the `form-view`.
- `x-expand-all`: (optional) enables expand all: comma-separated list of the nested expandable collection fields, if any. Form field only, not on a top-level grid.

## TreeGrid

For `one-to-many` fields; tree-like structure in a grid. With `editable="true"`, `Ctrl+Enter` while editing a row adds a subitem.

```xml
<panel-related field="items" editable="true" widget="TreeGrid" x-tree-field="items" x-tree-limit="2" x-tree-field-title="Add subline">
  <field name="product"/>
</panel-related>
```

![](../assets/widgets/tree-grid.png)

Attributes:

- `x-tree-field`: (optional) nested o2m field; default: the panel-related/field name.
- `x-tree-limit`: (optional) nesting depth limit.
- `x-tree-field-title`: (optional) title of the add subitem button (shown only when the item has no subitems); default "Add subitem".
- `x-expand-all`: (optional) enabled by default with the `x-tree-field` value; `"false"` disables it.
- `summary-view`: (optional) extended form view shown along with the sub-lines.

Only the `onChange` of the root collection runs; actions on sub-items are not supported.

## Binary

`widget="binary"`: file upload for `binary` fields. `x-accept` → [Extra Attributes](#extra-attributes).

![](../assets/widgets/binary.png)

## BinaryLink

`widget="binary-link"` on `many-to-one` fields to `com.axelor.meta.db.MetaFile`; single-click download and upload. `x-accept` → [Extra Attributes](#extra-attributes).

![](../assets/widgets/binary-link.png)

## Image

`widget="image"` on `binary` image fields or `many-to-one` fields to `com.axelor.meta.db.MetaFile`. `x-accept` → [Extra Attributes](#extra-attributes).

![](../assets/widgets/image.png)

## Drawing

`widget="drawing"`: free drawing on a pop-up canvas; same field types as `Image`.

![](../assets/widgets/drawing.png)
![](../assets/widgets/drawing-2.png)

Attributes: `x-stroke-width` (default 0.5), `x-stroke-color` (color name, default black), `x-drawing-height` (px, default 200), `x-drawing-width` (px, default 500).

## Barcode

`widget="Barcode"` on `string` fields; a barcode in readonly mode.

![](../assets/widgets/barcode.png)
![](../assets/widgets/barcode-2.png)
![](../assets/widgets/barcode-3.png)

Attributes:

- `height`: px. Default `100`.
- `x-barcode-width`: bar width in px. Default `2`.
- `x-barcode-line-color`: color of bars and text. Default `#000000`.
- `x-barcode-background-color`: Default `#ffffff`.
- `x-barcode-display-value`: show the value under the barcode. Default `true`.
- `x-barcode-format`: `CODE128` (default), `EAN13`, `EAN8`, `UPC`, `CODE39`, `ITF14` or `Codabar`.

## QrCode

`widget="QrCode"` on `string` fields; a QR Code in readonly mode. `height`: px (default 140).

![](../assets/widgets/qrcode.png)

## Button

Clickable button on a form.

```xml
<button name="customBtn" title="Click Me!" onClick="actions" prompt="This is a confirmation message." icon="check-square" />
```

![](../assets/widgets/button.png)
![](../assets/widgets/button-2.png)

Attributes:

- `onClick`: action
- `prompt`: confirmation message before the action
- `link`: renders the button as a link; empty for only the link look, with the action in `onClick`
- `icon` / `iconHover`: image or icon (normal / hover)

## Progress

`widget="Progress"`: progress bar.

![](../assets/widgets/progress.png)

Attributes:

- `min`: default `0`
- `max`: default `100`
- `x-colors`: four colors with the upper bound of each percentage range; default `r:24,y:49,b:74,g:100`

## SelectProgress

`widget="SelectProgress"` on selection fields with numeric values (e.g. `0`/`50`/`100`): a selection in edit mode, a `Progress` widget in readonly mode.

![](../assets/widgets/select-progress.png)
![](../assets/widgets/select-progress-2.png)

## NavSelect

`widget="NavSelect"`: breadcrumb-like widget for selection fields.

![](../assets/widgets/nav-select.png)

## Stepper

`widget="Stepper"` on `selection`, `enum` and `many-to-one` fields; progress through a multi-step process.

![](../assets/widgets/stepper.png)
![](../assets/widgets/stepper-2.png)

Attributes:

- `x-stepper-show-description`: description below the label. Not on reference fields. Default `false`.
- `x-stepper-type`: `"icon"` shows an icon instead of the number. Not on reference fields. Default `numeric`.
- `x-stepper-completed`: current step indicator fully colored instead of a border. Default `true`.

## RadioSelect

`widget="RadioSelect"` on selection fields; radio list. `x-direction="vertical"` (default horizontal).

![](../assets/widgets/radio-select.png)

## CheckboxSelect

`widget="CheckboxSelect"`: same as `RadioSelect` with a checkbox list.

![](../assets/widgets/checkbox-select.png)

## ImageSelect

`widget="ImageSelect"` on selection fields whose option `icon` is an image url or a font icon (`<option value="1" icon="discord">Discord</option>`); without `icon` the value is used as icon.
`x-labels`: show the selection text (default `true`).

![](../assets/widgets/image-select.png)

## MultiSelect

`widget="MultiSelect"` on selection fields; multiple values as tags, colored by the option `color` attribute (`<option value="OPEN" color="yellow">Open</option>`).
`x-selection-show-checkbox`: show checkbox (default false).

![](../assets/widgets/multi-select.png)

## SingleSelect

`widget="SingleSelect"` on selection fields; a single value as a tag, colored as in `MultiSelect`.

![](../assets/widgets/single-select.png)

## SuggestBox

`widget="SuggestBox"` on `many-to-one`/`one-to-one` fields; suggestion list of matching records.

![](../assets/widgets/suggest-box.png)

## Tag

`widget="Tag"` on `many-to-one`/`one-to-one` fields; a single record as a tag. Also in grid views.

![](../assets/widgets/tag.png)

Attributes:

- `x-color-field`: tag color field: a `color.name.selection` value or a hexadecimal value.
- `x-image-field`: image field to use.

## Tags

`widget="Tags"` on `many-to-many` fields; multiple values as tags.
`TagSelect` is the former, deprecated name: use `Tags`.

![](../assets/widgets/tags.png)

Attributes: `x-color-field` (accepts hexadecimal values) and `x-image-field` as in `Tag`.

Also supported in grid views, without `x-color-field`; excessive use in grids hurts rendering performance.

Tag color values (`color.name.selection`) for `MultiSelect`, `SingleSelect`, `Tags` and `Tag`: `red`, `pink`, `purple`, `deeppurple`, `indigo`, `blue`, `lightblue`, `cyan`, `teal`, `green`, `lightgreen`, `lime`, `yellow`, `amber`, `orange`, `deeporange`, `brown`, `grey`, `bluegrey`, `black`, `white`.

## RefSelect

References a record of one of several types (e.g. an `Email` linking an `Invoice`, a `SaleOrder` or a `Contact`), which a `ManyToOne` cannot do.
Requires two entity fields and a selection of types:

```xml
<string name="reference" /> <!-- stores the type name -->
<integer name="referenceId" /> <!-- stores the record id -->

<selection name="my.reference.select">
  <option value="com.axelor.sale.db.Order">SaleOrder</option> <!-- value = fully qualified type name -->
  <option value="com.axelor.contact.db.Contact" data-domain="self.email LIKE '%gmail%'" data-grid="my-custom-grid-view">Contact</option> <!-- extra attributes with `data-` prefix -->
</selection>

<field name="reference" selection="my.reference.select" widget="RefSelect" />
```

![](../assets/widgets/ref-select.png)
![](../assets/widgets/ref-select-2.png)

Attributes:

- `x-related`: related field. Default fieldName + "Id" (reference => referenceId).

`data-grid`/`data-form` on the option select other views.

## RefLink

`widget="RefLink"`: same as [RefSelect](#refselect) in edit mode; in readonly mode only the link to the record (no type). `x-related` as in `RefSelect`.

![](../assets/widgets/ref-link.png)

## ImageLink

`widget="ImageLink"`. Edit mode: `string` input (interpolated string value); readonly mode: Image widget with that value as src.

![](../assets/widgets/image-link.png)
![](../assets/widgets/image-link-2.png)

## EvalRefSelect

![](../assets/widgets/eval-ref-select.png)

Selects a reference value whose target model is dynamic. Required attributes:

- `x-eval-target`: expression to find target model
- `x-eval-target-name`: expression to find target model name field
- `x-eval-value`: expression to get/set reference value (id)
- `x-eval-title`: expression to get/set reference title (name value)

```xml
<field name="contextFieldValue" widget="eval-ref-select" x-eval-target="contextFieldTarget" x-eval-target-name="contextFieldTargetName" x-eval-value="contextFieldValue" x-eval-title="contextFieldTitle" />
```

## RefText

![](../assets/widgets/ref-text.png)

Selects a string field value of a record.

- `x-target`: target model
- `x-target-name`: target model name field
- `x-target-search`: optional additional field value in selection list, displayed as `x-target-name` (`x-target-search`)
- `x-domain`: optional domain filter on target model

```xml
<field name="view" widget="ref-text" x-target="com.axelor.meta.db.MetaView" x-target-name="name" x-target-search="module" x-domain="self.model = :model AND self.type IN ('form', 'grid')" />
```

## CodeEditor

`widget="code-editor"` on `string` fields. `x-code-syntax`: syntax highlighting (e.g. `xml`); `x-code-theme`: not supported.

![](../assets/widgets/code-editor.png)

## HTML

`widget="html"`: Html editor for `string` fields. `x-lite`: lighter version (default false).

![](../assets/widgets/html.png)
![](../assets/widgets/html-2.png)

## InfoButton

A button displaying data bound to a record value (real or dummy): bound to the field with the same name as the button, or to the field named in `x-field`.
With `x-field`, the field's attributes format the value and the button's change independently.

```xml
<button name="btnTotalAmount" title="Total amount" icon="bar-chart" onClick="save" widget="info-button" x-field="totalAmount"/>
<field name="totalAmount" hidden="true"/>
```

![](../assets/widgets/info-button.png)

## Extra Attributes

Besides the common properties, depending on the widget/type:

| Attribute | Description | Default |
|---|---|---|
| `x-bind` | expression to bind to the field value | |
| `x-dirty` | whether the field contributes to the record dirty check | `true` |
| `x-create` | required fields for quick record creation from the `select` widget | |
| `x-icon` | icon | |
| `x-icon-hover` | icon for hover state | |
| `x-exclusive` | exclusive boolean inside the o2m repeat editor | `false` |
| `x-show-icons` | comma-separated list of names of icons to show, or `false` to hide them all. Editor: `edit`, `view`, `select`, `clear`. Multirelational field: `select`, `new`, `edit`, `view`, `remove` | |
| `x-reset-state` | whether to reset dummy field value on form save | `false` |
| `x-can-copy` | whether to allow copy of o2m/m2m field items | `false` |
| `onCopy` | action after duplicating a record in o2m/m2m grid (with `x-can-copy`) | |
| `onDelete` | action on deleting a record in o2m/m2m grid | |
| `x-direction` | layout direction (horizontal, vertical) of some widgets (e.g. `radio-select`) | `horizontal` |
| `x-code-syntax` | syntax highlighting for the code editor widget | |
| `x-order` | order of the suggest box list | |
| `x-limit` | max items in the suggest box list | `10` |
| `x-search-limit` | page limit of the search popup | `40` |
| `x-precision` | → [Decimal](#decimal) | |
| `x-scale` | → [Decimal](#decimal) | `2` |
| `x-accept` | accepted file types: extensions or MIME types (as HTML `<input accept>`) | |
| `x-image-field` | image field for `m2o` and `tags`/`tag` | |
| `x-popup-maximized` | open the `editor`, `selector` or `all` popups maximized | |

## Expressions

Boolean expressions on the current form values that set a widget's state:

- `showIf` - show the widget
- `hideIf` - hide the widget
- `requiredIf` - mark the widget as required
- `readonlyIf` - mark the widget as readonly
- `validIf` - validate the field

Special variables:

- `$moment(d)` - date to moment.js object
- `$number(d)` - text to number
- `$contains(list, item)` - whether list contains the item
- `$readonly()` - whether the widget is readonly
- `$required()` - whether the widget is required
- `$valid([name])` - whether the widget is valid
- `$invalid([name])` - whether the widget is invalid
- `$get(path)` - get the value with dotted path
- `$popup()` - whether the form is a popup
- `$user` - login of current user
- `$group` - group code of current user

```xml
<field name="amount" validIf="$number(amount) &gt;= 100" />
```
