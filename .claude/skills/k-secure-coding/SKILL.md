---
name: k-secure-coding
description: Reglas de codificación segura para la secretaría virtual sobre Axelor: modelo de confianza cliente↔servidor (endpoint REST automático `/ws/rest/<FQN>`; `readonly`/`showIf`/`hidden` en XML **NO son defensa**), control de qué campos dicta el cliente (`AllowProperties`, asignación incondicional en el servicio y restauración de campos inmutables), multi-centro / IDOR, inyección JPQL/SQL, log injection, adjuntos y secretos. **CRITICAL**: saltarse una regla introduce fallos de seguridad explotables. Úsalo al escribir, diseñar o revisar servicios, controladores, `allowPropertiesXxx`, `validate*`, `<domain>` de vistas, consultas JPQL, subidas de adjuntos, logs o configuración con secretos, y siempre que un cambio toque entidades, servicios o controladores. Distinto de los roles/ACL del negocio (código de `subsystem/security/`): este dice cómo se escribe el código para que ese modelo no se pueda saltar.
---

# k-secure-coding

Eres autor o revisor: aplica estas reglas al escribir o revisar Java, XML, JPQL o configuración.
**CRITICAL**: aplicación obligatoria.
Saltarse una regla es un fallo de seguridad explotable: el reviewer **MUST** bloquear el cambio hasta corregirlo.
Qué puede hacer cada rol lo dice el código de `src/main/java/com/educaflow/subsystem/security/` (`k-seguridad` está obsoleto → `CLAUDE.md`); este skill, **cómo** se escribe el código para que no se pueda saltar.

## Índice

Secciones: §1 Modelo mental · §2 Vocabulario · §3 `allowPropertiesXxx` seguros (§3.1-§3.6) · §4 Multi-centro / IDOR · §5 Inyección JPQL/SQL · §6 Logs · §7 Adjuntos · §8 Secretos · §9 `validate*` en el servicio · §10 Checklist de revisión · Quick Guidelines

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `adjuntos.md` | §7: tipo por contenido, tamaño, `filename`. | Código que recibe, valida, guarda o muestra ficheros subidos. |
| `secretos.md` | §8: cifrado en reposo y secretos de solo escritura. | Cambios con contraseñas, tokens, PIN, certificados, `encrypted="true"` o credenciales. |
| `examples/validate.md` | ✅/❌ de §9.1 y §9.2. | Al escribir o revisar un `validate*` o un `insert/update/remove` sobrescrito. |
| `checklist-revision.md` | §10: checklist de revisión. | Al revisar un PR o cambio de `*ServiceImpl`, `*Controller`, `<form>` que escribe en BD o un endpoint nuevo. |

---

## 1. Modelo mental: por dónde entra el ataque

Hechos que **MUST** asumir como verdad operativa:

1. Hay dos vías de entrada:
   - **Vía A**: el botón de una `<action-method>` (`POST /ws/action/<accion>` → controller `@CallMethod`).
   - **Vía B**: el endpoint REST que Axelor expone por cada entidad JPA sin configurarlo (`POST /ws/rest/<FQN>`, `GET /ws/rest/<FQN>/<id>`…), el del Guardar estándar del form; un atacante con `curl` manda el JSON entero del bean.
2. La Vía B NO pasa por el controller ni por el `Tramitador`: solo filtra con el `allowPropertiesInsert/Update` del `*ServiceImpl` de la entidad (`ModelService.validate`), allow-all si no tiene servicio propio (§3.2).
3. `JpaSecurity`/`MetaPermissions` se ejecuta en ambas vías y controla **quién** invoca el save (`READ`/`WRITE`/`CREATE`/`REMOVE`), pero no valida los **valores** del JSON.
4. La única capa universal donde sobrescribir y validar campo a campo es `*ServiceImpl` (`insert/update/remove` + `validateInsert/Update/Remove`): por ahí pasa todo save genérico (REST y Guardar estándar); las acciones propias, no → §9.

**MUST NOT** tratar como defensa (son UX; `curl` las ignora): `readonly`/`readonlyIf`, `hidden`/`showIf`/`hideIf`, `required`, validaciones JavaScript, ni que un campo o botón no aparezca en pantalla.

