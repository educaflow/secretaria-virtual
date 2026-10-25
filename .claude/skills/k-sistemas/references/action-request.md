# `ActionRequest`: métodos públicos

`com.axelor.rpc.ActionRequest` es lo que recibe un `@CallMethod` del cliente: contexto del formulario, filtros, paginación, campos solicitados.
Cómo se lee el contexto en los controladores del proyecto → `controladores.md` §"Reglas del controlador".
Fuente de verdad (léela en vivo si dudas de un método): `../axelor-open-platform/axelor-core/src/main/java/com/axelor/rpc/ActionRequest.java`.

## Índice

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

---

## Acceso al contexto del formulario

### `getContext()`

Devuelve el registro activo del formulario como `Context`, sin ir a BD.
`asType(X.class)` convierte al tipo del modelo; `getParent().asType(...)` da el registro padre (formulario contenedor en un o2m/m2m).

```java
// Patrón estándar: convertir el contexto al tipo del modelo
UserToken userToken = actionRequest.getContext().asType(UserToken.class);

// Acceder al registro padre (formulario contenedor en un o2m/m2m)
User owner = actionRequest.getContext().getParent().asType(User.class);
```

Para persistir, buscar la entidad real por `id`: el objeto de `asType()` no es una entidad JPA.

---

### `getRawContext()`

Devuelve el contexto como `Map<String, Object>` (`context` + `_domainContext`).
Preferirlo a `getContext()` para claves técnicas (`_signal`, `_domainAction`, variables `_campo`) no mapeadas en la entidad.

```java
// MailController.java
String type = (String) actionRequest.getRawContext().get("type");
```

---

### `getScriptHelper()`

Devuelve un `ScriptHelper` ligado al contexto para evaluar expresiones dinámicas (Groovy/JS) con los valores del formulario; propio de infraestructura, no de controladores de negocio.

```java
// MetaController.java
ScriptHelper sh = actionRequest.getScriptHelper();
Object result = sh.eval("record.amount * 2");
```

---

## Modelo y metadatos

### `getModel()` / `getBeanClass()`

`getModel()` devuelve el FQN de la clase (`"com.axelor.auth.db.User"`); `getBeanClass()` lo resuelve a `Class<?>` (`null` si el modelo no está definido).

```java
// Verificar tipo antes de operar
if (actionRequest.getBeanClass() != null
    && MetaView.class.isAssignableFrom(actionRequest.getBeanClass())) { ... }

// Metadatos de campos
actionResponse.setData(MetaStore.findFields(actionRequest.getBeanClass(), actionRequest.getFields()));
```

---

### `getCriteria()`

Devuelve los filtros del cliente como `Criteria` (lazy); para acciones de búsqueda o listado.

```java
// Resource.java
if (actionRequest.getCriteria() != null) {
    query = actionRequest.getCriteria().createQuery(model, ...);
}
```

---

### `isTranslate()`

Indica si los valores se traducen al idioma del usuario al construir queries y criterios; lo gestiona el framework (único caso manual: `Resource.export(...)` fuerza `setTranslate(false)`).

---

## Paginación y orden

### `getLimit()` / `getOffset()`

Paginación: máximo de registros y posición de inicio.

---

### `getSortBy()`

Lista de campos de ordenación; el prefijo `-` indica descendente (`"-date"`).

---

## Datos y proyección

### `getData()`

Mapa bruto con el payload completo (`context`, `_domainContext` y el resto de parámetros); en controladores de negocio → `controladores.md` §"MUST NOT — acceder a `actionRequest.getData().get("context")` con casts".

```java
// SearchService.java
final String matching = (String) actionRequest.getData().get("search");
```

---

### `getRecords()`

Lista de registros seleccionados en el grid, cada uno un `Map<String, Object>` con al menos `id` y `version`; para acciones masivas sobre una selección.

```java
// MailController.java — obtener el registro asociado
final Model related = (Model) actionRequest.getRecords().getFirst();

// RestService.java — extraer los IDs de una selección múltiple
Long[] ids = actionRequest.getRecords().stream()
    .map(rec -> Long.valueOf(((Map<?, ?>) rec).get("id").toString()))
    .toArray(Long[]::new);
```

---

### `getFields()`

Lista de campos que el cliente quiere en la respuesta (proyección de la query).

---

### `getRelated()`

Mapa de relaciones a expandir con sus subcampos: `{ "campoRelacional": ["subcampo1", "subcampo2"] }`; lo rellena Jackson desde el JSON, no se llama desde Java.

---

### `getSelect()`

Grafo de selección de campos para transformaciones (exportaciones, respuestas enriquecidas); como `getRelated()`, llega serializado del cliente.

---

## Acceso estático

### `Request.current()` _(estático)_

Devuelve el `Request` del hilo actual; `null` fuera de una petición HTTP.
Solo para infraestructura (Jackson, listeners, helpers estáticos); en controladores ya llega como parámetro.

```java
// ObjectMapperProvider.java — desde código de serialización sin inyección
final Request request = Request.current();
if (request == null) {
    return true; // fuera de contexto de petición, valor por defecto
}
final ScriptHelper helper = request.getScriptHelper();
```
