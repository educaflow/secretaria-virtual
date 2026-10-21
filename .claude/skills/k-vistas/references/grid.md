# Grid View

The grid view shows data in a list with several columns.
As it fetches many records, show only important information.

```xml
<grid name="contact-grid" title="Contacts" model="com.axelor.contact.db.Contact">
  <field name="fullName" />
  <field name="email" />
  <field name="phone" />
  <field name="dateOfBirth" />
</grid>
```

Attributes of `<grid>`:

| Attribute | Description |
|---|---|
| **`name`** | name of the view, duplicate name is considered as overriding |
| **`model`** | the fully qualified name of the domain model this view belongs to |
| **`title`** | the grid title |
| `id` | if overriding some existing one, provide a unique id to identify this one |
| `editable` | whether the grid is inline editable |
| `orderBy` | comma-separated list of field names to sort the records |
| `groupBy` | comma-separated list of field names to group the records |
| `edit-icon` | whether to show edit icon in first column (default true) |
| `customSearch` | whether advanced custom search is enabled |
| `freeSearch` | specify the free-search mode: 'all' (default), 'none', or comma-separated list of field names |
| `canNew` | whether to allow creating new records |
| `canEdit` | whether to allow editing records |
| `canDelete` | whether to allow deleting records |
| `canSave` | whether to allow saving records |
| `canMove` | whether to allow re-ordering of rows with drag & drop |
| `canArchive` | whether to allow archiving/unarchiving records |
| `widget` | name of the widget to be used in the grid: `expandable`/`tree-grid` |
| `x-no-fetch` | whether to fetch initial records |
| `x-selector` | specify the row selection control: `checkbox` (default) to show checkbox selection, `none` to disable it. |
| `onSave` | action to call on saving form in editable grid |
| `onDelete` | action to call when deleting selected records |

- With `canMove`, sequencing is done on the single integer field given by `orderBy`; on a top-level grid `orderBy` is required with `canMove`.
- With `editable="true"`, `Enter` commits the current row; on the last row it also adds a new one.
- `widget="expandable"` / `widget="tree-grid"`: see `widgets.md` §"Expandable" and §"TreeGrid". On a top-level grid `x-expand-all` is not supported.
- TreeGrid limitations: first-level rows are added at the bottom only; `Ctrl+Enter` to add a subitem is not supported on first-level rows; grid `onSave` is not supported on subitems.

Child items, in this order: `help` (first child), `field`, `button`, `toolbar`, `menubar`, `hilite`, `summary-bar` (after all `field`/`button`).

---

## Help

`help` is a **child element** (the `help` attribute exists only on fields/widgets) and MUST be the **first** child of `<grid>` (VAR-8.3). → `grids.md` §"Mensaje de ayuda (`<help>`)".

---

## Field

A `<field>` defines a column bound to a field of the domain model. → `grids.md` §"Field".

| Attribute | Description |
|---|---|
| **`name`** | name of the field |
| `title` | title to be shown as column header, calculated if not provided |

Fields also accept the attributes of form view fields; they are used by the inline editors.

---

## Button

A `<button>` puts a button on every row.

| Attribute | Description |
|---|---|
| **`name`** | name of the button |
| `title` | title text for the button |
| `icon` | name of the icon to show |
| `prompt` | text to show if confirmation is required when button is clicked |
| **`onClick`** | the name of the action to execute when button is clicked |
| `css` | custom CSS class to apply |

---

## Toolbar

Custom buttons shown along with the top toolbar.

```xml
<toolbar>
  <button name="btnPrint" icon="printer" title="Print" onClick="act1"/>
  <button name="btnExport" icon="rocket-takeoff-fill" title="Export" onClick="act2"/>
</toolbar>
```

When the grid is a child of a form view or a dashlet, only the first three buttons are displayed.

---

## Menubar

Custom menus shown in the top toolbar.

```xml
<menubar>
  <menu title="Actions" icon="img/address-book.png" showTitle="false">
    <item title="Send Greetings" action="act1"/>
    <item title="Home Page" action="act2"/>
    <divider/>
    <item title="Test" action="act3"/>
  </menu>
  ...
</menubar>
```

When the grid is a child of a form view or a dashlet, only the first menu is displayed.

---

## Hilite

`<hilite>` on the grid highlights whole rows; on a `<field>` it highlights that cell.

```xml
<grid ...>
  <hilite background="warning" if="$contains(email, 'gmeil.com')"/>
  ...
</grid>
```

| Attribute | Description |
|---|---|
| **`if`** | boolean expression |
| `color` | name of the text color style |
| `background` | name of the background color style |
| `strong` | whether to show text in bold fonts |

Color & background styles:

| Style | Description |
|---|---|
| `default` | do not highlight |
| `primary` | highlight style to show some importance |
| `warning` | highlight style to show warning |
| `success` | highlight style to indicate success |
| `danger` | highlight style to show criticality |
| `info` | highlight style to indicate information |