**Regla absoluta**: el servidor es la única fuente de verdad; todo valor del cliente es hostil: body JSON, query params, cookies y headers (salvo autenticación), nombres de fichero y `Content-Type` de uploads, `actionRequest.getData()`.

---

## 2. Vocabulario

| Término | Qué es / dónde vive | Cuándo se ejecuta |
|---|---|---|
| `*ServiceImpl.insert/update/remove` | Servicio de la entidad (`k-sistemas`). | Todo save genérico (§1); acciones propias, no (§9). |
| `validateInsert/Update/Remove` | Devuelven `Optional<BusinessMessages>`; ahí van las reglas `VAL-` (`k-validaciones`). | Antes de `insert/update/remove`; con mensaje, el save aborta. |
| `@CallMethod` | Método de controller invocado desde una `<action-method>`. | Solo Vía A. |
| `AllowProperties` | `com.axelor.db.modelservice.AllowProperties` (AOP): filtra qué campos del JSON llegan al bean. | Vía A: en el `@CallMethod`; Vía B: en `ModelService.validate` (§1). |
| `ActionRequest` / `ActionResponse` | Datos del cliente en el `@CallMethod` (`getContext()`, DTOs de `AllowProperties`). | Solo Vía A. |
| `SecurityUtil.getUser()` | Usuario autenticado del servidor, nunca del JSON → `CLAUDE.md` §"Usuario autenticado". | Siempre en servidor. |
| `CentroUsuario` | `subsystem/common/domains/CentroUsuario.xml`: centros del usuario con sus tipos. | Alcance del filtro multi-centro (§4). |
| `JPA.all(X.class).filter(...).bind(...)` | API JPQL de Axelor (§5). | Repositorios (→ `k-sistemas/servicios.md`). |
| `BusinessMessages` | Mensajes de error de negocio (`com.axelor.db.modelservice.BusinessMessages`, AOP). | Lo devuelve un `validate*` que rechaza. |
| `VAL-` / `RN-` / `RUI-` | Validaciones, reglas de negocio y de UI de la spec (`k-validaciones`). | Trazabilidad análisis→diseño→código. |
| Origen del valor (`cliente`/`servidor`, §3.1) | Se deduce de la línea `AllowProperties` de cada acción en la spec: si el campo aparece, `cliente`; si no, `servidor`, asignado incondicionalmente (§3.3) → `k-validaciones` §2. | Análisis SDD. |

---

## 3. Cómo implementar `allowPropertiesXxx` seguros

**CRITICAL**: defensa central contra mass-assignment; aplicación obligatoria.

### 3.1 Origen de cada campo

- **`cliente`**: lo aporta el usuario en el JSON (`asunto`, `cuerpo`).
- **`servidor`**: lo asigna el servidor —reloj, usuario logueado, cálculo— (`fechaCreacion`, `estado`, `centro`).

**Regla absoluta**: el cliente NUNCA dicta un campo `servidor`; el servicio tiene que honrarlo.

### 3.2 Elegir la forma del `allowPropertiesXxx`

**CRITICAL — el caso sin servicio.** Sin `*ServiceImpl` con el nombre exacto de la entidad (la factoría no recorre la herencia: una subclase no hereda el de su base) cae en `DefaultModelService` y el REST automático es `createAllowAllProperties()`: fail-open silencioso.
**MUST** comprobarlo en cada entidad nueva, subclases de una protegida incluidas → `k-sistemas/servicios.md`.
**Excepción — subclases de `Expediente`**: **MUST NOT** tapar su Vía B con un `*ServiceImpl` deny-all tipo a tipo (se decidirá en el generador `createdatainittipoexpediente`); mientras, queda abierta a propósito y **MUST NOT** darse por protegida porque la tramitación valide por evento (§1).

| Forma | Cuándo |
|---|---|
| `createAllowProperties(Map.of(...))` (**whitelist**) | Enumera solo los `cliente` que esta acción acepta; un `servidor` que no asigna queda **fuera**. **Obligatorio** si hay algún `servidor` que la acción no asigna. |
| `createAllowAllProperties()` (**abierto**) | Admisible **solo** si la acción asigna incondicionalmente **todos** los `servidor` de la entidad (o no hay ninguno). |
| `createDenyAllProperties()` (**cerrado**) | La acción no acepta **ningún** campo del cliente (reenviar, firmar en servidor). **MUST** usarse en lugar de una whitelist vacía. |

