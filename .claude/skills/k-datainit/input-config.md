# input-config.xml — formato del manifiesto de binding (XML data-import de Axelor)

Formato del manifiesto `input-config.xml`; dónde va la carpeta `data-init` y las convenciones están en `SKILL.md`.

> Fuente: XSD `data-import.xsd` y la documentación `dev-guide/data-import/xml-import.adoc` + `scripting.adoc` de axelor-open-platform.

## Índice

1. Modelo conceptual
2. Cabecera y elemento raíz `<xml-inputs>` (plantilla y `priority`)
3. `<input>`
4. `<bind>` (atributos y upsert `search`/`create`/`update`)
5. Binding por XPath (`node`)
6. Scripting Groovy: `eval`, `if`, `if-empty`, `call`
7. `<adapter>`
8. Ejemplo completo: permisos
9. Checklist de validación del manifiesto
10. Anti-patrones del formato

---

## 1. Modelo conceptual

El manifiesto no contiene datos: cada `<input>` enlaza un fichero de `input/` (`file=`, `root=`) y cada `<bind node="…">` mapea nodos XPath a campos (`to=`).
Solo se documenta `<xml-inputs>` (el proyecto no usa `<csv-inputs>`).

---

## 2. Cabecera y elemento raíz `<xml-inputs>`

```xml
<?xml version="1.0"?>
<xml-inputs priority="10" xmlns="http://axelor.com/xml/ns/data-import" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://axelor.com/xml/ns/data-import https://axelor.com/xml/ns/data-import/data-import_<versión>.xsd">

  <!-- cero o más <adapter> y uno o más <input> -->
  <input file="Cosas.xml" root="datos">
    <bind node="cosas/cosa" type="com.educaflow.system.gruposnotas.db.Cosa" search="self.code = :code" create="true" update="true">
      <bind node="@code" to="code"/>
      <bind node="@name" to="name"/>
    </bind>
  </input>

</xml-inputs>
```

- **`priority`** (`int`, default `0`): ordena la carga **entre distintos `input-config.xml`** del proyecto.
  - `DataLoader.sortDataInitByPriority()` ordena **descendente**: **a MAYOR valor, se carga ANTES**.
  - Úsalo para que los datos referenciados existan antes de ser referenciados: el manifiesto que crea la entidad referenciada lleva más `priority` que el que la referencia (consulta los valores actuales en los `input-config.xml` reales).
  - Con la misma prioridad, **el orden NO está garantizado**.
  - Solo ordena entre manifiestos XML: todos los `<xml-inputs>` cargan antes que cualquier `<csv-inputs>`.
- **Contenido**: cero o más `<adapter>` seguidos de **uno o más `<input>`** (al menos uno es obligatorio).
- El namespace **MUST** ser `http://axelor.com/xml/ns/data-import`.
- En el `schemaLocation`, `<versión>` es la del XSD que usan los `input-config.xml` existentes (léela de ellos).
- **El `schemaLocation` es solo una pista** para validadores externos:
  - En runtime Axelor resuelve el XSD por **namespace** desde el jar (el XSD empaquetado del fork), no descargando esa URL.
  - `priority` es un **añadido del fork** y no existe en el XSD público de `axelor.com`: un fichero con `priority=` solo valida contra el XSD del fork.

---

## 3. `<input>` — enlazar un fichero de datos con una entidad

Atributos de `<input>` (ejemplo en §2):

| Atributo | Oblig. | Descripción |
|----------|--------|-------------|
| `file`   | **sí** | Nombre del fichero de datos dentro de `input/` (p.ej. `tiposUsuario.xml`). |
| `root`   | **sí** | Nombre del **elemento raíz** del fichero de datos. **MUST** coincidir exactamente con la etiqueta raíz del XML de `input/` (`<datos>` → `root="datos"`, `<auth>` → `root="auth"`). |

- ✅ CORRECTO: fichero con raíz `<auth>` y `<input file="auth-common.xml" root="auth">`
- ❌ INCORRECTO: fichero con raíz `<auth>` y `root="datos"` (no casa y no carga nada)

- Un `<input>` contiene cero o más `<adapter>` y **uno o más `<bind>`** de primer nivel.
- Cada `<bind>` de primer nivel suele ser el **bind de la entidad** (lleva `type=`): localiza el nodo repetido de cada registro y declara la clase JPA destino.

---

## 4. `<bind>` — el corazón del mapeo

Un `<bind>` hace una de dos cosas según dónde esté:

1. **Bind de entidad** (primer nivel, lleva `type=`): por cada nodo que casa con `node=`, instancia/busca un objeto de la clase `type=` y lo persiste. Sus `<bind>` hijos rellenan los campos.
2. **Bind de campo** (anidado, lleva `to=`): mapea el valor de un nodo/atributo XPath al campo `to=` del objeto padre.

