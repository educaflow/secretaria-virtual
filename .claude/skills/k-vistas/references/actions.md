# Actions

Actions are defined in xml and change views or objects, call controllers or do specific tasks.
Each action needs a globally unique name (VAR-2.6).

---

## Events

`onNew`, `onLoad`, `onSave`, `onChange`, `onSelect` (relational fields only), `onClick`.
Project rule (events reference an `<action-group>`) → `actions.md` §"Eventos habituales donde se usan".

---

## Context

The context is a map of key-value pair of the current object being edited, plus `__parent__`.
Values of multi-value fields (O2M/M2M) carry a `selected` flag.

Extra attributes:

- `_viewName` - name of the current view
- `_viewType` - type of the current view
- `_views` - all the views defined by current action-view
- `_source` - name of the action source (field name)

---

## Expressions

An expression is either a:

- groovy expression - prefixed with `eval:`
- select expression - JPQL select queries, prefixed with `select:`
- action expression - another action, prefixed with `action:`
- call expression - call a method, prefixed with `call:`
- constant expression - the expression is considered as constant value

Groovy and Java EL can be mixed in the same action definition:

- `expr="eval: ..."` - use groovy
- `expr="select: ..."` - use EL
- `expr="#{...}"` - use EL
- `expr="..."` - return as it is (constant)
- `search="..."` - search expression on `action-record` are handled with EL
- `if="#{...}"` - use EL
- `if="eval: ..."` - use groovy
- `if="select: ..."` - use EL
- `if="..."` - use groovy

### Helper functions

Available in all supported scripting languages:

- `__repo__(modelClass)` - Get a repository for a given model class.
- `__bean__(beanClass)` - Get a bean instance of a given type.

Additionally, in EL:

- `is(Object, Class)` - check whether the given object is instance of the class
- `as(Object, Class)` - cast the object as the given class (generally, casting is automatic in EL but useful to convert context to a model class)
- `str(Object)` - convert object to string (if null, returns empty string "")
- `imp(String)` - import a class by name
- `fmt:text(String, Object...)` - string format helper

```xml
<action-attrs name="action-test">
  <attribute ... if="code == 'some'" expr="eval: __self__?.customer?.fullName" /> <!-- 1 -->
  <attribute ... if="#{code == 'some'}" expr="#{ __self__.customer.fullName }" /> <!-- 2 -->
  <attribute ... expr="call: com.axelor.contact.SomeController:method" /> <!-- 3 -->
  <attribute ... expr="select: s.fullName from Contact s where s.code = :code" /> <!-- 4 -->
</action-attrs>
```

1. standard groovy expressions
2. Java EL expression needs to be wrapped inside `#{...}`, also no need of null value check
3. `call:` expressions are handled with JavaEL
4. `select:` expressions are handled with JavaEL

---

## Built-ins variables

- `__date__` - current date as `LocalDate`
- `__time__` - current datetime as `LocalDateTime`
- `__datetime__` - current datetime as `ZonedDateTime`
- `__user__` - current user
- `__this__` - the record being edited (representing form values)
- `__self__` - the corresponding record from the database
- `__parent__` - the parent record
- `__ref__` - the first selected record in multi-object search view
- `__id__` - ID of the current record
- `__ids__` - list of IDs of the selected records
- `__config__` - global context configuration

---

## Special actions

Position restriction:

- `save`, `validate` - can be used anywhere
- `new`, `close`, `back`, `force-back`, `delete` - can be used at the end only

Semantics and which one the project uses where → `actions.md` §"Acciones predefinidas del framework de Axelor".

```xml
<form ...>
  ...
  <!-- save current form before executing some-action,
       and save again at the end -->
  <field name="some" onChange="save,some-action,another-action,save" />
  ...
  <!-- close current view after action is complete -->
  <field name="some" onChange="some-action,close" />
</form>
```

---

## Attrs Action

The `<action-attrs>` changes attributes of view items.

```xml
<action-attrs name="order.on-confirm">
  <attribute for="orderDate" name="readonly" expr="confirmed" /> <!-- 1 -->
  <attribute for="name" name="hidden" expr="!id" /> <!-- 2 -->
</action-attrs>
```