Also available as colors: `red`, `pink`, `purple`, `deeppurple`, `indigo`, `blue`, `lightblue`, `cyan`, `teal`, `green`, `lightgreen`, `lime`, `yellow`, `amber`, `orange`, `deeporange`, `brown`, `grey`, `bluegrey`, `black`, `white`.

---

## Summary bar

`<summary-bar>` shows a summary row at the bottom of the grid and MUST come after all grid `<field>` and `<button>` items.

```xml
<summary-bar>
  <field name="totalAmount" aggregate="sum" title="All sum" on="page" />
  <field name="totalAmount" aggregate="sum" title="Selected sum" on="selection" align="end" />

  <field name="totalAmount" aggregate="avg" title="All avg" on="page" />
  <field name="totalAmount" aggregate="avg" title="Selected avg" on="selection" align="end" />

  <call action="com.axelor.sale.web.SaleOrderController:fetchSummary">
    <field name="allTotal" type="decimal" title="All total" align="end" />
  </call>
</summary-bar>
```

| Attribute | Description |
|---|---|
| `hint` | Optional placeholder text displayed when no summary values are available (for example, when no rows are selected) |

### Field

Aggregation performed in the summary bar.

| Attribute | Description |
|---|---|
| **`name`** | Name of the field to aggregate. Used for value formatting based on grid field metadata |
| **`aggregate`** | Aggregation function to apply: `sum` \| `min` \| `max` \| `avg` \| `count` \| `median` |
| **`on`** | Defines the aggregation scope: `selection` \| `page` (selection – summary based on selected records, page - summary of currently displayed records) |
| **`title`** | Label shown in the summary bar |
| `align` | Horizontal alignment of the summary block: `start` \| `end`. (Default: start) |

### Call

Summary block whose values are computed on the server (typically over the entire dataset).
Only supported on a main grid view: used for a collection field, the action call is skipped.

| Attribute | Description |
|---|---|
| **`action`** | Action method used to retrieve summary values |

```java
public void fetchSummary(ActionRequest request, ActionResponse response) {
    var allTotal =
        JPA.em()
            .createQuery("SELECT SUM(self.totalAmount) FROM Order AS self", BigDecimal.class)
            .getSingleResult();
    response.setValue("allTotal", allTotal); // Response can set several values
}
```

#### Field

A summary value returned by the `<call>` action.

| Attribute | Description |
|---|---|
| **`name`** | key used to retrieve the value from the action result |
| **`title`** | label shown in the summary bar |
| `type` | type hint for formatting when the field does not exist in the grid. (Default: string) |
| `align` | Horizontal alignment of the summary block: `start` \| `end`. (Default: start) |

---

## Advanced search

`<search-filters>` customizes the advanced search (nested fields, o2m/m2m fields).

```xml
<search-filters name="filter-sales" title="Filter Sale Orders" model="com.axelor.sale.db.Order">
  <!-- change title -->
  <field name="name" title="Order Ref." />

  <!-- include nested field -->
  <field name="customer.addresses.city" title="Customer city" />

  <!-- include nested field, but only if the condition is true -->
  <field name="items.product.name" title="Product Name" if="some condition" />

  <!-- hide the field from advanced search -->
  <field name="items" hidden="true" />

  <!-- optionally -->
  <filter title="Confirmed" name="confirmed">
    <domain>self.confirmed = true</domain>
  </filter>

</search-filters>
```

- At least one `<field>` or `<filter>` MUST be present.
- `<filter name>` is used in the list of names of the `default-search-filters` `view-param`.
- Searching on o2m/m2m fields may return duplicate records; there is no generic way to prevent it.

---

## Example

```xml
<grid name="contact-grid" title="Contacts" model="com.axelor.contact.db.Contact" editable="true">
  <toolbar>
    <button name="btnGreetAll" title="Greet" onClick="action.contact.greet.all"/>
  </toolbar>
  <menubar>
    <menu title="Actions">
      <item title="Action 1" action="action.some" />
      <item title="Action 2" action="action.thing" />
    </menu>
  </menubar>
  <hilite background="warning" if="$contains(email, 'gmeil.com')"/>
  <field name="fullName"/>
  <field name="firstName"/>
  <field name="lastName" onChange="com.axelor.contact.web.HelloController:guessEmail"/>
  <field name="email">
    <hilite strong="true" if="$contains(email, 'gmeil.com')"/>
  </field>
  <field name="phone"/>
  <field name="company"/>
  <field name="dateOfBirth">
    <hilite color="danger" strong="true" if="$moment().diff(dateOfBirth, 'years') &lt; 18"/>
  </field>
  <button name="btnGreet" title="Greet" onClick="action.contact.greet" />
</grid>
```
