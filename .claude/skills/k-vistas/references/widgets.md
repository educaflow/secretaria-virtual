# Widgets

## Table of Contents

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

Every widget represents a domain object field and can override all its properties (`min`, `max`, `required`, `readonly`, etc.).

---

## String

For `string` fields.

```xml
<field name="code"/>
```

![String widget](widgets/string.png)

---

## Email

For `string` fields; the value is validated as an email address. The icon opens the default email client.

```xml
<field name="email" widget="email" />
```

![Email widget](widgets/email.png)

---

## Url

For `string` fields; the value is validated as a url. The icon opens the url in a new tab.

```xml
<field name="url" widget="url" />
```

![Url widget](widgets/url.png)

---

## Phone

For `string` fields; formats phone numbers. Readonly: phone link; edit: input with a country/region selector.
Default country: from user language, else a matching country in the browser locales, else a fallback (`fr` + `fr-CA` → `ca`; `ja` → `jp`).

```xml
<field name="phone" widget="phone" />
```

![Phone widget](widgets/phone.png)

Attributes:

- `x-placeholder-number-type`: country-dependent number type to use for the placeholder: `FIXED_LINE` (default) or `MOBILE`
- `x-initial-country`: initial country selection by specifying its two-letter country code (defaults to user/browser locale)
- `x-preferred-countries`: countries to appear at the top of the list (comma-separated list of two-letter country codes) (defaults to user/browser locales)
- `x-only-countries`: in the country dropdown, only display the specified countries (comma-separated list of two-letter country codes)

---

## Password

For `string` fields; characters shown as dots, with an eye icon to toggle visibility.

```xml
<field name="password" widget="password" />
```

![Password widget](widgets/password.png)

---

## Integer

For `integer` fields.

```xml
<field name="quantity" widget="Integer"/>
```

![Integer widget](widgets/integer.png)

Attributes:

- `min`: lowest bound of the value
- `max`: upper bound of the value
- `x-step`: amount to increment or decrement on each step. Accept negative and integer values. Default to `1`.

---

## Decimal

For `decimal` fields; works like `Integer`.

```xml
<field name="price" widget="Decimal" x-scale="2" x-precision="18"/>
<field name="decimal" widget="Decimal" x-scale="currency.decimalPlaces" x-precision="18" x-step="2.5" />
```

![Decimal widget](widgets/decimal.png)

Attributes:

- `min`: lowest bound of the value
- `max`: upper bound of the value
- `x-scale`: scale of the decimal value (total number of digits in decimal part). It accepts an integer
  for a fix scale, or a field name for a dynamic evaluation.
- `x-precision`: precision of the decimal value (total number of digits).
- `x-step`: amount to increment or decrement on each step. Accept negative and decimal/integer values. Default to `1`.

---

## Slider

For `integer` and `decimal` fields; selects a value within a range.

```xml
<field name="price" widget="Slider" x-step="10" />
<field name="price" widget="Slider" min="1" max="10" x-scale="currency.decimalPlaces" x-slider-show-min-max="true" />
```

![Slider widget](widgets/slider.png)
![Slider widget 2](widgets/slider-2.png)

Attributes:

- `x-step`: slider's step value. Default to `1` for `integer` fields type and to scale value for `decimal` fields type.
- `x-slider-show-min-max`: display min and max values below slider. Default to `false`.

---

## ColorPicker

For `string` fields; picks a color in a popper, stored as hex `#RRGGBB` (`#RRGGBBAA` when alpha is enabled).

```xml
<field name="color" widget="ColorPicker"/>
<field name="color" widget="ColorPicker" x-lite="true"/>
```

![ColorPicker widget](widgets/color-picker.png) ![ColorPicker widget 2](widgets/color-picker-2.png)

Attributes:

- `x-lite`: change color picker popper to a basic palette. Default to `false`.
- `x-color-picker-show-alpha`: whether to accept color with alpha (ie, opacity). Not supported with `x-lite` attribute. Default to `true`.

---

## Rating

For `integer`/`long`/`decimal` fields.
`star` is yellow and `heart` pink when checked; first icon = `1`, last = `max`; clicking the last checked icon resets to `0`.
Partial rating on decimal fields is display-only (e.g. an average).

