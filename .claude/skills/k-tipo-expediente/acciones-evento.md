# 6. Catálogo de acciones de un evento

Cada acción de un `trigger*` es un **acto** de `tramites/actos/` (catálogo y reglas en `actos.md`): el tipo nombra el acto y los actos hacen la mecánica.
Catálogo **abierto**: una capacidad nueva se añade como acto, y aquí como un apartado más con su patrón.

## Índice

§6.1 Generar un PDF · §6.2 Registro de entrada · §6.3 Registro de salida · §6.4 Firmar · §6.5 Avisar al solicitante · §6.6 Servicios de otros subsistemas.

## 6.1 Generar un documento PDF y guardarlo en la entidad

```java
DocumentoPdf solicitudPdf = expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.SOLICITUD);
documentosExpediente.generarSolicitud(expediente, solicitudPdf);
```

`getDocumentoPdf` genera el documento de `documentospdf/` (`documentos.md`) y es del tipo; `generarSolicitud` deja `pdfSolicitud` con su `fechaHoraPdfSolicitud` (cada `pdf<X>` con su `fechaHoraPdf<X>`, `modelo.md` §1).

Los actos de `DocumentosExpediente` (guardar la solicitud o la resolución generadas, vaciarlas) → `actos.md` §2.

**MUST** asignar los datos que estampa el documento **antes** de llamar a `getDocumentoPdf`, en el mismo evento: el PDF es una foto de la entidad.
Ni la fecha ni el municipio de la firma son de esos datos → `documentos-campo-firma.md`.

- ✅ CORRECTO:
  ```java
  if (expediente.getTipoResolucion() != TipoResolucionMiTramiteV1.RECHAZAR) {
      expediente.setMotivoRechazo(null);
  }
  DocumentoPdf resolucionPdf = expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.RESOLUCION);
  documentosExpediente.generarResolucion(expediente, resolucionPdf);
  ```
- ❌ INCORRECTO: generar `resolucionPdf` y limpiar `motivoRechazo` en la línea siguiente (el documento sale con un motivo que ya no aplica).
- ❌ INCORRECTO: limpiar `motivoRechazo` en `onEnter<Estado>` del estado destino (se ejecuta después del evento que ya generó el documento).
- ❌ INCORRECTO: `expediente.setPdfSolicitud(MetaFileHelper.createMetaFile(solicitudPdf))` en el trigger (E6 prohíbe `MetaFileHelper`; el acto además fecha el PDF).

**Generar en un evento y firmar en otro.**
- Solo `ponerResolucionAFirmar` reutiliza el PDF que `generarResolucion` guardó en `pdfResolucion` (`recetas/firma-tarea-firma.md`).
- Si entre los dos eventos cambian datos que el documento estampa, el segundo evento **regenera** con `getDocumentoPdf` y `generarResolucion` antes de ponerlo a firmar.
- Con el certificado del cargo, el evento que firma pide `getDocumentoPdf` y pasa el resultado a `firmarResolucionConCertificadoDelCargo` (`recetas/firma.md` §2).
- **MUST NOT** generar ni firmar un documento que el destino no necesita (p. ej. la resolución cuando se pide subsanar).

## 6.2 Registro de entrada (el usuario presenta documentación)

```java
registroActos.registrarEntradaSolicitud(expediente, List.of(expediente.getJustificante()), eventContext);
```

Qué hace `registrarEntradaSolicitud` → `recetas/presentacion.md` §1.1; la solicitud de la fase `ENTRADA` → `recetas/presentacion.md` §5.3.
Un tipo **MUST NOT** llamar a `eventContext.createRegistroEntrada` (→ `phaseeventmanager.md` §"3. API de `EventContext`"); si hace falta registrar otro documento de entrada, falta un acto (`actos.md` §6).

## 6.3 Registro de salida (la administración emite un documento)

```java
registroActos.registrarSalidaResolucion(expediente, List.of(), eventContext);
```

Qué hace `registrarSalidaResolucion` → `actos.md` §2 (`RegistroActos`).
Un tipo **MUST NOT** llamar a `eventContext.createRegistroSalida` (→ `phaseeventmanager.md` §"3. API de `EventContext`").

## 6.4 Firmar documentos

→ `recetas/firma.md`: el usuario firma al presentar (`FirmaActos.firmarSolicitud`, `recetas/firma-usuario.md`), el centro firma con su certificado (`FirmaActos.firmarResolucionConCertificadoDelCargo`, `recetas/firma.md` §2), poner a firmar a otro usuario (`TareaFirmaActos`, `recetas/firma-tarea-firma.md`).

## 6.5 Avisar al solicitante

- Aviso de un registro: ya incluido en `registrarEntradaSolicitud` / `registrarSalidaResolucion` (§6.2, §6.3).
- Subsanación: `verificacionActos.pedirSubsanacion(expediente)` → `actos.md` §2 (`VerificacionActos`).
- Un aviso que no sea ninguno de estos: falta un acto (`actos.md` §6), público, en el `*Actos` que corresponda, que use `NotificacionActos` por dentro; **MUST NOT** insertar un `Correo` a mano desde el trigger ni resolver `CorreoService` con `modelServiceFactory` (E6).
  El envío (qué canal, adjuntos, sin destinatario no se envía) es de `NotificacionOperaciones`.

## 6.6 Acceder a servicios de otros subsistemas

Desde un `trigger*` **no se accede** a un servicio de un subsistema (`modelServiceFactory`, `*Service`): E6 lo prohíbe y cualquier llamada que lo necesite es un acto nuevo en `tramites/actos/` (`actos.md`).
`modelServiceFactory.resolve(<Entidad>.class)` devuelve el `ModelService` del subsistema dueño, y se usa **dentro de los actos**; para dependencias que no son `ModelService`, inyección Guice normal.
