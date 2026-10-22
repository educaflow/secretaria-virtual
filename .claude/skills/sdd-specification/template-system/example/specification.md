---
type: specification
template: system
---

# Objetivo

Permitir que los alumnos soliciten certificados académicos a uno de sus centros y que la secretaría los resuelva, emitiéndolos o rechazándolos. Es un **subsistema**. Depende funcionalmente del envío de notificaciones por correo y del registro de entrada/salida de documentos.

# Actores

- **Alumno**: solicita certificados y consulta el estado de sus solicitudes.
- **Secretario**: resuelve las solicitudes de certificado de sus centros.

# Historias de usuario

## HU-001 — Como Alumno quiero solicitar un certificado académico para acreditar mis estudios ante terceros

- ESC-001 — Solicitud correcta:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre «Mis certificados».
  3. Pulsa «Nueva solicitud».
  4. Elige el centro «CIPFP Mislata» y el tipo de certificado «Certificado de matrícula».
  5. Pulsa «Enviar».
  6. El sistema muestra la solicitud en su listado con estado PENDIENTE.
- ESC-002 — Solicitud sin tipo:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre «Mis certificados».
  3. Pulsa «Nueva solicitud».
  4. Elige el centro «CIPFP Mislata».
  5. Pulsa «Enviar» sin elegir el tipo de certificado.
  6. El sistema muestra «El tipo de certificado es obligatorio».

## HU-002 — Como Secretario quiero resolver las solicitudes recibidas para emitir o rechazar los certificados de mis centros

- ESC-003 — Emisión con y sin email del alumno:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre «Mis certificados».
  3. Pulsa «Nueva solicitud».
  4. Elige el centro «CIPFP Mislata» y el tipo de certificado «Certificado de matrícula».
  5. Pulsa «Enviar».
  6. El alumno cierra sesión.
  7. El secretario «secretario@mislata.es» inicia sesión con la contraseña «demo1234».
  8. Abre «Solicitudes de certificado».
  9. Abre la solicitud pendiente de «alumno1@mislata.es».
  10. Pulsa «Emitir».
  11. El sistema muestra la solicitud con estado EMITIDA y el certificado generado en «documento emitido».
  12. Si el alumno tiene email registrado: el sistema le envía un correo con el certificado adjunto.
  13. Si no tiene email registrado: el sistema no envía ningún correo y la solicitud queda EMITIDA igualmente.
- ESC-004 — Rechazo sin motivo:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre «Mis certificados».
  3. Pulsa «Nueva solicitud».
  4. Elige el centro «CIPFP Mislata» y el tipo de certificado «Certificado de matrícula».
  5. Pulsa «Enviar».
  6. El alumno cierra sesión.
  7. El secretario «secretario@mislata.es» inicia sesión con la contraseña «demo1234».
  8. Abre «Solicitudes de certificado».
  9. Abre la solicitud pendiente de «alumno1@mislata.es».
  10. Pulsa «Rechazar» sin indicar motivo.
  11. El sistema muestra «El motivo es obligatorio».

## HU-003 — Como Alumno quiero consultar el estado de mis solicitudes para saber si mi certificado está disponible

- ESC-005 — Consulta:
  1. El alumno «alumno1@mislata.es» inicia sesión con la contraseña «demo1234».
  2. Abre «Mis certificados».
  3. Pulsa «Nueva solicitud».
  4. Elige el centro «CIPFP Mislata» y el tipo de certificado «Certificado de matrícula».
  5. Pulsa «Enviar».
  6. Vuelve al listado «Mis certificados».
  7. El sistema muestra la solicitud con estado PENDIENTE.

# Modelos

| Fichero | Modelo | Qué representa |
|---|---|---|
| [entity-SolicitudCertificado.md](./entity-SolicitudCertificado.md) | SolicitudCertificado | Petición de un alumno para obtener un certificado académico, con su ciclo de resolución. |
| [entity-AdjuntoSolicitud.md](./entity-AdjuntoSolicitud.md) | AdjuntoSolicitud | Documento que el alumno aporta junto a una solicitud de certificado. |
| [entity-TipoCertificado.md](./entity-TipoCertificado.md) | TipoCertificado | Catálogo de certificados que el centro puede emitir. |

Una SolicitudCertificado referencia un único TipoCertificado del catálogo. El catálogo de tipos existe con independencia de las solicitudes. Una SolicitudCertificado contiene cero o varios AdjuntoSolicitud (composición: los adjuntos se borran al borrar la solicitud).

# Pantallas

| Fichero | Pantalla | Para qué sirve |
|---|---|---|
| [screen-mis-solicitudes.md](./screen-mis-solicitudes.md) | Mis certificados (alumno) | Listado del alumno con sus solicitudes y el formulario de alta/detalle de una solicitud. |
| [screen-solicitudes-centro.md](./screen-solicitudes-centro.md) | Solicitudes del centro (secretaría) | Listado de las solicitudes del centro y el formulario de resolución (Emitir/Rechazar). |

# Seguridad

- **Administrador:** ve las solicitudes de todos los centros, en solo lectura.
- **Supervisor:** ve las solicitudes de los centros donde es Supervisor, en solo lectura.
- **Alumno:** crea solicitudes y ve solo las suyas.
- **Exalumno:** ve solo las suyas; no puede crear nuevas.
- **Familiar:** ve las solicitudes de los alumnos a su cargo; no puede crear.
- **Cargos Secretario y Vicesecretario:** resuelven (emiten/rechazan) las solicitudes de los centros donde tienen el cargo.
- **Cargos Director, Jefes de estudio, Administrativas y Conserjes:** consultan las solicitudes de los centros donde tienen el cargo, en solo lectura.

# Recursos y datos iniciales

- Plantilla PDF de cada tipo de certificado.
- Catálogo de tipos de certificado precargado al arrancar (matrícula, notas, traslado).

# Fuera de alcance

- Firma digital del certificado emitido.
- Pago de tasas asociado a la solicitud.
