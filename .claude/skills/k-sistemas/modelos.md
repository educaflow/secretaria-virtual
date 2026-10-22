# Guía de modelos de dominio en EducaFlow

Reglas del proyecto sobre el modelo de dominio XML de Axelor.
La sintaxis completa del XML (incluido el `package` del `<module>`, que define el paquete de la entidad) está en [references/models.md](references/models.md) y la de los repositorios en [references/repositories.md](references/repositories.md).

`../axelor-open-platform/axelor-core/src/main/resources/domain-models.xsd` — **schema XSD oficial de Axelor 8.1**: fuente de verdad sobre qué atributos y etiquetas son válidos en cualquier elemento de dominio y sobre si un fichero XML está bien formado.
Consultarlo ante cualquier duda sobre si un atributo existe o cuáles son sus valores permitidos.

Ejemplo completo de dominio de un subsistema → `examples/TareaFirma.xml` (cárgalo cuando necesites un ejemplo completo de fichero de dominio de un subsistema).

- Cada entidad va en su propio fichero XML, en la carpeta `domains` del sistema/subsistema, con sus atributos (tipo, título, ayuda, validaciones), relaciones (`many-to-one`, `one-to-many`) y enumerados (`<enum>` con `<item>`: nombre, título y descripción).
  Excepciones: el `domains.xml` de la raíz de versión de un tipo de expediente (→ `k-tipo-expediente`) y los modelos de vista de `views-models/`.
- Los nombres de campo siguen camelCase, sin espacios ni caracteres especiales (son propiedades Java del bean JPA generado).
- `extends` en `<entity>` indica herencia: `<entity name="MiExpedienteconcreto" extends="com.educaflow.base.db.Expediente">`; si la clase padre está en el mismo paquete se omite el package: `extends="Expediente"`.
- Si los campos vienen de un PDF: analizar el PDF para extraer campos, tipos, títulos, ayudas y validaciones.
  El nombre del campo del PDF se usa como nombre de atributo si es válido; si no, se genera uno a partir de las etiquetas cercanas al campo o de sus sugerencias (suelen traer valenciano y castellano separados por una barra).
  Ejemplo: etiqueta «Nombre completo del solicitante» → `nombreCompletoSolicitante`.

## REGLA CRÍTICA — Campos rellenados por el sistema NO llevan `required="true"`

Los campos que rellena el sistema en `service.insert(...)` / `service.update(...)` (estados, fechas de creación/actualización, contadores, motivos automáticos, usuario auditado…) **NUNCA** llevan `required="true"`, aunque al final del flujo nunca queden a null.

Motivo: Bean Validation corre en `JPA.manage` antes de que `insert` rellene los campos (`ConstraintViolationException`).

`required="true"` solo en campos **introducidos por el usuario** cuya ausencia es un error funcional (asunto, DNI del destinatario, fichero a importar…).

### Patrón estándar para campos del sistema

```xml
<!-- Dominio: NO declarar required en estos campos -->
<entity name="TareaCorreo">
    <string name="asunto" required="true" title="Asunto"/>            <!-- usuario → required SÍ -->
    <string name="cuerpo" required="true" large="true" title="Cuerpo"/>  <!-- usuario → required SÍ -->

    <datetime name="fechaCreacion" title="Fecha de creación"/>        <!-- sistema → SIN required -->
    <integer  name="numeroIntentos" title="Número de intentos"/>      <!-- sistema → SIN required -->
    <enum     name="estado" ref="EstadoTareaCorreo" title="Estado"/>  <!-- sistema → SIN required -->
</entity>
```

Qué va inline en `insert` y qué va en un `fireActionRule_*`, y por qué la asignación de campos `servidor` es incondicional → `[[k-validaciones]]` `reglas-negocio.md` §1.0 y `[[k-secure-coding]]` §3.