- Cada acción que recibe la entidad del request (no las escalares) declara su `allowPropertiesXxx` (→ `k-sistemas/servicios.md`) y su modo va en `design.md`.

✅ `update` que no recalcula `fechaCreacion`:

```java
@Override
public AllowProperties allowPropertiesUpdate() {
    return AllowProperties.createAllowProperties(Map.of("asunto", Map.of(), "cuerpo", Map.of()));
}
```

❌ La misma whitelist con `"fechaCreacion", Map.of()` (campo `servidor` que la acción no pisa; más en §3.4).

### 3.3 Asignar campos `servidor` en la acción

✅ CORRECTO (asignación **incondicional**, sin guardas, en la acción):

```java
correo.setFechaCreacion(LocalDateTime.now(Convert.defaultZoneId));
correo.setEstado(EstadoCorreo.PENDIENTE);
correo.setCentro(expediente.getCentro());
```

❌ INCORRECTO (respeta el valor del cliente aunque la whitelist esté bien):

```java
if (correo.getFechaCreacion() == null) correo.setFechaCreacion(LocalDateTime.now(Convert.defaultZoneId));
```

En `update`, un campo inmutable (`fechaCreacion`, `numeroSecuencial`) se restaura incondicionalmente desde `original`: `entity.setFechaCreacion(original.getFechaCreacion());`.

### 3.4 Detectores mecánicos (code-review)

Patrones que **bloquean** el cambio (reglas de §3.2 y §3.3):

- `if (entidad.getCampo() == null) entidad.setCampo(...)` con campo `servidor`.
- `createAllowAllProperties()` en acción que no asigna todos los `servidor`.
- `createAllowProperties(Map.of(...))` que enumera un campo `servidor`.
- `createAllowProperties` con mapa vacío (`Map.of()`, `new HashMap<>()`, `Collections.emptyMap()`): oculta la intención de cerrar la acción → `createDenyAllProperties()`.

### 3.5 Excepción: alta programática vía DTO

Si la entrada viene de otro subsistema con un `record`/DTO propio (no del REST), el DTO ya **es** la whitelist: no hace falta `AllowProperties`.
Un campo `servidor` en el DTO sin justificación es un error de diseño.

### 3.6 Referencia al padre en un alta dentro de un formulario hijo

En un alta embebida en el form del padre (maestro-detalle) la referencia al padre la rellena el cliente con una `RUI-` y viaja en el JSON; en `*ServiceImpl` no hay `_parent`: el servidor no conoce el padre por su cuenta.

1. El campo del padre se clasifica **`cliente`** y entra en la whitelist de `allowPropertiesInsert`.
2. **CRITICAL — la regla de UI NO es la defensa** (la Vía B manda cualquier padre). La única defensa es validar el padre en `validateInsert` (§9):
   - está indicado;
   - el usuario está autorizado sobre él —su centro/alcance (§4)—;
   - el estado del padre admite la operación (p.ej. grupo ABIERTO).
3. El campo del padre es **inmutable**: va en `allowPropertiesInsert` y **MUST NOT** ir en `allowPropertiesUpdate` (un hijo no se reparenta; se quita y se crea otro).

- ✅ CORRECTO: `alumnoGrupo.grupo` es `cliente`, está en `allowPropertiesInsert`, y `validateInsert` comprueba que está indicado, es de uno de los centros del usuario y está ABIERTO.
- ❌ INCORRECTO: confiar en que el `<grid>` maestro-detalle "ya fija el grupo" y omitir la validación (Postman manda un grupo de otro centro → IDOR).
- ❌ INCORRECTO: restaurar el padre en el controller desde `getContext().getParent()` como única defensa (la Vía B no pasa por el controller).

---

## 4. Multi-centro / IDOR

