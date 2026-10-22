# Ejemplo completo de especificación

Ejemplo **instanciado** de una especificación terminada («solicitud de certificados académicos»), tal y como quedaría en la carpeta de una iniciativa real (→ `../README.md` «Ficheros de esta carpeta de plantillas», fila `example/`).

- `specification.md` — el índice (único con frontmatter `type: specification`).
- `entity-SolicitudCertificado.md` — modelo con ciclo de vida: estados, restricciones, campo calculado y varias acciones con sus propiedades editables (`AllowProperties`), validaciones y reglas de negocio.
- `entity-AdjuntoSolicitud.md` — modelo hijo (composición): los documentos que el alumno aporta con una solicitud; inmutables una vez creados.
- `entity-TipoCertificado.md` — modelo de catálogo, sin ciclo de vida (muestra cómo se omiten las secciones no aplicables).
- `screen-mis-solicitudes.md` — pantalla de **varias vistas anidadas** que alternan listado y formulario: listado de solicitudes → formulario de solicitud → listado de adjuntos (maestro-detalle) → formulario del adjunto. Muestra el árbol «Estructura jerárquica de las vistas» con una `## Vista` por vista y cómo se describen un **listado** (columnas, orden, búsqueda, qué formulario abre) y un **formulario** (modo, paneles tipados).
- `screen-solicitudes-centro.md` — pantalla de **varias vistas**: un listado y su formulario de detalle (con la acción de resolución y su regla de UI `RUI`).

**MUST NOT** copiarse el contenido de estos ficheros al output: es solo referencia de forma.