```java
@Override
public TareaCorreo insert(TareaCorreo entidad) {
    validateInsert(entidad).ifPresent(BusinessMessages::throwIfInvalid);
    fireActionRule_AsignarValoresIniciales(entidad);   // R-TareaCorreo-001
    return repository.save(entidad);                   // NUNCA super.insert (ver [[k-sistemas]] servicios.md)
}

private void fireActionRule_AsignarValoresIniciales(TareaCorreo entidad) {
    entidad.setEstado(EstadoTareaCorreo.PENDIENTE);
    entidad.setFechaCreacion(LocalDateTime.now(Convert.defaultZoneId));
    entidad.setNumeroIntentos(0);
}
```

Antipatrones:

- ❌ Suplir la inicialización con un `<action-record>` desde `onNew` en la vista: depende de que la creación pase por esa vista; la inicialización vive en el servicio.
- ❌ `if (entidad.getId() == null) { ... }` dentro de `insert`: `JPA.manage` ya hizo `persist`, así que el id **nunca** es null ahí y la inicialización queda muerta; quita el `if`.
- ❌ **CRÍTICO de seguridad**: `if (entidad.getCampo() == null) { entidad.setCampo(valor); }` → **MUST** asignar incondicionalmente (`[[k-secure-coding]]` §3).

### Checklist al añadir un campo nuevo a un dominio

- [ ] ¿Quién rellena el valor? **usuario** → `required="true"` si la regla de negocio lo exige; **sistema** → **sin** `required`.
- [ ] Si es del sistema, ¿el servicio (`insert`/`update` o una transición) lo rellena en algún camino? Si no, es un bug: queda null para siempre.
- [ ] No usar `<action-record>` en `onNew` como sustituto de la inicialización en el servicio.
- [ ] ¿El **tipo** corresponde a la naturaleza del dato (§Tipo del campo)?
- [ ] Si es `<string large="true">`, ¿es de verdad un texto largo (§Tamaño de un `<string>`)?

## REGLA — El tipo del campo corresponde a la naturaleza del dato

**MUST** elegir el tipo por lo que el dato **es**, no por cómo se teclea:

| El dato es… | Tipo | **MUST NOT** |
|---|---|---|
| Una cantidad contable (unidades, intentos, página) | `<integer>` / `<long>` | `<string>` |
| Un importe o una medida con decimales | `<decimal>` con `precision`/`scale` | `<string>`, `<integer>` |
| Un sí/no | `<boolean>` | `<string>` con `"S"`/`"N"`, `<integer>` con `0`/`1` |
| Una fecha, o una fecha con hora | `<date>` / `<datetime>` | `<string>` con la fecha formateada |
| Un valor de una lista cerrada y conocida | `<enum>` | `<string>` con constantes sueltas |
| Una referencia a otra entidad | `<many-to-one>` | `<string>`/`<integer>` con el id o el nombre copiado |

- ✅ CORRECTO: `<integer name="page" title="Página" required="true"/>`
- ❌ INCORRECTO: `<string name="fechaEnvio"/>` (una fecha como texto: se ordena mal y no admite filtro por rango)
- ❌ INCORRECTO: `<string name="estado"/>` con valores fijos (lista cerrada → `<enum>`)

**Excepción**: los identificadores que solo parecen números y nunca se operan (DNI, NIF, código postal, teléfono, número de cuenta) **MUST** ser `<string>`.

## REGLA — Tamaño de un `<string>`: o nada, o `large="true"`

Un `<string>` sin atributos de tamaño ya es `varchar(255)`; solo hay dos decisiones, excluyentes:

1. El contenido cabe holgadamente en **255 caracteres** → **MUST NOT** poner nada: ni `max` ni `large`.
2. El contenido puede **pasar de 255** → `large="true"`, normalmente con `multiline="true"`.

**MUST NOT** escribir un `max="N"` inventado: `max` solo cuando N sale de una `VAL-` escrita, y si N ≤ 255 déjalo fuera.