- Un usuario pertenece a uno o varios centros (sus `CentroUsuario`) → `CLAUDE.md` §"La aplicación".
- Toda consulta que devuelve entidades de un centro **MUST** filtrar por los centros del usuario, obtenidos del servidor, con la subquery `self.centro.id IN (SELECT cu.centro.id FROM CentroUsuario cu WHERE cu.usuario.id = :usuarioId)`, en JPQL y en `<domain>`.
- **Excepción — expedientes** → `CLAUDE.md` §"La aplicación": el centro es `expediente.centro`, y en él se resuelven los perfiles → `subsystem/security/service/PerfilesUsuarioService`.
- **MUST NOT** confiar en el `centro` que viene del cliente (Postman manda el de otro tenant).

✅ CORRECTO (XML, `<action-view>` «del centro»): el `<domain>` va **antes** que el `<context>` (XSD):

```xml
<domain>self.centro.id IN (SELECT cu.centro.id FROM CentroUsuario cu JOIN cu.centroUsuarioTipoUsuario cut WHERE cu.usuario.id = :usuarioId AND cut.tipoUsuario.codigo = 'SUPERVISOR')</domain>
<context name="usuarioId" expr="eval: __user__?.id"/>
```

❌ INCORRECTO (IDOR: lee de otro centro con un id válido):

```java
JPA.all(Correo.class).filter("self.id = :id").bind("id", id).fetchOne();
```

✅ CORRECTO (Java, filtrado por los centros del usuario):

```java
JPA.all(Correo.class).filter("self.centro.id IN (SELECT cu.centro.id FROM CentroUsuario cu WHERE cu.usuario.id = :usuarioId) AND self.id = :id").bind("usuarioId", usuarioId).bind("id", id).fetchOne();
```

- En un `<domain>`:
  - **MUST NOT** usar `:__user__.campo`: Hibernate no admite el punto (listado vacío o `no viable alternative at input '.'`); `:__user__` solo sin punto.
  - Para un campo del usuario define un `<context>` y referéncialo como `:nombrePlano`.
  - `self.centro` es el campo de la entidad consultada: el `User` no guarda ningún centro, solo sus `CentroUsuario`.
  - ❌ `<domain>self.centro = :__user__.centro</domain>` (con punto) → `<context name="usuarioId" expr="eval: __user__?.id"/>` + la subquery de `CentroUsuario`.
- **Centro al crear**: llega del contexto (expediente elegido por el usuario, o padre `__parent__` en un alta embebida) y se valida como en §3.6: indicado, uno de los centros autorizados (o el del expediente, en trámites) y en estado que admita la operación.
- **Administradores**: rama explícita `if (esAdministrador(user)) { ... } else { filtrar por los centros del usuario }`; nunca quitar el filtro sin más.
- **Multi-pertenencia**: las validaciones por tipo de usuario **MUST** considerar los tipos del `CentroUsuario` en juego (`user.getCentroUsuario(centro)`), no asumir un único `CentroUsuario`.

---

## 5. Inyección JPQL / SQL

- **MUST** usar parámetros nombrados (`:param`) en JPQL y bindings (`?`) en SQL.
- **MUST NOT** construir JPQL/SQL concatenando, con `String.format` ni con `MessageFormat` valores que provengan (aunque sea indirectamente) del cliente, ni siquiera los que parezcan controlados (un enum del cliente es un string arbitrario antes del setter).
- En `<domain>` XML: `:__user__` (sin punto), `:__date__` y `:foo` con `<context name="foo" expr="..."/>`; nunca interpolar literales ni `:__user__.campo` (§4).

✅ CORRECTO:

```java
JPA.all(Correo.class).filter("self.asunto LIKE :patron AND self.estado = :estado").bind("patron", "%" + filtro + "%").bind("estado", EstadoCorreo.ENVIADO).fetch();
```

❌ INCORRECTO (inyección JPQL):

```java
String jpql = "self.asunto LIKE '%" + filtro + "%' AND self.estado = '" + estado + "'";
JPA.all(Correo.class).filter(jpql).fetch();
```

---

## 6. Logs

