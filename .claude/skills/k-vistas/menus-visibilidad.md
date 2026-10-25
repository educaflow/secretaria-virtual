# Visibilidad por usuario (`MenuSecurityService`)

`groups` solo distingue `admins` de `users`; la visibilidad fina la decide `MenuSecurityServiceImpl.isVisible(name)` (`src/main/java/com/educaflow/subsystem/security/service/impl/`, léela antes de tocarla: es la fuente de verdad).

- **MUST NOT** escribir `if` en un `<menuitem>` (VAR-10.7): el preprocesador (EducaFlowBuildTools) lo añade a todos como `if="__config__.menuSecurity.isVisible(&quot;<name>&quot;)"` y el build falla si ya está.
- Para condicionar un menú: un `case "<name>"` en el `switch` de `isVisible`; el `default` devuelve `true`, así que sin `case` solo depende de `groups`.
- Con `user == null` devuelve `false` antes del `switch`.
- Las preguntas sobre el usuario son siempre «en algún centro del usuario»:
  - `admin` (`SecurityUtil.isAdmin(user)`) y `supervisor` (`user.tieneTipoUsuario(TipoUsuarioCodigo.SUPERVISOR)`) son variables locales calculadas antes del `switch`;
  - el resto se delega: `perfilesUsuarioService.isTramitador(user)` o `isTramitador(user, UnidadTramitadoraCodigo.X)`, y `GestorNotificacionesUtil.esGestorEnAlgunCentro(user)`.
- Un `case` agrupa varios `name` si comparten condición (`case "firmas-delCentro-menuitem", "miCentro-menuitem" -> supervisor;`).
- Un raíz con hijos solo para `admins` **MUST** ser visible para el administrador (`admin || …` en su `case`) (ocultarlo oculta su submenú, → `menus.md`).
- La visibilidad no autoriza nada: la vista la protegen los permisos de Axelor y el tramitador.

✅ `<menuitem name="registro-menuitem" title="Registro" groups="admins,users" order="40"/>` + `case "registro-menuitem" -> admin || perfilesUsuarioService.isTramitador(user, UnidadTramitadoraCodigo.SECRETARIA) || supervisor;`
❌ `groups="secretario"` (`groups` solo admite `admins`/`users`); `if="__config__.menuSecurity.isVisible('registro-menuitem')"` en el fuente (lo añade el preprocesador y el build falla si ya está, VAR-10.7).
