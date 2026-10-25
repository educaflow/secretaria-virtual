# 3.2 Paneles comunes de las fases `ENTRADA` y `VERIFICACION`

Los paneles de las dos fases comunes (`SKILL.md` §1.2) se incluyen con nombre punteado desde `tramites/shared` (fuente de verdad: sus `common-template-views.xml`, léelo en tiempo real):

- `presentadoenpapel/common-template-views.xml`: la solicitud escaneada.
- `expedienteresoluble/common-template-views.xml`: la verificación y los visores/descargas de los PDF (`vistas-visor-pdf.md`); **solo** desde un tipo con `extends="ExpedienteResoluble"` (`vistas.md` §3).
- `firma/common-template-views.xml`: la firma de la solicitud.

**MUST** incluirlos desde ahí: **MUST NOT** redeclararlos en el form plantilla del tipo.

| Panel | Qué pinta | Campos del tipo que necesita | Se incluye |
|---|---|---|---|
| `presentadoenpapel.solicitud-escaneada-upload` | Subida del PDF de la solicitud entregada en papel (`binary-link`, solo `.pdf`) | `pdfSolicitudFirmada` | sin guion, en `PENDIENTE_DOCUMENTO_ESCANEADO` |
| `presentadoenpapel.solicitud-escaneada-readonly` | Descarga de esa solicitud escaneada; solo se ve si `presentadoEnPapel` | `pdfSolicitudFirmada` | con `-`, en el form `profile="TRAMITADOR"` de `ENTRADA_DATOS` |

- Estos paneles nombran campos que **no son de `Expediente`**: vienen de `ExpedienteResoluble` y **MUST NOT** redeclararse → `modelo.md` §4.1.
- Los tres paneles de la **verificación**:
  - `expedienteresoluble.verificacion` (**sin guion**, en `PENDIENTE_VERIFICACION`): `resultadoVerificacion` (`RadioSelect`) y, si vale `SUBSANAR`, `textoSubsanacion`.
  - `-expedienteresoluble.subsanacion` (el primero, en los forms de `ENTRADA` en los que se corrige la solicitud): lo que hay que subsanar; solo se ve mientras `textoSubsanacion` tiene valor.
  - `-expedienteresoluble.verificacion-readonly` (donde haga falta consultar la verificación hecha): `resultadoVerificacion`, `fechaVerificacion` y, si es `SUBSANAR`, `textoSubsanacion`.
  - Comparan `resultadoVerificacion=='SUBSANAR'`: el ítem del enum → `modelo.md` §4.1.
- El panel de la firma `firma.firma-solicitud` (sin guion, en `PENDIENTE_PRESENTACION`) y las acciones `exp-<Code>-…` que lo acompañan → `recetas/firma-usuario.md` §1.3.
- Qué form incluye cada panel, estado a estado: `recetas/presentacion.md`.
