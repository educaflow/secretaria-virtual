# Form View

The form view shows a single record. Modes: `readonly` (field values as html text) and `editable` (field editors).

```xml
<form name="contact-form" title="Contact" model="com.axelor.contact.db.Contact"> <!-- 1 -->
  <panel name="overviewPanel" title="Overview"> <!-- 2 -->
    <field name="fullName" readonly="false"> <!-- 3 -->
      <editor> <!-- 4 -->
        <field name="title" colSpan="3"/>
        <field name="firstName" colSpan="4"/>
        <field name="lastName" colSpan="5"/>
      </editor>
    </field>
    <field name="dateOfBirth" />
    <field name="email">
      <viewer><![CDATA[ <!-- 5 -->
      <>
        <a href={`mailto:${email}`}>{email}</a>
      </>
      ]]></viewer>
    </field>
    <field name="phone">
      <viewer><![CDATA[
        <>
          <a href={`tel:${phone}`}>{phone}</a>
        </>
      ]]></viewer>
    </field>
  </panel>
  <panel name="aboutMePanel" title="About me">
      <field name="notes" showTitle="false" colSpan="12"/>
  </panel>
  <panel-related name="addressesPanel" field="addresses"> <!-- 6 -->
      <field name="street"/>
      <field name="area"/>
      <field name="city"/>
      <field name="state"/>
      <field name="zip"/>
      <field name="country"/>
  </panel-related>
  <panel name="sidebarPanel" sidebar="true"> <!-- 7 -->
    <field name="createdOn"/>
    <field name="createdBy"/>
    <field name="updatedOn"/>
    <field name="updatedBy"/>
  </panel-side>
</form>
```

1. form of the domain model
2. panel grouping fields
3. field bound to the model
4. custom editor of the field
5. custom template to display the value
6. panel-related for o2m/m2m fields
7. panel in the right sidebar

Form attributes:

| Attribute | Description |
|---|---|
| **`name`** | name of the view, duplicates are considered overriding |
| **`model`** | fully qualified name of the domain model |
| **`title`** | the form view title |
| `id` | If overriding some existing one, provide a unique id to identify this one. |
| `editable` | whether the form is editable |
| `readonlyIf` | boolean expression to make form readonly |
| `onNew` | action to call on creating new record |
| `onLoad` | action call when record is loaded |
| `onCopy` | action call when record is copied |
| `onDelete` | action to call when deleting record |
| `onSave` | action to call on saving this form |
| `canNew` | whether to allow creating new record (JavaScript expression) |
| `canEdit` | whether to allow editing record (JavaScript expression) |
| `canDelete` | whether to allow deleting record (JavaScript expression) |
| `canCopy` | whether to allow copying record (JavaScript expression) |
| `canArchive` | whether to allow archiving/unarchiving record (JavaScript expression) |
| `canSave` | whether to allow saving record (JavaScript expression) |
| `canAttach` | whether to allow attaching files to record (JavaScript expression) |
| `width` | The preferred width style of the view: `mini`, `mid`, `large` or `*` (occupy all the available width). |

Responsive layout of 12 columns: the first 8 hold the main panels and the last 4 the sidebar panels; without sidebar panels the main panels take all 12.

---

## Panels

- `panel` - 12 columns, for simple fields
- `panel-tabs` - child panels as notebook tabs
- `panel-stack` - attached child panels
- `panel-related` - o2m/m2m fields
- `panel-include` - includes another panel form
- `panel-dashlet` - embeds other views

### Panel