### 4.1 Atributos de `<bind>` (XMLBind)

| Atributo | Tipo | Descripción |
|----------|------|-------------|
| `node` | string | **XPath** que localiza el nodo (elemento, atributo o ruta relativa con `/`). Relativo al nodo padre o al `root`. |
| `to` | string | Nombre del campo del modelo destino. |
| `type` | string | FQN de la clase del objeto a bindear. Para el bind de entidad y para campos relacionales "dummy" cuando la relación no existe en el objeto actual. |
| `json-model` | string | Nombre de un modelo custom (en vez de `type`). |
| `alias` | string | Si `node` es una ruta relativa, nombre simple con el que el valor queda disponible en el contexto (para usarlo en `eval`/`if`/`search`). |
| `search` | string | Cláusula **JPQL** `where` para buscar un registro existente (upsert). |
| `create` | boolean | `false` para **impedir crear** el registro si no se encuentra (referencias a datos que deben existir ya). |
| `update` | boolean | `true` para **permitir actualizar** un registro existente. |
| `eval` | string | Expresión **Groovy** que transforma el valor. |
| `if` | string | Expresión Groovy booleana: solo bindea si es verdadera. |
| `if-empty` | boolean | Solo actualiza el campo destino si está vacío/null. |
| `adapter` | string | Adaptador de tipo, con argumento opcional separado por `\|`. |
| `call` | string | Llama a un método una vez poblado el objeto (`FQN:metodo`). Recibe `(Object bean, Map values)` (ver §6). |

- Los `<bind>` pueden **anidarse** para mapear campos relacionales (uno-a-muchos / muchos-a-uno).

**CRITICAL — `check` / `check-message` NO funcionan en import XML:**

- El XSD los declara en el `complexType Bind` base, así que un fichero con `check=` **valida** sin error.
- Pero `XMLBind.java` **no tiene** esos campos y `XMLBinder` **nunca los lee**: en `<xml-inputs>` se **ignoran en silencio** (solo existen en `CSVBind`/`CSVBinder`).
- **MUST NOT** usarlos esperando que validen nada: para condicionar el binding usa `if`, y para post-validar el objeto, `call`.

### 4.2 Semántica de `search` / `create` / `update` (upsert)

- **`search`** define la **identidad** del registro mediante su clave natural. Los parámetros `:nombre` del JPQL se resuelven con campos ya bindeados o valores del contexto. Ej.: `search="self.codigo = :codigo"`.
- **`create="true"` `update="true"`** → upsert idempotente: si no existe, lo crea; si existe, lo actualiza. Recargar **no duplica**. Es lo habitual para los **datos propios** del sistema.
- **`create="false"` `update="false"`** → **referencia**: busca un registro que **debe existir ya** (no lo crea ni lo modifica). Es lo habitual para apuntar a entidades de otro sistema; combínalo con `priority` para garantizar el orden.

```xml
<!-- Dato propio: upsert por clave natural -->
<bind node="cargos/cargo" type="...db.Cargo" search="self.code = :code" create="true" update="true">
    <bind node="@code" to="code"/>
    <bind node="@name" to="name"/>
    <!-- Referencia a otra entidad por su clave natural; NO se crea -->
    <bind node="@tipoUsuario" to="tipoUsuario" search="self.codigo = :tipoUsuario" update="false" create="false"/>
</bind>
```

---

## 5. Binding por XPath (`node`)

`node` es XPath **relativo** al nodo padre (o al `root` del `<input>` para el bind de entidad): `@code`, `text()`, `can/@create`, `name[@type='F']`, `../../@location`.

`alias` permite capturar un valor de una ruta relativa y reutilizarlo después en `eval`/`if`/`search`:

```xml
<bind node="city/@country" alias="city_country"/>
<bind to="country" search="self.code = :country" eval="city_country" if="city_country != null" create="false" update="false"/>
```

---

## 6. Scripting Groovy: `eval`, `if`, `if-empty`, `call`

El data-import evalúa expresiones Groovy con el contexto del registro actual (nombre de campo/alias → valor).

- **`eval`** transforma el valor antes de asignarlo. Soporta interpolación `${...}`:
  ```xml
  <bind to="email" eval='"${firstName}.${lastName}@gmail.com".toLowerCase()' if="email == null || email.empty"/>
  ```
- **`if`** condiciona el binding (solo bindea si es `true`). Cuidado con `&&` en XML → `&amp;&amp;`:
  ```xml
  <bind to="country" search="self.code = :country" eval="'FR'" if="location_contact == null &amp;&amp; city_country == null" create="false" update="false"/>
  ```
