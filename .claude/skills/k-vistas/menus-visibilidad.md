# Visibilidad por usuario (`MenuSecurityService`)

`groups` solo distingue `admins` de `users`; la visibilidad fina (cargo, tipo de usuario, perfiles `AceProfile*` del `CentroUsuario`) la decide `MenuSecurityServiceImpl.isVisible(name)` (`subsystem/security/service/impl/`).

- **MUST NOT** escribir `if` en un `<menuitem>` (VAR-10.7): el preprocesador (EducaFlowBuildTools) lo añade a todos como `if="__config__.menuSecurity.isVisible(&quot;<name>&quot;)"` y el build falla si ya está.
- Para condicionar un menú: un `case "<name>"` en el `switch` de `isVisible`; el `default` devuelve `true`, así que sin `case` solo depende de `groups`.
- Las preguntas sobre el usuario («¿es tramitador?», «¿es supervisor?») son métodos privados de `MenuSecurityServiceImpl`, debajo del `switch`.
- Un raíz con hijos solo para `admins` **MUST** ser visible para el administrador (`admin || …` en su `case`) (ocultarlo oculta su submenú, → `menus.md`).
- La visibilidad no autoriza nada: la vista la protegen los permisos de Axelor y el tramitador.

✅ `<menuitem name="registro-menuitem" title="Registro" groups="admins,users" order="40"/>` + `case "registro-menuitem" -> admin || atribuciones.isSupervisor(user) …`
❌ `groups="secretario"`; `if="__config__.menuSecurity.isVisible('registro-menuitem')"` en el fuente.
