# Models

## Índice

- [Definition](#definition)
  - [strategy](#strategy)
  - [persistable](#persistable)
  - [allocationSize](#allocationsize)
  - [\<module\> tag](#module-tag)
- [Fields](#fields)
  - [Field types](#field-types)
    - [String](#string)
    - [Boolean](#boolean)
    - [Integer](#integer)
    - [Long](#long)
    - [Decimal](#decimal)
    - [Date](#date)
    - [Time](#time)
    - [DateTime](#datetime)
    - [Enum](#enum)
    - [Binary](#binary)
    - [ManyToOne](#manytoone)
    - [OneToOne](#onetoone)
    - [OneToMany](#onetomany)
    - [ManyToMany](#manytomany)
  - [Other usages](#other-usages)
    - [Formula](#formula)
- [Index](#index)
- [Unique Constraint](#unique-constraint)
- [Field Encryption](#field-encryption)
- [Extra Code](#extra-code)
- [Entity Listeners](#entity-listeners)

---

## Definition

Mandatory file header:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<domain-models xmlns="http://axelor.com/xml/ns/domain-models"
  xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
  xsi:schemaLocation="http://axelor.com/xml/ns/domain-models
  https://axelor.com/xml/ns/domain-models/domain-models_8.1.xsd">

  <!-- entity definitions here -->

</domain-models>
```

> **⚠️ Important:** Java reserved keywords can't be used as field names; SQL reserved keywords (PostgreSQL, MySQL & Oracle) can't be used as column names.

Example:

```xml
<module name="contact" package="com.axelor.contact.db" />

<entity name="Contact">
  <many-to-one name="title" ref="Title"/> <!-- 1 -->
  <string name="firstName" required="true" /> <!-- 2 -->
  <string name="lastName" required="true" />

  <string name="fullName" namecolumn="true" search="firstName,lastName"> <!-- 3 -->
    <![CDATA[
    if (firstName == null && lastName == null)
        return null;
    if (title == null)
        return firstName + " " + lastName;
    return title.getName() + " " + firstName + " " + lastName;
  ]]></string>

  <date name="dateOfBirth"/>

  <string name="email" required="true" unique="true" max="100" />
  <string name="phone" max="20" massUpdate="true"/>
  <string name="notes" title="About me" large="true" />

  <one-to-many name="addresses" ref="Address" mappedBy="contact"/> <!-- 4 -->

  <finder-method name="findByName" using="fullName" /> <!-- 5 -->
  <finder-method name="findByEmail" using="email" />
</entity>
```

1 many-to-one `title` → `Title`; 2 string `firstName`; 3 calculated string `fullName` (Java body); 4 one-to-many `addresses` → `Address`; 5 custom finder `findByName`.

`<entity>` attributes:

- `name` - name of the Entity (should begin with upper case letter)
- `cacheable` - whether to make this entity cacheable (default is false)
- `repository=[none|default|abstract]` - how to generate repository class
- `table` - table name for the entity
- `logUpdates` - whether to enable update logging (default is true)
- `extends` - inheritance base entity class
- `implements` - list of interfaces to implement (generally empty, or confirming the getter/setter)
- `persistable` - whether this entity is persistable (in database).
- `strategy=[SINGLE|JOINED|CLASS]` - inheritance strategy (default is SINGLE)
- `equalsIncludeAll` - whether to include all the simple non-function fields in equality test (default is false)
- `jsonAttrs` - whether to enable/disable generating "attrs" json field
- `allocationSize` - the amount to increment by when allocating sequence numbers from the sequence

### strategy

The `strategy` attribute can be used on base entity only.

`SINGLE`, `JOINED` and `CLASS` map to JPA `InheritanceType.SINGLE_TABLE`, `JOINED` and `TABLE_PER_CLASS`.

> **⚠️** Avoid `CLASS`: queries on the parent entity become extremely slow as data grows (`UNION ALL`).

### persistable

The `persistable` attribute can be used to define a non-persistable entity class annotated with `@MappedSuperclass` that can be used as base class of other entities.

### allocationSize

→ `references/allocation-size.md` (cárgalo cuando configures `allocationSize` o el `INCREMENT BY` de una secuencia).

### `<module>` tag

Defines package names of the generated entities and repositories:

```xml
<module name="contact" package="com.axelor.contact.db" repo-package="com.axelor.contact.db.repo" table-prefix="contact" />
```

- `name` - is required, used to group entities in a logical module
- `package` - is required, used as java package name of the generated entity class
- `repo-package` - is optional, used as java package name of the generated repository class, defaults to `<package>.repo`
- `table-prefix` - is optional, used as table name prefix, defaults to module `name`

> **⚠️ Warning:** If package name ends with `.db`, the second to last part of package name is used instead of module `name` for default table prefix, e.g. if package is named `com.axelor.sale.db`, `sale` will be used as default table prefix.

---

## Fields

Common attributes for all field types:

| Attribute | Description |
|---|---|
| **`name`** | name of the field (required) |
| `title` | display title of the field |
| `help` | detailed help string |
| `column` | database column name (if field name is reserved name in underlying database) |
| `index` | whether to generate index of this field |
| `default` | default value of the field |
| `required` | whether the field value is required |
| `readonly` | whether the field value is readonly |
| `unique` | whether the field value is unique (defines unique constraint) |
| `insertable` | whether the column is included in SQL INSERT statements generated by the persistence provider |
| `updatable` | whether the column is included in SQL UPDATE statements generated by the persistence provider |
| `hidden` | whether the field is hidden by default in user interfaces |
| `transient` | whether the field is transient (can't be saved in db) |
| `initParam` | whether to use the field as a contractor parameter |
| `massUpdate` | whether to allow mass update on this field |

Extra attributes of non-relational fields:

| Attribute | Description |
|---|---|
| `nullable` | allow null value to be stored for fields that by default uses their system default when value is not given |
| `selection` | selection key name |
| `equalsInclude` | whether the field is included in equality test |
| `formula` | whether this is a native SQL formula field |

### Field types

#### String

`<string>`: textual data.

| Attribute | Description |
|---|---|
| `min` | minimum length of the text value |
| `max` | maximum length of the text value |
| `large` | whether to use large text type |
| `search` | comma-separated list of field names used by autocompletion UI component to search. |
| `sequence` | user the specified custom sequence generator |
| `multiline` | whether the string is multiline text (used by UI components) |
| `translatable` | whether the field value is translatable |
| `password` | whether the field is storing password text |
| `encrypted` | whether the field is encrypted ([learn more](#field-encryption)) |
| `json` | whether the field is used to store json data |
| `namecolumn` | whether this is a name column (used by UI components to display the record) |

```xml
<string name="firstName" min="1" />
<string name="lastName"/>
<string name="notes" large="true" multiline="true"/>
<string name="name" translatable="true" />
```

`translatable` values are stored in same general translation table (no context saved).
`encrypted` values use AES-256 with the `encryption.password` config key.

#### Boolean

```xml
<boolean name="active" />
```

#### Integer

`<integer>`: non-decimal numeric.

| Attribute | Description |
|---|---|
| `min` | minimum value (inclusive) |
| `max` | maximum value (inclusive) |

```xml
<integer name="quantity" min="1" max="100"/>
```

#### Long

`<long>`: same `min`/`max` as `<integer>`.

> **⚠️ Important:** avoid it: some DBMS (Oracle) allow only one long column per table, already used by `id`.

```xml
<long name="counter"/>
```

#### Decimal

`<decimal>`: `java.math.BigDecimal`; `min`/`max` as `<integer>`, plus:

| Attribute | Description |
|---|---|
| `precision` | precision of the decimal value (total number of digits) |
| `scale` | scale of the decimal value (total number of digits in decimal part) |

```xml
<decimal name="price" precision="8" scale="2" />
```

#### Date

`<date>`: `java.time.LocalDate`.

```xml
<date name="orderDate" />
```

#### Time

`<time>`: `java.time.LocalTime`.

```xml
<time name="duration" />
```

#### DateTime

`<datetime>`: `java.time.LocalDateTime`; with `tz="true"`, `java.time.ZonedDateTime`.

| Attribute | Description |
|---|---|
| `tz` | whether to use timezone info |

```xml
<datetime name="startsOn" />
<datetime name="startsOn" tz="true"/>
```

#### Enum

`<enum>`: Java enumeration type.

| Attribute | Description |
|---|---|
| `ref` | the fully qualified type name of the enumeration |

```xml
<enum name="status" ref="OrderStatus" />
```

The `OrderStatus` enumeration is defined in domain xml.

**Enum with default values**

```xml
<enum name="OrderStatus">
  <item name="DRAFT" />
  <item name="OPEN" />
</enum>
```

**Enum with custom string values**

```xml
<enum name="OrderStatus">
  <item name="DRAFT" value="draft" />
  <item name="OPEN" value="open" />
</enum>
```

**Enum with custom numeric values**

```xml
<enum name="OrderStatus" numeric="true">
  <item name="DRAFT" value="1" />
  <item name="OPEN" value="2" />
</enum>
```

In JPQL, `enum` fields **MUST** be compared through a query parameter.

```java
// ✅
em.createQuery("SELECT s FROM Order s WHERE s.status = :status").setParameter("status", OrderStatus.OPEN);
// ❌ (string literal instead of a bound parameter)
em.createQuery("SELECT s FROM Order s WHERE s.status = 'OPEN'");
// Axelor Query API: binds accept the enum or its name
Query.of(Order.class).filter("self.status = :status").bind("status", "OPEN");
Query.of(Order.class).filter("self.status = ?1 OR self.status = ?2", "DRAFT", OrderStatus.OPEN);
```

In scripting expressions, `enum` should be referenced using its type name:

```xml
<check field="confirmDate" if="status == OrderStatus.OPEN &amp;&amp; confirmDate == null" error="Invalid value..." />
```

#### Binary

`<binary>`: binary blobs.

| Attribute | Description |
|---|---|
| `image` | if the field is intended to store image data |
| `encrypted` | whether the field is encrypted |
| `large` | whether the data is very large |

> **💡 Tip:** only use this field for small or non-reusable binary data, prefer using a `many-to-one` to `com.axelor.meta.db.MetaFile`.

By default a binary field maps to `bytea`; `large="true"` maps to `oid` (large object in `pg_largeobject`).
Use `large` only when data is very large and needs streaming access: deleting the row doesn't delete the Large Object.

```xml
<binary name="photo" image="true" />
```

#### ManyToOne

`<many-to-one>`: single value reference.

| Attribute | Description |
|---|---|
| `ref` | name of the reference entity class (FQN if not in same package) |
| `table` | specify the join table name. |
| `column2` | name of the foreign key column in the underlying database table referring the non-owning table. |

```xml
<many-to-one name="customer" ref="com.axelor.contact.db.Contact" />
```

#### OneToOne

`<one-to-one>`: single value reference, one-to-one relationship.

| Attribute | Description |
|---|---|
| `ref` | name of the reference entity class (FQN if not in same package) |
| `mappedBy` | for bidirectional fields, name of the owner side field |
| `orphanRemoval` | specify whether to remove orphaned records if they have been removed from the relationship. |
| `table`, `column2` | as in `<many-to-one>` |

```xml
<!-- defined in Engine object -->
<one-to-one name="car" ref="com.axelor.cars.db.Car" />

<!-- defined in Cat object -->
<one-to-one name="engine" ref="com.axelor.cars.db.Engine" mappedBy="car"/>
```

#### OneToMany

`<one-to-many>`: multi-value field, one-to-many relationship.

| Attribute | Description |
|---|---|
| `ref` | name of the reference entity class (FQN if not in same package) |
| `mappedBy` | for bidirectional fields, name of the inverse many-to-one field |
| `orphanRemoval` | whether to remove orphaned records (default true) |
| `orderBy` | specify the ordering of the collection value by the given field |
| `table`, `column2` | as in `<many-to-one>` |

```xml
<one-to-many name="items" ref="OrderItem" mappedBy="order" />
```

#### ManyToMany

`<many-to-many>`: multi-value field, many-to-many relationship.

| Attribute | Description |
|---|---|
| `ref` | name of the reference entity class (FQN if not in same package) |
| `mappedBy` | for bidirectional fields, name of the owner side field |
| `orderBy` | specify the ordering of the collection value by the given field. |
| `table`, `column2` | as in `<many-to-one>` |

```xml
<many-to-many name="taxes" ref="Tax" />
```

### Other usages

#### Formula

`formula="true"` defines a read-only SQL fragment (subselects allowed) instead of mapping a property into a column; the field is not created/saved in database.
The other variant of a calculated field, a Java body without `formula`, is the `fullName` of the `Contact` example in [Definition](#definition).

> **⚠️ Warning:** `formula` takes a native SQL clause, which may affect database portability.

```xml
<string name="fullName" namecolumn="true" search="firstName,lastName" formula="true">
  <![CDATA[
        CASE
            WHEN title IS NULL THEN first_name || ' ' || last_name
            ELSE (SELECT contact_title.name FROM contact_title WHERE contact_title.id = title) || ' ' || first_name || ' ' || last_name
        END
  ]]>
</string>
```

---

## Index

`<index>` defines a composite index.

- `columns` : comma-separated list of field names (database column name from field `column` attribute can also be used)
- `name` : and optional name for the unique constraint.

```xml
<index columns="firstName,lastName,fullName" name="idx_names"/>
```

On a field, `index="true"` or a custom name starting with `idx_` (else default index name is generated using table name and column name).
By default, all reference fields, namecolumn, name, and code are automatically indexed.

```xml
<string name="firstName" required="true" index="true"/>
<string name="lastName" required="true" index="idx_contact_last_name"/>
```

---

## Unique Constraint

`<unique-constraint>` defines a composite unique constraint.

- `columns` : comma-separated list of field names (database column name from field `column` attribute can also be used)
- `name` : and optional name for the unique constraint.

```xml
<unique-constraint columns="firstName,lastName" name="uni_contact_first_name_last_name"/>
```

---

## Field Encryption

Required application settings:

```properties
# Encryption
# ~~~~~
# Set encryption password
encryption.password = MySuperSecretKey

# Set encryption algorithm (CBC or GCM)
#encryption.algorithm = CBC
```

`<string>` and `<binary>` fields are marked as encrypted:

```xml
<string name="myEmail" encrypted="true" />
<binary name="myPicture" encrypted="true" />
```

Encrypted values are longer than the plain ones: size the field to hold the encrypted value.

---

## Extra Code

`<extra-imports-model>` and `<extra-code-model>` add code to the generated model class (unlike `<extra-imports>`/`<extra-code>`, which go to the repository class).
Usage rule (only simple entity helpers, no business logic) → `modelos.md` §"Extra code en dominio".

```xml
<entity name="Title">
  <extra-imports-model>
  <![CDATA[
  import java.util.Locale;
  ]]>
  </extra-imports-model>

  <extra-code-model>
  <![CDATA[
  public String getDisplayCode() {
    return this.code == null ? null : this.code.toUpperCase(Locale.ROOT);
  }
  ]]>
  </extra-code-model>
</entity>
```

---

## Entity Listeners

One or more `<entity-listener>` tags add an `@EntityListeners` annotation to the generated entity class.
The project almost never uses it: → `SKILL.md` §"`db/`".

```xml
<entity name="Contact">
  ...
  <entity-listener class="com.axelor.contact.db.repo.ContactListener"/>
</entity>
```

| Attribute | Description |
|---|---|
| `class` | fully qualified name of the entity listener class (with the JPA callback methods) |
