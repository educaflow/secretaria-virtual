# Patrones de vista: visor de PDF embebido (§5) y firma en cliente (§6) (`vistas.md`)

Las §N citadas sin fichero son de `vistas.md`, salvo las de los apartados que este fichero contiene.

## 5. Patrón: visor de PDF embebido

Un campo `many-to-one` a `MetaFile` se muestra con un panel con nombre por cada PDF (para incluirlo estado a estado).
El `name` del campo dummy es libre; el campo real va en el `depends` del `<viewer>`:

```xml
<panel name="<panel>" title="…">
    <field name="<dummy>" showTitle="false" readonly="true" colSpan="12">
        <viewer depends="<campoPdf>"><![CDATA[
            <>
            <Box as="iframe" height="900" border="0"
                 src={`ws/rest/com.axelor.meta.db.MetaFile/${<campoPdf>.id}/content/download?inline=true&name=${<campoPdf>.fileName}`}></Box>
            </>
        ]]></viewer>
    </field>
</panel>
```

- El `depends` **MUST** ser el nombre del campo `MetaFile` real de la entidad.
- La `height` del iframe: alta para el documento principal, más baja para uno de apoyo.
- El panel **MUST** ir en el form plantilla de la raíz.

## 6. Patrón: firma en cliente (AutoFirma) desde la vista

Firma del ciudadano con su certificado en su máquina: tres ficheros, ningún código de AutoFirma en el `PhaseEventManagerImpl`.

| Pieza | Fichero | Qué se escribe |
|---|---|---|
| 1. Modelo | `domains.xml` | El **par** de campos `MetaFile`: `<campoOrigen>` y `<campoDestino>` |
| 2. Vista | `views.xml` de **la fase** | Una `<action-method>` al `FirmaClienteController` + el botón encadenado con `serial:` |
| 3. Validación | `StateEventValidatorImpl.kt` | `+Required()` y `+FirmaPdf(model::get<CampoOrigen>)` sobre el campo **destino** |

La pieza 2:

```xml
<action-method name="exp-<Entidad>-<accion>-action">
    <call class="com.educaflow.tramites.shared.firma.FirmaClienteController"
          method='firmarDocumentoEnCampo(id,"<campoOrigen>","<campoDestino>","<campoFirma>")'/>
</action-method>

<button name="<EVENTO>" colSpan="<2|3>" title="…"
        onClick="serial:exp-<Entidad>-<accion>-action,subsysTramitador-event-action"/>
```

Los **4 argumentos**, en orden:

| Pos | Parámetro | Significado |
|---|---|---|
| 1 | `id` | id del expediente, escrito literalmente `id` |
| 2 | `"<campoOrigen>"` | campo `MetaFile` **origen** (el PDF a firmar) |
| 3 | `"<campoDestino>"` | campo `MetaFile` **destino** donde AutoFirma deja el firmado |
| 4 | `"<campoFirma>"` | atributo `campoFirma` del hueco de esa firma en `documentospdf/<doc>.xml` (`design-contract.md` §7) |

Los argumentos 2-4 van entre comillas dobles.

- El atributo `method` **MUST** ir entre comillas simples.
- **MUST NOT** situarse la firma con coordenadas (`firmarDocumento(…,<x>,<y>,<ancho>,<alto>,<pagina>)`): el contenido se desplaza y la firma se sale de su hueco.
- La `<action-method>` **MUST** declararse en el `views.xml` de **la fase** que la usa, no en la raíz.
- El `onClick` **MUST** ser `serial:<action-method propia>,subsysTramitador-event-action`, terminando siempre en esta última (Y3, §4).
- Firma siempre el usuario autenticado (el controlador lee y valida su DNI); el `triggerInitialEvent` no rellena nada para la firma.
- El campo destino es `servidor` a efectos del modelo pero **sí** aparece en el validador (`+Required()` + `+FirmaPdf(...)`): única excepción a «solo campos `usuario` en el validador», y **MUST** documentarse como tal en el `design.md` (`design-contract.md` §12.4).
- `serial:` sirve para encadenar cualquier acción propia antes del evento, no solo la firma.
- La firma en servidor por cargo no toca la vista: vive entera en el `trigger*` (`design-contract.md`, «Especificación de los PhaseEventManagerImpl»).
