# `tramites/operaciones` — el pegamento de bajo nivel de los actos

Una **operación** combina varias piezas de los subsistemas o de `base`, o toma una decisión técnica, y **no es de ningún subsistema**: los subsistemas son de nivel más bajo que los trámites y no deben conocer este pegamento.

```
tramites/<tipo>/<vN>/   →   tramites/actos/   →   tramites/operaciones/   →   subsystem/*   →   base
```

## Reglas

- **MUST** usarla solo `tramites/actos/`: un tipo **MUST NOT** importarla (lo verifica el test E6, `tiposexpedientes/phaseeventmanager/UnicaPuertaActosTest`).
  Si un tipo necesita una capacidad de aquí, falta un acto (`tramites/actos/CLAUDE.md`).
- **MUST NOT** importar `tramites.actos..` ni ningún tipo.
- Una operación existe **solo si combina dos o más piezas o toma una decisión técnica**.
  Si solo haría una llamada, **MUST NOT** crearse: el acto llama directamente al subsistema.
- Habla el vocabulario del dispositivo: recibe y devuelve `MetaFile`, `DocumentoPdf`, `Notificacion`, `TareaFirma`, `uidEstado`; a lo sumo un `Expediente` genérico.
  **MUST NOT** recibir un `ExpedienteResoluble` ni un campo suyo.
- Clase concreta con sufijo `Operaciones`, con `@Inject` de campo y JIT binding de Guice, sin módulo, y con su test en `src/test/java/com/educaflow/tramites/operaciones/` (`crapCheck` falla si no).

## Catálogo

| Clase | Métodos | Hace |
|---|---|---|
| `PdfOperaciones` | `getFechaUltimaFirma(MetaFile)` | abre el PDF y toma la fecha mayor de sus firmas; `IllegalStateException` si no tiene ninguna |
| `FirmaServidorOperaciones` | `firmarSiCorresponde(dni, clave, MetaFile, nombreCampoFirma)` | recalcula la situación de firma del DNI y, si le toca firmar en el servidor, firma y crea el `MetaFile`; si no, vacío, porque AutoFirma__!! ya lo trajo firmado |
| | `firmarConCertificadoDelCargo(DocumentoPdf, Centro, CargoCodigo, nombreCampoFirma)` | firma con el almacén de clave del cargo en el centro y crea el `MetaFile` |
| `NotificacionOperaciones` | `enviarCorreo(Expediente, TextosNotificacion, MetaFile...)`, `enviarSms(Expediente, TextosNotificacion)` | construye y guarda la notificación con los datos del solicitante, si tiene ese dato; solo se puede llamar dentro de un `trigger*`, porque enlaza el último historial |
| `CallbackTareaFirmaOperaciones` | `getExpediente`, `getRequestData`, `dispararEvento` | carga el expediente de una tarea de firma, arma el `requestData` y dispara el evento con el `uidEstado` de cuando se puso a firmar |

Y dos estructuras:

- `TextosNotificacion(motivo, asunto, cuerpo, cuerpoCorto)`: los textos concretos los pone `NotificacionActos`.
- `ReferenciaEstadoExpediente`: el id del expediente y el `uidEstado` en que estaba al crearse, que viaja en el `callBackData` de la tarea de firma.
  El callback **MUST** pasar ese `uidEstado` al `EventContext` con el que dispara el evento, como hace `TramitadorController` con el de la pantalla, para que `TramitadorService` lo rechace si el expediente ya ha seguido adelante.

> **CRITICAL — mover `ReferenciaEstadoExpediente`.**
> Su FQCN se guarda en la columna `fqcnCallBackData` de cada `TareaFirma`.
> Moverla o renombrarla deja las tareas pendientes apuntando a una clase que no existe, y **MUST** actualizarse esa columna (skill `k-tipo-expediente`, `recetas/firma-tarea-firma.md` §3.4).
