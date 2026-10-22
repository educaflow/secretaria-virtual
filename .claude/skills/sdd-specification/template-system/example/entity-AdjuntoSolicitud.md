# Modelo: AdjuntoSolicitud

Documento que el alumno aporta junto a una solicitud de certificado (por ejemplo, un justificante). Pertenece a una única solicitud y se aporta durante el alta; una vez enviada la solicitud, sus adjuntos no cambian. No tiene ciclo de vida propio.

## Campos

- **nombre de fichero** — nombre del documento aportado
- **contenido** — el fichero en sí
- **solicitud** — la solicitud de certificado a la que pertenece

## Restricciones

- RES-AdjuntoSolicitud-001 — Dentro de una misma solicitud no puede haber dos adjuntos con el mismo nombre de fichero
- RES-AdjuntoSolicitud-002 — El nombre de fichero es obligatorio
- RES-AdjuntoSolicitud-003 — El contenido es obligatorio

## Acción: Crear

**Input AllowProperties:** solicitud, nombre de fichero, contenido

(La **solicitud** va en la lista porque el adjunto se da de alta dentro del formulario de su solicitud y el servidor no puede deducirla: la fija la regla de UI `RUI-mis-solicitudes-formulario-adjunto-003` y la defienden las validaciones de abajo.)

**Validaciones:**

- VAL-AdjuntoSolicitud-001 — La solicitud del adjunto está indicada
  - mensaje: "El adjunto debe pertenecer a una solicitud"
- VAL-AdjuntoSolicitud-002 — La solicitud del adjunto es del alumno que lo aporta
  - actor: [ALUMNO]
  - mensaje: "No puede aportar documentos a una solicitud que no es suya"
- VAL-AdjuntoSolicitud-003 — La solicitud del adjunto aún no se ha enviado
  - mensaje: "No se pueden aportar documentos a una solicitud ya enviada"

## Acción: Modificar

**Input AllowProperties:** (ninguna — los adjuntos son inmutables una vez creados)