```xml
<field name="fidelity" type="Integer" widget="Rating"/>
<field name="myRating" type="Integer" widget="Rating" x-rating-icon="heart"/>
<field name="myRating" type="Integer" widget="Rating" max="8" x-rating-icon="airplane"/>
<field name="myRating" type="Integer" widget="Rating" x-rating-icon="1-square,2-square,3-square,4-square,5-square"/>
<field name="satisfaction" type="Integer" widget="Rating" x-rating-icon="emoji-angry,emoji-frown,emoji-neutral,emoji-smile,emoji-laughing" x-rating-color="#d32f2f,#d32f2f,#ed6c02,#2e7d32,#2e7d32" x-rating-highlight-selected="true" x-rating-fill="false"/>
```

![Rating widget](widgets/rating.png)
![Rating widget 2](widgets/rating-2.png)

Attributes:

- `max`: the number of icon to display. Default to `5`.
- `x-rating-icon`: [Bootstrap](https://icons.getbootstrap.com/) icon to use. It also supports comma-separated list of icons. Default to `star`.
- `x-rating-color`: color to use when checked. It also supports comma-separated list of colors.
- `x-rating-fill`: whether the icon should use fill style when checked. Defaults to `true`.
- `x-rating-highlight-selected`: whether to highlight only the selected icon. Defaults to `false`.

---

## Date

For `Date` fields; the icon opens a calendar popper in edit mode.

```xml
<field name="date" widget="Date" />
```

![Date widget](widgets/date.png)

---

## Time

For `Time` fields.

```xml
<field name="time" widget="Time" />
```

![Time widget](widgets/time.png)

Attributes:

- `x-seconds`: Show seconds. Default to false.

---

## DateTime

For `DateTime` fields; a `Date` widget that also accepts hours and minutes.

```xml
<field name="dateTime" widget="DateTime" />
```

![DateTime widget](widgets/date-time.png)

Attributes:

- `x-seconds`: Show seconds. Default to false.

---

## RelativeTime

For `Date` and `DateTime` fields; renders the time relative to now.

```xml
<field name="updatedOn" widget="RelativeTime" />
```

![RelativeTime widget](widgets/relative-time.png)

On a `datetime` field type:

| Range | Sample Output |
|---|---|
| 0 to 44 seconds | `A few seconds ago` |
| 45 to 89 seconds | `A minute ago` |
| 90 seconds to 44 minutes | `2 minutes ago ... 44 minutes ago` |
| 45 to 89 minutes | `An hour ago` |
| 90 minutes to 21 hours | `2 hours ago ... 21 hours ago` |
| 22 to 35 hours | `A day ago` |
| 36 hours to 25 days | `2 days ago ... 25 days ago` |
| 26 to 45 days | `A month ago` |
| 46 days to 10 months | `2 months ago ... 10 months ago` |
| 11 months to 17 months | `A year ago` |
| 18 months+ | `2 years ago ... 20 years ago` |

On a `date` field type:

- if date is today: `Today`
- if date is tomorrow: `Tomorrow`
- if date is yesterday: `Yesterday`
- if date is within next week: `Monday ... Sunday` (name of the day of the week)
- if date is within last week: `Last Monday ... Sunday` (name of the day of the week)

---

## Duration

For `integer`/`long` fields.

```xml
<field name="duration" widget="Duration" />
```

![Duration widget](widgets/duration.png)

Attributes:

- `x-big`: If expected duration is more than 100 hours. Default to false.
- `x-seconds`: Show seconds. Default to false.

---

## Boolean

For `boolean` fields.

```xml
<field name="boolean" widget="boolean" />
```

![Boolean widget](widgets/boolean.png)

---

## BooleanSelect

For `boolean` fields; combo box with yes/no.

```xml
<field name="booleanSelect" widget="BooleanSelect" />
<field name="booleanSelect" widget="BooleanSelect" x-true-text="On" x-false-text="Off" />
```

![BooleanSelect widget](widgets/boolean-select.png)

Attributes:

- `x-true-text`: Change true text. Default to "Yes".
- `x-false-text`: Change false text. Default to "No".

---

## BooleanRadio

For `boolean` fields; two radio boxes with yes/no text.

```xml
<field name="booleanRadio" widget="boolean-radio" />
<field name="booleanRadio" widget="boolean-radio" x-true-text="On" x-false-text="Off" />
```

![BooleanRadio widget](widgets/boolean-radio.png)

Attributes:

- `x-true-text`: Change true text. Default to "Yes".
- `x-false-text`: Change false text. Default to "No".
- `x-direction`: If value is "vertical", renders the radio list vertically. Default to horizontal.

---

## BooleanSwitch

For `boolean` fields; switching selector.

```xml
<field name="booleanSwitch" widget="boolean-switch" />
```

![BooleanSwitch widget](widgets/boolean-switch.png)

---

## Toggle

For `boolean` fields; two-state toggle button. Default icons: `square` unchecked, `square-fill` checked.

```xml
<field name="confirmed" widget="toggle" />
<field name="confirmed" type="Boolean" widget="Toggle" x-icon="star" x-icon-active="star-fill"/>
```

![Toggle widget](widgets/toggle.png)
![Toggle widget 2](widgets/toggle-2.png)

Attributes:

- `x-icon`: specify an icon for unchecked state
- `x-icon-hover`: specify an icon for hover state
- `x-icon-active`: specify an icon for checked state

---

## InlineCheckbox

For `boolean` fields; default boolean widget with the title on the right.

```xml
<field name="inlineCheckbox" widget="InlineCheckbox" />
```

![InlineCheckbox widget](widgets/inline-checkbox.png)

---

## Text

For multiline or large `string` fields.

```xml
<field name="description" widget="Text"/>
```

![Text widget](widgets/text.png)

Attributes:

- `height`: specify the visible height of the text area, in lines. Default to 5.

---

## Label

Static text.

```xml
<label title="Some help text goes here...."/>
```

![Label widget](widgets/label.png)

---

## Help

Static help information in form view.

```xml
<help variant="info">
<![CDATA[
<>
Some help text goes here....
</>
]]>
</help>
```

![Help widget](widgets/help.png)
![Help widget 2](widgets/help-2.png)
![Help widget 3](widgets/help-3.png)
![Help widget 4](widgets/help-4.png)

Attributes:

- `variant`: Style variant. Supported values are `info`, `success`, `warning` and `danger`. Default to `info`.

> **⚠️ Warning:** "variant" is replacing "css" attribute, making it deprecated since 7.3.

---

## Static

Like help but without any specific style.

```xml
<static>
<![CDATA[
Some static text goes here....
]]>
</static>
```

![Static widget](widgets/static.png)

---

## ManyToOne

For `many-to-one` fields.

```xml
<field name="customer" /> <!-- assuming it's m2o field -->
<field name="some" x-type="many-to-one" x-target="com.axelor.contact.db.Contact" x-target-name="fullName" /> <!-- dummy m2o field -->
```

![ManyToOne widget](widgets/many-to-one.png)

`viewer` and `editor` refer to the linked record.

```xml
<field name="contact">
  <viewer>
  <![CDATA[
    <>
      <strong>{fullName}</strong>
    </>
  ]]>
  </viewer>
  <editor>
    <field name="firstName" />
    <field name="lastName" />
  </editor>
</field>
```

![ManyToOne widget 2](widgets/many-to-one-2.png)

---

## OneToOne

For `one-to-one` fields; same as `many-to-one`.

---

## OneToMany

For `one-to-many` fields.

```xml
<panel-related field="items" /> <!-- assuming it's o2m field -->
<panel-related field="some" x-type="one-to-many" x-target="com.axelor.sale.db.OrderItem" /> <!-- dummy o2m field -->
```

![OneToMany widget](widgets/one-to-many.png)

Default: a grid of the linked records; the fields to show can be listed:

```xml
<panel-related field="items">
  <field name="product" />
  <field name="quantity" />
  <field name="price" />
  <field name="taxes" />
</panel-related>
```

![OneToMany widget 2](widgets/one-to-many-2.png)

Or as repeated `viewer`/`editor` with a normal `field`:

```xml
<field name="addresses" colSpan="12">
  <viewer><![CDATA[
  <>
    <Box>{street} {area}</Box>
    <Box>{city}, {state} - {zip}</Box>
    <Box>{country.name}</Box>
  </>
]]></viewer>
  <editor x-show-titles="false">
    <field name="street" colSpan="12" />
    <field name="area" colSpan="12" />
    <field name="city" colSpan="4" />
    <field name="state" colSpan="4" />
    <field name="zip" colSpan="4" />
    <field name="country" colSpan="12" widget="SuggestBox" />
  </editor>
</field>
```

![OneToMany widget 3](widgets/one-to-many-3.png)

---

## ManyToMany

For `many-to-many` fields; same as `one-to-many` plus an icon to select existing records.

---

## MasterDetail

For `one-to-many` and `many-to-many` fields; shows a form view below the grid for the selected row.

```xml
<panel-related field="items" readonlyIf="confirmed" editable="true" orderBy="sequence" onChange="com.axelor.sale.web.SaleOrderController:calculate" widget="MasterDetail">
  <field name="product" onChange="action-order-line-change-product" />
  <field name="price" />
  <field name="quantity" />
  <field name="taxes" />
</panel-related>
```

![MasterDetail widget](widgets/master-detail.png)

Attributes:

- `summary-view`: (optional) used to define the form view shown below the grid view. If not specified, the view specified by `form-view` attribute is used instead.

> **Note:** If grid is editable, summary form view stays readonly.

---

## Expandable

For `one-to-many` fields and top-level grids; shows an expandable form view below each row.

```xml
<panel-related field="items" readonlyIf="confirmed" editable="true" orderBy="sequence" onChange="com.axelor.sale.web.SaleOrderController:calculate" widget="Expandable">
  <field name="product" onChange="action-order-line-change-product"/>
  <field name="price"/>
  <field name="quantity"/>
  <field name="taxes"/>
</panel-related>
```

![Expandable widget](widgets/expandable.png)

Attributes:

- `summary-view`: (optional) used to define the expandable form view. If not specified, the view specified by `form-view` attribute is used instead.
- `x-expand-all`: (optional) to enable expand all feature, you have to specify a comma-separated list of nested expandable collection fields, if any. Supported on form field only, not on top-level grid.

---

## TreeGrid

For `one-to-many` fields; tree-like structure in a grid. With `editable="true"`, `Ctrl+Enter` while editing a row adds a subitem.

```xml
<panel-related title="Items (Tree)" readonlyIf="confirmed" field="items" form-view="order-line-form" grid-view="order-line-grid" editable="true" onChange="com.axelor.sale.web.SaleOrderController:computeItems" widget="TreeGrid" x-tree-field="items" x-tree-limit="2" x-tree-field-title="Add subline">
  <field name="product" onChange="action-order-line-change-product"/>
  <field name="price" width="200" />
  <field name="quantity" width="150" />
</panel-related>
```

![TreeGrid widget](widgets/tree-grid.png)

Attributes:

- `x-tree-field`: (optional) used to define the nested o2m field, defaults to panel-related/field name.
- `x-tree-limit`: (optional) used to specify limit to support nested tree structure.
- `x-tree-field-title`: (optional) title used for add subitem button, defaults to "Add subitem" (button is shown only when item contains no subitems).
- `x-expand-all`: (optional) it's enabled by default with tree-grid, it uses `x-tree-field` value as `x-expand-all` value. To disable it, we can set it to `"false"`.
- `summary-view`: (optional) used to define the extended form view, which will be displayed along with sub-lines view.

> **Note:** Only `onChange` action on root collection is performed. Actions defined on sub-items are not supported.

---

## Binary

File upload for `binary` fields.

```xml
<field name="file" widget="binary" />
```

![Binary widget](widgets/binary.png)

Attributes: `x-accept` → [Extra Attributes](#extra-attributes).

---

## BinaryLink

For `many-to-one` fields referencing `com.axelor.meta.db.MetaFile`; single-click download and upload.

```xml
<field name="metaFile" widget="binary-link" />
```

![BinaryLink widget](widgets/binary-link.png)

Attributes: `x-accept` → [Extra Attributes](#extra-attributes).

---

## Image

For `binary` fields storing image data or `many-to-one` fields referencing `com.axelor.meta.db.MetaFile`.

```xml
<field name="picture" widget="image" />
```

![Image widget](widgets/image.png)

Attributes: `x-accept` → [Extra Attributes](#extra-attributes).

---

## Drawing

Free drawing on a pop-up canvas; for `binary` fields storing image data or `many-to-one` fields referencing `com.axelor.meta.db.MetaFile`.

```xml
<field name="signature" widget="drawing" />
<field name="signature" widget="drawing" x-stroke-width="2" x-stroke-color="red" />
<field name="signature" widget="drawing" x-stroke-width="1.5" x-stroke-color="aqua" x-drawing-height="800" x-drawing-width="700" />
```

![Drawing widget](widgets/drawing.png)
![Drawing widget 2](widgets/drawing-2.png)

Attributes:

- `x-stroke-width`: The stroke width. Default to 0.5.
- `x-stroke-color`: The stroke color. Can be any color name. Default to black.
- `x-drawing-height`: The drawing height in px. Default to 200.
- `x-drawing-width`: The drawing width in px. Default to 500.

---

## Barcode

For `string` fields; displayed as a barcode in readonly mode.

```xml
<field name="name" widget="Barcode" />
<field name="gtin" widget="Barcode" x-barcode-format="EAN13" />
<field name="codabar" widget="Barcode" height="50" x-barcode-line-color="red" x-barcode-width="3" x-barcode-background-color="#ccffff" x-barcode-format="codabar" />
```

![Barcode widget](widgets/barcode.png)
![Barcode widget 2](widgets/barcode-2.png)
![Barcode widget 3](widgets/barcode-3.png)

Attributes:

- `height`: The barcode height in px. Default to `100`.
- `x-barcode-width`: The bar width in px. Default to `2`.
- `x-barcode-line-color`: The html color of the bars and the text. Default to `#000000`.
- `x-barcode-background-color`: The html background color. Default to `#ffffff`.
- `x-barcode-display-value`: Whether to display the value under the barcode. Default to `true`.
- `x-barcode-format`: The barcode format. Accepted formats are: `CODE128`, `EAN13`, `EAN8`, `UPC`, `CODE39`, `ITF14`, `Codabar`. Default to `CODE128`.

---

## QrCode

For `string` fields; displayed as a QR Code in readonly mode.

```xml
<field name="url" widget="QrCode" height="200" />
```

![QrCode widget](widgets/qrcode.png)

Attributes:

- `height`: The QR Code height in px. Default to 140.

---

## Button

Clickable button on a form.

```xml
<button name="customBtn" title="Click Me!" onClick="actions" prompt="This is a confirmation message." icon="check-square" />
<button name="customBtn" title="Button" link="https://axelor.com" />
```

![Button widget](widgets/button.png)
![Button widget 2](widgets/button-2.png)

Attributes:

- `onClick`: action to execute on click event
- `prompt`: confirmation message before performing client action
- `link`: If specified then the button is rendered as a link.
  Use empty value if you only need a link effect and perform actual action with onClick.
- `icon`: button icon (an image or an icon)
- `iconHover`: button icon on mouse hover (an image or an icon)

---

## Progress

Progress bar.

```xml
<field name="progress" title="Progress" widget="Progress" x-colors="r:24,y:49,b:74,g:100" />
```

![Progress widget](widgets/progress.png)

Attributes:

- `min`: number value to specify minimum range for progress (default to `0`)
- `max`: number value to specify maximum range for progress (default to `100`)
- `x-colors`: color options to configure the bar color (default to `r:24,y:49,b:74,g:100`)

`x-colors` takes four colors; with `r:24,y:49,b:74,g:100` the bar color by percentage is:

- red (r) - if percentage value in range [0, 24]
- yellow (y) - if percentage value in range [25, 49]
- blue (b) - if percentage value in range [50, 74]
- green (g) - if percentage value in range [75, 100]

---

## SelectProgress

For selection fields: a selection in edit mode, a `Progress` widget in readonly mode.

```xml
<selection name="select.progress.selection">
  <option value="0">None</option>
  <option value="50">Half</option>
  <option value="100">Full</option>
</selection>

<field name="selectProgress" widget="SelectProgress" selection="select.progress.selection"/>
```

![SelectProgress widget](widgets/select-progress.png)
![SelectProgress widget 2](widgets/select-progress-2.png)

---

## NavSelect

Breadcrumb-like widget for selection fields.

```xml
<field name="status" widget="NavSelect" />
```

![NavSelect widget](widgets/nav-select.png)

---

## Stepper

For `selection`, `enum` and `many-to-one` fields; indicates progress through a multi-step process.

```xml
<field name="status" widget="Stepper" />
<field name="stepper" widget="Stepper" x-stepper-show-description="true" x-stepper-type="icon" x-stepper-completed="false" selection="stepper.process.selection"/>
```

![Stepper widget](widgets/stepper.png)
![Stepper widget 2](widgets/stepper-2.png)

Attributes:

- `x-stepper-show-description`: If true, display description below label. Not supported on reference fields. Default to `false`.
- `x-stepper-type`: If value is "icon", display icon instead of numeric indicator. Not supported on reference fields. Default to `numeric`.
- `x-stepper-completed`: If true, the current step indicator is fully colored instead of having a simple border. Default to `true`.

---

## RadioSelect

For selection fields; radio selection list.

```xml
<field name="status" widget="RadioSelect" />
```

![RadioSelect widget](widgets/radio-select.png)

Attributes:

- `x-direction`: If value is "vertical", renders the radio list vertically. Default to horizontal.

---

## CheckboxSelect

Same as `RadioSelect` but with a checkbox list; `x-direction` as in `RadioSelect`.

```xml
<field name="status" widget="CheckboxSelect" />
```

![CheckboxSelect widget](widgets/checkbox-select.png)

---

## ImageSelect

For selection fields whose option `icon` is an image url or a font icon; without `icon` the value is used as icon.

Attributes:

- `x-labels`: show the selection text. Default to `true`.

```xml
<field name="IconSelect" selection="my.social.network.selection" widget="ImageSelect" title="Social network"/>

<selection name="my.social.network.selection">
   <option value="1" icon="discord">Discord</option>
   <option value="2" icon="facebook">Facebook</option>
   <option value="3" icon="instagram">Instagram</option>
   <option value="4" icon="linkedin">Linkedin</option>
   <option value="5" icon="twitter-x">X</option>
</selection>
```

![ImageSelect widget](widgets/image-select.png)

---

## MultiSelect

For selection fields; multiple values displayed as tags. Tag colors come from the option `color` attribute.

```xml
<selection name="product.color.selection">
  <option value="black" color="black ">Black</option>
  <option value="white" color="white">White</option>
  <option value="gray" color="grey">Gray</option>
  <option value="red" color="red">Red</option>
  <option value="green" color="green">Green</option>
  <option value="blue" color="blue">Blue</option>
  <option value="yellow" color="yellow">Yellow</option>
  <option value="chocolate" color="brown">Brown</option>
  <option value="orange" color="orange">Orange</option>
  <option value="purple" color="purple">Purple</option>
  <option value="pink" color="pink">Pink</option>
</selection>

<field name="colorVariants" widget="MultiSelect" selection="product.color.selection" />
```

![MultiSelect widget](widgets/multi-select.png)

Attributes:

- `x-selection-show-checkbox`: Show checkbox. Default to false.

---

## SingleSelect

For selection fields; a single value displayed as a tag. Tag colors come from the option `color` attribute.

```xml
<selection name="order.status.selection">
  <option value="DRAFT" color="blue">Draft</option>
  <option value="OPEN" color="yellow">Open</option>
  <option value="CANCELED" color="red">Canceled</option>
  <option value="CLOSED" color="green">Closed</option>
</selection>

<field name="orderStatus" widget="SingleSelect" selection="order.status.selection"/>
```

![SingleSelect widget](widgets/single-select.png)

---

## SuggestBox

For `many-to-one` or `one-to-one` fields; suggestion list of matching records (like selection fields).

```xml
<field name="title" widget="SuggestBox"/>
```

![SuggestBox widget](widgets/suggest-box.png)

---

## Tag

For `many-to-one`/`one-to-one` fields; a single record displayed as a tag. Also supported in grid views.

```xml
<field name="category" widget="Tag"/>
```

![Tag widget](widgets/tag.png)

Attributes:

- `x-color-field`: specify the tag color field that should either use selection `color.name.selection` or a hexadecimal value.
- `x-image-field`: specify the image field to use.

---

## Tags

For `many-to-many` fields; multiple values displayed as tags.
`TagSelect` is the former, deprecated name: use `Tags`.

```xml
<field name="circles" widget="Tags"/>
```

![Tags widget](widgets/tags.png)

Attributes:

- `x-color-field`: specify the tag color field that should either use selection `color.name.selection`. From version _7.2.1_, it also accepts a hexadecimal value.
- `x-image-field`: specify the image field to use.

Also supported in grid views, where `x-color-field` is not supported.

> **⚠️ Caution:** Excessive use of `Tags` in grids views can cause performance issue during rendering due to dynamic calculation of items depending on the available column width.

Available tag color values for `MultiSelect`, `SingleSelect`, `Tags` and `Tag`:

```xml
<selection name="color.name.selection">
  <option value="red" color="red">Red</option>
  <option value="pink" color="pink">Pink</option>
  <option value="purple" color="purple">Purple</option>
  <option value="deeppurple" color="deeppurple">Deep Purple</option>
  <option value="indigo" color="indigo">Indigo</option>
  <option value="blue" color="blue">Blue</option>
  <option value="lightblue" color="lightblue">Light Blue</option>
  <option value="cyan" color="cyan">Cyan</option>
  <option value="teal" color="teal">Teal</option>
  <option value="green" color="green">Green</option>
  <option value="lightgreen" color="lightgreen">Light Green</option>
  <option value="lime" color="lime">Lime</option>
  <option value="yellow" color="yellow">Yellow</option>
  <option value="amber" color="amber">Amber</option>
  <option value="orange" color="orange">Orange</option>
  <option value="deeporange" color="deeporange">Deep Orange</option>
  <option value="brown" color="brown">Brown</option>
  <option value="grey" color="grey">Grey</option>
  <option value="bluegrey" color="bluegrey">Blue Grey</option>
  <option value="black" color="black">Black</option>
  <option value="white" color="white">White</option>
</selection>
```

---

## RefSelect

References a record of one of several types (e.g. an `Email` linking an `Invoice`, a `SaleOrder` or a `Contact`), which a `ManyToOne` cannot do.
Requires two fields in the entity and a selection of types:

```xml
<entity ...>
  ...
  <string name="reference" /> <!-- 1 - will store the reference object type name -->
  <integer name="referenceId" /> <!-- 2 - will store the reference record id -->
</entity>
```

```xml
<selection name="my.reference.select">
  <option value="com.axelor.sale.db.Order">SaleOrder</option> <!-- 1 - define selection option with fully qualified type name as value -->
  <option value="com.axelor.contact.db.Contact" data-domain="self.email LIKE '%gmail%'" data-grid="my-custom-grid-view">Contact</option> <!-- 2 - you can define extra attributes using `data-` prefix -->
</selection>
```

```xml
<form ...>
  ...
  <field name="reference" selection="my.reference.select" widget="RefSelect" />
</form>
```

![RefSelect widget](widgets/ref-select.png)
![RefSelect widget 2](widgets/ref-select-2.png)

Attributes:

- `x-related`: specify related field. Default to fieldName + "Id" concatenated (reference => referenceId).

> **Note:** Use `data-grid` or `data-form` attributes to specify different views.

---

## RefLink

Same as [RefSelect](#refselect) in edit mode; in readonly mode only the link to the record is displayed (no type).

![RefLink widget](widgets/ref-link.png)

Example from `TeamTask`:

```xml
<field name="relatedModel" title="Link" widget="RefLink" selection="team.task.links" x-related="relatedId" />
```

Attributes:

- `x-related`: specify related field. Default to fieldName + "Id" concatenated (reference => referenceId).

---

## ImageLink

Edit mode: `string` input (interpolated string value); readonly mode: Image widget with that value as src.

```xml
<field name="imageLink" widget="ImageLink" />
```

![ImageLink widget](widgets/image-link.png)
![ImageLink widget 2](widgets/image-link-2.png)

---

## EvalRefSelect

![EvalRefSelect widget](widgets/eval-ref-select.png)

Selects a reference value whose target model is dynamic. Required attributes:

- `x-eval-target`: expression to find target model
- `x-eval-target-name`: expression to find target model name field
- `x-eval-value`: expression to get/set reference value (id)
- `x-eval-title`: expression to get/set reference title (name value)

Example from `MetaJsonField`:

```xml
<field name="contextFieldValue" widget="eval-ref-select" x-eval-target="contextFieldTarget" x-eval-target-name="contextFieldTargetName" x-eval-value="contextFieldValue" x-eval-title="contextFieldTitle" />
```

---

## RefText

![RefText widget](widgets/ref-text.png)

Selects a string field value of a record.

- `x-target`: target model
- `x-target-name`: target model name field
- `x-target-search`: optional additional field value in selection list, displayed as `x-target-name` (`x-target-search`)
- `x-domain`: optional domain filter on target model

Model name of a meta model:

```xml
<field name="model" required="true" widget="ref-text" x-target="com.axelor.meta.db.MetaModel" x-target-name="fullName" />
```

Name of a meta view, with module name in the list and a domain filter:

```xml
<field name="view" widget="ref-text" x-target="com.axelor.meta.db.MetaView" x-target-name="name" x-target-search="module" x-domain="self.model = :model AND self.type IN ('form', 'grid')" />
```

---

## CodeEditor

Code editor for `string` fields.

```xml
<field name="script" widget="code-editor" x-code-syntax="xml"/>
```

![CodeEditor widget](widgets/code-editor.png)

Attributes:

- `x-code-syntax`: syntax highlighting
- `x-code-theme`: theme to style the editor. If not defined, use the default theme.

> **⚠️ Warning:** As part of the new v7 front-end built on top of React, `x-code-theme` is no more supported. It will be
> re-added in a future version.

---

## HTML

Html editor for `string` fields.

```xml
<field name="note" widget="html"/>
<field name="note" widget="html" x-lite="true"/>
```

![HTML widget](widgets/html.png)
![HTML widget 2](widgets/html-2.png)

Attributes:

- `x-lite`: Show a lighter version of the widget. Default to false.

---

## InfoButton

A button displaying data bound to a record value (real or dummy): bound to the field with the same name as the button, or to the field named in `x-field`.
With `x-field`, button and field are distinct elements: the field's attributes format the value and the button's attributes can change without touching the field.

```xml
<panel>
  <button name="btnTotalAmount" title="Total amount" icon="bar-chart" onClick="check-order-dates,com.axelor.sale.web.SaleOrderController:calculate,save" widget="info-button" x-field="totalAmount"/>
  <field name="totalAmount" hidden="true"/>
</panel>
```

![InfoButton widget](widgets/info-button.png)

---

## Extra Attributes

Besides the common properties, depending on the widget/type:

| Attribute | Description | Default |
|---|---|---|
| `x-bind` | expression to bind to the field value | |
| `x-dirty` | whether the field contributes to the record dirty check | `true` |
| `x-create` | the names of required fields to be used for quick record creation from `select` widget | |
| `x-icon` | specify an icon | |
| `x-icon-hover` | specify an icon for hover state | |
| `x-exclusive` | whether the boolean field used inside the o2m repeat editor should be exclusive | `false` |
| `x-show-icons` | comma-separated list of names of icons to show, or `false` to hide them all. Editor: `edit`, `view`, `select`, `clear`. Multirelational field: `select`, `new`, `edit`, `view`, `remove` | |
| `x-reset-state` | whether to reset dummy field value on form save | `false` |
| `x-can-copy` | whether to allow copy of o2m/m2m field items | `false` |
| `onCopy` | action to call after duplicating record in o2m/m2m grid, used when `x-can-copy` is `true` | |
| `onDelete` | action to call when deleting record in o2m/m2m grid | |
| `x-direction` | layout direction (horizontal, vertical) of some widgets (e.g. `radio-select`) | `horizontal` |
| `x-code-syntax` | syntax highlighting for the code editor widget | |
| `x-order` | specify the order of suggest box list | |
| `x-limit` | specify the maximum number of items in suggest box list | `10` |
| `x-search-limit` | specify the default page limit of search popup | `40` |
| `x-precision` | precision of the decimal value (total number of digits) | |
| `x-scale` | scale of the decimal value (total number of digits in decimal part). It accepts an integer for a fix scale, or a field name for a dynamic evaluation. | `2` |
| `x-accept` | specify the file types the file input should accept: a filename extension or a MIME type (see [MDN doc](https://developer.mozilla.org/en-US/docs/Web/HTML/Element/input/file#unique_file_type_specifiers)) | |
| `x-image-field` | specify the image field to use with `m2o` and `tags`/`tag` widget | |
| `x-popup-maximized` | specify whether to open the `editor`, `selector`, or `all` popups as maximized | |

---

## Expressions

Boolean expressions, evaluated against the current form values, that set a widget's state:

- `showIf` - show the widget
- `hideIf` - hide the widget
- `requiredIf` - mark the widget as required
- `readonlyIf` - mark the widget as readonly
- `validIf` - validate the field

Special variables:

- `$moment(d)` - a helper to convert date to moment.js object
- `$number(d)` - a helper to convert text to number
- `$contains(list, item)` - a helper to check whether list contains the item
- `$readonly()` - whether the widget is readonly
- `$required()` - whether the widget is required
- `$valid([name])` - whether the widget is valid
- `$invalid([name])` - whether the widget is invalid
- `$get(path)` - get the value with dotted path
- `$popup()` - whether the form is a popup
- `$user` - login of current user
- `$group` - group code of current user

```xml
<field name="createDate" readonlyIf="confirmed"/>

<field name="amount" validIf="$number(amount) &gt;= 100" />

<field name="password" validIf="password.length &gt; 5" />
<field name="confirmPassword" validIf="password === confirmPassword" />
```
