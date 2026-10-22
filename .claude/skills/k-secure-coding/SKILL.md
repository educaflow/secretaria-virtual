---
name: k-secure-coding
description: Reglas de codificación segura para la secretaría virtual sobre Axelor. Cubre el modelo de confianza cliente↔servidor (endpoint REST automático `/ws/rest/<FQN>` y por qué `readonly`/`showIf`/`hidden` en XML **NO son defensa**), el control de qué campos puede dictar el cliente (la defensa central que unifica `AllowProperties`, sobrescritura incondicional en el servicio y restauración de campos inmutables), autorización multi-centro / IDOR, inyección JPQL/SQL, log injection, validación de adjuntos y manejo de secretos. **CRITICAL**: este skill define defensas que protegen al resto del sistema; saltarse cualquiera de sus reglas introduce fallos de seguridad explotables incluso si el resto del análisis/diseño/código es correcto. Distinto de `k-seguridad`, que describe el modelo de roles/ACL del negocio; este skill describe cómo se escribe el código para que ese modelo no se pueda saltar.
---

# k-secure-coding

Eres autor o revisor de código de la secretaría virtual: aplica estas reglas al escribir o revisar Java, XML, JPQL o configuración.
**CRITICAL**: aplicación obligatoria en todo el pipeline SDD y en cualquier modificación de código que toque entidades, servicios o controladores.
Saltarse una regla no es un fallo de estilo sino un fallo de seguridad explotable: el reviewer **MUST** bloquear el cambio hasta corregirlo.
`k-seguridad` dice **qué** puede hacer cada rol; este skill dice **cómo** se escribe el código para que eso no se pueda saltar.

---

## 1. Modelo mental: por dónde entra el ataque

```
┌─ Cliente (browser, Postman, curl, otro servicio) ──────────────────┐
│                                                                    │
│  Vía A: el botón de la UI                                          │
│    POST /ws/action/<accion> → controller @CallMethod               │
│      ↳ filtra campos con AllowProperties                           │
│      ↳ delega en *ServiceImpl                                      │
│                                                                    │
│  Vía B: endpoint REST genérico (Postman, curl)                     │
│    POST /ws/rest/<FQN>     ← JSON ENTERO del bean, SIN pasar       │
│                              por el controller ni AllowProperties  │
│      ↳ Axelor deserializa JSON → bean                              │
│      ↳ llama directamente a Repository.save() → *ServiceImpl       │
│                                                                    │
└────────────────────────────┬───────────────────────────────────────┘
                             │
                             ▼
            ┌────────────────────────────────────┐
            │  *ServiceImpl.insert/update/remove │  ← ÚNICA capa que
            │    + validateInsert/Update/Remove  │    siempre se ejecuta
            │      (defensa en profundidad)      │
            └────────────────────────────────────┘
                             │
                             ▼
                            DB
```

Hechos que **MUST** asumir como verdad operativa:

1. Axelor expone un endpoint REST por cada entidad JPA sin configurarlo (`POST /ws/rest/<FQN>`, `GET /ws/rest/<FQN>/<id>`…): un atacante con `curl` manda el JSON entero del bean.
2. Ese endpoint NO pasa por el controller ni por `AllowProperties`; `@CallMethod` + `AllowProperties` solo defiende la Vía A (botón de UI con `<action-method>`).
3. `JpaSecurity`/`MetaPermissions` se ejecuta en ambas vías y controla **quién** invoca el save (`READ`/`WRITE`/`CREATE`/`REMOVE`), pero no valida los **valores** del JSON.
4. La única capa universal donde sobrescribir y validar campo a campo es `*ServiceImpl` (`insert/update/remove` + `validateInsert/Update/Remove`): por ahí pasan todas las peticiones.

**MUST NOT** tratar como defensa (son UX; `curl` las ignora): `readonly`/`readonlyIf`, `hidden`/`showIf`/`hideIf`, `required`, validaciones JavaScript, ni que un campo o botón no aparezca en pantalla.

**Regla absoluta**: el servidor es la única fuente de verdad; todo valor del cliente es hostil: body JSON, query params, cookies y headers (salvo autenticación), nombres de fichero y `Content-Type` de uploads, `actionRequest.getData()`.