1. make the `orderDate` field readonly if order is `confirmed`
2. make the `name` field hidden if the order is not saved yet

| Name | Description |
|---|---|
| **name** | name of the action |

- `<attribute>` - specify the attribute to update
  - `for` - comma-separated list of target field names
  - `name` - the name of the attribute to change
  - `expr` - groovy expression to calculate attribute value
  - `if` - a groovy boolean expression against the current context

Attributes that can be changed:

- `required` - mark the field as required or not
- `readonly` - mark the field as readonly or not
- `hidden` - show/hide the field
- `domain` - change the domain filter of relational field
- `title` - change the title of the field
- `value` or `value:set` - the value to set
- `value:add` - add a new item to the multi-valued relational field
- `value:del` - remove an item from the multi-valued relational field value
- `collapse` - collapsed state of a panel
- `precision` - total number of digits of a decimal value
- `scale` - number of digits in decimal part of a decimal value
- `css` - CSS of an element
- `icon` - icon of an element
- `refresh` - refresh a dashlet
- `selection-in` - The filter on the selection
- `focus` - focus the field
- `active` - open the given panel if included in a panel-tabs
- `url` or `url:set` - change the iframe url in dashlet
- `prompt` - change prompt message of button
- `link` - change the link url of button

---

## Condition Action

The `<action-condition>` checks the validity of a field and shows a message under the field.

```xml
<action-condition name="check-order-dates">
  <check field="orderDate"/>
  <check field="createDate"/>
  <check field="createDate" if="orderDate &gt; createDate" error="Order creation date is in the future."/>
</action-condition>
```

- `<check>` - define a check
  - `field` - name of the field
  - `error` - error message; if not specified, a default message is displayed
  - `if` - a boolean expression against the current context; if not specified, it checks if the field is null

---

## Group Action

The `<action-group>` gathers actions.

```xml
<action-group name="action-validate-invoice">
  <action name="act1"/>
  <action name="act2"/>
  <action name="act3" if="invoiceDate"/>
</action-group>
```

| Name     | Description        |
|----------|--------------------|
| **name** | name of the action |

- `<action>` - define an action
  - `name` - name of the action
  - `if` - a boolean expression against the current context

---

## Method Action

The `<action-method>` calls a controller method.

```xml
<action-method name="act.hello">
  <call class="com.axelor.contact.web.HelloController" method="say"/>
</action-method>
```

| Name     | Description        |
|----------|--------------------|
| **name** | name of the action |

- `<call>` - define a call
  - `class` - fully qualified name of the target class
  - `method` - method name

`action-method` can also be called with arbitrary arguments and its result assigned to any field:

```java
import com.axelor.meta.CallMethod;

public class Hello {

  @CallMethod
  public String say(String what) {
    return "About: " + what;
  }
}
```

```xml
<action-method name="act.hello">
  <call class="com.axelor.contact.web.HelloController" method="say(fullName)"/>
</action-method>
```

---

## Record Action

The `<action-record>` constructs an object with some values.

```xml
<action-record name="default-order-record" model="com.axelor.sale.db.Order">
  <field name="customer" expr="action:default-customer-record" if="!_contact"/>
  <field name="customer" expr="eval: _contact" if="_contact"/>
  <field name="orderDate" expr="eval: __date__"/>
  <field name="createDate" expr="eval: __date__"/>
  <field name="items" expr="action:default-orderline-record"/>
</action-record>
```

| Name      | Description                                                                             |
|-----------|-----------------------------------------------------------------------------------------|
| **name**  | name of the action                                                                      |
| **model** | the domain model to construct the object of                                             |
| search    | search for existing record before creating new                                          |
| ref       | reference to the existing record from context, gets preference over `search`            |
| copy      | if record is found, whether to create a copy of it                                      |
| saveIf    | save if the given expression is true and `id` is `null` or `version` value is provided. |

- `<field>` - define a field to update
  - `name` - name of the field
  - `expr` - expression to execute to get the value
  - `if` - a groovy boolean expression against the current context
  - `copy` - if the expression return a model object, whether to copy it

`expr` format:

- `eval: ...` - evaluate as groovy expression
- `call: ...` - call a given controller method
- `action: ...` - call a given action
- `select: ...` - execute a select query and return first matched record
- `select[]: ...` - execute a select query and return all matched records
- `...` - if none of the above, consider the expression as static value

