# 9. Patrón: visor de PDF embebido

Los PDF heredados de `ExpedienteResoluble` (`modelo.md` §1) tienen dos paneles comunes cada uno en `tramites/shared/expedienteresoluble/common-template-views.xml` (fuente de verdad, léelo en tiempo real), incluidos con nombre punteado (`vistas.md` §3) y con `-`:

- `expedienteresoluble.ver-<pdf>`: el visor embebido y su `fechaHora<Pdf>`.
- `expedienteresoluble.descargar-<pdf>`: el enlace de descarga (`binary-link`) y su `fechaHora<Pdf>`.
- **MUST NOT** redeclarar en el form plantilla un visor o una descarga de esos PDF: se incluye el común.
- Exigen `extends="ExpedienteResoluble"` → `vistas.md` §3.

- ✅ CORRECTO: `-expedienteresoluble.ver-pdfSolicitudFirmada`
- ❌ INCORRECTO: `-pdfSolicitudFirmada` (ese panel ya no existe: el build falla)

PDF **propio** del tipo (**LIMIT**: 1 panel por PDF propio), cada uno con un field *dummy* cuyo `<viewer>` pinta un iframe al download inline.

- El `name` del dummy no existe en la entidad y el campo real va en el `depends` del viewer; nombre que diga qué muestra (`visorAnexo`), distinto en cada panel.
- El `title` del panel dice qué documento es, no «Documento» en todos.
- Para descargar sin visor basta el propio campo con `widget="binary-link"`.

```xml
<panel name="pdfAnexo" title="PDF del anexo">
    <field name="visorAnexo" showTitle="false" readonly="true" colSpan="12">
        <viewer depends="pdfAnexo"><![CDATA[
            <>
            <Box as="iframe" height="900" border="0" src={`ws/rest/com.axelor.meta.db.MetaFile/${pdfAnexo.id}/content/download?inline=true&name=${pdfAnexo.fileName}`} ></Box>
            </>
        ]]></viewer>
    </field>
</panel>
```
