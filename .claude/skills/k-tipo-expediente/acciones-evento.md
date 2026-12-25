# 6. Catálogo de acciones de un evento

Catálogo **abierto**: una capacidad nueva se añade aquí como un apartado más con su patrón.

## Índice

§6.1 Generar un PDF · §6.2 Registro de entrada · §6.3 Registro de salida · §6.4 Firmar · §6.5 Enviar correos · §6.6 Servicios de otros subsistemas.

## 6.1 Generar un documento PDF y guardarlo en la entidad

```java
DocumentoPdf solicitudPdf = expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.SOLICITUD);
expediente.setPdfSolicitud(MetaFileHelper.createMetaFile(solicitudPdf));
expediente.setFechaHoraPdfSolicitud(LocalDateTime.now(Convert.defaultZoneId));   // cada pdf<X> con su fechaHoraPdf<X> (modelo.md §1)
```

`getDocumentoPdf` genera el documento de `documentospdf/` (`documentos.md`).

**MUST** asignar los datos que estampa el documento **antes** de llamar a `getDocumentoPdf`, en el mismo evento: el PDF es una foto de la entidad.
Ni la fecha ni el municipio de la firma son de esos datos → `documentos-campo-firma.md`.

- ✅ CORRECTO:
  ```java
  if (expediente.getTipoResolucion() != TipoResolucionMiTramiteV1.RECHAZAR) {
      expediente.setMotivoRechazo(null);
  }
  DocumentoPdf resolucionPdf = expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.RESOLUCION);
  ```
- ❌ INCORRECTO: generar `resolucionPdf` y limpiar `motivoRechazo` en la línea siguiente (el documento sale con un motivo que ya no aplica).
- ❌ INCORRECTO: limpiar `motivoRechazo` en `onEnter<Estado>` del estado destino (se ejecuta después del evento que ya generó el documento).

Operaciones de `DocumentoPdf` (fuente de verdad: `base/infrastructure/pdf/DocumentoPdf.java`, léela en tiempo real): `firmar(...)` (§6.4), `anyadirDocumentoPdf` (concatenar, p. ej. un justificante con `MetaFileHelper.getDocumentoPdfFromImagenOrPdf(metaFile)`), `estamparTextoConAppend`, `addNewPage`, `getPlainText`.

**Generar en un evento y firmar en otro.** El PDF guardado en un campo se recupera con `MetaFileHelper.getDocumentoPdf(metaFile)`:

```java
// evento 1 (p.ej. ENVIAR_A_FIRMA): se genera sin firmar para que el firmante lo revise
expediente.setPdfResolucion(MetaFileHelper.createMetaFile(expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.RESOLUCION)));
expediente.setFechaHoraPdfResolucion(LocalDateTime.now(Convert.defaultZoneId));

// evento 2 (p.ej. FIRMAR): se recupera, se firma (recetas/firma.md §2) y se registra de salida (§6.3)
DocumentoPdf resolucion = MetaFileHelper.getDocumentoPdf(expediente.getPdfResolucion());
DocumentoPdf resolucionFirmada = resolucion.firmar(almacenDirector, new CampoFirma(CAMPO_FIRMA_RESOLUCION));
MetaFile pdfResolucionFirmada = MetaFileHelper.createMetaFile(resolucionFirmada);
```

- Si entre los dos eventos cambian datos que el documento estampa, el evento 2 lo **regenera** con `getDocumentoPdf` en vez de recuperarlo.
- **MUST NOT** generar ni firmar un documento que el destino no necesita (p. ej. la resolución cuando se pide subsanar).

## 6.2 Registro de entrada (el usuario presenta documentación)

```java
RegistroEntrada registroEntrada = eventContext.createRegistroEntrada(expediente.getPdfAlegacionesFirmada(), List.of(expediente.getJustificante()));
expediente.setPdfAlegacionesRegistroEntrada(registroEntrada.getDocumentoResguardoPresentacion());
expediente.setFechaHoraPdfAlegacionesRegistroEntrada(registroEntrada.getFecha());
notificacionesExpedienteHelper.notificarRegistroEntrada(expediente, registroEntrada);
```

Se guarda en la entidad el **resguardo de presentación** sellado, fechado con el asiento (`modelo.md` §1).

