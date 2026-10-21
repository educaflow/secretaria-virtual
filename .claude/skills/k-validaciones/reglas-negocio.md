# Reglas de negocio (`RN-`) y campos calculados (`CC-`)

Una `RN-` es una acción automática que reacciona a un evento sobre la entidad: **siempre tiene efecto, nunca bloquea** — si la operación no debe permitirse, es una `VAL-`.
Aquí solo **cómo se implementa**:

- **ActionRules** (§1) — métodos `fireActionRule_*` del `*ServiceImpl`, para las `RN-` y los `CC-` de escritura.
- **Campos calculados** (§2) — según su `momento`, una ActionRule `Antes` (escritura) o un campo derivado del modelo XML (lectura).

---

## 1. ActionRules (`fireActionRule_*`)

### 1.0 Qué es y qué no es una ActionRule

**CRITICAL**: `fireActionRule_X` es lo que el negocio exige que ocurra **además** de lo que la acción pública *es*.
El cuerpo de la acción (poner el estado, fijar la fecha, firmar los documentos) va **inline** en la propia acción, entre el `validate*` y el `repository.save`.

Un método lleva el prefijo solo si pasa **las dos** pruebas:

- **Prueba del negocio**: ¿lo reconocería como regla alguien de secretaría que no sabe que esto es un programa? («se avisa a quien puso a firmar» → sí; «si falla el aviso la tarea pasa a ERRONEA con la traza» → no).
- **Prueba de la resta**: si quito el método, ¿la acción sigue siendo lo que dice su nombre pero el negocio queda incompleto? (sin avisar, la tarea sigue rechazada → regla; sin poner `RECHAZADO`, ya no hay rechazo → cuerpo de la acción).

**MUST NOT** usarse el prefijo para:

- El **cuerpo de la acción**, aunque dos acciones compartan las mismas líneas: se repite inline en las dos (`[[k-code-quality]]` «La máxima»).
- Los **trozos** en que se parte el cuerpo de una acción por motivos de programación (`firmarEnServidor` *es* firmar los documentos **y** dejar la tarea firmada: dos pasos, una acción). Si hace falta trocear, los trozos van a «Otras funciones» sin prefijo; si nadie más los llama, no trocear.
- La **mecánica informática**: transacciones, rollback, releer una entidad desconectada, reintentos, estados de error del software.

Ejemplos reales de `TareaFirmaServiceImpl`:

- ✅ CORRECTO: `fireActionRule_NotificarFirmaResuelta(tareaFirma)` tras `repository.save` en `marcarComoRechazada` (el negocio exige avisar a quien la puso a firmar; sin él la tarea sigue rechazada).
- ❌ INCORRECTO: `fireActionRule_ResolverComoRechazada` que solo hace `setEstadoTareaFirma(RECHAZADO)` + `setFechaResolucion(...)` (es el cuerpo de `marcarComoRechazada`: va inline).
- ❌ INCORRECTO: `fireActionRule_ResolverComoFirmada` compartido por `marcarComoFirmada` y `firmarEnServidor` «para no repetir dos líneas» (cuerpo de cada acción; se repite inline en las dos).
- ❌ INCORRECTO: `fireActionRule_FirmarDocumentosEnServidor` (firmar *es* `firmarEnServidor`; los pasos `firmarDocumentosEnMemoria`/`publicarDocumentosFirmados` van en «Otras funciones»).
- ❌ INCORRECTO: `fireActionRule_MarcarComoErronea` que deja la tarea `ERRONEA` con el `stackTrace` tras un rollback (mecánica de fallo del software; es `marcarComoErronea` en «Otras funciones»).

### 1.1 Un método `fireActionRule_*` por regla

Cada `RN-` es un método privado del `*ServiceImpl`:

- **Nombre**: `fireActionRule_<NombreDescriptivo>` — describe **la acción que realiza**, no la condición que la dispara.
- **Firma**: recibe la entidad; también `original` si la regla depende del cambio entre el valor anterior y el nuevo.
- **Devuelve `void`**.
- **No lanza `BusinessException`** — bloquear es una `VAL-` en `validate*`.

```java
private void fireActionRule_AsignarNumeracion(MiEntidad entidad) { ... }
private void fireActionRule_RecalcularTotal(MiEntidad entidad) { ... }
private void fireActionRule_PropagarCambioNif(MiEntidad entidad, MiEntidad original) { ... }
```

### 1.2 Dónde se invoca: `Antes` o `Después` de la persistencia

El atributo `fase` de la spec determina el momento:

| `fase` (spec) | Momento | Dónde en el código | Por qué |
|---|---|---|---|
| `antes_de_commit` | **Antes** | Antes de `repository.save/remove` | Escribe sobre el **mismo registro**. |
| `después_de_commit` | **Después** | Después de `repository.save/remove` | **Efectos colaterales** (otros registros, envíos externos, documentos). |

Persistencia y primera línea de `insert/update/remove` → `[[k-sistemas]]` `servicios.md` §"Persistir: siempre `repository`, nunca `super.*`".

```java
@Override
public MiEntidad insert(MiEntidad entidad) {
    validateInsert(entidad).ifPresent(BusinessMessages::throwIfInvalid);   // VAL-

    fireActionRule_AsignarNumeracion(entidad);     // RN- Antes — escribe sobre el mismo registro
    entidad = repository.save(entidad);            // persiste (NUNCA super.insert)
    fireActionRule_EnviarNotificacion(entidad);    // RN- Después — efecto colateral externo
    return entidad;
}
```

