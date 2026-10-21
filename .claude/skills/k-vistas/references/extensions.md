# Extension Views

An _extension view_ alters a form or grid view: same `name`, a unique `id`, and `extension="true"`.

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
| `target` | [XPath expression](https://www.w3.org/TR/1999/REC-xpath-19991116/) to select the target element of the extension operation (extend operation is performed on the first match only) |
| `if-feature` | name of a feature and only apply this extension if this feature is enabled _(optional)_ |
| `if-module` | name of a module and only apply this extension if this module is installed _(optional)_ |

`if-feature` works with a class extending `com.axelor.app.AppConfig`, specified by `application.config-provider` in `axelor-config.properties`:

```java
import com.axelor.app.AppConfig;

public class AppService implements AppConfig {

  @Override
  public boolean hasFeature(String featureName) {
    // Return whether the feature is enabled.
  }
}
```

### insert

Insert elements at a position relative to the target element.

```xml
<insert position="before|after|inside">
  <!-- Elements to insert -->
</insert>
```

| Attribute | Description |
|---|---|
| `position` | position where to insert these elements, relative to the target element: `before`, `after`, or `inside` |

### replace

Replace the target element by the specified elements; with no elements, the target element is removed.
Only one `replace` operation may be applied to one target element.

```xml
<replace>
  <!-- Elements to replace the target element with -->
</replace>
```

### move

Move a source element to a position relative to the target element.

```xml
<move position="before|after|inside" source="<XPath expression>"/>
```

| Attribute | Description |
|---|---|
| `position` | position where to move this source element, relative to the target element: `before`, `after`, or `inside` |
| `source` | [XPath expression](https://www.w3.org/TR/1999/REC-xpath-19991116/) to select the source element of the `move` operation |

### attribute

Change an attribute on the target element; an empty value removes the attribute.

```xml
<attribute name="<attribute name>" value="<attribute value>"/>
```

| Attribute | Description |
|---|---|
| `name` | name of the attribute to change |
| `value` | new value of the attribute |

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
