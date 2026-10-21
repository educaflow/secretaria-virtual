# Repositories

## Table of Contents

- [Finders](#finders)
- [Extra Code](#extra-code)

---

Atributo `repository` de `<entity>`:

- `default` - genera la clase repositorio (valor por defecto)
- `abstract` - genera solo `Abstract<Entidad>Repository`; la implementación concreta la escribe el módulo
- `none` - no genera repositorio

Generar solo los repositorios necesarios; si hacen falta métodos extra, `abstract` + implementación concreta (más legible y mejor soportado por el IDE que `<extra-code>`).
Solo una implementación de cada repositorio puede estar bound en Guice.

En el proyecto: cuándo es obligatorio `repository="abstract"` y dónde vive la implementación (`db/repo`) → `SKILL.md` §"`db/`"; las consultas con `filter`/`bind` van en el repositorio, nunca en el servicio → `servicios.md` §"Las consultas con filtros van en el repositorio, nunca en el servicio".

---

## Finders

`<finder-method>` dentro de `<entity>` define métodos de búsqueda del repositorio.

| Attribute | Description |
|---|---|
| **`name`** | method name, as a convention use `findBy` prefix |
| **`using`** | fields to be used as method params, see bellow for custom params |
| `filter` | provide custom filter expression (jpql where clause) |
| `all` | whether to return all values (default false) |
| `orderBy` | name of the field to order the result |
| `cacheable` | whether the select query used is cacheable |
| `flush` | whether the query flush mode is auto (default true) |

`using` es una lista separada por comas: cada elemento es un nombre de campo de la entidad o `type:name`, con `type` uno de:

- `int`, `long`, `double`, `boolean`
- `Integer`, `Long`, `Double`, `Boolean`
- `String`, `BigDecimal`
- `LocalDate`, `LocalTime`, `LocalDateTime`, `DateTime`

Si todos los parámetros son nombres de campo y no hay `filter`, se genera un filtro AND sobre ellos.

examples:

```xml
<finder-method name="findByName" using="fullName" />
<finder-method name="findByNameOrEmail" using="fullName,email" />

<finder-method name="findByCountry" using="String:country"
  filter="self.country.code = :country" all="true" />

<finder-method name="findByAnyOf" using="long:id,email,String:country"
  filter="self.id = :id or self.email = :email or self.country.code = :country"
  all="true" />
```

---

## Extra Code

`<extra-imports>` y `<extra-code>` añaden código a la clase repositorio generada.
No abusar: preferir `repository="abstract"` + implementación concreta.

example:

```xml
<extra-imports>
<![CDATA[
import org.slf4j.*;
import java.util.*;
]]>
</extra-imports>

<extra-code>
<![CDATA[
protected final Logger log = LoggerFactory.getLogger(getClass());

public List<String> getFooNames() {
  final List<String> names = new ArrayList<>();
  names.add("foo");
  names.add("bar");
  return names;
}

public Title saveAndLog(Title title) {
  log.info("saving Title instance: " + title.getCode());
  try {
    title = this.save(title);
  } catch (Exception e) {
    log.error("error saving Title");
  }
  return title;
}
]]>
</extra-code>
```

Equivalente con repositorio abstracto:

```xml
<entity name="Title" repository="abstract">
...
</entity>
```

y la implementación concreta de `AbstractTitleRepository` (en el proyecto, en `db/repo`):

```java
package com.axelor.contact.db.repo;

import org.slf4j.*;
import java.util.*;

public class TitleRepository extends AbstractTitleRepository {

  protected final Logger log = LoggerFactory.getLogger(getClass());

  public List<String> getFooNames() {
    final List<String> names = new ArrayList<>();
    names.add("foo");
    names.add("bar");
    return names;
  }

  public Title saveAndLog(Title title) {
    log.info("saving Title instance: " + title.getCode());
    try {
      title = this.save(title);
    } catch (Exception e) {
      log.error("error saving Title");
    }
    return title;
  }
}
```
