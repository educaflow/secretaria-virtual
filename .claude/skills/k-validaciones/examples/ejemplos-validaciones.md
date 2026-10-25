# Catálogo de patrones de validación en cliente

Patrones de `<action-condition>` y `<action-validate>` para copiar y adaptar.
Cuál usar → `validaciones.md` §3 "Cómo elegir el patrón"; mensaje → `validaciones.md` §6.
Cuándo se duplica en cliente una validación de servidor y dónde se engancha cada acción → `validaciones.md` §3 y §4.
Los nombres de acción de los patrones que no validan (P12, P13, P15, P16) son ilustrativos; el de las que validan → `validaciones.md` §3 (P14 confirma dentro del guardado, por eso es `Local-validateSave-action`).

## Índice

- `<action-condition>` — error pegado a un campo: P1–P6
- `<action-validate>` — diálogos a nivel de formulario: P7–P17

## `<action-condition>` — error pegado a un campo

**P1. Campo obligatorio (referencia o select)**

```xml
<action-condition name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <check field="motivoRechazo" if="motivoRechazo == null" error="Debe indicar un motivo de rechazo"/>
</action-condition>
```

Select o enum numérico (→ `validaciones.md` §3):

```xml
<check field="estado" if="estado == null || estado == 0" error="Debe seleccionar un estado"/>
```

**P2. Comparación entre dos fechas del mismo registro**

```xml
<action-condition name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <check field="fechaFin" if="fechaInicio != null &amp;&amp; fechaFin != null &amp;&amp; fechaFin &lt; fechaInicio" error="La fecha de fin debe ser posterior a la de inicio"/>
</action-condition>
```

**P3. Validación cruzada de dos campos (ambos o ninguno)**

```xml
<action-condition name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <check field="alto" if="ancho &gt; 0 &amp;&amp; alto == 0" error="Si indica el ancho debe indicar también el alto"/>
    <check field="ancho" if="alto &gt; 0 &amp;&amp; ancho == 0" error="Si indica el alto debe indicar también el ancho"/>
</action-condition>
```

**P4. Comparación con un campo del registro padre (`__parent__`)**

```xml
<action-condition name="subsysXxx.Main@MiEntidad.Linea-Local-validateSave-action">
    <check field="importe" if="__parent__.totalSinImpuestos == null || importe &gt; __parent__.totalSinImpuestos" error="El importe de la línea no puede superar el total del pedido"/>
</action-condition>
```

**P5. Fecha en el futuro (`__config__.date` = fecha actual del servidor)**

```xml
<action-condition name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <check field="fechaNacimiento" if="fechaNacimiento?.isAfter(__config__.date)" error="La fecha de nacimiento no puede estar en el futuro"/>
</action-condition>
```

**P6. Varios campos obligatorios agrupados** — un `<check>` por campo dentro del mismo `<action-condition>`, como en P3.

Con el mensaje del propio campo (→ `validaciones.md` §3): `<check field="nombre"/>`.

---

## `<action-validate>` — diálogos a nivel de formulario

**P7. Varios errores en un mismo `action-validate` (`if` independientes)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <error message="Debe rellenar los datos bancarios de la empresa." if="datosBancariosEmpresa == null"/>
    <error message="Debe rellenar la fecha de pago." if="fechaPago == null"/>
</action-validate>
```

Mismo `<action-validate>` que P7; solo cambia el `if` de cada `<error>`:

**P8. Cantidad fuera de rango** — `if="cantidad &lt; 0"` y otro `<error>` con `if="cantidad &gt; cantidadReal"`.

**P9. Lista o colección vacía (al menos uno)** — `if="facturasParaFusionar == null || facturasParaFusionar.size() == 0"`.

**P10. Estado no admite la operación** — `if="estado == 'CONTABILIZADA'"`, en `Local-validateAprobar-action` (nombre → `validaciones.md` §3).

**P11. Permiso por grupo de usuario (`__user__.group`; solo UX, la autorización → `validaciones.md` §2)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateEnviar-action">
    <error message="No está autorizado a realizar esta acción" if="__user__.group?.code == 'cliente_externo'"/>
</action-validate>
```

**P12. `alert` para confirmación (operación válida que el usuario debe confirmar)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-confirmar-action">
    <alert message="Esta factura no tiene impuestos. ¿Desea continuar?" if="lineasImpuestos == null || lineasImpuestos.isEmpty()"/>
</action-validate>
```

**P13. `alert` sin `if` — confirmación sin condición**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-confirmRegenerar-action">
    <alert message="Regenerar el documento puede generar copias en conflicto. ¿Desea continuar?"/>
</action-validate>
```

**P14. `alert` con interpolación de valores (`${campo}` = valor actual del registro)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <alert message="Ya existe una factura con el número ${numeroFactura} y año para el proveedor ${proveedor.nombreCompleto}. ¿Desea continuar?" if="duplicadoMismoAnio"/>
</action-validate>
```

**P15. `info` — diálogo que solo se acepta**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-showArchivedInfo-action">
    <info message="Este expediente está archivado. No se puede modificar." if="estado == 'ARCHIVADO'"/>
</action-validate>
```

**P16. `notify` — aviso en esquina sin interrumpir (éxito, avisos secundarios)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-checkEmpresa-action">
    <notify message="No ha indicado empresa: se usará la del centro" if="empresa == null"/>
</action-validate>
```

**P17. `error` con acción correctiva (`action=` se ejecuta al dispararse; p.ej. limpiar el campo inválido)**

```xml
<action-validate name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <error message="La fecha hasta no puede ser anterior a la fecha desde" if="fechaHasta != null &amp;&amp; fechaHasta &lt; fechaDesde" action="subsysXxx.Main@MiEntidad-set-fechaHasta-null-action"/>
</action-validate>
```

---

→ Combinar errores por campo y generales a la vez: `validaciones.md` §3 "Combinar varios patrones a la vez".