---

## 2. Vocabulario

Si un término no te resulta familiar, refresca el skill correspondiente antes de seguir.

| Término | Qué es / dónde vive | Cuándo se ejecuta |
|---|---|---|
| `*ServiceImpl.insert/update/remove` | Servicio de la entidad (`k-sistemas`); único punto por el que pasa todo save. | Toda petición que persiste (Vía A o B). |
| `validateInsert/Update/Remove` | Devuelven `Optional<BusinessMessages>`; ahí van las reglas `V-…` (`k-validaciones`). | Antes de `insert/update/remove`; con mensaje, el save aborta. |
| `@CallMethod` | Método de controller invocado desde una `<action-method>`. | Solo Vía A. |
| `AllowProperties` | `base/util/AllowProperties.java`: filtra qué campos del JSON llegan al bean; se usa **dentro** de los `@CallMethod`. | Solo en el controller, nunca en el REST genérico. |
| `ActionRequest` / `ActionResponse` | Datos del cliente en el `@CallMethod` (`getContext()`, DTOs de `AllowProperties`). | Solo Vía A. |
| `SecurityUtil.getUser()` | Usuario autenticado del servidor, nunca del JSON; **MUST NOT** llamar a `AuthUtils.getUser()` (la única llamada permitida es la de dentro de `SecurityUtil`, que envuelve la API de Axelor para poder mockearla con `Mockito.mockStatic`) → `CLAUDE.md` §"Usuario autenticado". | Siempre en servidor. |
| `CentroUsuario` | `subsystem/common/domains/CentroUsuario.xml`: centros del usuario con sus tipos; no existe «centro activo» → `CLAUDE.md` §"La aplicación". | Alcance del filtro multi-centro (§4). |
| `JPA.all(X.class).filter(...).bind(...)` | API JPQL de Axelor; `:param` + `bind` → §5. | Repositorios y servicios. |
| `BusinessMessages` | Mensajes de error de negocio de `validate*` (`base/infrastructure/validation`). | Carga útil de una validación que rechaza. |
| `V-<E>-NNN` / `R-<E>-NNN` / `U-<E>-NNN` | Validaciones, reglas de negocio y reglas de UI de una entidad, definidas en `entity-*.md` (`k-validaciones`). | Trazabilidad análisis→diseño→código. |
| Columna "Origen del valor" | Columna obligatoria del `entity-*.md`: cada campo es `cliente` o `servidor`; input de §3. | Análisis SDD; diseñador e implementador la consultan. |

---

## 3. Cómo implementar `allowPropertiesXxx` seguros

**CRITICAL**: defensa central contra mass-assignment; aplicación obligatoria.

### 3.1 Origen de cada campo

- **`cliente`**: lo aporta el usuario en el JSON (`asunto`, `cuerpo`).
- **`servidor`**: lo asigna el servidor —reloj, usuario logueado, cálculo— (`fechaCreacion`, `estado`, `centro`).

**Regla absoluta**: el cliente NUNCA dicta un campo `servidor`; el servicio tiene que honrarlo.

### 3.2 Elegir la forma del `allowPropertiesXxx`

**CRITICAL — el caso sin servicio.** Sin `*ServiceImpl` con el nombre exacto de la entidad (la factoría no recorre la herencia: una subclase no hereda el de su base) cae en `DefaultModelService` y el REST automático es `createAllowAllProperties()`: fail-open y silencioso, sin error de compilación ni de arranque.
**MUST** comprobarlo en cada entidad nueva, subclases de una protegida incluidas → `k-sistemas/servicios.md`.

| Forma | Cuándo |
|---|---|
| `createAllowProperties(Map.of(...))` (**whitelist**) | Enumera solo los `cliente` que esta acción acepta. **Obligatorio** si hay algún `servidor` que la acción no asigna. |
| `createAllowAllProperties()` (**abierto**) | Admisible **solo** si la acción asigna incondicionalmente **todos** los `servidor` de la entidad (o no hay ninguno). |
| `createDenyAllProperties()` (**cerrado**) | La acción no acepta **ningún** campo del cliente (reenviar, firmar en servidor). **MUST** usarse en lugar de una whitelist vacía. |

