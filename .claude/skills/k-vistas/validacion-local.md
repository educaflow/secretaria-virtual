# Patrón: `Local-validateXXX-action` directo o como `<action-group>`

`<action-validate>` (solo `<error>`/`<alert>`/`<info>`/`<notify>`) y `<action-condition>` (solo `<check>`) **no se pueden mezclar en el mismo elemento**.
`subsysXxx.Main@MiEntidad-Local-validateSave-action` se materializa así:
- solo errores generales del formulario → un `<action-validate>` con ese nombre;
- solo errores pegados a campos → un `<action-condition>` con ese nombre;
- **los dos** → un `<action-group>` con ese nombre que encadena ambos con sub-nombres.

El `<action-group>` del botón referencia siempre `Local-validateSave-action`; lo de detrás es interno.

**Caso 1 — Solo un tipo (un único elemento):**

```xml
<action-condition name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-action">
    <check field="name" if="name == null" error="El nombre es obligatorio"/>
    <check field="code" if="code == null" error="El código es obligatorio"/>
</action-condition>
```

**Caso 2 — Hace falta combinar `<action-validate>` con `<action-condition>`:**

```xml
<action-group name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-action">
    <action name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-requiredFields-action"/>
    <action name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-codeFormat-action"/>
</action-group>

<action-condition name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-requiredFields-action">
    <check field="name" if="name == null" error="El nombre es obligatorio"/>
    <check field="code" if="code == null" error="El código es obligatorio"/>
</action-condition>

<action-validate name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-codeFormat-action">
    <error message="El código no puede empezar por número" if="code != null &amp;&amp; code ==~ /^[0-9].*/"/>
    <alert message="El código contiene caracteres especiales. ¿Continuar?" if="code != null &amp;&amp; code ==~ /.*[^a-zA-Z0-9].*/"/>
</action-validate>
```

Sub-nombres del Caso 2: `Local-{validacion}-{subPropósito}-action`, donde `{subPropósito}` describe **qué se valida**, no el tipo XML.
- ✅ `Local-validateSave-requiredFields-action`, `Local-validateSave-dateRange-action`
- ❌ `Local-validateSave-condition-action`, `Local-validateSave-validate-action`