**MUST** avisar al solicitante de todo registro de entrada: un `trigger*` que llame a `createRegistroEntrada` directamente **MUST** llamar justo después a `NotificacionesExpedienteHelper.notificarRegistroEntrada` (`@Inject`; fuente de verdad: `tramites/shared/notificaciones/NotificacionesExpedienteHelper.java`, léelo en tiempo real), que manda el resguardo por correo y el número por SMS y omite sin abortar el canal que falte.

La solicitud de la fase `ENTRADA` usa `RegistroEntradaSalidaExpedienteHelper.registroEntradaSolicitudYNotificar(...)` → `recetas/presentacion.md` §5.3.

## 6.3 Registro de salida (la administración emite un documento)

```java
expediente.setPdfResolucionFirmada(pdfResolucionFirmada);
firmaExpedienteHelper.actualizarFechaHoraPdfResolucionFirmada(expediente);
registroEntradaSalidaExpedienteHelper.registroSalidaResolucionYNotificar(expediente, List.of(), eventContext);
```

`registroSalidaResolucionYNotificar` (`@Inject`; fuente de verdad: `tramites/shared/registro/RegistroEntradaSalidaExpedienteHelper.java`, léelo en tiempo real) llama a `eventContext.createRegistroSalida(pdfResolucionFirmada, anexos)`, guarda el **documento registrado** (`getDocumento()`) en `pdfResolucionFirmadaRegistroSalida` con la fecha del asiento y avisa al solicitante.
La fecha de la firma la pone antes el tipo con `actualizarFechaHoraPdfResolucionFirmada` (`recetas/firma-tarea-firma.md` §3.4).

**MUST** avisar al solicitante de todo registro de salida: un `trigger*` que llame a `createRegistroSalida` directamente **MUST** llamar justo después a `NotificacionesExpedienteHelper.notificarRegistroSalida` (`tramites/shared/notificaciones`, `@Inject`), que manda el documento por correo y el número por SMS y omite sin abortar el canal que falte.

## 6.4 Firmar documentos

→ `recetas/firma.md`: el usuario firma al presentar (`recetas/firma-usuario.md`), el centro firma con su certificado (`recetas/firma.md` §2), poner a firmar a otro usuario (`recetas/firma-tarea-firma.md`).

## 6.5 Enviar correos (subsistema Correos)

Se inserta un `Correo` con su servicio; el alta programa el envío.
Campos y validaciones de `Correo` (fuente de verdad: `subsystem/notificaciones/domains/Correo.xml` y `subsystem/notificaciones/service/CorreoService.java`, léelos en tiempo real).
Solo para un correo que no sea ya un aviso de `NotificacionesExpedienteHelper` (`tramites/shared/notificaciones`).

```java
CorreoService correoService = (CorreoService) modelServiceFactory.resolve(Correo.class);
Correo correo = new Correo();
correo.setPara(solicitante.getEmail());            // admite varios separados por comas
correo.setDniDestinatario(solicitante.getDni());
correo.setNombre(solicitante.getNombre());
correo.setApellidos(solicitante.getApellidos());
correo.setAsunto(I18n.get("...").formatted(expediente.getNumeroExpediente()));
correo.setCuerpo(I18n.get("...").formatted(...));
correo.setCentro(expediente.getCentro());
// opcionales: enCopia, enCopiaOculta, adjuntos, historialEstado

if (correoService.validateInsert(correo).isPresent()) {
    return;                                        // no hay a quién escribir: el aviso no bloquea el evento
}
correoService.insert(correo);
```

- Si el correo es **una cortesía y no parte del trámite**, pregunta antes con `validateInsert` y no lo envíes si no se puede (en papel puede faltar el correo del solicitante): **MUST NOT** dejar que un aviso aborte el evento.
- Crea el `Correo` solo con el contenido definitivo: no se puede modificar ni borrar después.
- Subsanación: `notificarSubsanacion`, no una copia de este patrón → `recetas/presentacion.md` §6.3.

## 6.6 Acceder a servicios de otros subsistemas

`modelServiceFactory.resolve(<Entidad>.class)` devuelve el `ModelService` del subsistema dueño.
Para dependencias que no son `ModelService`, inyección Guice normal.
