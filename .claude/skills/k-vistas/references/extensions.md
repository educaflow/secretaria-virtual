# Extension Views

An _extension view_ alters a form or grid view: same `name`, a unique `id`, and `extension="true"`.

## Índice

- Example
- Tags
- Positioning

## Example

```xml
<form name="contact-form" title="Contact" model="com.axelor.contact.db.Contact" id="sale-contact-form" extension="true">

  <!-- Insert a dashlet after Contacts panel. -->
  <extend target="panel[@title='Contacts']">
    <insert position="after">
      <panel-dashlet action="action-view-orders-by-contact" title="Orders"/>
    </insert>
  </extend>

  <!-- Replace fullName field by firstName and lastName fields. -->
  <extend target="//field[@name='fullName']">
    <replace>
      <field name="firstName"/>
      <field name="lastName"/>
    </replace>
  </extend>

  <!-- Move Extra panel before first sidebar panel. -->
  <extend target="panel[@sidebar='true']">
    <move position="before" source="panel[@title='Extra']"/>
  </extend>

  <!-- Change widget attribute on notes field. -->
  <extend target="//field[@name='notes']">
    <attribute name="widget" value="html"/>
  </extend>

  <!-- Change attributes on the root element. -->
  <extend target="/">
    <attribute name="canAttach" value="false"/>
    <attribute name="width" value="large"/>
  </extend>

</form>
```

Extension views generate computed views (`computed="true"`) with a priority higher than the original views', regenerated whenever the extension views or the original views are updated.

## Tags

### extend

One or more `<extend>` tags, each with one or more operations among `insert`, `replace`, `move` and `attribute`:

```xml
<extend target="<XPath expression>" if-feature="<feature name>" if-module="<module name>">
  <!-- One or more extension operations -->
</extend>
```

| Attribute | Description |
|---|---|
| `target` | XPath expression to select the target element of the extension operation (extend operation is performed on the first match only) |
| `if-feature` | name of a feature and only apply this extension if this feature is enabled _(optional)_ |
| `if-module` | name of a module and only apply this extension if this module is installed _(optional)_ |

`if-feature` works with a class implementing `com.axelor.app.AppConfig` (its `boolean hasFeature(String featureName)` says whether the feature is enabled), specified by `application.config-provider` in `axelor-config.properties`.

### insert

Insert elements at a position relative to the target element.

```xml
<insert position="before|after|inside">
  <!-- Elements to insert -->
</insert>
```

### replace

Replace the target element by the specified elements; with no elements, the target element is removed.
Only one `replace` operation may be applied to one target element.

### move

Move a source element to a position relative to the target element.

```xml
<move position="before|after|inside" source="<XPath expression>"/>
```

### attribute

Change an attribute on the target element; an empty value removes the attribute.

```xml
<attribute name="<attribute name>" value="<attribute value>"/>
```

## Positioning

`before`/`after` are relative to the target element, except when the target is `"/"` (root element of the view): `before` = before the first child, `after` = after the last child.
Elements that need to stay on top (`<toolbar>`, `<menubar>`) are dealt with automatically: an insert `before` on `/` lands after them.

```xml
<extend target="/">
  <insert position="before">
    <panel-dashlet action="action-view-orders-by-contact" title="Orders"/>
  </insert>
</extend>
```