- Un campo `servidor` que la acción no asigna queda **fuera** de la whitelist.
- Cada acción invocada desde `@CallMethod` declara su `allowPropertiesXxx` (→ `k-sistemas/servicios.md`) y el modo elegido se declara en `design.md`.
- ✅ CORRECTO: `return AllowProperties.createDenyAllProperties();`
- ❌ INCORRECTO: `return AllowProperties.createAllowProperties(Map.of());` (oculta la intención de cerrar la acción)

✅ `insert` que asigna todos los `servidor`:

```java
@Override
public AllowProperties allowPropertiesInsert() {
    return AllowProperties.createAllowAllProperties();
}
```

✅ `update` que no recalcula `fechaCreacion`:

```java
@Override
public AllowProperties allowPropertiesUpdate() {
    return AllowProperties.createAllowProperties(Map.of(
        "asunto", Map.of(),
        "cuerpo", Map.of()
    ));
}
```

### 3.3 Asignar campos `servidor` en la acción

Asignación **incondicional**, sin guardas, en el cuerpo de la acción:

```java
correo.setFechaCreacion(LocalDateTime.now(Convert.defaultZoneId));
correo.setEstado(EstadoCorreo.PENDIENTE);
correo.setCentro(expediente.getCentro());
```

**MUST NOT** envolver en `if (campo == null)`: respeta el valor del cliente y rompe la defensa aunque la whitelist esté bien.

### 3.4 Detectores mecánicos (code-review)

Las reglas de §3.2 y §3.3 en forma de detector:

- `if (entidad.getCampo() == null) entidad.setCampo(...)` con campo `servidor` → **bloquear**.
- `createAllowAllProperties()` en acción que no asigna todos los `servidor` → **vulnerabilidad**.
- `createAllowProperties(Map.of(...))` que enumera un campo `servidor` → **bloquear**.
- `createAllowProperties` con mapa vacío (`Map.of()`, `new HashMap<>()`, `Collections.emptyMap()`) → sustituir por `createDenyAllProperties()`.

### 3.5 Excepción: alta programática vía DTO

Si la entrada viene de otro subsistema con un `record`/DTO propio (no del REST), el DTO ya **es** la whitelist: no hace falta `AllowProperties`.
Un campo `servidor` en el DTO sin justificación es un error de diseño.

### 3.6 Referencia al padre en un alta dentro de un formulario hijo

En un alta embebida en el form del padre (maestro-detalle) la referencia al padre la rellena el cliente con una regla `U-…` y viaja en el JSON; en `*ServiceImpl` no hay `_parent`, así que el servidor no conoce el padre por su cuenta.

1. El campo del padre se clasifica **`cliente`** y entra en la whitelist de `allowPropertiesInsert`.
2. **CRITICAL — la regla de UI NO es la defensa** (la Vía B manda cualquier padre). La única defensa es validar el padre en `validateInsert` (§9): (a) está indicado; (b) el usuario está autorizado sobre él —su centro/alcance (§4)—; (c) el estado del padre admite la operación (p.ej. grupo ABIERTO).
3. El campo del padre es **inmutable**: va en `allowPropertiesInsert` y **MUST NOT** ir en `allowPropertiesUpdate` (un hijo no se reparenta; se quita y se crea otro).

- ✅ CORRECTO: `alumnoGrupo.grupo` es `cliente`, está en `allowPropertiesInsert`, y `validateInsert` comprueba que está indicado, es de uno de los centros del usuario y está ABIERTO.
- ❌ INCORRECTO: confiar en que el `<grid>` maestro-detalle "ya fija el grupo" y omitir la validación (Postman manda un grupo de otro centro → IDOR).
- ❌ INCORRECTO: restaurar el padre en el controller desde `getContext().getParent()` como única defensa (la Vía B no pasa por el controller).

---

## 4. Multi-centro / IDOR

