# `ActionRequest`: métodos públicos

`com.axelor.rpc.ActionRequest` es el objeto que recibe un `@CallMethod` con lo que ha enviado el cliente: contexto del formulario, filtros, paginación, campos solicitados.
En los controladores del proyecto el contexto se lee con `ActionRequestHelper` (`getModel(allowProperties)`, `getOriginalModel()`, `getId()`), no con casts sobre `getData()` → `controladores.md` §"ActionRequestHelper y ActionResponseHelper".

## Resumen de los métodos

| Uso | Métodos |
|---|---|
| **Acceso al formulario** (lo más habitual) | `getContext()`, `getRawContext()` |
| **Acciones sobre selección en grid** | `getRecords()` |
| **Búsquedas y listados** | `getCriteria()`, `getLimit()`, `getOffset()`, `getSortBy()`, `getFields()` |
| **Metadatos y tipo de entidad** | `getModel()`, `getBeanClass()` |
| **Evaluar expresiones dinámicas** | `getScriptHelper()` |
| **Infraestructura / serialización** | `Request.current()`, `getData()`, `getSelect()`, `getRelated()` |
| **Raramente necesario a mano** | `getAction()`, `isTranslate()` |

```java
public void miAccion(ActionRequest actionRequest, ActionResponse actionResponse) { ... }
```

---

## Métodos propios de `ActionRequest`

### `getAction()`

Nombre de la acción (`NombreClase:nombreMetodo` o nombre de acción de metadatos).

```java
// Resource.java — enrutar llamada al método del controlador
String[] parts = request.getAction().split("\\:");

// ActionHandler.java — resolver acción de metadatos
String name = request.getAction();
```

---

## Acceso al contexto del formulario

### `getContext()`

Devuelve el registro activo del formulario como `Context`: el método más importante en controladores, trabaja con los datos del formulario sin ir a BD.
`asType(X.class)` convierte al tipo del modelo; `getParent().asType(...)` da el registro padre (formulario contenedor en un o2m/m2m).

```java
// Patrón estándar: convertir el contexto al tipo del modelo
UserToken userToken = request.getContext().asType(UserToken.class);

// Acceder al registro padre (formulario contenedor en un o2m/m2m)
User owner = request.getContext().getParent().asType(User.class);

// Múltiples campos con asType
MetaFilter filter = request.getContext().asType(MetaFilter.class);
```

El objeto de `asType()` es un proxy con los valores del cliente, **no** una entidad gestionada por JPA: para persistir hay que buscar la entidad real por su `id`.

---

### `getRawContext()`

Devuelve el contexto como `Map<String, Object>` (`context` + `_domainContext`).
Preferirlo a `getContext()` para claves técnicas (`_signal`, `_domainAction`, variables `_campo`) no mapeadas en la entidad.

```java
// MailController.java
String type = (String) request.getRawContext().get("type");
```

---

### `getScriptHelper()`

Devuelve un `ScriptHelper` ligado al contexto para evaluar expresiones dinámicas (Groovy/JS) con los valores del formulario; propio de infraestructura, no de controladores de negocio.

```java
// MetaController.java
ScriptHelper sh = request.getScriptHelper();
Object result = sh.eval("record.amount * 2");

// GridView.java — evaluar condición de visibilidad
final ScriptHelper helper = request.getScriptHelper();
boolean visible = (Boolean) helper.eval(condition);
```

---

## Modelo y metadatos

### `getModel()` / `getBeanClass()`

`getModel()` devuelve el FQN de la clase (`"com.axelor.auth.db.User"`); `getBeanClass()` lo resuelve a `Class<?>` (`null` si el modelo no está definido).

```java
// Verificar tipo antes de operar
if (request.getBeanClass() != null
    && MetaView.class.isAssignableFrom(request.getBeanClass())) { ... }

// Metadatos de campos
response.setData(MetaStore.findFields(request.getBeanClass(), request.getFields()));
```

---

### `getCriteria()`

Devuelve los filtros del cliente como `Criteria` (lazy); para acciones de búsqueda o listado.

```java
// Resource.java
if (request.getCriteria() != null) {
    query = request.getCriteria().createQuery(model, ...);
}
```

---

### `isTranslate()`

Indica si los valores se traducen al idioma del usuario al construir queries y criterios; lo gestiona el framework (único caso manual: `Resource.export(...)` fuerza `setTranslate(false)`).

```java
// Resource.java
query.translate(request.isTranslate());

// Criteria.java
return parse(raw, request.getBeanClass(), request.isTranslate());
```

---

## Paginación y orden

### `getLimit()` / `getOffset()`

Paginación: máximo de registros y posición de inicio.

```java
// Resource.java
int offset = request.getOffset();
int limit  = request.getLimit();

// MailController.java
final List<Object> all = find(SQL_INBOX, request.getOffset(), request.getLimit());
```

---

### `getSortBy()`

Lista de campos de ordenación; el prefijo `-` indica descendente (`"-date"`).

```java
// Resource.java
if (request.getSortBy() != null) {
    sortOn.addAll(request.getSortBy());
}
```

---

## Datos y proyección

### `getData()`

Mapa bruto con el payload completo (`context`, `_domainContext` y el resto de parámetros); en controladores de negocio preferir `getContext()`/`getRawContext()`.

```java
// SearchService.java
final String matching = (String) request.getData().get("search");
final List<?> selected = (List<?>) request.getData().get("selected");
```

---

### `getRecords()`

Lista de registros seleccionados en el grid, cada uno un `Map<String, Object>` con al menos `id` y `version`; para acciones masivas sobre una selección.

```java
// MailController.java — obtener el registro asociado
final Model related = (Model) request.getRecords().getFirst();

// RestService.java — extraer los IDs de una selección múltiple
Long[] ids = request.getRecords().stream()
    .map(rec -> Long.valueOf(((Map<?, ?>) rec).get("id").toString()))
    .toArray(Long[]::new);
```

---

### `getFields()`

Lista de campos que el cliente quiere en la respuesta (proyección de la query).

```java
// Resource.java — proyección en la query
if (request.getFields() != null) {
    query.select(request.getFields().toArray(new String[0]));
}
```

---

### `getRelated()`

Mapa de relaciones a expandir con sus subcampos: `{ "campoRelacional": ["subcampo1", "subcampo2"] }`; lo rellena Jackson desde el JSON, no se llama desde Java.

```java
// Resource.java
final Map<String, List<String>> related = request.getRelated();
// ... inyecta los datos relacionados en la respuesta
```

---

### `getSelect()`

Grafo de selección de campos para transformaciones (exportaciones, respuestas enriquecidas); como `getRelated()`, llega serializado del cliente.

```java
// Resource.java
final Map<String, Object> select = request.getSelect();
if (select != null) {
    // mezcla resultado de toGraph(...)
}
```

---

## Acceso estático

### `Request.current()` _(estático)_

Devuelve el `Request` del hilo actual (`ThreadLocal`); `null` fuera de una petición HTTP.
Solo para infraestructura (serialización Jackson, listeners, helpers estáticos) que no recibe el `Request` como parámetro; en controladores ya llega como parámetro.

```java
// ObjectMapperProvider.java — desde código de serialización sin inyección
final Request request = Request.current();
if (request == null) {
    return true; // fuera de contexto de petición, valor por defecto
}
final ScriptHelper helper = request.getScriptHelper();
```
