# 3.1 Paneles comunes de las personas

`tramites/shared/solicitanteinteresada/common-template-views.xml` trae estos paneles (nombre punteado); sus dos acciones están en `tramites/shared/system-template-views.xml` (fuente de verdad: ambos ficheros, léelos en tiempo real):

| Panel / acción | Qué es |
|---|---|
| `solicitanteinteresada.persona-solicitante-readonly` | Nombre, apellidos, DNI, email y teléfono de quien presenta, readonly; solo visible si `presentadoEnRepresentacion` |
| `solicitanteinteresada.persona-solicitante` | Lo mismo en un `<editor>`, para el estado en que se teclea (en papel y en representación nadie más lo rellena) |
| `solicitanteinteresada.persona-interesada` | Un `<editor>` sobre `personaInteresada` con su identificación y sus datos de contacto (email, teléfono, dirección, municipio, CP) |
| `subsysExpedientes-persona-interesada-onLoad-action` | Readonly nombre, apellidos y DNI del interesado salvo en representación o en papel |
| `subsysExpedientes-persona-solicitante-onLoad-action` | Readonly nombre, apellidos, DNI, email y teléfono del solicitante salvo en papel |

- La acción de cada persona editable **MUST** estar en el `onLoad` del form en el que se edita (en un `<action-group>` si el form ya tenía `onLoad`).
- Qué persona nace vacía en cada modo y qué hay que pedir: `modelo.md` §2.1.

Si el tipo necesita otros datos (p. ej. el NIA), declara en su form plantilla **su propio** panel con el mismo patrón y usa la misma acción:

```xml
<panel name="datos-interesado" title="Datos del interesado" colSpan="12">
    <field name="personaInteresada" showTitle="false" colSpan="12" canNew="false" canSelect="false" canRemove="false">
        <editor x-show-titles="true">
            <field name="nombre" colSpan="6" required="true"/>
            <field name="nia" colSpan="6" required="true"/>
        </editor>
    </field>
    <field name="presentadoEnRepresentacion" hidden="true"/>
    <field name="presentadoEnPapel" hidden="true"/>
</panel>
```

- **CRITICAL**: Axelor pinta **siempre** de solo lectura un campo con punto (`personaInteresada.nia`): lo editable de una persona **MUST** ir dentro de un `<editor>` sobre la relación.
- **MUST NOT** poner en el mismo form un campo con punto `personaInteresada.<campo>` y un `<editor>` con ese `<campo>`: el cliente pasa al campo del editor los atributos (`hidden`, `readonly`) del campo con punto.
- **MUST NOT** usar `_parent` en un `showIf`/`readonlyIf` de un campo del editor (no se evalúa): lo que depende del expediente va en una `<action-attrs for="personaInteresada.<campo>">` del form.
- **LIMIT**: 1 `<editor>` sobre `personaInteresada` por form (**MUST**): el panel común o el propio, no los dos.
- **MUST** poner `canSelect="false"`, `canNew="false"` y `canRemove="false"` en el campo del editor (si no, ofrece buscar, crear o quitar la `Persona`); **MUST NOT** poner `canEdit="false"` ni `canView="false"` (el editor deja de pintarse).
- **MUST** incluir `<field name="presentadoEnRepresentacion" hidden="true"/>` y `<field name="presentadoEnPapel" hidden="true"/>` **al final** del panel: sin ellos el cliente no recibe lo que evalúan las acciones de `onLoad`; al principio descuadran la rejilla.

- ✅ CORRECTO: el panel de arriba.
- ❌ INCORRECTO: `<field name="personaInteresada.nia"/>` en el panel (Axelor lo pinta de solo lectura).
- ❌ INCORRECTO: los dos `<field ... hidden="true"/>` al principio del panel (descuadran la rejilla).