- Un usuario pertenece a uno o varios centros (sus `CentroUsuario`); no hay «centro activo» → `CLAUDE.md` §"La aplicación".
- Toda consulta que devuelve entidades de un centro **MUST** filtrar por los centros del usuario, obtenidos del servidor: `user.getCentroUsuario(centro)` en Java; `self.centro.id IN (SELECT cu.centro.id FROM CentroUsuario cu WHERE cu.usuario.id = :usuarioId)` en un `<domain>`.
- **Excepción — expedientes**: `subsystem/expedientes`, `subsystem/tramitador`, `tramites` y `system/ventanilla` **MUST NOT** filtrar por los centros del usuario; el centro es `expediente.centro`, elegido al crearlo → `CLAUDE.md` §"La aplicación". Los perfiles sobre un expediente se resuelven en `expediente.centro` (`PerfilesUsuarioService`) → `k-tipo-expediente/perfiles.md`.
- **MUST NOT** confiar en el `centro` que viene del cliente (Postman manda el de otro tenant).

✅ CORRECTO (XML, `<action-view>`): el alcance son los centros del usuario (aquí, los que supervisa); el `<domain>` va **antes** que el `<context>` (XSD) y el grid muestra la columna «centro» para filtrar cuando son varios (patrón «Firmas → Del centro» / «Correos → Del centro»):

```xml
<domain>self.centro.id IN (SELECT cu.centro.id FROM CentroUsuario cu JOIN cu.centroUsuarioTipoUsuario cut WHERE cu.usuario.id = :usuarioId AND cut.tipoUsuario.codigo = 'SUPERVISOR')</domain>
<context name="usuarioId" expr="eval: __user__?.id"/>
```

Dentro del form de un centro, el alcance de un `panel-dashlet` es el registro padre (`__parent__`), no una elección del usuario.

❌ INCORRECTO (IDOR: el usuario del centro A lee del centro B con un id válido):

```java
JPA.all(Correo.class).filter("self.id = :id").bind("id", id).fetchOne();
```

❌ INCORRECTO (API eliminada / campo inexistente):

```java
SecurityUtil.getUser().getCentroActivo()          // no existe: el «centro activo» se eliminó
<domain>self.centro = :__user__.centro</domain>  // el User no tiene ningún campo de centro
```

- En un `<domain>` **MUST NOT** usar `:__user__.campo` (parámetro con punto: Hibernate no lo admite, listado vacío o `no viable alternative at input '.'`); `:__user__` solo sin punto; para un campo del usuario define un `<context>` y referéncialo como `:nombrePlano`. `self.centro` es el campo de la entidad consultada: el `User` no guarda ningún centro, solo sus `CentroUsuario`.
- **Centro al crear**: llega del contexto (expediente elegido por el usuario, o padre `__parent__` en un alta embebida) y se valida como en §3.6: indicado, uno de los centros autorizados (o el del expediente, en trámites) y en estado que admita la operación.
- **Administradores**: rama explícita `if (esAdministrador(user)) { ... } else { filtrar por los centros del usuario }`; nunca eliminar el filtro indiscriminadamente.
- **Multi-pertenencia**: las validaciones por tipo de usuario **MUST** considerar los tipos del `CentroUsuario` en juego (`user.getCentroUsuario(centro)`), no asumir un único `CentroUsuario`.

---

## 5. Inyección JPQL / SQL

- **MUST** usar parámetros nombrados (`:param`) en JPQL y bindings (`?`) en SQL.
- **MUST NOT** concatenar input del usuario, ni para valores que parezcan controlados (un enum del cliente es un string arbitrario antes del setter).
- **MUST NOT** usar `String.format`, concatenación ni `MessageFormat` para construir JPQL/SQL con valores que provengan (aunque sea indirectamente) del cliente.
- En `<domain>` XML: `:__user__` (sin punto), `:__date__` y `:foo` con `<context name="foo" expr="..."/>`; nunca interpolar literales ni `:__user__.campo` (§4).

✅ CORRECTO:

```java
JPA.all(Correo.class)
   .filter("self.asunto LIKE :patron AND self.estado = :estado")
   .bind("patron", "%" + filtro + "%")
   .bind("estado", EstadoCorreo.ENVIADO)
   .fetch();
```

❌ INCORRECTO (inyección JPQL):

```java
String jpql = "self.asunto LIKE '%" + filtro + "%' AND self.estado = '" + estado + "'";
JPA.all(Correo.class).filter(jpql).fetch();
```

---

## 6. Logs

