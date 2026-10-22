# Modelo: SolicitudCertificado

Petición de un alumno para obtener un certificado académico a uno de sus centros. Tiene ciclo de vida: nace pendiente y la secretaría la resuelve emitiéndola o rechazándola.

## Campos

- **alumno solicitante** — el alumno que pide el certificado
- **centro** — el centro al que se dirige la solicitud, que el alumno elige al crearla entre sus centros
- **tipo de certificado** — el tipo elegido del catálogo
- **documentos adjuntos** — los ficheros que el alumno aporta junto a la solicitud
- **fecha de solicitud** — cuándo se registró la solicitud
- **estado** — situación de la solicitud (sus valores, en «Estados y transiciones»)
- **motivo de rechazo** — explicación cuando se rechaza
- **fecha de resolución** — cuándo se emitió o rechazó
- **documento emitido** — el certificado generado al emitir la solicitud

## Estados y transiciones

- Estado inicial: PENDIENTE
- PENDIENTE → EMITIDA: el secretario emite el certificado.
- PENDIENTE → RECHAZADA: el secretario rechaza la solicitud indicando un motivo.
- EMITIDA y RECHAZADA son terminales.

## Restricciones

- RES-SolicitudCertificado-001 — El alumno solicitante pertenece al centro de la solicitud
  - mensaje: "No puede solicitar certificados a un centro al que no pertenece"
- RES-SolicitudCertificado-002 — La fecha de resolución no puede ser anterior a la fecha de solicitud

## Campos calculados

- CC-SolicitudCertificado-001 — fecha de solicitud
  - momento: escritura
  - sobreescribible: nunca
  - cálculo: fecha y hora actuales en el momento de crear la solicitud
- CC-SolicitudCertificado-002 — alumno solicitante
  - momento: escritura
  - sobreescribible: nunca
  - cálculo: el usuario que crea la solicitud
- CC-SolicitudCertificado-003 — fecha de resolución
  - momento: escritura
  - sobreescribible: nunca
  - cálculo: fecha y hora actuales al emitir o rechazar la solicitud

## Acción: Crear

**Input AllowProperties:** centro, tipo de certificado, documentos adjuntos

**Validaciones:**

- VAL-SolicitudCertificado-001 — El tipo de certificado está indicado
  - mensaje: "El tipo de certificado es obligatorio"
- VAL-SolicitudCertificado-006 — El centro está indicado
  - mensaje: "El centro es obligatorio"

**Reglas de negocio:**

- RN-SolicitudCertificado-001 — Registrar la solicitud en el registro de entrada
  - fase: antes_de_commit
- RN-SolicitudCertificado-002 — Avisar a la secretaría del centro de la solicitud
  - fase: después_de_commit

## Acción: Modificar

**Input AllowProperties:** (ninguna — una vez enviada, la solicitud no se edita; solo cambia de estado por las acciones de resolución)

## Acción: Emitir

**Validaciones:**

- VAL-SolicitudCertificado-002 — La solicitud está en estado PENDIENTE
  - mensaje: "Solo se pueden emitir solicitudes pendientes"
- VAL-SolicitudCertificado-003 — El usuario pertenece a la secretaría del centro de la solicitud
  - actor: [SECRETARIO, VICESECRETARIO]
  - mensaje: "No tiene permisos para emitir certificados"

**Reglas de negocio:**

- RN-SolicitudCertificado-003 — Generar el documento del certificado a partir de la plantilla
  - fase: antes_de_commit
- RN-SolicitudCertificado-004 — Enviar al alumno un correo con el certificado emitido
  - fase: después_de_commit
  - condición: el alumno tiene email registrado

## Acción: Rechazar

**Input AllowProperties:** motivo de rechazo

**Validaciones:**

- VAL-SolicitudCertificado-004 — La solicitud está en estado PENDIENTE
  - mensaje: "Solo se pueden rechazar solicitudes pendientes"
- VAL-SolicitudCertificado-005 — El motivo de rechazo está indicado
  - mensaje: "El motivo es obligatorio"
- VAL-SolicitudCertificado-007 — El usuario pertenece a la secretaría del centro de la solicitud
  - actor: [SECRETARIO, VICESECRETARIO]
  - mensaje: "No tiene permisos para rechazar solicitudes"

**Reglas de negocio:**

- RN-SolicitudCertificado-005 — Enviar al alumno un correo con el motivo del rechazo
  - fase: después_de_commit
