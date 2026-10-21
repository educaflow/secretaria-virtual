# Catálogo de patrones de validación en cliente

Patrones de `<action-condition>` y `<action-validate>` para copiar y adaptar.
Cuál usar → `validaciones.md` §3 "Cómo elegir el patrón"; mensaje → `validaciones.md` §6.
Todos son duplicación opcional de validaciones que ya existen en servidor (→ `validaciones.md` §1); solo se replican las evaluables sin BD.

## `<action-condition>` — error pegado a un campo

Va dentro del `action-group` Local → Remote → save (→ `validaciones.md` §4).

**P1. Campo obligatorio (referencia o select)**

```xml
<action-condition name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <check field="motivoRechazo"
           if="motivoRechazo == null"
           error="Debe indicar un motivo de rechazo"/>
</action-condition>
```

Selects o enums numéricos: también `== 0`.

```xml
<check field="estado" if="estado == null || estado == 0"
       error="Debe seleccionar un estado"/>
```

**P2. Comparación entre dos fechas del mismo registro**

```xml
<action-condition name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <check field="fechaFin"
           if="fechaInicio != null &amp;&amp; fechaFin != null &amp;&amp; fechaFin &lt; fechaInicio"
           error="La fecha de fin debe ser posterior a la de inicio"/>
</action-condition>
```

**P3. Validación cruzada de dos campos (ambos o ninguno)**

**Dos `<check>`**, cada uno apuntando a su propio campo, para que el mensaje salga en el campo que falta.

```xml
<action-condition name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <check field="alto"  if="ancho &gt; 0 &amp;&amp; alto == 0"
           error="Si indica el ancho debe indicar también el alto"/>
    <check field="ancho" if="alto &gt; 0 &amp;&amp; ancho == 0"
           error="Si indica el alto debe indicar también el ancho"/>
</action-condition>
```

**P4. Comparación con un campo del registro padre (`__parent__`)**

```xml
<action-condition name="subsysXxx.Main@MiEntidad.Linea-Local-validateSave-action">
    <check field="importe"
           if="__parent__.totalSinImpuestos == null || importe &gt; __parent__.totalSinImpuestos"
           error="El importe de la línea no puede superar el total del pedido"/>
</action-condition>
```

**P5. Fecha en el futuro (`__config__.date` = fecha actual del servidor)**

```xml
<action-condition name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <check field="fechaNacimiento"
           if="fechaNacimiento?.isAfter(__config__.date)"
           error="La fecha de nacimiento no puede estar en el futuro"/>
</action-condition>
```

**P6. Varios campos obligatorios agrupados (un `<check>` por campo)**

```xml
<action-condition name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <check field="nombre"   if="nombre == null || nombre.isEmpty()"
           error="El nombre es obligatorio"/>
    <check field="email"    if="email == null || email.isEmpty()"
           error="El email es obligatorio"/>
    <check field="telefono" if="telefono == null"
           error="El teléfono es obligatorio"/>
</action-condition>
```

Atajo para "no debe estar vacío": `<check field="nombre"/>` sin `if` ni `error` (Axelor usa los del campo).

---

## `<action-validate>` — diálogos a nivel de formulario

Va también dentro del `action-group` Local → Remote → save.

**P7. Varios errores en un mismo `action-validate` (`if` independientes)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <error message="Debe rellenar los datos bancarios de la empresa."
           if="datosBancariosEmpresa == null"/>
    <error message="Debe rellenar la fecha de pago."
           if="fechaPago == null"/>
</action-validate>
```

**P8. Cantidad fuera de rango**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <error message="La cantidad no puede ser negativa."
           if="cantidad &lt; 0"/>
    <error message="La cantidad no puede superar la cantidad real."
           if="cantidad &gt; cantidadReal"/>
</action-validate>
```

**P9. Lista o colección vacía (al menos uno)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <error message="Debe seleccionar al menos una factura"
           if="facturasParaFusionar == null || facturasParaFusionar.size() == 0"/>
</action-validate>
```

**P10. Estado no admite la operación**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateAprobar-action">
    <error message="No es posible volver al estado VALIDADO desde una factura contabilizada."
           if="estado == 'CONTABILIZADA'"/>
</action-validate>
```

**P11. Permiso por grupo de usuario (`__user__.group`; solo UX, la autorización → `validaciones.md` §2)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateEnviar-action">
    <error message="No está autorizado a realizar esta acción"
           if="__user__.group?.code == 'cliente_externo'"/>
</action-validate>
```

**P12. `alert` para confirmación (operación válida que el usuario debe confirmar)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-confirmar-action">
    <alert message="Esta factura no tiene impuestos. ¿Desea continuar?"
           if="lineasImpuestos == null || lineasImpuestos.isEmpty()"/>
</action-validate>
```

**P13. `alert` sin `if` — confirmación obligatoria siempre (operaciones destructivas)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-confirmRegenerar-action">
    <alert message="Regenerar el documento puede generar copias en conflicto. ¿Desea continuar?"/>
</action-validate>
```

**P14. `alert` con interpolación de valores (`${campo}` = valor actual del registro)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateGuardar-action">
    <alert message="Ya existe una factura con el número ${numeroFactura} y año para el proveedor ${proveedor.nombreCompleto}. ¿Desea continuar?"
           if="duplicadoMismoAnio"/>
</action-validate>
```

**P15. `info` — diálogo que solo se acepta; suele invocarse desde `onLoad` vía `action-group`**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-showArchivedInfo-action">
    <info message="Este expediente está archivado. No se puede modificar."
          if="estado == 'ARCHIVADO'"/>
</action-validate>
```

**P16. `notify` — aviso en esquina sin interrumpir (éxito, avisos secundarios)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-checkEmpresaActiva-action">
    <notify message="Seleccione la empresa activa"
            if="__repo__(Empresa).all().count() != 1"/>
</action-validate>
```

**P17. `error` con acción correctiva (`action=` se ejecuta al dispararse; p.ej. limpiar el campo inválido)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateFechaHasta-action">
    <error message="La fecha hasta no puede ser anterior a la fecha desde"
           if="fechaHasta != null &amp;&amp; fechaHasta &lt; fechaDesde"
           action="subsysXxx.Main@MiEntidad-set-fechaHasta-null-action"/>
</action-validate>
```

---

→ Combinar errores por campo y generales a la vez: `validaciones.md` §3 "Combinar varios patrones a la vez".