- **MUST** sanitizar `\n`/`\r` en cualquier valor del cliente antes de loguearlo (log injection).
- **MUST** usar parametrización del logger (`log.info("Procesando correo id={}", id)`), no concatenación.
- **MUST NOT** loguear: contraseñas, tokens, claves privadas, certificados completos; DNI o IBAN completos; bytes de adjuntos; JSON completo del request; stack traces con valores sensibles.
- Para trazar un valor sensible, loguear solo un fragmento o un hash truncado (SHA-256), nunca el valor entero.
- ✅ CORRECTO: `log.info("Login intentado para usuario id={}", userId);`
- ❌ INCORRECTO: `log.info("Login intentado: usuario=" + username + " password=" + password);` (password en claro y por concatenación)

---

## 7. Adjuntos / MetaFile

### 7.1 Validación de tipo (por contenido, no por extensión)

- **MUST NOT** confiar en la extensión del nombre, en el `Content-Type` declarado ni en `URLConnection.guessContentTypeFromName(nombre)` (todo lo dicta el cliente o es heurística por extensión).
- **MUST** validar el tipo por **magic bytes** cuando el tipo importa para el flujo: usa el helper de `base/util/` o `base/infrastructure/` si existe; si no, añádelo antes de implementar el flujo sensible.

### 7.2 Tamaño y memoria

- **MUST** imponer un límite de tamaño por fichero (configurable, documentado en `design.md`).
- **MUST** imponer un límite agregado por request si se permiten varios adjuntos.
- **MUST** comprobar el tamaño **antes** de cargar el fichero en memoria como `byte[]`; ficheros grandes con `InputStream`/streaming.

### 7.3 Nombre de fichero (path traversal)

- **MUST NOT** usar el `filename` del cliente como ruta en disco (`../../../etc/passwd`).
- **MUST** sanitizar el `filename` antes de mostrarlo o guardarlo: solo nombre base, sin separadores ni caracteres de control, Unicode normalizado.
- Si se almacena en disco, el nombre real lo genera el servidor (UUID o id); el `filename` original solo como metadato visible.

---

## 8. Secretos

- **MUST** mantener contraseñas, tokens, claves privadas y secretos fuera del código fuente: `application.properties` no commiteado con valores reales, o variables de entorno.
- Passwords de usuario con el hashing del framework (Axelor/Shiro); **MUST NOT** implementar hashing propio.
- Los secretos que la app gestiona en nombre del usuario (contraseñas de certificados, PIN, tokens externos) se cifran en reposo con `encrypted="true"` en el modelo (cifrado estándar de AOP); solo cifra si `encryption.password` está definida en la config privada, obligatoria en producción → `agent_docs/deploy.md`.
- Esos secretos son de **solo escritura** en el form:
  1. El form **MUST NOT** mostrar el campo real: muestra un campo `transient="true"` (p.ej. `nuevaContrasena`) con `widget="password"`.
  2. El campo real queda **fuera** de `allowPropertiesInsert/Update`; el transitorio va dentro.
  3. `insert/update` copian el transitorio al real solo si viene relleno (vacío en `update` = se conserva) y después lo vacían para que la respuesta no lo devuelva.
  4. Si el secreto es obligatorio, `validateInsert` exige el transitorio.
- ✅ CORRECTO: `<string name="pin" encrypted="true"/>` + `<string name="nuevoPin" transient="true"/>`; la vista solo tiene `nuevoPin`.
- ❌ INCORRECTO: `<field name="pin" widget="password"/>` en el form (el JSON del form trae el valor descifrado; `widget="password"` solo lo oculta en pantalla).
- ❌ INCORRECTO: cifrar en reposo con una utilidad propia en lugar de `encrypted="true"` (duplica lo que ya da AOP y su migración `database encrypt`).
- **MUST NOT** hardcodear secretos en `.java`, `.xml`, `.properties` commiteados ni en tests.
- **MUST NOT** devolver secretos en responses JSON; si un endpoint devuelve un `Usuario`, **MUST** verificar que el password hasheado no se serializa.
- **MUST NOT** dar por protegido un secreto por llevar `encrypted="true"`: se descifra al cargar y el REST automático lo devuelve igual (§1).
- **MUST NOT** loguear secretos a ningún nivel (§6).