Cómo decidir — **CRITICAL**: estima el **contenido real esperado**, no el máximo teórico del formato:

1. Escribe tres valores típicos del campo y cuenta sus caracteres.
2. Piensa en el peor caso realista (el usuario más pesado, no el límite del estándar).
3. Queda cómodamente por debajo de 255 → caso 1.
4. Lo supera, o es texto redactado por una persona sin final previsible (descripción, motivo, observaciones), o un volcado técnico (traza, JSON, plantilla) → caso 2.
5. Si el campo es una **lista** (direcciones, códigos concatenados), cuántos elementos admite es una regla de negocio: si nadie la ha decidido, **MUST NOT** inventártela → caso 1.

- ✅ CORRECTO: `<string name="motivoRechazo" large="true" multiline="true" title="Motivo del rechazo"/>` (texto redactado, sin final previsible)
- ✅ CORRECTO: `<string name="para" title="Para"/>` (lista de direcciones: las reales miden ~25-35 caracteres y nadie ha fijado un máximo de destinatarios)
- ❌ INCORRECTO: `<string name="para" title="Para" max="2000"/>` (número inventado: ninguna `VAL-` dice 2000)
- ❌ INCORRECTO: `<string name="dni" title="DNI" large="true"/>` (un DNI son 9 caracteres)
- ❌ INCORRECTO: `<string name="observaciones" title="Observaciones" max="255"/>` (si caben en 255, sobra el atributo; si no, es `large`)

Anti-patrones:

- **MUST NOT** calcular el tamaño a partir del límite de un estándar o formato.
  Si te ves multiplicando para justificar un número, para: aplica el caso 1.
- **MUST NOT** justificar `large="true"` con «sin él la BD truncaría antes de que la `VAL-` diera su mensaje».
  Es falso: `remote-validationSave-action` (`validateInsert`/`validateUpdate`) va **antes** de `save` en el `<action-group>` de guardar.
  Si un dominio tiene ese comentario, el `large` sobra: quitarlo y dejar el default.
  Sobre una entidad ya desplegada es **un cambio destructivo de esquema** (ver `[[k-secure-coding]]` y el contrato de `/developer-model-reviewer`): lo decide el usuario, no el corrector.

---

## REGLA CRÍTICA — `name` del `<module>` debe coincidir con el final del paquete

El `name` del `<module>` **siempre** es idéntico al último segmento del `package` antes del sufijo `.db`: el paquete acaba en `.{name}.db`.

- Paquete `com.educaflow.subsystem.firma.db` → `name="firma"` ✅
- Paquete `com.educaflow.subsystem.firma.db` → `name="firmas"` ❌ (no coincide con `firma`)
- Paquete `com.educaflow.subsystem.firma` → cualquier `name` ❌ (el paquete no acaba en `.db`)

Checklist del `<module>`:

- [ ] El `package` acaba en `.{name}.db`, con el segmento **exacto** (mismo singular/plural, sin guiones bajos extra).
- [ ] Ambos coinciden con el nombre de la carpeta del sistema/subsistema (`subsystem/<nombre>/` o `system/<nombre>/`).

# Repositorios

- Repositorio personalizado (`<NombreEntidad>Repository` que extiende el `Abstract<NombreEntidad>Repository` generado, en `db/repo/`, con `repository="abstract"`) → `SKILL.md` §"`db/`"; cómo lo llama el servicio → `servicios.md`.

## Funciones de búsqueda personalizadas en repositorios

`<finder-method>` → [references/repositories.md](references/repositories.md).

## Extra code en repositorios

`<extra-code>` (código en `Abstract<NombreEntidad>Repository`) → [references/repositories.md](references/repositories.md).

# Extra code en dominio

`<extra-imports-model>` y `<extra-code-model>` dentro de `<entity>` añaden código a la clase de dominio generada: solo helpers simples de la entidad, sin lógica de negocio.

Sintaxis y ejemplo → [references/models.md](references/models.md).
