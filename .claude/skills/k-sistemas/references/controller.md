# Controllers

> **ATENCIÓN**: extracto de la doc oficial de Axelor. Su patrón `@RequestScoped` + `@Inject` de servicios **NO** se usa en el proyecto → `controladores.md` §"Obtener el servicio con ModelServiceFactory".

- Qué hace (y no hace) un controlador → `controladores.md` §"MUST NOT — lógica de negocio, I/O o acceso a BD en el controlador".
- Tipos de método (`ActionRequest`/`ActionResponse` o forma libre), `asType`, `setFlash` → `controladores.md` §"Estructura del controlador"; `@CallMethod` obligatorio → §"Reglas del controlador".

## Response Signals

`ActionResponse.setSignal(signal, data)` envía una señal arbitraria al cliente. Las de interés:

| Signal        | Description                                             |
|---------------|---------------------------------------------------------|
| `refresh-app` | refresh browser tab (send null data)                    |
| `refresh-tab` | refresh current tab in the application (send null data) |
| `back`        | In current tab go to the previous view  (send null data)|

Cerrar el form tras persistir: `force-back`, no `back` → `controladores.md` §"Reglas del controlador".

## Llamar al controlador desde XML

Desde `<action-method>` → `k-vistas` `references/actions.md` §"Method Action". Desde un atributo de evento de la vista, el formato es:

```text
<fqcn>:<method>[(var1,var2[,...])]
```

Los parámetros, solo en un método de forma libre, son valores del contexto actual.

```xml
<button name="greet" title="Greet" onClick="com.axelor.contact.web.HelloController:say" />
<field name="email" onChange="com.axelor.contact.web.HelloController:validate(email)"/>
```