---

## 9. Defensa en profundidad: `validate*` en el servicio

- `validateInsert/Update/Remove` son la red de seguridad final del flujo de guardado genérico: Vía A y Vía B acaban pasando por ahí.
- **Acciones propias** (`marcarComoFirmada`, `cambiarEstado`…): solo se alcanzan por Vía A, persisten con `repository.save/remove` y NO pasan por `validateUpdate`; **MUST** implementar las V-rules que les apliquen en su propio `validateMiAccion(...)`, primera línea de la acción (validate + throw).
- En la `*Impl` **MUST NOT** llamar nunca a `super.insert/update/remove`; se persiste con `repository.save/remove` y `validateXxx(...).ifPresent(throwIfInvalid)` va como primera línea → `k-sistemas/servicios.md` §"Persistir: siempre `repository`, nunca `super.*`".
- **MUST** implementar las validaciones `V-<Entidad>-NNN` en el `validate*` del servicio; **MUST NOT** dejarlas solo en `<action-validate>`/`<action-condition>` ni en JS (la Vía B se salta la vista entera) → `k-validaciones/validaciones.md`.
- El controller no es el sitio de las V-rules: extrae el bean con `AllowProperties`, hace la autorización contextual (p.ej. «solo el rol X invoca esta acción») y delega → `k-sistemas/controladores.md`.

### 9.1 Forma general de un `validate*`

Comprueba una condición y devuelve el mensaje solo cuando falla; `Optional.empty()` si todo bien (→ `k-validaciones/validaciones.md` §2):

```java
@Override
public Optional<BusinessMessages> validateUpdate(Correo nuevo, Correo original) {
    if (seCumpleLaValidacionA(nuevo, original)==false) {
        return Optional.of(BusinessMessages.single(
                I18n.get("Mensaje de negocio explicando que no se cumple la validación A.")));
    }
    return Optional.empty();
}
```

Si sobrescribes `update`/`remove`: `validateUpdate(...).ifPresent(throwIfInvalid)` como primera línea y luego el flujo normal (sobrescrituras `servidor`, restauraciones de inmutables, `repository.save/remove`); las comprobaciones de la V-… viven en `validateUpdate`, no se repiten inline.

### 9.2 Caso particular: entidad que NUNCA admite la operación

Si la entidad no admite la operación en absoluto (p.ej. `Correo` inmutable tras crearse), el `validate*` pierde el `if` y siempre rechaza, y solo en este caso `update`/`remove` lanza `UnsupportedOperationException` incondicional; las dos a la vez, porque el `validate*` da el mensaje de negocio y la excepción es el cinturón final contra un caller programático que ignore el `Optional`:

```java
@Override
public Optional<BusinessMessages> validateUpdate(Correo nuevo, Correo original) {
    return Optional.of(BusinessMessages.single(
            I18n.get("El correo es inmutable tras su creación.")));
}

@Override
public Correo update(Correo nuevo, Correo original) {
    throw new UnsupportedOperationException(
            I18n.get("El Correo es inmutable tras su creación."));
}
```

---

## 10. Checklist de revisión

Aplicar a cada PR o cambio que toque `*ServiceImpl`, `*Controller`, vistas XML con `<form>` que escriben en BD, o que añada un endpoint.