- **MUST** sanitizar `\n`/`\r` en cualquier valor del cliente antes de loguearlo (log injection).
- **MUST** parametrizar el logger (`log.info("Procesando correo id={}", id)`), no concatenar.
- **MUST NOT** loguear: contraseñas, tokens, claves privadas, certificados completos; DNI o IBAN completos; bytes de adjuntos; JSON completo del request; stack traces con valores sensibles.
- Para trazar un valor sensible, loguea solo un fragmento o un hash SHA-256 truncado.

---

## 7. Adjuntos / MetaFile

→ `adjuntos.md` (cárgalo cuando el código reciba, valide, guarde o muestre ficheros subidos).

---

## 8. Secretos

- **MUST NOT** hardcodear secretos en `.java`, `.xml`, `.properties` commiteados ni en tests.
- **MUST NOT** devolver secretos en responses JSON; si un endpoint devuelve un `User`, **MUST** verificar que el password hasheado no se serializa.
- Resto → `secretos.md` (cárgalo cuando el cambio toque secretos o credenciales).

---

## 9. Defensa en profundidad: `validate*` en el servicio

- `validateInsert/Update/Remove` son la red de seguridad final del save genérico (§1).
- **Acciones propias** (`marcarComoFirmada`, `cambiarEstado`…): solo se alcanzan por Vía A, persisten con `repository.save/remove` y NO pasan por `validateUpdate`; **MUST** implementar las `VAL-` que les apliquen en su propio `validateMiAccion(...)`, primera línea de la acción (validate + throw).
- En la `*Impl` **MUST NOT** llamar nunca a `super.insert/update/remove`; se persiste con `repository.save/remove` y `validateXxx(...).ifPresent(throwIfInvalid)` va como primera línea → `k-sistemas/servicios.md` §"Persistir: siempre `repository`, nunca `super.*`".
- **MUST** implementar las `VAL-` en el `validate*` del servicio; **MUST NOT** dejarlas solo en `<action-validate>`/`<action-condition>` ni en JS (la Vía B se salta la vista) → `k-validaciones/validaciones.md`.
- El controller no es el sitio de las `VAL-`: extrae el bean con `AllowProperties` y delega; la autorización por rol va en el servicio (la acción o su `validateMiAccion`) con `SecurityUtil.getUser()` → `k-sistemas/controladores.md`.

### 9.1 Forma general de un `validate*`

Comprueba una condición y devuelve el mensaje solo cuando falla; `Optional.empty()` si todo bien (→ `k-validaciones/validaciones.md` §2).

→ ✅/❌: `examples/validate.md` §9.1 (cárgalo al escribir o revisar un `validate*` o un `insert/update/remove` sobrescrito).

### 9.2 Caso particular: entidad que NUNCA admite la operación

Si la entidad no admite la operación en absoluto (p.ej. `Correo` inmutable tras crearse):

- el `validate*` pierde el `if` y siempre rechaza: da el mensaje de negocio;
- y solo en este caso `update`/`remove` lanza además `UnsupportedOperationException` incondicional: cinturón final contra un caller programático que ignore el `Optional`.

→ ✅/❌: `examples/validate.md` §9.2 (cárgalo al implementar este caso).

---

## 10. Checklist de revisión

→ `checklist-revision.md` (cárgalo al revisar un PR o cambio).

---

## Quick Guidelines

- El servidor es la única fuente de verdad; la UI es UX, no defensa (§1).
- Dos vías de entrada; la única capa universal del save genérico es `*ServiceImpl`; las acciones propias validan en su `validateMiAccion` (§1, §9).
- Control de campos: ¿quién dicta el campo? `allowPropertiesXxx` por acción (whitelist por defecto) + asignación de `servidor` sin `if`; los `servidor` no tocados, fuera de la whitelist (§3).
- Multi-centro: filtrar por los centros del usuario o el del expediente/padre; `<context>` + `:nombrePlano`; el centro al crear llega del contexto y se valida (§4).
- JPQL/SQL solo `:param` con `bind`, cero concatenación (§5).
- Adjuntos por contenido, tamaño limitado, `filename` saneado; logs sin secretos ni CRLF; secretos cifrados y de solo escritura (§6-§8).
- Las `VAL-` van en el `validate*` del servicio, no en el controller ni solo en la UI (§9).
