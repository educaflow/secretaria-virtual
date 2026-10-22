# `ActionResponse`: métodos públicos

Catálogo de la API `com.axelor.rpc.ActionResponse` que un controlador usa para enviar instrucciones al cliente tras una acción.
Cómo se usa en el proyecto (errores de negocio, cierre del form, helpers) → `controladores.md`.

## Resumen de los métodos

| Método | Efecto en la vista |
|---|---|
| `setReload` | Recarga la vista actual. |
| `setCanClose` | Permite o bloquea el cierre de la vista. |
| `setInfo` | Muestra un diálogo informativo modal. |
| `setNotify` | Muestra una notificación no modal. |
| `setAlert` | Muestra una alerta con opción de confirmación/cancelación. |
| `setError` | Muestra un diálogo de error modal. |
| `setPending` | Deja acciones pendientes para ejecutar después del diálogo. |
| `setExportFile` | Dispara la descarga de un archivo en el cliente. |
| `setValues` | Actualiza varios campos de la vista a la vez. |
| `setValue` | Actualiza un campo específico. |
| `setView` | Abre una vista (formulario, grid, popup…). |
| `setSignal` | Envía una señal de UI con datos opcionales. |
| `setAttrs` | Reemplaza atributos visuales de múltiples campos. |
| `setAttr` | Cambia un atributo visual de un campo. |
| `setRequired` | Marca o desmarca un campo como obligatorio. |
| `setReadonly` | Marca o desmarca un campo como solo lectura. |
| `setHidden` | Oculta o muestra un campo. |
| `setColor` | Cambia el color visual de un campo. |

```java
public void miAccion(ActionRequest actionRequest, ActionResponse actionResponse) { ... }
```

---

## Control general de la vista

### `setReload(boolean reload)`

Úsalo cuando un cambio en BD exige refrescar toda la pantalla.

```java
actionResponse.setReload(true);
actionResponse.setNotify(I18n.get("Multi-factor authentication has been enabled."));
```

### `setCanClose(boolean canClose)`

En una acción dentro de un popup, `true` lo cierra; suele combinarse con `setView`.

```java
actionResponse.setCanClose(true);
actionResponse.setView(
    ActionView.define("API key")
        .model(UserToken.class.getName())
        .add("form", "user-token-api-key-form")
        .param("popup", "true")
        .map());
```

---

## Mensajes al usuario

En el proyecto los errores de negocio no se entregan con `setError`/`setInfo` sino con `ActionResponseHelper` → `controladores.md` §"MUST NOT — usar `actionResponse.setError(String)` para errores de negocio".

### `setInfo(String message)` / `setInfo(message, title)` / `setInfo(message, title, confirmBtnTitle)`

Diálogo informativo modal: bloquea hasta cerrarlo.

```java
actionResponse.setInfo("Hello World!!!", "My title");
```

### `setNotify(String message)` / `setNotify(message, title)`

Notificación no modal (toast).

```java
actionResponse.setNotify(I18n.get("Job has been updated."));
```

### `setAlert(String message)` / `setAlert(message, title)` / `setAlert(message, title, confirmBtnTitle, cancelBtnTitle, action)`

Alerta con confirmar/cancelar; `action` se ejecuta al cancelar o cerrar.

```java
actionResponse.setAlert(
    I18n.get(
        "You have changed your email address. Please reconfigure it for"
            + " multi-factor authentication."));
```

### `setError(String message)` / `setError(message, title)` / `setError(message, title, confirmBtnTitle, action)`

Diálogo de error modal; `action` se ejecuta al cerrarlo.

```java
actionResponse.setError(I18n.get("Invalid cron :") + " " + cronExpression);
```

### `setPending(String actions)`

Registra acciones (separadas por coma) que se ejecutan después de que el usuario cierre el diálogo de `setAlert`/`setError`.

```java
actionResponse.setError("Debe completar los datos requeridos.");
actionResponse.setPending("save,reload");
```

---

## Exportación de archivos

- `setExportFile(String path)`: nombre de descarga = nombre real del fichero.
- `setExportFile(String path, String fileName)`: fuerza el nombre de descarga.
- `setExportFile(Path path)` / `setExportFile(Path path, String fileName)`: igual con `java.nio.file.Path`.
- `setExportFile(InputStream stream, String fileName)`: exporta desde un stream.

```java
try (InputStream stream = zipDirectory(outputDir)) {
    actionResponse.setExportFile(stream, fileName);
}
```

---

## Valores de campos

### `setValues(Object context)`

Admite `Map`, `Context` o proxy de `Model` (`Context.asType()`); útil para campos calculados o auxiliares (prefijo `_`).

```java
actionResponse.setValues(
    Map.of(
        "_qrCode", qrCodeData,
        "_secretKey", mfa.getTotpSecret(),
        "isTotpValidated", mfa.getIsTotpValidated()));
```

### `setValue(String fieldName, Object value)`

Las llamadas se acumulan en el mismo mapa y se encadenan.
Regla de uso en el proyecto → `controladores.md` §"Retorno de valores".

```java
actionResponse.setValue("id", user.getId());
actionResponse.setValue("name", name.get(user));
actionResponse.setValue("nameField", name.getName());
actionResponse.setValue("login", user.getCode());
actionResponse.setValue("lang", user.getLanguage());
```

---

## Apertura de vistas

### `setView(Map<String, Object> view)`

El mapa se construye con el builder `ActionView`.

```java
actionResponse.setView(
    ActionView.define("API key")
        .model(UserToken.class.getName())
        .add("form", "user-token-api-key-form")
        .param("popup", "true")
        .param("show-toolbar", "false")
        .param("show-confirm", "false")
        .param("popup-save", "false")
        .context("_apiKey", userToken.getApiKey())
        .map());
```

### `setView(String title, String model, String mode, String domain)`

Atajo para abrir una vista de un modelo con título y filtro.

```java
actionResponse.setView(
    ActionView.define(metaField.getTypeName())
        .model(MetaModel.class.getName())
        .domain(domain)
        .map());
```

---

## Señales al cliente

### `setSignal(String signal, Object data)`

Catálogo de señales → `controller.md`.
`back` **MUST NOT** usarse: cierre tras persistir con `force-back` → `controladores.md` §"Reglas del controlador".

```java
actionResponse.setSignal("back", true);
actionResponse.setSignal("refresh-tab", tabIndex);
```

---

## Atributos de campos

### `setAttrs(Map<String, Map<String, Object>> attrs)`

Reemplaza los atributos de varios campos; estructura `{ "campo": { "atributo": valor } }`.

### `setAttr(String fieldName, String attr, Object value)`

Atributo puntual de un campo (`domain`, `readonly`, `required`, `hidden`…).

```java
actionResponse.setAttr("user", "domain", getDomain(actionRequest, DMSPermission::getUser));
actionResponse.setAttr("group", "domain", getDomain(actionRequest, DMSPermission::getGroup));
```

### `setRequired(String fieldName, boolean required)`

Atajo de `setAttr(fieldName, "required", required)`.

```java
actionResponse.setRequired("email", true);
```

### `setReadonly(String fieldName, boolean readonly)`

Atajo de `setAttr(fieldName, "readonly", readonly)`.

```java
actionResponse.setReadonly("code", true);
```

### `setHidden(String fieldName, boolean hidden)`

Atajo de `setAttr(fieldName, "hidden", hidden)`.

```java
actionResponse.setHidden("internalNotes", true);
```

### `setColor(String fieldName, String color)`

Atajo de `setAttr(fieldName, "color", color)`; aplica un color CSS al campo.

```java
actionResponse.setColor("status", "#FF0000");
```