- [ ] **`allowPropertiesXxx`** (§3.2): declarado en cada acción invocada desde `@CallMethod`; whitelist solo con `cliente`; allow-all solo si todos los `servidor` se asignan incondicionalmente; sin campos → `createDenyAllProperties()`.
- [ ] **Asignación incondicional** (§3.3): ningún `if (campo == null) setCampo(...)` para un campo `servidor`.
- [ ] **`servidor` que la acción no toca** (§3.2): excluidos de la whitelist.
- [ ] **Padre de un alta anidada** (§3.6): en la whitelist de `insert` como `cliente`, validado en `validateInsert` (indicado, autorizado, estado), fuera de la whitelist de `update`.
- [ ] **Multi-centro** (§4): toda consulta de detalle/listado filtra por los centros del usuario; en XML `<context>` + `:nombrePlano` (nunca `:__user__.campo`); `<action-view>` de centro con `<domain>`.
- [ ] **Centro al crear** (§4): llega del contexto (padre/expediente) y `validateInsert` comprueba que es un centro autorizado.
- [ ] **JPQL/SQL** (§5): todo filtro con `:param` + `bind`; ninguna query concatena input.
- [ ] **Logs** (§6): sin password/token/clave/DNI completo/bytes de adjunto; CRLF saneados.
- [ ] **Adjuntos** (§7): tipo por contenido, límite de tamaño, `filename` saneado.
- [ ] **Secretos** (§8): nada hardcodeado en el diff; ningún response devuelve campos sensibles; `encrypted="true"` + solo escritura en el form.
- [ ] **`validate*`** (§9): las V-… implementadas en el servicio, no solo en controller ni XML.
- [ ] **UI ≠ seguridad** (§1): eliminar cualquier suposición «readonly en UI → no hace falta validar en servidor».

---

## 11. Anti-patrones detectados en revisiones reales

**MUST NOT** repetir ninguno.

| Anti-patrón | Por qué falla | Patrón correcto |
|---|---|---|
| `if (bean.getCampo() == null) bean.setCampo(valorInicial)` para campo `servidor` | Postman envía el campo relleno y la guarda lo respeta | Asignación incondicional (§3.3) |
| `createAllowAllProperties()` en una acción que no sobrescribe en una R-… todos los no-`cliente` | El cliente manda cualquier campo y el servicio no lo neutraliza | Whitelist o extender la R-… (§3.2) |
| `update` que no restaura campos inmutables ni lanza `UnsupportedOperationException` | El cliente pisa `fechaCreacion`/`numeroSecuencial` | Restaurar desde `original` o lanzar (§9.2) |
| `filter("self.id = :id")` sin centro | IDOR cross-tenant | `filter("self.centro.id IN (SELECT cu.centro.id FROM CentroUsuario cu WHERE cu.usuario.id = :usuarioId) AND self.id = :id").bind("usuarioId", usuarioId)` |
| Confiar en que el maestro-detalle "ya fija el padre" sin validarlo en `validateInsert` | Vía B manda un padre de otro centro o cerrado → IDOR | §3.6 |
| `SecurityUtil.getUser().getCentroActivo()` | API eliminada | Centros del usuario = `CentroUsuario`; centro en juego = expediente o padre (§4) |
| `AuthUtils.getUser()` directo | Salta el wrapper; no se puede mockear | `SecurityUtil.getUser()` |
| `<domain>self.centro = :__user__.centro</domain>` | El `User` no tiene campo de centro | `<context name="usuarioId" expr="eval: __user__?.id"/>` + subquery `CentroUsuario` (§4) |
| `<domain>self.dni = :__user__.dni</domain>` | Punto en el parámetro → listado vacío | `<context name="dniUsuario" expr="eval: __user__?.dni"/>` + `:dniUsuario` (domain antes que context) |
| `"WHERE x = '" + valor + "'"` en JPQL | Inyección | `filter("self.x = :v").bind("v", valor)` |
| `URLConnection.guessContentTypeFromName(filename)` como única defensa de tipo | Heurística por extensión | Magic bytes (§7.1) |
| `log.info("payload=" + json)` | Logs llenos de secretos | Solo IDs y campos no sensibles (§6) |

---

## Quick Guidelines

- El servidor es la única fuente de verdad; la UI es UX, no defensa (§1).
- Dos vías de entrada; la única capa universal es `*ServiceImpl` (§1).
- Control de campos: ¿quién dicta el campo? `allowPropertiesXxx` por acción (whitelist por defecto) + asignación de `servidor` sin `if`; los `servidor` no tocados, fuera de la whitelist (§3).
- Multi-centro: filtrar por los centros del usuario o el del expediente/padre; `<context>` + `:nombrePlano`; el centro al crear llega del contexto y se valida (§4).
- JPQL/SQL solo `:param` con `bind`, cero concatenación (§5).
- Adjuntos por contenido, tamaño limitado, `filename` saneado; logs sin secretos ni CRLF; secretos cifrados y de solo escritura (§6-§8).
- `validate*` en el servicio implementa las V-…, además del controller y la UI (§9).