---

## 2. Campos calculados (`CC-`)

Un `CC-` lo calcula siempre el servidor, nunca el cliente (un `CC-` con `sobreescribible: nunca` jamás aparece en `AllowProperties`).
El atributo `momento` de la spec decide el mecanismo:

| `momento` (spec) | Mecanismo | Dónde vive | ¿Se persiste? |
|---|---|---|---|
| `escritura` | `fireActionRule_*` `Antes` de `repository.save` | `*ServiceImpl` | Sí |
| `lectura` | campo derivado: cuerpo Java o `formula="true"` (SQL) | modelo XML del dominio | No |

### 2.1 `momento: escritura` — una ActionRule `Antes`

Se implementa **exactamente igual que una `RN-` `Antes`** (§1.2): un `fireActionRule_<Nombre>` que calcula el valor y lo asigna antes de `repository.save`.

```java
@Override
public RegistroSalida insert(RegistroSalida entidad) {
    validateInsert(entidad).ifPresent(BusinessMessages::throwIfInvalid);

    fireActionRule_AsignarNumeroRegistro(entidad);   // CC- escritura → Antes del save
    entidad = repository.save(entidad);
    return entidad;
}

// CC-001 numeroRegistro — cálculo: secuencial por centro y año, formato NNNNN/AAAA-<códigoDeCentro>
private void fireActionRule_AsignarNumeroRegistro(RegistroSalida entidad) {
    String anyo = String.valueOf(LocalDate.now(Convert.defaultZoneId).getYear());
    String codigoCentro = entidad.getCentro().getCode();
    long numero = numeradorRepository.getSiguienteNumeroRegistroSalida(codigoCentro, anyo);
    entidad.setNumeroRegistro(String.format("%05d", numero) + "/" + anyo + "-" + codigoCentro);
}
```

- La asignación es **incondicional**: machaca lo que enviara el cliente → `[[k-secure-coding]]` §3.
- **Excepción `sobreescribible`**: si la spec lista roles que pueden forzar un valor manual, la condición vive dentro del propio `fireActionRule_*` — solo entonces la asignación deja de ser incondicional:

```java
// CC-002 descuentoEspecial — sobreescribible: [ADMIN]
private void fireActionRule_AsignarDescuentoEspecial(Pedido entidad) {
    if (usuarioActualTieneRol("ADMIN") && entidad.getDescuentoEspecial() != null) {
        return;                                      // rol autorizado con valor manual: se respeta
    }
    entidad.setDescuentoEspecial(BigDecimal.ZERO);   // resto de casos: se recalcula siempre
}
```

### 2.2 `momento: lectura` — campo derivado en el modelo XML

Sin método en el servicio ni columna en la base de datos: el campo se declara en el **modelo XML del dominio**.
Sintaxis de ambas variantes → [`../k-sistemas/references/models.md`](../k-sistemas/references/models.md) §Formula.

**a) Cuerpo Java** — `<![CDATA[...]]>` con Java que deriva el valor de otros campos de la propia entidad (`subsystem/common/domains/Persona.xml`):

```xml
<string name="nombreApellidos" namecolumn="true" search="nombre,apellidos">
    <![CDATA[
        StringBuilder sb = new StringBuilder();
        if (this.getNombre() != null) {
            sb.append(this.getNombre());
        }
        if (this.getApellidos() != null) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(this.getApellidos());
        }
        return sb.toString();
    ]]>
</string>
```

**b) `formula="true"`** — SQL nativo calculado por la base de datos (admite subselects):

```xml
<integer name="totalLineas" formula="true">
    <![CDATA[ (SELECT COUNT(*) FROM pedido_linea l WHERE l.pedido = id) ]]>
</integer>
```

Criterio de elección:

- Deriva **solo de campos de la propia entidad** ya cargada → cuerpo Java (a).
- Necesita **otros registros/tablas** o debe **filtrarse/ordenarse** en un grid a nivel SQL → `formula="true"` (b).
- En (a), si el campo se usa en autocompletado, `search="..."` lista las columnas reales (el campo derivado no existe en la BD).

### 2.3 Ejemplos ✅/❌

- ✅ CORRECTO: `CC-` `momento: escritura` asignado en un `fireActionRule_*` antes de `repository.save`.
- ❌ INCORRECTO: calcular el `CC-` en la vista (`onChange`/`<action-record>`) y aceptar el valor del cliente (el cliente puede enviar cualquier valor por REST).
- ❌ INCORRECTO: implementar un `CC-` de escritura como `fireActionRule_*` `Después` de `repository.save` (el valor calculado no se persiste).
- ❌ INCORRECTO: implementar un `CC-` de lectura con un `fireActionRule_*` que lo persiste (se desincroniza en cuanto cambian los campos de los que deriva).

---

## 3. Referencias

- [`validaciones.md`](validaciones.md) — `VAL-` (bloquean) frente a `RN-` (ejecutan).
- [`../k-sistemas/references/models.md`](../k-sistemas/references/models.md) — campos `formula`/derivados.
- `k-sistemas/servicios.md` — estructura del `*ServiceImpl`, sobreescritura de `insert`/`update`/`remove`.