- **`if-empty="true"`** solo actualiza si el campo destino está vacío/null (no pisa datos ya presentes).
- **`call="FQN:metodo"`** post-procesa el objeto ya poblado, antes de persistir; útil para validar o derivar campos.
  - `FQN` es el nombre completo de la clase, que se instancia con `Beans.get(...)` (bean Guice).
  - **CRITICAL**: se resuelve con `klass.getMethod(metodo, Object.class, Map.class)`, así que el método **MUST** tener **exactamente dos parámetros** `(Object bean, Map values)` —el bean poblado y el mapa de valores bindeados— y devolver el bean.
  - ✅ CORRECTO: `public Object validateSaleOrder(Object bean, Map<String, Object> values) { ... ; return bean; }`
  - ❌ INCORRECTO: `public Object validateSaleOrder(Object bean) { ... }` (lanza `NoSuchMethodException` en runtime)
- **`eval="call: FQN:metodo(arg1, arg2)"`** es una vía distinta de `call`: invoca un método con **argumentos arbitrarios** (evaluados desde el contexto) y usa su retorno como valor del campo.
  Úsala cuando necesites pasar parámetros concretos; el atributo `call` (de arriba) siempre recibe `(bean, values)` fijos.

---

## 7. `<adapter>` — adaptadores de tipo

Convierte cadenas a tipos concretos (fechas, booleanos, etc.).
Se declara a nivel de `<xml-inputs>` o de `<input>` y se referencia con el atributo `adapter` de un `<bind>`:

```xml
<adapter name="LocalDate" type="com.axelor.data.adapter.JavaTimeAdapter">
    <option name="format" value="dd/MM/yyyy"/>
</adapter>
...
<bind node="@fecha" to="fecha" adapter="LocalDate"/>
```

El argumento opcional del `adapter` del `<bind>` se separa con `|` (p.ej. `adapter="LocalDate|dd-MM-yyyy"`).

---

## 8. Ejemplo completo: permisos (`auth-<sistema>.xml`)

Manifiesto de `auth-common.xml` (raíz `<auth>`) a `com.axelor.auth.db.Permission`; el fichero de datos tiene la forma de `SKILL.md` §3.4:

```xml
<input file="auth-common.xml" root="auth">
    <bind node="permission" type="com.axelor.auth.db.Permission" search="self.name = :name" create="true" update="true">
        <bind node="@name" to="name"/>
        <bind node="@object" to="object"/>
        <bind node="@condition" to="condition"/>
        <bind node="@conditionParams" to="conditionParams"/>
        <bind node="can/@create" to="canCreate"/>
        <bind node="can/@read" to="canRead"/>
        <bind node="can/@write" to="canWrite"/>
        <bind node="can/@remove" to="canRemove"/>
        <bind node="can/@export" to="canExport"/>
    </bind>
</input>
```

---

## 9. Checklist de validación del manifiesto

- [ ] La raíz es `<xml-inputs>` con el namespace `http://axelor.com/xml/ns/data-import`.
- [ ] Hay al menos un `<input>`, cada uno con `file=` (existe en `input/`) y `root=` (= etiqueta raíz del fichero de datos).
- [ ] Cada bind de entidad lleva `type=` (FQN válido) y `search=` con clave natural.
- [ ] Datos propios → `create="true" update="true"`; referencias → `create="false" update="false"`.
- [ ] Las dependencias de datos se ordenan con `priority` (mayor = antes).
- [ ] Los `&&`/`<`/`>` dentro de `if`/`eval`/`search` van escapados (`&amp;&amp;`, `&lt;`, `&gt;`).
- [ ] Los `node` XPath casan con la estructura real del fichero de datos.
- [ ] NO se usan `check`/`check-message` (no funcionan en XML; usar `if` o `call`).
- [ ] Si hay `call=`, el método tiene firma `(Object bean, Map values)` y devuelve el bean.

---

## 10. Anti-patrones del formato

- **MUST NOT** poner el `root` distinto de la etiqueta raíz del fichero de datos → §3.
- **MUST NOT** omitir `search`: sin clave natural, recargar **duplica** registros.
- **MUST NOT** usar `create="true"` en referencias a entidades que deben existir ya (crearía duplicados huérfanos); usa `create="false"` + `priority`.
- **MUST NOT** confiar en el orden entre manifiestos con la misma `priority` → §2.
- **MUST NOT** usar `check`/`check-message` en `<xml-inputs>` → §4.1.
- **MUST NOT** declarar el método de `call` con un solo parámetro → §6.
- **MUST NOT** dejar `&&` / `<` / `>` sin escapar en atributos `if`/`eval`/`search` (XML inválido).