| Attribute | Description |
|---|---|
| **`title`** | title of the panel |
| `name` | name of the panel |
| `colSpan` | number of columns taken by the widget |
| `colOffset` | number of empty columns left before the widget |
| `itemSpan` | default span for child items |
| `hidden` | whether to hide the widget |
| `hideIf` | boolean expression to hide the panel |
| `readonly` | whether the widget should be considered readonly |
| `readonlyIf` | boolean expression to mark the panel readonly |
| `showIf` | boolean expression to show the panel |
| `onTabSelect` | an action to execute when the panel tab is selected (if it's top-level in panel-tabs) |
| `showFrame` | whether to show frame around the panel |
| `showTitle` | whether to show the panel title |
| `sidebar` | whether to show this panel in sidebar |
| `attached` | whether to attach the panel with previous one |
| `stacked` | whether the stack panel items |
| `if-module` | use the widget if the given module is installed |
| `canCollapse` | specify whether the panel is collapsible |
| `collapseIf` | specify a boolean expression to collapse/expend this panel |
| `help` | help text displayed on mouse hover |

```xml
<panel title="Overview">
  <!-- widgets -->
</panel-tabs>
```

### Panel Tabs

Other panels shown as notebook tabs. All `panel` attributes except `itemSpan`, `title` and `showTitle`.

```xml
<panel-tabs>
  <panel-related field="relatedField"/>
  <panel title="Notes">
    <!-- widgets -->
  </panel>
</panel-tabs>
```

### Panel Stack

Child panels placed one by one. All `panel` attributes except `itemSpan`, `title` and `showTitle`.

```xml
<panel-stack showIf="color">
  <panel title="Page 1" showIf="color == 'black'"/>
  <panel title="Page 2" showIf="color == 'white'"/>
  <panel title="Page 3" showIf="color == 'gray'"/>
</panel-stack>
```

### Panel Related

Grid widget for o2m/m2m fields, shown below the normal panels. All `panel` and `relational` attributes except `itemSpan`, plus:

| Attribute     | Description                                                                                               |
|---------------|-----------------------------------------------------------------------------------------------------------|
| **`field`**   | title of the panel                                                                                        |
| `editable`    | whether the grid is inline editable                                                                       |
| `orderBy`     | comma-separated list of field names to sort the records                                                   |
| `onNew`       | action to call on creating new record                                                                     |
| `onChange`    | action to call when field value is changed                                                                |
| `canMove`     | whether to allow re-ordering of rows with drag & drop                                                     |
| `height`      | number of rows (not pixel height)                                                                         |
| `x-selector`  | specify the row selection control: `checkbox` (default) to show checkbox selection, `none` to disable it. |
| `edit-window` | display mode of edit window for relational fields. Can be `self`, `blank` or `popup` (default value).     |
| `widget`      | name of the widget to be used on the collection field: `tags`, `master-detail`, `expandable`, `tree-grid` |
| `showFooter`  | If showFooter="false" hide the footer                                                                     |

> **⚠️ Important:** With `canMove`, sequencing is done on field specified by `orderBy`, and it must be only one integer field. If not specified, not sequencing is done.
> On one-to-many/many-to-many grids, `orderBy` is required with `canMove`, except for dummy fields.

```xml
<panel-related field="addresses">
  <!-- grid widgets -->
</panel-related>
```

> **Note:** See widgets [Tags](widgets.md#tags), [MasterDetail](widgets.md#masterdetail), [Expandable](widgets.md#expandable) and [TreeGrid](widgets.md#treegrid) for usage and available widget attributes.

### Panel Include

| Attribute | Description |
|---|---|
| **`view`** | Name of an existing view |
| `from` | Name of the module from which the view should be included |
| `if-module` | use the widget if the given module is installed |

```xml
<panel-include view="product-from" from="axelor-sale"/>
```

### Panel Dashlet

Embeds other views (chart, portlet, iframe…).

| Attribute | Description |
|---|---|
| **`action`** | |
| `name` | name of the panel |
| `title` | title of the panel |
| `canSearch` | enable search header (for grid views) or search box (for card views) |
| `height` | height taken by the widget |
| `colSpan` | number of columns taken by the widget |
| `colOffset` | number of empty columns left before the widget |
| `hidden` | whether to hide the widget |
| `hideIf` | boolean expression to hide the panel |
| `readonly` | whether the widget should be considered readonly |
| `readonlyIf` | boolean expression to mark the panel readonly |
| `showIf` | boolean expression to show the panel |
| `showTitle` | whether to show the panel title |
| `if-module` | use the widget if the given module is installed |

```xml
<panel-dashlet action="chart:chart.sales.per.month"/>
```

---

## Panel Widgets

- `menu` - custom menu for the panel
- `field` - binds a model field, picks the widget automatically
- `spacer` - skips a cell
- `separator` - boundary
- `label` - static label (prefer `static`)
- `static` - static text
- `help` - static help information
- `button` - executes an action
- `button-group` - group of buttons
- `panel`, `panel-dashlet`, `panel-include`, `panel-related` - embedded panels

Most common field properties: `name`, `hidden`, `readonly`, `required`.

---

## Dummy fields

Fields not bound to the model, used to provide additional context.

```xml
<!-- string field if type is not specified -->
<field name="some" />
<!-- integer field, prefixed with $ to avoid dirty flag -->
<field name="$another" type="integer" min="1" max="100" />

<!-- relational fields -->
<field name="some" type="many-to-one" x-target="com.axelor.contact.db.Contact" x-target-name="fullName" />
```

`x-dirty="false"` avoids the dirty flag on the form when the field is updated.

Legacy way: `$` prefix on the field name (deprecated, scheduled to be removed). Rules:

- server side: set the value with the `$` prefix, read it without it.
- client side: always access it with the `$` prefix.

```xml
<field name="some" x-dirty="false"/>
<field name="$another" type="integer"/>
```

---

## Field editor

Custom editor with an `<editor>` child element on a field.

```xml
<!-- editor for a computed field -->
<field name="fullName">
  <editor>
    <field name="title" />
    <field name="firstName" />
    <field name="lastName" />
  </editor>
</field>

<!-- editor for a many-to-one field -->
<field name="customer">
  <editor x-viewer="true">
    <field name="firstName" />
    <field name="lastName" />
    <field name="email" />
  </editor>
</field>

<!-- editor for a one-to-many field -->
<field name="emails">
  <editor layout="table" onNew="compute-default-email">
    <field name="email" />
    <field name="primary" widget="toggle" x-icon="star" x-icon-active="star-fill" x-exclusive="true" />
    <field name="optOut" widget="toggle" x-icon="ban" />
    <field name="invalid" widget="toggle" x-icon="exclamation-circle-fill" />
  </editor>
</field>
```

`editor` properties:

- `layout` - `panel` (default) or `table`
- `onNew` - action on creating a new record (one-to-many editors only)
- `x-viewer` - treat the editor as viewer
- `x-show-titles` - show titles on editor fields
- `x-show-on-new` - show the editor when creating a new record

`toggle` widget (boolean flags in one-to-many editors):

- `x-icon` - icon when the value is unset or `false`
- `x-icon-active` - icon when the value is `true`
- `x-exclusive` - if `true`, only one line of the o2m list can be `true`

Widgets allowed in an `editor`: `field`, `button`, `spacer`, `separator`, `label`, `panel`.

---

## Field viewer

Custom template with a `<viewer>` child element on a field.

```xml
<!-- custom viewer on a normal field -->
<field name="customer">
  <viewer><![CDATA[
    <>
      <strong>{fullName}</strong>
    </>
  ]]></viewer>
</field>

<!-- custom viewer on a many-to-one field -->
<field name="customer">
  <viewer depends="fullName,email"><![CDATA[
    <>
      <a href=`mailto:${email}`>{email}</a>
    </>
  ]]></viewer>
</field>

<!-- customer viewer on a one-to-many field -->
<field name="emails">
  <viewer><![CDATA[
    <>
      <a href={`mailto:${email}`}>{email}</a>
    </>
  ]]></viewer>
</field>
```

Fields used by the viewer but not in the form view MUST be listed, comma separated, in `depends=""`.

Template helpers:

- `$get(name)` - nested value
- `$moment(date)` - date as `moment.js` instance
- `$number(value)` - text as number
- `$image(fieldName)` - image url of the image field
- `$fmt(fieldName)` - formatted value of the field

---

## Field tooltip

A `<tooltip>` template on a field shows extra information on mouse over.

```xml
<field name="customer">
  <tooltip depends="fullName">
  <![CDATA[
    <>
      <strong>Name: </strong><span>{fullName}</span>
    </>
  ]]>
  </tooltip>
</field>
```