---

## Script Action

The `<action-script>` is a controller method written in a scripting language.

```xml
<action-script name="create.invoice" model="com.axelor.sale.db.Order"> <!-- 1 --> <!-- 2 -->
  <script language="js" transactional="true"> <!-- 3 --> <!-- 4 -->
  <![CDATA[
  var req = $request; <!-- 5 -->
  var res = $response; <!-- 6 -->
  var so = req.context;
  var invoice = new Invoice();
  invoice.date = so.confirmDate;
  // prepare invoice lines from sale order
  //TODO: invoice.invoiceLines = listOf(...);

  // if you want to save invoice
  //invoice.saleOrder = em.find(Order.class, so.id);
  //return $em.persist(invoice);

  res.setValue('invoice', invoice);
  res.setReadonly('customer', true);
  // and so on...
  ]]>
  </script>
</action-script>
```

1. the name of the action (required)
2. the name of the context model
3. scripting language to use (required, currently `js` and `groovy` only)
4. whether the code is transactional
5. the `ActionRequest` is available as `$request`
6. the `ActionResponse` is available as `$response`

Variables available in script execution context:

| Name        | Description                                                       |
|-------------|-------------------------------------------------------------------|
| `$request`  | the `ActionRequest`                                               |
| `$response` | the `ActionResponse`                                              |
| `$em`       | the `EntityManager` if script is `transactional`                  |
| `$json`     | instance of `MetaJsonRecordRepository` to work with custom models |

Custom models example:

```xml
<action-script name="create.hello" model="com.axelor.meta.db.MetaJsonRecord">
  <script language="js" transactional="true">
  <![CDATA[
    var hello = $json.create('hello'); <!-- 1 -->
    hello.name = "Hello!!!";           <!-- 2 -->

    var world = $json.all('world').by('name', '=', 'World!!!').fetchOne(); <!-- 3 -->
    if (world == null) {
        world = $json.create('world');
        world.name = "World!!!";
        world = $json.save(world); <!-- 4 -->
        // now we can't update world, as it's converted to real instance
    }

    hello.world = world;  <!-- 5 -->

    // return as response values
    $response.values = hello;

  ]]>
  </script>
</action-script>
```

1. create a new empty context for `MetaJsonRecord` for the `hello` model
2. the context allows seamless access to custom field values
3. find a `world` model record by field `name`
4. record(s) intended for relational field values must be saved manually
5. set relational value (m2o)

---

## Validate Action

The `<action-validate>` validates a record: it displays a dialog or a brief notification.

```xml
<action-validate name="action-sale-order-validate">
  <error message="Create Date is in future." if="confirmed &amp;&amp; createDate &gt; __date__"/>
  <error message="Order Date is in future." if="confirmed &amp;&amp; orderDate &gt; __date__"/>
  <alert message="No Sale Order Items. Would you like to continue?" if="confirmed &amp;&amp; !items"/>
</action-validate>
```

| Name     | Description        |
|----------|--------------------|
| **name** | name of the action |

- `<error>` - define an error condition
  - `if` - a boolean expression against the current context
  - `message` - the message to show if condition failed
  - `action` - an action to be executed to make corrective measures
  - `title` - title of the modal/notification, default to `Error`
  - `confirm-btn-title` - title of the confirm button, default to `Ok`
- `<alert>` - define an alert condition
  - `if` - a boolean expression against the current context
  - `message` - the message to show if condition failed
  - `action` - an action to be executed to make corrective measures
  - `title` - title of the modal/notification, default to `Warning`
  - `confirm-btn-title` - title of the confirm button, default to `Ok`
  - `cancel-btn-title` - title of the cancel button, default to `Cancel`
- `<info>` - define an information condition
  - `if` - a boolean expression against the current context
  - `message` - the message to show if condition failed
  - `title` - title of the modal/notification, default to `Information`
  - `confirm-btn-title` - title of the confirm button, default to `Ok`
- `<notify>` - define a notification condition
  - `if` - a boolean expression against the current context
  - `message` - the message to show if condition failed

Effect on pending actions:

- `error` - processing terminated; the error action (if provided) runs when the dialog is closed.
- `alert` - processing halted until confirmed; the alert action (if provided) runs when the dialog is canceled.
- `info` - message shown; pending actions run when the dialog is closed.
- `notify` - pending actions run; a brief popup is shown at the bottom right corner and disappears after 5 seconds if not closed.

---

## Actions & Menus

### View Action

The `<action-view>` opens object views and defines application menu entries.

| Name     | Description                                |
|----------|--------------------------------------------|
| **name** | name of the action                         |
| title    | override the view title                    |
| model    | fully qualified name of the model object   |
| icon     | icon displayed on top-level navigation tab |

- `<view>` - specify the view to use
  - `type` - the view type
  - `name` - the view name
- `<view-param>` - define additional view parameter
  - `name` - parameter name
  - `value` - parameter value
- `<domain>` - specify a domain filter to restrict search (jpql where clause); named parameters are evaluated against the context
- `<context>` - define the base context for the action
  - `name` - context variable name
  - `expr` - context variable value expression

Project usage (`<view>` order, `view-param`s the project always sets) → `actions.md` §"`<action-view>`".

`<view-param>` names:

- `forceEdit` - `true` to force to open in editable mode
- `forceTitle` - `true` to force to use action title instead of view title
- `showArchived` - `true` to include archived records
- `details-view` - `true` to show grid and form views side by side
- `search-filters` - name of custom search filters
- `default-search-filters` - comma-separated list of search filter names to apply by default (used in conjunction with `search-filters`)
- `limit` - maximum number of records per page (grid/cards view) or per column (kanban view)
- `popup` - `true` to open view as popup, `reload` to reload parent upon closing the popup ([details](#popup-reload))
- `popup-save` - `false` to hide OK button used to save record upon closing the popup
- `popup.maximized` - `true` to open as maximized popup
- `popup.show-header` - `false` to hide popup header
- `popup.show-footer` - `false` to hide popup footer
- `show-toolbar` - `false` to hide form toolbar in grid view and from view
- `show-toolbar-grid` - `false` to hide form toolbar only in grid view
- `show-toolbar-form` - `false` to hide form toolbar only in form view
- `show-confirm` - `false` to disable dirty check
- `reload-dotted` - `true` to refresh the grid when switching back from form view
- `download` - `true` to mark view as pointing to a downloadable link
- `kanban-hide-columns` - hide specific columns in kanban (comma separated list of names)
- `kanban-column-width` - desired kanban column width
- `auto-reload` - enable view auto-reloading with value specified in seconds
- `hideActions` - `true` to hide the actions in the search view
- `target` - in case of html view, it opens the link in a new tab. `_blank` opens the url in new browser tab.

<a id="popup-reload"></a>

> **Note:**
> When `<view-param>` `popup` is set to `reload` on a dashlet,
> there is a save confirmation dialog before opening the popup.
> The parent record is then reloaded if the popup is closed via the OK button or close action.

Special context variable names:

- `_showRecord` - show the record by given id in form view
- `_showSingle` - `true` to show the only record in form view
- `__check_version`- `true` to check record version in form view when tab is active

```xml
<action-view name="contact.all" title="Contacts" model="com.axelor.contact.db.Contact"> <!-- 1 -->
  <view type="grid" name="contact-grid"/> <!-- 2 -->
  <view type="form" name="contact-form"/> <!-- 3 -->
</action-view>

<action-view name="contact.friends" title="My Friends" model="com.axelor.contact.db.Contact">
  <view type="grid" name="contact-grid"/>
  <view type="form" name="contact-form"/>
  <domain>self.circle.code = :circleCode</domain> <!-- 4 -->
  <context name="circleCode" expr="friend"/> <!-- 5 -->
</action-view>
```

1. define an `action-view` for the given object
2. use the `contact-grid` view defined for the `grid` view
3. use the `contact-form` view defined for the `form` view
4. define a domain filter (jpql where clause)
5. define a context variable

### Application Menu

`<menuitem>` attributes, `tag-style` values and default visibility rules → `references/menu.md` §"Atributos" and §"Reglas de visibilidad".
Project rules (files, `groups`, `order`, naming) → `menus.md`.

---
