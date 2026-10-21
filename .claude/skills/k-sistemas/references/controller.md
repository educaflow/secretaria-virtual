# Controllers

> **ATENCIÓN — patrón del proyecto**: este fichero es un extracto de la documentación oficial de Axelor. Su patrón `@RequestScoped` + `@Inject private HelloService service` **NO se usa en este proyecto**: sin `@RequestScoped` y sin `@Inject` directo de servicios; los servicios se obtienen con `modelServiceFactory.resolve(MiEntidad.class)` → `controladores.md` §"Obtener el servicio con ModelServiceFactory". Las reglas del proyecto están en `controladores.md`; aquí solo queda la doc oficial que no las contradice.

Un controlador es el intermediario entre las vistas y los servicios: trata la petición RPC, no implementa lógica de negocio (→ `controladores.md` §"MUST NOT — lógica de negocio, I/O o acceso a BD en el controlador").

- Método de controlador: `public void say(ActionRequest actionRequest, ActionResponse actionResponse)`; `actionRequest.getContext().asType(Contact.class)` obtiene el contexto de la vista como objeto de negocio y `actionResponse.setFlash(...)` muestra el mensaje en el cliente.
- Método de forma libre: parámetros Java cualesquiera (las vistas pasan los valores desde el contexto) y puede devolver un valor (`Response` o un valor usable en la vista); **MUST** llevar `@CallMethod` (→ `controladores.md` §"Reglas del controlador"); los tres tipos de método en `controladores.md` §"Estructura del controlador".

### Response Signals

`ActionResponse.setSignal(signal, data)` envía una señal arbitraria al cliente. Las de interés:

| Signal        | Description                                             |
|---------------|---------------------------------------------------------|
| `refresh-app` | refresh browser tab (send null data)                    |
| `refresh-tab` | refresh current tab in the application (send null data) |
| `back`        | In current tab go to the previous view  (send null data)|

Para cerrar el form tras persistir el proyecto usa `force-back`, no `back` → `controladores.md` §"Reglas del controlador".

### Llamar al controlador desde XML

Desde `<action-method>` → `action-method.md`. Desde un atributo de evento de la vista, el formato es:

```text
<fqcn>:<method>[(var1,var2[,...])]
```

`fqcn` es el nombre completo de la clase del controlador, `:` y el nombre del método; los parámetros, solo en un método de forma libre, son valores del contexto actual.

```xml
<button name="greet" title="Greet" onClick="com.axelor.contact.web.HelloController:say" />
<field name="email" onChange="com.axelor.contact.web.HelloController:validate(email)"/>
```
