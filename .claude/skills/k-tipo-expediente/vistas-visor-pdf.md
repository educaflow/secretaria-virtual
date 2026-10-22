# 9. Patrón: visor de PDF embebido

Los seis PDF de `ExpedienteResoluble` (`pdfSolicitud`, `pdfSolicitudFirmada`, `pdfJustificanteRegistroEntrada`, `pdfResolucion`, `pdfResolucionFirmada`, `pdfResolucionFirmadaRegistroSalida`) tienen dos paneles comunes cada uno en `tramites/shared/expedienteresoluble/common-template-views.xml`, incluidos con nombre punteado (`vistas.md` §3) y con `-`:

- `expedienteresoluble.ver-<pdf>`: el visor embebido y su `fechaHora<Pdf>`.
- `expedienteresoluble.descargar-<pdf>`: el enlace de descarga (`binary-link`) y su `fechaHora<Pdf>`.
- **MUST NOT** redeclarar en el form plantilla un visor o una descarga de esos seis PDF: se incluye el común.
- Exigen `extends="ExpedienteResoluble"` → `vistas.md` §3; un tipo que extienda de `Expediente` declara sus `pdf*` y sus visores con el patrón de abajo.

- ✅ CORRECTO: `-expedienteresoluble.ver-pdfSolicitudFirmada`
- ❌ INCORRECTO: `-pdfSolicitudFirmada` (ese panel ya no existe: el build falla)

PDF **propio** del tipo: un panel por PDF con un field *dummy* cuyo `<viewer>` pinta un iframe al download inline.

- El `name` del dummy no existe en la entidad y el campo real va en el `depends` del viewer; nombre que diga qué muestra (`visorResolucion`), distinto en cada panel.
- El `title` del panel dice qué documento es, no «Documento» en todos.
- Para descargar sin visor basta el propio campo con `widget="binary-link"`.

```xml
<panel name="pdfResolucion" title="Resolución">
    <field name="visorResolucion" showTitle="false" readonly="true" colSpan="12">
        <viewer depends="pdfResolucion"><![CDATA[
            <>
            <Box as="iframe" height="900" border="0" src={`ws/rest/com.axelor.meta.db.MetaFile/${pdfResolucion.id}/content/download?inline=true&name=${pdfResolucion.fileName}`} ></Box>
            </>
        ]]></viewer>
    </field>
</panel>
```
