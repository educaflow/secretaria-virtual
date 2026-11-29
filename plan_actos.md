# Plan — Capas de Actos y Operaciones en `tramites/`

## Objetivo

Que un `PhaseEventManagerImpl` se escriba con un **vocabulario cerrado** en los términos del expediente, y no con las operaciones de los subsistemas y de `base`.
Ese vocabulario tiene dos familias que el `trigger*` encadena como una receta: los **actos** (registrar, firmar, verificar, controlar el acceso, poner a firmar), que son acciones que negocio reconoce, y los **pasos del expediente** (generar, descartar, recibir o recoger un documento), que dejan coherente un invariante de `ExpedienteResoluble`.
Quien escribe un tipo nuevo descubre qué tiene que hacer abriendo `tramites/actos/`, no recordando invariantes como «cada `pdfX` va con su `fechaHoraPdfX`».

La definición de la capa (las familias, qué es un acto y qué es un paso, actos frente a operaciones, qué queda fuera a propósito) es el texto del **Apéndice A** de este plan; se incorpora tal cual al `CLAUDE.md` de `tramites/actos/` (fase 0).

## Estado de la ejecución

**Último resultado.**
  El plan está ejecutado en el árbol de trabajo, sin commits.
  `./gradlew clean build` en verde (tests JUnit, `cpdCheck`, `crapCheck`, `GenerateDocs`, `countLines`).
  La pasada final de la suite E2E de `src/test/e2e/tramites` (fase 7, punto 2) está pendiente.

**Decisiones del usuario pendientes** (sin resolver, no bloquean el código):

1. Tareas de firma pendientes en pre y pro: ver «Riesgos», `fqcnCallBackData`.
2. `interesadoDistintoDelSolicitante` da por bueno un DNI en blanco, y en la presentación telemática en representación nada rechaza a un solicitante sin DNI, aunque su Javadoc diga lo contrario.
   Es anterior a este plan.
   Opciones: rechazarlo, que cambia el comportamiento, o corregir el Javadoc o la rama del validador.
3. `triggerContinuar` lleva `exigeSerElCreador` en anulación y no en justificación, y la receta `presentacion-papel.md` tampoco la lleva.
   Opciones: añadirla a justificación y a la receta, o quitarla de anulación.

**Decisiones que un revisor MUST NOT deshacer.**
  Hay que pasárselas a `/developer-code-reviewer` y a `/skill-reviewer`:
    `atenderResultadoDeLaTareaDeFirma` es el nombre definitivo y es un adaptador, no un acto;
    `DocumentosExpediente` es la clase de los pasos del expediente, con sufijo `Expediente` y nombres de paso, no de negocio;
    clases concretas con `@Inject` de campo y paquetes planos con sufijo `Actos` / `Expediente` / `Operaciones`;
    `descartarClaveCertificado` es privado de `FirmaActos` y el `trigger*` no limpia la clave;
    `descartarResolucionFirmada` es privado de `DocumentosExpediente`;
    no se crean actos compuestos por anticipación;
    el `Preconditions.checkState` de modo se repite en cada tipo;
    no se toca código fuera de `tramites/`.

**Revisiones.**
  `/developer-code-reviewer` y `/skill-reviewer` se pasan en la fase 7 con esas decisiones.

## Restricción de alcance

**Fuera de `src/main/java/com/educaflow/tramites/` no se cambia código.**
Ni `base`, ni ningún `subsystem/`, ni EFBT: lo de bajo nivel que hoy vive en `tramites/shared` y no es un acto **se queda en `tramites/`**, en su propia capa (`operaciones/`), porque los subsistemas son de nivel aún más bajo y no deben conocer el pegamento de los trámites.
Las únicas excepciones, por ser imprescindibles para que lo que ya está escrito no quede falso:

- el test E6 en `src/test/java/com/educaflow/tiposexpedientes/` (es el test de los trámites, aunque viva en `src/test`);
- las frases de `CLAUDE.md`, `agent_docs/` y los `CLAUDE.md` de `subsystem/tramitador` y `subsystem/expedientes` que hoy dicen «lo compartido va a `tramites/shared/<propósito>/`» (CLAUDE.md exige mantenerlos coherentes);
- el skill `k-tipo-expediente` y las referencias de otros skills a `tramites/shared` como sitio del código común (si no, enseñarían a escribir el código que E6 prohíbe).

Todo lo demás que el plan anterior tocaba fuera de `tramites/` **se descarta**: no se añade `DocumentoPdf.getFechaUltimaFirma()` a `base`, no se añade `firmarSiCorresponde` a `FirmaEnServidorService`, y no se renombra `shared → comun` (cableado en EFBT: `TramitesLayout.getSharedPath()`, `PanelFinder`, `ViewFileFinder`).
El renombrado queda como **apéndice opcional** al final, por si algún día se decide; el plan no depende de él.

## Diagnóstico (lo que hay hoy)

Los `trigger*` mezclan dos niveles: el del trámite («el usuario presenta») y la mecánica de `ExpedienteResoluble`, cuyos invariantes solo están en la cabeza del autor y en los skills:

| Invariante | Dónde está hoy escrito a mano |
|---|---|
| Al generar un PDF su fecha es `now()` | `entrada/` (×2), `resolucion/` (×2), `firma/` |
| Al firmar, la fecha es la de la última firma del PDF | `firmarSolicitudEnServidorSiCorresponde` + `actualizarFechaHoraPdf*Firmada` siempre en pareja (×4) |
| El escaneado se fecha con el `createdOn` del fichero | `triggerContinuar` (×2) |
| Al descartar un documento se anula su fecha | `setPdf*(null)` + `setFechaHoraPdf*(null)` (×6) |
| La resolución firmada por un firmante pasa a ser el borrador que firma el siguiente | clon + 4 setters en `firma/` |
| La resolución firmada que llega de la tarea se copia al expediente con la fecha de su última firma | clon + `getFechaUltimaFirmaInPdf` en `firma/` |
| La clave del certificado no sobrevive al evento | la cubren el motor y `firmarSolicitud` (ver «Por qué la clave del certificado no necesita al `trigger*`») |
| Al verificar se fecha y, si es correcta, se borra el texto de subsanación | `triggerVerificar` ×2 → `VerificacionActos` |
| Tras registrar siempre hay resguardo y aviso | `registroEntradaSolicitudYNotificar` ya lo hace, pero el nombre lo anuncia como dos cosas y el `CLAUDE.md` lo exige con un **MUST** |

Además los tipos importan directamente `MetaFileHelper`, `MetaFileUtil`, `DocumentoPdf`, `SecurityUtil`, `ModelServiceFactory`, `UserService`, `CertificadoDigitalService`, `TareaFirmaService`, `TramitadorService`: ninguna «única puerta».

Y dentro del propio `tramites/shared` hay dos niveles mezclados en la misma clase: `FirmaExpedienteHelper` tiene métodos que hablan del expediente (`firmarSolicitudEnServidorSiCorresponde`) y privados que hablan del dispositivo (`getFechaUltimaFirmaInPdf`, `firmarEnServidor` con `SituacionFirma`, `CampoFirma`, `MetaFile`); `NotificacionesExpedienteHelper` tiene los textos del aviso (negocio) junto a `enviarCorreo`/`enviarSms`/`rellenarDatosComunes` (dispositivo); el `notify` de `firma/` tiene 50 líneas de reconstrucción de expediente y `EventContext` que no son del tipo.

## Las tres carpetas de `tramites/`

```
tramites/<tipo>/<vN>/   →   tramites/actos/   →   tramites/operaciones/   →   subsystem/*, base
                                                   tramites/shared/        →   subsystem/*, base   (vistas y DSL; nadie en Java lo importa salvo los validadores)
```

| Carpeta | Qué contiene | Vocabulario | Quién la usa | Qué importa |
|---|---|---|---|---|
| `actos/` | El vocabulario cerrado de los `PhaseEventManagerImpl`, `InitialEventManagerImpl` y `<Code>Util`: los actos `RegistroActos`, `FirmaActos`, `TareaFirmaActos`, `VerificacionActos`, `ControlAccesoActos`, los pasos del expediente `DocumentosExpediente` y la pieza interna `NotificacionActos` | Del expediente: solicitud, resolución, solicitante, subsanación, firmante, cargo | Solo los tipos | `operaciones/`, subsistemas y `base` cuando la llamada es directa, el motor |
| `operaciones/` | El pegamento de bajo nivel que combina varias piezas de subsistemas/`base` o toma una decisión técnica y que **no es de ningún subsistema**: fecha de la última firma de un PDF, firmar en servidor si la situación lo pide, enviar un correo/SMS a partir de un `Expediente`, reconstruir un expediente y su `EventContext` desde un callback de tarea de firma, `ReferenciaEstadoExpediente` | Del dispositivo: `MetaFile`, `DocumentoPdf`, `CampoFirma`, `SituacionFirma`, `Notificacion`, `TareaFirma`, `uidEstado` | Solo `actos/` | Subsistemas, `base`, motor. **Nunca** `actos/` ni un tipo |
| `shared/` | Lo que **no es Java del `trigger*`**: el modelo común (`expedienteresoluble/domains.xml`), los paneles comunes (`*-template-views.xml`) y sus i18n, y el Java que solo sirve a esas vistas y al DSL de validación (`FirmaClienteController`, `FirmaServidorRules.kt`) | El de la vista | Las vistas (por XML), los `StateEventValidatorImpl.kt` (DSL) y EFBT (`getSharedPath()`) | Subsistemas y `base`. **Nunca** `actos/` ni `operaciones/` |

Regla para decidir si algo es operación o va directo al subsistema: **una operación existe solo si combina dos o más piezas o toma una decisión** (consultar la situación de firma *y* firmar *y* crear el `MetaFile`; leer las firmas *y* quedarse con la última).
Si el acto solo hace una llamada (`eventContext.createRegistroEntrada`, `userService.getByCentroAndCargo`, `MetaFileHelper.createMetaFile`), la hace él directamente: no se crea una operación de paso.

## Decisiones tomadas

1. **Tres carpetas hermanas** bajo `tramites/`: `actos/` (nueva), `operaciones/` (nueva) y `shared/` (la de hoy, vaciada de Java de `trigger*`).
   `shared` conserva su nombre: EFBT lo tiene cableado y renombrarlo toca otro repositorio (apéndice).
2. **Detrás de la puerta hay tres familias**, con criterios distintos, porque no todo lo que necesita un `trigger*` es una acción que negocio reconozca:
   los **actos** (`*Actos`), con nombre de negocio y completos respecto a lo que negocio entiende por esa acción;
   los **pasos del expediente** (`DocumentosExpediente`), que dejan coherente una pareja `pdf<X>`/`fechaHoraPdf<X>` y llevan nombre de paso (`generarResolucion`, `recibirSolicitudEscaneada`), nunca de dispositivo ni de campo;
   el **adaptador** del callback de la tarea de firma (`atenderResultadoDeLaTareaDeFirma`), excepción declarada que convierte un callback de `subsystem/firmas` en un evento del expediente.
   Además `NotificacionActos` es una pieza interna de paquete que solo usan las demás clases de `actos/`.
   La completitud se exige a cada invariante, no a cada línea del `trigger*`: que un evento encadene tres llamadas es correcto si cada una es completa respecto a lo suyo.
3. **El orden es del tipo.**
   Los trámites son diversos, así que la capa cierra los invariantes y deja al `trigger*` en qué evento se genera, se descarta o se pasa al siguiente firmante cada documento.
   **MUST NOT** crearse actos compuestos que encadenen otros actos y pasos por anticipación; solo cuando dos tipos repitan literalmente la misma secuencia y `cpdCheck` la señale.
4. **`actos/` y `operaciones/` son paquetes planos**, una clase por propósito con sufijo `Actos` (actos), `Expediente` (pasos) u `Operaciones`.
   Plano a propósito: el catálogo se ve de un vistazo.
   La «única puerta» no se apoya en la visibilidad de paquete de Java (hay dos paquetes), sino en el test E6: los tipos solo importan `tramites.actos`, nunca `tramites.operaciones`.
5. **La cola de bajo nivel no baja a `base` ni a `criptografia`**: va a `operaciones/`.
   `getFechaUltimaFirmaInPdf` → `PdfOperaciones.getFechaUltimaFirma(MetaFile)`; `firmarEnServidor` → `FirmaServidorOperaciones.firmarSiCorresponde(dni, clave, MetaFile, nombreCampoFirma): Optional<MetaFile>`; la firma de `emitirResolucion` → `FirmaServidorOperaciones.firmarConCertificadoDelCargo`.
6. **Única puerta verificada por test** a mano en `src/test/java/com/educaflow/tiposexpedientes` (regla E6, fase 4), que además fija la dirección entre capas: `operaciones` no importa `actos` ni tipos; `actos` no importa tipos; `shared` no importa `actos` ni `operaciones`.
7. **No se envuelve** lo que ya es única puerta y es del tipo: `eventContext.updateState(States…)`, `ExpedienteUtil.getState(original)`, `Preconditions.checkState(...)` de modo único, la limpieza de campos propios del tipo (`setMotivoRechazo(null)`…), `getDocumentoPdf(TipoDocumentoPdf.X)` (el PDF es del tipo).
   Tampoco se envuelve lo que ya garantiza el motor: la clave del certificado no la limpia el `trigger*` (ver «Por qué la clave del certificado no necesita al `trigger*`»).
8. **Un método público que ningún tipo llama es código muerto con nombre de acto**: se hace privado o se borra.
   Por eso `descartarClaveCertificado` es privado de `FirmaActos` y `descartarResolucionFirmada` es privado de `DocumentosExpediente`.
9. **Guice**: todas las clases `*Actos`, `DocumentosExpediente` y `*Operaciones` son concretas con `@Inject` de campo y se inyectan como hoy los helpers (JIT binding, sin módulo).
   `ControlAccesoActos` **deja de ser estática**: hoy ya no es pura (`Beans.get(PerfilesUsuarioService.class)`) y necesita un servicio inyectado; sus guardas pasan a métodos de instancia y los `PhaseEventManagerImpl` la reciben por `@Inject` como a los demás actos.
10. **Comportamiento idéntico**: la refactorización no cambia lo que hace ningún evento, salvo que la clave deja de limpiarse fuera de `firmarSolicitud` y que `triggerResolver` deja de anular una `pdfResolucionFirmada` que en ese estado siempre es `null`.
    Lo garantizan los tests unitarios movidos, la suite E2E (`src/test/e2e/`) y la prueba de los caminos que la suite no cubre (fase 7).
11. **`.sdd/` no se toca** (material de pipeline). `plan_security.md`/`plan_security2.md` citan `tramites/shared` como ejemplo: se dejan.

## Contrato de la capa de operaciones (`tramites/operaciones/`)

Cada operación recibe y devuelve tipos del dispositivo; a lo sumo un `Expediente` genérico; nunca un `ExpedienteResoluble` ni un campo suyo.

### `PdfOperaciones` (desde el privado `getFechaUltimaFirmaInPdf` de `FirmaExpedienteHelper`)

| Método | Hace |
|---|---|
| `getFechaUltimaFirma(MetaFile pdf): LocalDateTime` | abre el `DocumentoPdf`, toma la fecha mayor de `getFirmasPdf()`; `IllegalStateException` si no hay firmas |

### `FirmaServidorOperaciones` (desde el privado `firmarEnServidor`)

| Método | Hace |
|---|---|
| `firmarSiCorresponde(dni, clave, MetaFile original, nombreCampoFirma): Optional<MetaFile>` | `getSituacionFirmaByDni`; si `isFirmaEnServidor()` firma con `FirmaEnServidorService` y crea el `MetaFile` firmado; si no, vacío (AutoFirma ya lo trajo) |
| `firmarConCertificadoDelCargo(DocumentoPdf, Centro, CargoCodigo, nombreCampoFirma): MetaFile` | `getAlmacenClaveByCentroCargo`, firma y crea el `MetaFile`: combina tres piezas, así que es operación y `FirmaActos` no necesita `ModelServiceFactory` |

### `NotificacionOperaciones` (desde los privados de `NotificacionesExpedienteHelper`)

| Método | Hace |
|---|---|
| `enviarCorreo(Expediente, TextosNotificacion, MetaFile... adjuntos)` | construye y guarda la `Notificacion` de correo con los datos del solicitante |
| `enviarSms(Expediente, TextosNotificacion)` | ídem SMS, si el solicitante tiene móvil |

`TextosNotificacion(motivo, asunto, cuerpo, cuerpoCorto)` pasa a ser un `record` público de `operaciones/`; los textos concretos los pone `NotificacionActos`.

### `CallbackTareaFirmaOperaciones` (desde los privados del `notify` de `firma/`)

| Método | Hace |
|---|---|
| `getExpediente(TareaFirma, ReferenciaEstadoExpediente, JpaRepository<E>): E` | carga el expediente de la referencia; `IllegalStateException` si no existe |
| `getRequestData(TareaFirma, nombreCampoDocumento): Map<String,Object>` | `switch` por estado: FIRMADO, el documento firmado de la tarea como `requestData` del evento; RECHAZADO, vacío; PENDIENTE/ERRONEA, `IllegalStateException` |
| `dispararEvento(expediente, uidEstado, nombreEvento, requestData)` | monta el `EventContext` y llama a `TramitadorService`; una `BusinessException` se convierte en `IllegalStateException`, porque tragársela dejaría la tarea firmada sin que el expediente se entere |

No hay `getMotivoRechazo`: sería una operación de una sola llamada (regla de «Operaciones de paso»); el motivo y su texto por defecto los resuelve `TareaFirmaActos`.

### `ReferenciaEstadoExpediente` (se mueve tal cual de `shared/callback/`)

Es la estructura que viaja en el `callBackData` de la tarea de firma (ids y `uidEstado`): dispositivo, no expediente.
Los tipos no la importan: la crea `TareaFirmaActos.ponerResolucionAFirmar` y la lee `TareaFirmaActos.atenderResultadoDeLaTareaDeFirma`.

## Contrato de la capa de actos (`tramites/actos/`)

Cada método público es **completo respecto a su invariante** (un acto hace todo lo que el negocio entiende por esa acción; un paso deja coherente su pareja `pdf<X>`/`fechaHoraPdf<X>`), **neutro** (recibe `Expediente` o `ExpedienteResoluble`, nunca un tipo) y **la única puerta** a su efecto.
Ningún acto ni paso llama a `updateState`.

| Familia | Clases | Criterio del nombre |
|---|---|---|
| Actos | `FirmaActos`, `RegistroActos`, `VerificacionActos`, `ControlAccesoActos`, `TareaFirmaActos` (salvo el adaptador) | de negocio: `firmarSolicitud`, `pedirSubsanacion` |
| Pasos del expediente | `DocumentosExpediente` | del expediente, no del dispositivo: `generarResolucion`, `recibirSolicitudEscaneada`; **MUST NOT** aparecer `MetaFile`, `clone` ni un nombre de campo |
| Adaptador | `TareaFirmaActos.atenderResultadoDeLaTareaDeFirma` | técnico, documentado como excepción |
| Pieza interna | `NotificacionActos` | métodos de paquete; un tipo no la ve |

### `DocumentosExpediente` (nueva) — los pasos sobre las parejas `pdf*` / `fechaHoraPdf*` de `ExpedienteResoluble`

| Método | Hace | Sustituye a |
|---|---|---|
| `generarSolicitud(exp, DocumentoPdf)` | `pdfSolicitud` = MetaFile del PDF; `fechaHoraPdfSolicitud` = now | 2 líneas en `entrada/` ×2 |
| `generarSolicitudConJustificante(exp, DocumentoPdf, MetaFile justificante)` | añade el justificante, imagen o PDF, detrás de la solicitud y hace `generarSolicitud`; el tipo no puede hacerlo porque E6 le prohíbe `MetaFileHelper` | `generarSolicitud` privado de justificación |
| `recibirSolicitudEscaneada(exp)` | `fechaHoraPdfSolicitudFirmada` = `pdfSolicitudFirmada.createdOn` (exige no nulo) | `triggerContinuar` ×2 |
| `descartarSolicitudFirmada(exp)` | `pdfSolicitudFirmada` y su fecha a null | `triggerGuardarDatos` ×2 |
| `generarResolucion(exp, DocumentoPdf)` | `pdfResolucion` + fecha now | `resolucion/` ×1, `firma-tarea-firma.md` |
| `descartarResolucion(exp)` | `pdfResolucion` + fecha a null | `firma/` ×2 |
| `recogerResolucionFirmada(exp)` | el documento que llega de la tarea es de la tarea, no del expediente: lo clona en `pdfResolucionFirmada` y fecha con su última firma (`PdfOperaciones`) | clon + `getFechaUltimaFirmaInPdf` en `registrarDeSalidaYCerrar` |
| `tomarResolucionFirmadaComoBorrador(exp)` | clona `pdfResolucionFirmada` → `pdfResolucion` (fecha now) y descarta la firmada con el privado `descartarResolucionFirmada` | clon + 4 setters en `ponerAFirmarAlDirector` |

`descartarResolucionFirmada` es privado: ningún evento lo necesita por separado, porque `pdfResolucionFirmada` solo se escribe en `FIRMAR` (el único evento cuyo validador admite ese campo) y en `PENDIENTE_RESOLUCION` siempre está a `null`.
Llama directamente a `MetaFileHelper`/`MetaFileUtil` de `base` (una sola pieza: no hay operación) y a `PdfOperaciones` para la fecha de la última firma.

### `FirmaActos` (desde `FirmaExpedienteHelper`) — firmar con el certificado del usuario o del centro

| Método | Hace | Sustituye a |
|---|---|---|
| `firmarSolicitud(exp, campoFirma)` | DNI del usuario autenticado; `FirmaServidorOperaciones.firmarSiCorresponde`; fecha = `PdfOperaciones.getFechaUltimaFirma`; en `finally` borra `claveCertificado` con el privado `descartarClaveCertificado` | `firmarSolicitudEnServidorSiCorresponde` + `actualizarFechaHoraPdfSolicitudFirmada` + `finally` ×2 |
| `firmarResolucionConCertificadoDelCargo(exp, DocumentoPdf resolucion, CargoCodigo, campoFirma)` | `FirmaServidorOperaciones.firmarConCertificadoDelCargo` con el centro del expediente; `pdfResolucionFirmada` + fecha | `emitirResolucion` de justificación |

`firmarResolucionEnServidorSiCorresponde` y `actualizarFechaHoraPdfResolucionFirmada` no pasan a `FirmaActos`: no tenían usuarios.
`descartarClaveCertificado` es privado y vive en el `finally` de `firmarSolicitud` como defensa en profundidad, con el comentario *por qué*: el motor no deja entrar la clave en otro evento ni la devuelve al cliente.
`FirmaActos` **MUST NOT** depender de `subsystem/firmas` (se mantiene la regla actual de `firma/`).

### `VerificacionActos` (nueva) — el resultado de la verificación

| Método | Hace | Sustituye a |
|---|---|---|
| `darPorCorrecta(exp)` | `fechaVerificacion` = hoy (`Convert.defaultZoneId`); `textoSubsanacion` = null | `triggerVerificar` ×2 |
| `pedirSubsanacion(exp)` | `fechaVerificacion` = hoy; avisa al solicitante con su `textoSubsanacion`, que se conserva | `triggerVerificar` ×2 |

Es concreta, con `@Inject` de `NotificacionActos`.
Los tres campos son de `ExpedienteResoluble` (`shared/expedienteresoluble/domains.xml`) y el bloque se repetía igual en los dos tipos: es el caso 3 de la regla del residuo técnico.
Los dos `triggerVerificar` quedan con: guardas (anulación) / `setMotivoDevolucion(null)` (justificación, campo propio) + `switch` con el acto y el `updateState`.

### `TareaFirmaActos` (nueva; desde `AnulacionMatriculaCicloFormativoV1Util.ponerResolucionAFirmar` y el `notify` de `firma/`) — poner un documento a la firma de otro

| Método | Familia | Hace | Sustituye a |
|---|---|---|---|
| `exigeCargoCubierto(exp, CargoCodigo)` | acto (guarda) | resuelve el usuario del cargo; falla si no hay exactamente uno | `userService.getByCentroAndCargo` en `resolucion/` |
| `ponerResolucionAFirmar(exp, CargoCodigo firmante, campoFirma, asunto, Class<? extends TareaFirmaNotifier> notifier)` | acto | resuelve el usuario del cargo; crea la `TareaFirma` con `ReferenciaEstadoExpediente.of(exp)` | `ponerResolucionAFirmar` + `UserService` en `resolucion/` y `firma/` |
| `atenderResultadoDeLaTareaDeFirma(tareaFirma, callBackData, repository, eventoFirmado, eventoRechazado)` | adaptador | con `CallbackTareaFirmaOperaciones`: reconstruye el expediente, anota el rechazo, mapea FIRMADO/RECHAZADO al evento y lo dispara con el `uidEstado` de la referencia | las 50 líneas de `notify` y sus cuatro privados |

**`atenderResultadoDeLaTareaDeFirma` es un adaptador, no un acto.**
  Recibe `TareaFirma`, `callBackData` y un `JpaRepository`: vocabulario del dispositivo, que negocio no reconoce.
  Está en `actos/` porque el `notify` del tipo tiene que llamar a algo y un tipo no puede llamar a `operaciones/`; su Javadoc lo declara como tal.
  La alternativa, un notifier común en `operaciones/` para que el tipo deje de implementar `TareaFirmaNotifier`, cambia el `fqcnFirmaNotifier` guardado en cada `TareaFirma` y obliga a otro `UPDATE` de las tareas pendientes: no compensa.

**Forma cerrada de `atenderResultadoDeLaTareaDeFirma`** (decisión tomada; un revisor **MUST NOT** renombrarlo):

```java
tareaFirmaActos.atenderResultadoDeLaTareaDeFirma(tareaFirma, callBackData, repository, EVENTO_FIRMAR, EVENTO_RECHAZAR_FIRMA);
```

- Del tipo solo recibe lo que es suyo: el repositorio de su entidad, los nombres de sus dos eventos; el texto de la nota de rechazo es fijo dentro del adaptador (solo lo usa un trámite; si otro necesita uno distinto, se vuelve a parametrizar).
- El `requestData` va **fijo** a `pdfResolucionFirmada` (campo de `ExpedienteResoluble`, común a todos): hoy ningún trámite pone a firmar otro documento; si aparece uno, se añade entonces una sobrecarga con el nombre del campo, no antes.
- El mapeo es FIRMADO → `eventoFirmado`, RECHAZADO → `eventoRechazado`, PENDIENTE/ERRONEA → `IllegalStateException`, como hoy.
- Si la tarea se rechazó sin motivo, la nota lleva el texto por defecto de hoy («Se ha rechazado firmar la resolución sin indicar el motivo»).
- El orden es el de hoy: expediente, evento, `requestData`, nota si se rechazó y disparo.

Depende de `subsystem/firmas`, de `UserService` para los cargos y, a través de `operaciones/`, del motor; es la única clase de `actos/` que depende de `subsystem/firmas`.

Lo que queda en el tipo para esta firma, en la `<Code>Util` de anulación: `CAMPO_FIRMA_*`, `getAsuntoFirmaResolucion(exp)` y `NOTIFIER_FIRMA_RESOLUCION`.
Esa constante hace falta porque `resolucion/` no puede escribir `PhaseEventManagerImpl.class` de `firma/`: se llama igual que su propia clase.

### `RegistroActos` (desde `RegistroEntradaSalidaExpedienteHelper`)

| Método | Hace |
|---|---|
| `registrarEntradaSolicitud(exp, anexos, eventContext)` | asienta `pdfSolicitudFirmada`, guarda resguardo y fecha, **avisa** al solicitante, da por atendida la subsanación |
| `registrarSalidaResolucion(exp, anexos, eventContext)` | asienta `pdfResolucionFirmada`, guarda documento registrado y fecha, **avisa** |

Es el código de hoy renombrado (ya avisa); lo que cambia es que `createRegistroEntrada/Salida` deja de ser alcanzable desde el tipo y el aviso deja de ser una frase **MUST** del `CLAUDE.md`.
Llama a `eventContext.createRegistro*` directamente (una pieza) y a `NotificacionActos` para el aviso.
No declara `throws BusinessException`: `createRegistro*` no la lanza.

### `NotificacionActos` (desde `NotificacionesExpedienteHelper`) — pieza interna

| Método | Visibilidad |
|---|---|
| `notificarSubsanacion(exp, texto)` | de paquete (solo `VerificacionActos`) |
| `notificarRegistroEntrada(exp, registro)`, `notificarRegistroSalida(exp, registro)` | de paquete (solo `RegistroActos`) |

Conserva los textos de cada aviso y qué documentos se adjuntan; el envío lo hace `NotificacionOperaciones`.
Ningún tipo la llama: es una pieza interna de `actos/`, y el `CLAUDE.md` de la capa la admite como tal.

### `ControlAccesoActos` (desde `ControlAccesoExpediente`, pasada a instancia inyectable) — las guardas de usuario

| Método | Hace | Sustituye a |
|---|---|---|
| `exigeSerElCreador(exp, mensaje)` | como hoy | `ControlAccesoExpediente.exigeSerElCreador` |
| `exigePertenecerAlCentroDelExpediente(exp, mensaje)` | como hoy | ídem |
| `exigeOstentarElPerfilDelEstado(exp, mensaje)` | como hoy, con `PerfilesUsuarioService` inyectado en vez de `Beans.get` | ídem |

`exigeCargoCubierto(exp, CargoCodigo)` (falla si nadie ostenta el cargo en el centro del expediente; precondición para arrancar un circuito de firma) va en `TareaFirmaActos`, no aquí.
No depende del usuario que actúa sino de la configuración del centro, lo usa solo el circuito de firma y comparte `UserService` con `ponerResolucionAFirmar`; así `ControlAccesoActos` no necesita `ModelServiceFactory`.
La clase deja de ser `final` con constructor privado y métodos estáticos: pasa a ser una clase concreta con `@Inject` de `PerfilesUsuarioService`, y los cuatro `PhaseEventManagerImpl` que hoy la llaman en estático (`entrada/` ×2, `resolucion/`, `verificacion/` de anulación) la reciben por `@Inject`.
`ControlAccesoExpedienteTest` pasa a `ControlAccesoActosTest`, a instancia (mock de `PerfilesUsuarioService`), y gana los casos de `exigeOstentarElPerfilDelEstado`, que antes no tenía.
`exigeOstentarElPerfilDelEstado` usa vocabulario del motor («perfil del estado»), pero el mensaje que recibe ya habla en términos de negocio: se deja.

### Regla de decisión para el residuo técnico de un `trigger*`

Antes de envolver en `actos/` una línea que no es de negocio, por este orden:

1. **¿Es un invariante del transporte/motor** (qué entra, qué sale, qué se persiste)?
   Lo garantiza el motor (whitelist, `transient`, relectura); el `trigger*` **MUST NOT** repetirlo.
   Ejemplo: `claveCertificado`.
2. **¿Es la limpieza de un dato que consume un acto?**
   La hace ese acto en su `finally`; **MUST NOT** existir un acto aparte solo para limpiar.
3. **¿Es el mismo bloque sobre campos de `ExpedienteResoluble` en más de un tipo?**
   Es un acto que falta.
   Ejemplo: la verificación.
4. **¿Es una pieza de la mecánica de `ExpedienteResoluble` que un trámite combina en su propio orden?**
   Es un paso del expediente: va a `DocumentosExpediente` con nombre de paso.
   Ejemplo: recoger la resolución firmada que llega de la tarea.
5. **Lo que de verdad queda** (`Preconditions` de modo, `getState(original)`, campos propios del tipo) se declara en «Qué queda fuera a propósito» con su motivo y **MUST NOT** envolverse en `actos/` con nombre de negocio.

Señal de alarma: un acto cuyo nombre nadie de negocio reconoce es que se han saltado los pasos 1-2, o que es un paso del expediente con nombre equivocado.

### Por qué la clave del certificado no necesita al `trigger*`

1. `claveCertificado` es `transient="true"` en `subsystem/expedientes/domains/Expediente.xml`; `TramitadorController.triggerEvent` carga el expediente de la BD → llega a `null`.
2. `Tramitador.triggerEvent` solo copia del `requestData` lo que whitelistea el validador del evento.
   `getForStatePendientePresentacionInEventBack()` es `rules { }` → `AllowPropertiesFactory.getAllowProperties` devuelve `null` → `AllowProperties.allowProperty` (AOP) devuelve `false` para todo → en `BACK` **nada** se copia.
   Un `descartarClaveCertificado` en `triggerBack` operaría sobre un `null`.
3. En éxito el controller responde `doResponseViewForm` → `_showRecord` + id (`ActionResponseHelper`): el cliente **vuelve a leer el registro de la BD**; la entidad en memoria nunca se serializa.
   En fallo solo viajan `BusinessMessages`, o un 403/500.
   Un `finally` exterior en `triggerPresentar` no protegería nada; el de `firmarSolicitud` queda como defensa en profundidad barata.
4. Donde la clave sí «sobrevive» es en el formulario del navegador, y eso ya lo vacía la `action-record` `…-set-claveCertificado-null-action` (`firma-usuario.md` §1.3), que no es Java.

Los dueños reales del invariante «la clave no sobrevive al evento» son el motor (whitelist + `transient` + relectura) y el acto que la consume.
Por eso `firma-usuario.md` no exige ningún `finally` ni limpieza en `triggerBack`.

### Lista blanca del test de única puerta (E6)

Imports permitidos en `PhaseEventManagerImpl` e `InitialEventManagerImpl`:

- el paquete base del propio tipo (`States`, `<Code>Util`, entidad vía `subsystem.expedientes.db`);
- `com.educaflow.tramites.actos..`;
- motor: `com.educaflow.subsystem.tramitador.tramitacion..` (`PhaseEventManager`, `EventContext`, `@WhenEvent`, `@OnEnterState`, `ExpedienteUtil`, `State`); `TramitadorService` **no** (lo usa `CallbackTareaFirmaOperaciones`);
- dominio: `com.educaflow.subsystem.expedientes.db..` (entidades, enums, repositorios), `ExpedienteNotasUtil` (utilidad pura del dominio, mismo rango que `TextUtil`) y las entidades y enumerados de `com.educaflow.subsystem.common.db..` (`Centro`, `Persona`, `CargoCodigo`…);
- contrato del callback de firma: `TareaFirmaNotifier` y `TareaFirma` de `subsystem.firmas`;
- tipos valor y utilidades puras: `DocumentoPdf`, `MetaFile`, `BusinessException`, `Convert`, `I18n`, `TextUtil`, `DniUtil`;
- Guice, slf4j, Guava `Preconditions`, `java.*`.

La lista abre `subsystem.expedientes.db..` y no todo `subsystem.expedientes..`: así `ExpedienteService`, `TramiteService`, `ExpedienteController` y `ExpedienteDocumentoPdfUtil` no son alcanzables desde un tipo sin pasar por un acto.

`EventContext` tiene que estar abierto porque es del motor, así que E6 prohíbe además **llamar** a `createRegistroEntrada` y `createRegistroSalida` desde un tipo: si no, seguirían siendo alcanzables.

Prohibidos explícitamente (hoy presentes): `com.educaflow.tramites.operaciones..`, `com.educaflow.tramites.shared..`, `MetaFileHelper`, `MetaFileUtil`, `SecurityUtil`, `ModelServiceFactory`, `UserService`, `CertificadoDigitalService`, `AlmacenClave`, `CampoFirma`, `TareaFirmaService`, `TareaFirmaInsertDTO`, `TramitadorService`, cualquier `*Service` de un subsistema.
`<Code>Util` recibe la misma lista más `com.axelor.db.JpaRepository` y `com.axelor.db.Query` (predicados de validación con consulta).

Dirección entre capas, también en E6: `tramites.operaciones..` no depende de `tramites.actos..` ni de ningún tipo; `tramites.actos..` no depende de ningún tipo; `tramites.shared..` no depende de `actos` ni de `operaciones`.

## Fases

Cada fase acaba con `./run.sh` en verde (build, tests, `cpdCheck`, `crapCheck`) y es un commit.
Ninguna fase toca código fuera de `src/main/java/com/educaflow/tramites/` salvo lo listado en «Restricción de alcance».

### Fase 0 — Cerrar el contrato

1. Escribir `src/main/java/com/educaflow/tramites/actos/CLAUDE.md` con el texto del Apéndice A (las tres familias, las propiedades, qué se cierra y qué se deja libre, actos frente a operaciones, el residuo técnico, qué queda fuera), «Cómo se escribe un acto o un paso», el catálogo con su columna `Familia` y las firmas definitivas, y la lista blanca E6.
2. Escribir `src/main/java/com/educaflow/tramites/operaciones/CLAUDE.md`: qué es una operación, la regla «solo si combina piezas o decide», el catálogo y «nunca importa `actos` ni un tipo».
3. Las dudas de forma (`atenderResultadoDeLaTareaDeFirma`, dónde va `exigeCargoCubierto`, familia de `DocumentosExpediente`) están decididas en el contrato de arriba y el usuario ya aprobó el texto del Apéndice A: se sigue sin esperar revisión.

### Fase 1 — Crear `tramites/operaciones/` (sin tocar los tipos)

1. Crear el paquete `com.educaflow.tramites.operaciones` con `PdfOperaciones`, `FirmaServidorOperaciones`, `NotificacionOperaciones` (+ `TextosNotificacion`) y `CallbackTareaFirmaOperaciones`, extrayendo el código de los privados de `FirmaExpedienteHelper`, `NotificacionesExpedienteHelper` y del `notify` de `firma/`.
   Mover `ReferenciaEstadoExpediente` con `ide_move_file` desde `shared/callback/` (el IDE actualiza los imports de los tipos; en la fase 2 desaparecen).
   Tras cada `ide_move_file` **MUST** comprobarse en disco: puede devolver éxito sin haber movido nada.
2. Los helpers de `shared` y el `notify` pasan a delegar en las operaciones (siguen existiendo hasta la fase 2).
3. Tests en `src/test/java/com/educaflow/tramites/operaciones/`: mover los casos de `FirmaExpedienteHelperTest` que prueban la rama «firma en servidor / no firma» y «última firma» a `FirmaServidorOperacionesTest` y `PdfOperacionesTest`; mover `ReferenciaEstadoExpedienteTest`; `NotificacionOperacionesTest` con lo que hoy prueba `NotificacionesExpedienteHelperTest` del envío; `CallbackTareaFirmaOperacionesTest` nuevo (mocks de `TramitadorService` y del repositorio).
   Skills: `k-code-quality` (todas las lentes), `k-secure-coding`, `k-guice`.

### Fase 2 — Crear `tramites/actos/`

1. Crear el paquete `com.educaflow.tramites.actos` con las siete clases del contrato.
   Mover con el MCP de IntelliJ (`ide_move_file` / `ide_refactor_rename`) `ControlAccesoExpediente → ControlAccesoActos`, `RegistroEntradaSalidaExpedienteHelper → RegistroActos`, `NotificacionesExpedienteHelper → NotificacionActos`, `FirmaExpedienteHelper → FirmaActos`; escribir de nuevo `DocumentosExpediente`, `TareaFirmaActos` y `VerificacionActos`.
   Como estas clases cambian casi enteras, también vale borrarlas (siguen en git) y escribirlas nuevas.
   `ControlAccesoActos` pasa a instancia inyectable en este mismo paso (quitar `final`, constructor privado y `static`; `@Inject` de `PerfilesUsuarioService`), y en los cuatro `PhaseEventManagerImpl` que la usan la llamada estática se cambia por un campo `@Inject ControlAccesoActos controlAccesoActos`.
   `descartarClaveCertificado` (en `FirmaActos`) y `descartarResolucionFirmada` (en `DocumentosExpediente`) nacen privados.
   `NotificacionActos.notificarSubsanacion` nace de paquete: solo la llama `VerificacionActos`.
   Tras esto, en `shared/` solo queda Java de vistas y DSL (`FirmaClienteController`, `FirmaServidorRules.kt`) y las carpetas `callback/`, `controlacceso/`, `notificaciones/`, `registro/` se borran.
   Ojo: `find -empty -delete` también borra las carpetas nuevas de tests si están vacías en ese momento.
2. Tests: mover `src/test/java/com/educaflow/tramites/shared/{controlacceso,notificaciones,registro,firma/FirmaExpedienteHelperTest}` a `src/test/java/com/educaflow/tramites/actos/` con los nuevos nombres; añadir `DocumentosExpedienteTest` (una prueba por invariante de la tabla, con mock de `PdfOperaciones` para `recogerResolucionFirmada`), `VerificacionActosTest` y `TareaFirmaActosTest` (mocks de `TareaFirmaService`, `UserService`, `CallbackTareaFirmaOperaciones`).
   `MetaFile` no tiene `setCreatedOn`: el test del escaneado usa un mock, y las firmas de un PDF se construyen antes del `when(...)`, porque un `when` anidado da `UnfinishedStubbingException`.
   `FirmaActosTest` prueba que `firmarSolicitud` borra la clave; no hay test de `descartarClaveCertificado` porque es privado.
   `ClaveCertificadoValidaTest.kt` e `IfSituacionFirmaTest.kt` se quedan en `shared/firma/` con `FirmaServidorRules.kt`.
3. Durante esta fase los tipos siguen compilando contra los nombres nuevos (el rename del IDE actualiza los imports), pero todavía con las líneas de bajo nivel.
   Skills: `k-code-quality` (todas las lentes), `k-secure-coding`, `k-guice`.

### Fase 3 — Reescribir los `PhaseEventManagerImpl` con actos y pasos

Ficheros (seis `PhaseEventManagerImpl` y un `Util`; rutas bajo `tramites/alumnos/anulacion_matricula_ciclo_formativo/v1/` y `tramites/profesores/justificacion_falta_profesorado/actual/v1/`):

| Fichero | Cambios |
|---|---|
| `anulacion…/v1/entrada/` | `triggerContinuar` → `recibirSolicitudEscaneada`; `triggerGuardarDatos` → `generarSolicitud` + `descartarSolicitudFirmada`; `triggerBack` solo cambia de estado; `triggerPresentar` → `firmarSolicitud` (sin `try/finally`, sin `SecurityUtil`) + `registrarEntradaSolicitud` |
| `anulacion…/v1/resolucion/` | `tareaFirmaActos.exigeCargoCubierto(exp, SECRETARIO)` y `(exp, DIRECTOR)` (con el comentario de hoy sobre por qué se exige ya), `generarResolucion`, `ponerResolucionAFirmar(SECRETARIO, …, NOTIFIER_FIRMA_RESOLUCION)`; desaparecen `ModelServiceFactory`, `UserService`, `MetaFileHelper` |
| `anulacion…/v1/firma/` | `ponerAFirmarAlDirector` → `tomarResolucionFirmadaComoBorrador` + `ponerResolucionAFirmar(DIRECTOR, …)`; `registrarDeSalidaYCerrar` → `recogerResolucionFirmada` + `registrarSalidaResolucion` + `descartarResolucion`; `triggerRechazarFirma` → `descartarResolucion`; `notify` → `tareaFirmaActos.atenderResultadoDeLaTareaDeFirma(...)`; se borran los cuatro privados del callback y los imports de `TramitadorService`, `ModelServiceFactory`, `UserService`, `MetaFileUtil` |
| `anulacion…/v1/AnulacionMatriculaCicloFormativoV1Util.java` | se borra `ponerResolucionAFirmar`; `CAMPO_FIRMA_*` y el asunto de la tarea se quedan (son del tipo), el asunto como `getAsuntoFirmaResolucion(exp)`; se añade `NOTIFIER_FIRMA_RESOLUCION` |
| `justificacion…/v1/entrada/` | igual que la entrada de anulación; `generarSolicitud` privado del tipo sigue, y según haya justificante llama a `documentosExpediente.generarSolicitud` o a `generarSolicitudConJustificante` |
| `justificacion…/v1/resolucion/` | `emitirResolucion` → `firmarResolucionConCertificadoDelCargo(exp, resolucion, DIRECTOR, CAMPO_FIRMA_RESOLUCION)` + `registrarSalidaResolucion`; `ExpedienteNotasUtil` y `I18n` siguen (el `DEVOLVER`) |
| `anulacion…/v1/verificacion/`, `justificacion…/v1/verificacion/` | `verificacionActos.darPorCorrecta/pedirSubsanacion`, y las guardas estáticas de `ControlAccesoExpediente` por el `controlAccesoActos` inyectado |
| `tramites/prueba/v1/{recepcion,tramitacion}/` | comprobar que ya cumplen la lista blanca; si no, mismo tratamiento |

Lo que queda en los `trigger*` además de actos, pasos y `updateState` es del tipo y se deja: `Preconditions.checkState(presentadoEnPapel…)` de modo (4 copias idénticas que `cpdCheck` no marca), `ExpedienteUtil.getState(original)`, `switch` por estado o por tipo de resolución, `getDocumentoPdf(TipoDocumentoPdf.X)`, la limpieza de campos propios (`motivoRechazo`, `motivoDevolucion`, `fechaFin`…) y el curso académico del `InitialEventManagerImpl`.

Comprobación: tests unitarios en verde, `cpdCheck` sin duplicados (las parejas repetidas desaparecen) y la suite E2E (`src/test/e2e/`, `k-playwright`) de los dos trámites; si algo se rompe, `/developer-repair-e2e-tests` decide si es el test o el código.
Revisión final con `/developer-code-reviewer` sobre `tramites/actos/`, `tramites/operaciones/` y los seis `PhaseEventManagerImpl` con `k-code-quality` y `k-secure-coding`.

### Fase 4 — Test de única puerta (E6)

1. Nuevo `src/test/java/com/educaflow/tiposexpedientes/phaseeventmanager/UnicaPuertaActosTest.java`, **a mano** (como el resto de `tiposexpedientes`), con ArchUnit sobre `Bytecode.all()` (`support/Bytecode.java`):
   - para cada fase de `TiposExpediente`, las dependencias de `PhaseEventManagerImpl`, `InitialEventManagerImpl` y `<Code>Util`, incluidas sus clases anidadas, solo pueden ir a la lista blanca; cada violación como `Violacion` con el fichero y la clase prohibida, y un mensaje que diga «usa un acto de `tramites/actos`» o, si la clase prohibida es de `tramites.operaciones`, «las operaciones solo las llaman los actos»;
   - esas mismas clases no llaman a `EventContext.createRegistroEntrada` ni `createRegistroSalida`;
   - el paquete base sale de `tipo.getBasePackageName()`, y se mira el bytecode, así que tampoco pasa un nombre totalmente cualificado;
   - dirección entre capas: `tramites.operaciones..` no depende de `tramites.actos..` ni de `tramites.<tipo>..`; `tramites.actos..` no depende de `tramites.<tipo>..`; `tramites.shared..` no depende de `actos` ni `operaciones`.
   La lista blanca es una constante del test, documentada en su Javadoc: `PAQUETES_PERMITIDOS` con `com.educaflow.subsystem.expedientes.db` (no todo `expedientes`) y `CLASES_PERMITIDAS` con `com.educaflow.subsystem.expedientes.util.ExpedienteNotasUtil`.
2. `k-tipo-expediente/tests.md`: fila E6 con la lista blanca y el motivo.
3. Comprobar que `ClasesDeFaseHuerfanasTest` y `ApiBaseReservadaTest` no necesitan cambios (no miran imports).

### Fase 5 — Documentación normativa (solo lo que quedaría falso)

| Fichero | Cambio |
|---|---|
| `src/main/java/com/educaflow/tramites/actos/CLAUDE.md` | el de la fase 0, ya definitivo: las tres familias, propiedades, qué se cierra y qué se deja libre, actos frente a operaciones, residuo técnico, qué queda fuera, cómo se escribe un acto o un paso, catálogo con columna `Familia`, lista blanca E6, dirección `tramites/<tipo> → actos → operaciones → subsystem → base`, «aquí no hay `updateState`» |
| `src/main/java/com/educaflow/tramites/operaciones/CLAUDE.md` | el de la fase 0, definitivo |
| `src/main/java/com/educaflow/tramites/shared/CLAUDE.md` | reescribir: qué queda (modelo, paneles, Java de las vistas y del DSL); desaparecen las condiciones de entrada sobre `trigger*` («llamar a notificar después de registrar», «el tipo pone la `fechaHoraPdf*Firmada` antes de registrar») y la frase «el pegamento con el `trigger*` va aquí» pasa a apuntar a `actos/` y `operaciones/` |
| `CLAUDE.md` raíz §Arquitectura | «lo que necesita un expediente concreto va a `tramites/actos/` si es una operación que invocan los `trigger*`, a `tramites/operaciones/` si es pegamento de bajo nivel que solo usan los actos, a `tramites/shared/` si es modelo o panel común, o a su carpeta de versión»; añadir `actos/CLAUDE.md` a los `CLAUDE.md` que hay que leer antes de tocar el motor; en §Skills, la fila de `k-tipo-expediente` menciona los actos |
| `agent_docs/architecture.md` §Expedientes | misma frase y los enlaces; añadir la flecha `tramites/<tipo> → tramites/actos → tramites/operaciones → subsystem → base` junto a la de C25 |
| `agent_docs/architecture-rules.md` | sin regla nueva (`..tramites..` es exento y E6 vive en `tiposexpedientes`); añadir en §Paquetes exentos una línea: «la única puerta de los tipos la verifica `tiposexpedientes/phaseeventmanager/UnicaPuertaActosTest` (E6)» para mantener coherentes ambos ficheros |
| `agent_docs/deploy.md` | «lo compartido por trámites va a `tramites/actos`, `tramites/operaciones` o `tramites/shared`» |
| `subsystem/tramitador/CLAUDE.md` y `subsystem/expedientes/CLAUDE.md` | sustituir `tramites/shared/<propósito>/` por `tramites/actos/` (código que invocan los `trigger*`), `tramites/operaciones/` (pegamento de bajo nivel) o `tramites/shared/` (modelo y paneles). Solo texto; el código de los subsistemas no cambia |

### Fase 6 — Skills (solo lo que quedaría falso)

Toda edición de un `SKILL.md` o `.md` auxiliar **MUST** seguir `/k-skill`; al acabar, `/skill-reviewer` sobre `k-tipo-expediente`.

**`k-tipo-expediente`** (el más afectado):

| Fichero | Cambio |
|---|---|
| `SKILL.md` | índice: nueva fila `actos.md` (actos, pasos del expediente y adaptador); §1.8 «Lo compartido entre tipos» pasa a describir `actos/` (sus familias y que el orden es del tipo), `operaciones/` y `shared/`; las frases «lógica común en `tramites/shared`» apuntan a `actos.md`; la `description` del frontmatter menciona los actos |
| `actos.md` (**nuevo**) | §1 reglas: las tres familias, el `trigger*` como receta, **MUST NOT** actos compuestos por anticipación, la regla del residuo técnico (una línea por paso); §2 catálogo con un ejemplo de llamada por método, `DocumentosExpediente` como «pasos» y `atenderResultadoDeLaTareaDeFirma` como adaptador; la lista blanca E6 (`subsystem.expedientes.db..`); «lo que queda fuera a propósito» (lo del tipo); una línea sobre `operaciones/` («no las llames desde el tipo; si falta un acto, créalo»); cómo crear un acto o un paso nuevo, empezando por decidir la familia; la señal de alarma |
| `phaseeventmanager.md` | §1: los `@Inject` son `RegistroActos`, `FirmaActos`, `DocumentosExpediente`…; «el `trigger*` delega en los actos y pasos de `actos.md` y solo añade lo propio del tipo y su `updateState`»; el ejemplo de `triggerResolver` usa actos |
| `acciones-evento.md` | reescribir el catálogo: cada acción nombra el acto o el paso, no la operación; se eliminan los **MUST** de «llamar a `notificarRegistro*` justo después de `createRegistro*`» y los `MetaFileHelper.createMetaFile` + `set*`; `createRegistroEntrada/Salida` directos dejan de documentarse para los tipos |
| `modelo.md` | quién fija `fechaHoraPdfJustificanteRegistroEntrada` y `fechaHoraPdf*Firmada`: `RegistroActos` y `FirmaActos`/`DocumentosExpediente`; ningún `set` a mano de `fechaHoraPdf<X>` |
| `code-util.md` | guarda común → `ControlAccesoActos` de `tramites/actos/` |
| `eventos-sistema.md` | el `uidEstado` lo pasa `TareaFirmaActos.atenderResultadoDeLaTareaDeFirma`; `ReferenciaEstadoExpediente` en `tramites/operaciones`, no la toca el tipo |
| `recetas/presentacion.md` | §1.1 «Dependencias» y §4-§6: código de ejemplo con actos y pasos; el bloque `firmar + actualizarFecha` se vuelve una línea; sin `descartarClaveCertificado` ni `try/finally`, y la explicación dice por qué basta con el acto |
| `recetas/presentacion-papel.md` | `documentosExpediente.recibirSolicitudEscaneada(exp)` y la explicación del `createdOn` se queda como motivo |
| `recetas/firma-usuario.md` | pasos 1-2 se funden en `firmaActos.firmarSolicitud(exp, CAMPO_FIRMA_SOLICITUD)`; §1.5 explica por qué basta con el acto (whitelist del motor, relectura del registro) y no pide limpiar la clave en `finally` ni en `triggerBack`; las rutas de `FirmaServidorRules.kt`, el panel y el controller siguen en `tramites/shared/firma` (no cambian) |
| `recetas/firma-tarea-firma.md` | `generarResolucion`, `ponerResolucionAFirmar`, `recogerResolucionFirmada`, `registrarSalidaResolucion`, `descartarResolucion`, `tomarResolucionFirmadaComoBorrador`, `atenderResultadoDeLaTareaDeFirma`; el orden de los pasos de `DocumentosExpediente` es el de la receta |
| `recetas/firma.md` | «fuente de verdad de las firmas de API» → `tramites/actos` |
| receta de la fase común de verificar | el `triggerVerificar` de ejemplo usa `verificacionActos.darPorCorrecta/pedirSubsanacion` |
| `tests.md` | fila E6 (fase 4) |

No cambian (siguen apuntando a `tramites/shared`, que conserva nombre y contenido de vistas): `recetas/tipo-nuevo.md`, `vistas.md`, `vistas-fases-comunes.md`, `vistas-personas.md`, `vistas-visor-pdf.md`, `documentos.md`, `validator.md`.
Ojo a dos trampas que el skill no debe enseñar: un `JpaRepository.of` admitido en el `trigger*` rompe E6, y un `set` a mano de `fechaHoraPdf<X>` en `modelo.md` se salta la puerta.

**`k-code-quality-*`**:

| Fichero | Cambio |
|---|---|
| `k-code-quality-disenyo/disenyo.md` | «sube a `tramites/actos/` si es una operación que invocan los `trigger*`, a `tramites/operaciones/` si es pegamento de bajo nivel para los actos, a `tramites/shared/<propósito>/` si es modelo o panel»; el ejemplo ✅ de `FirmaExpedienteHelper` y el `max` pasa a `PdfOperaciones.getFechaUltimaFirma`; el ❌ de `RegistroEntradaSalidaExpedienteHelper.estaEn` → `RegistroActos.estaEn` |
| `k-code-quality-estructura/metodos.md` | «en un acto de `tramites/actos`» |
| `k-code-quality-refactor/varias-clases.md` | mismas rutas; añadir a la lista de «nombre que no define función» que en `tramites/actos` y `tramites/operaciones` los sufijos `Actos` (actos), `Expediente` (pasos del expediente) y `Operaciones` son los permitidos y el patrón declarado |
| `k-code-quality-proyecto/proyecto.md` | nueva viñeta en «fronteras entre subsistemas»: un tipo de expediente solo llega a los subsistemas a través de `tramites/actos` (E6); las operaciones solo las llaman los actos |

**Plantillas SDD** (solo las líneas que hablan del código común de los `trigger*`; las de vistas y validadores no cambian):

| Fichero | Cambio |
|---|---|
| `sdd-designer/template-expediente/contexto-proyecto.md` | leer también `tramites/actos/CLAUDE.md`; describir `actos/` (actos y pasos del expediente, «no reinventar un acto ni crear actos compuestos por anticipación»), `operaciones/` y `shared/` |
| `sdd-designer/template-expediente/design-contract.md` (fila «Materializar») | `documentosExpediente.generarSolicitud/generarResolucion(...)` en vez de `MetaFileHelper.createMetaFile` + `set<Campo>` |
| `sdd-designer/template-free/contexto-proyecto.md`, `sdd-implementer/template-free/README.md`, `implementation.md`, `build-corrector.md`, `sdd-implementer/template-expediente/build-corrector.md`, `sdd-debug-with-test-e2e-desc/template-free/README.md` | donde dicen «el código común de dos tipos va a `tramites/shared`» → «va a un acto de `tramites/actos` (o a una operación de `tramites/operaciones` si es pegamento de bajo nivel)» |

### Fase 7 — Verificación final

1. `./run.sh` completo (build, tests, `cpdCheck`, `crapCheck`, `GenerateDocs`, `countLines`).
2. Suite E2E de los dos trámites: `npx playwright test src/test/e2e/tramites`.
   Cubre presentar con firma en servidor, papel, «Atrás», resolver y firmar secretario+director (anulación) y resolver con certificado del centro (justificación).
   **No** cubre subsanar ni el rechazo de firma: se prueban con un spec temporal basado en `t-008`, que se borra al acabar, y se comprueba en la BD la nota, el aviso de subsanación, los dos registros de entrada y las fechas.
   Ojo con ese spec: si falla, deja una solicitud abierta del alumno y bloquea la siguiente («Ya tiene una solicitud de anulación en curso»), y el reintento de Playwright crea otro expediente.
   AutoFirma necesita a una persona (`@manual`).
3. Manual, con un usuario que teclee la clave: presentar con firma en servidor con la pestaña de red abierta y comprobar que ni la respuesta del evento ni la relectura del registro traen `claveCertificado`.
4. `/developer-code-reviewer` sobre `tramites/actos/`, `tramites/operaciones/` y los tipos con `k-code-quality` y `k-secure-coding`; `/skill-reviewer` sobre `k-tipo-expediente`; a los dos se les pasan las decisiones de «Estado de la ejecución».
   Tras las correcciones se repiten `./run.sh` y la suite E2E, porque los revisores no ejecutan nada.
5. Comprobar con `ide_search_text` que no queda ningún `Helper` de trámites, ningún `setFechaHoraPdf` fuera de `tramites/actos/`, ningún `setFechaVerificacion` fuera de `VerificacionActos`, `descartarClaveCertificado` solo en `FirmaActos` (privado), `descartarResolucionFirmada` solo en `DocumentosExpediente` (privado), ningún import de `tramites.shared` en un `PhaseEventManagerImpl` y ningún import de `tramites.operaciones` fuera de `tramites/actos/`.
6. `git diff --stat` para confirmar que fuera de `src/main/java/com/educaflow/tramites/` solo cambiaron tests de `tiposexpedientes`, tests movidos de `src/test/.../tramites/`, los `.md` listados en las fases 5 y 6 y nada más.

## Orden de commits propuesto

Los commits los decide el usuario: sin que los pida, todo queda en el árbol de trabajo.
Si se hacen, las fases 1 a 3 solo admiten commits separados y en verde dejando los helpers delegando en las operaciones; sin commits intermedios esa etapa sobra y se hacen juntas.

1. Fase 1 — «Crear la capa de operaciones de los trámites (`tramites/operaciones`)».
2. Fase 2 — «Crear la capa de actos de los trámites (`tramites/actos`)».
3. Fase 3 — «Reescribir los PhaseEventManager con los actos».
4. Fase 4 — «Test E6: un tipo de expediente solo llega a los subsistemas por `tramites/actos`».
5. Fases 5-6 — «Documentar las capas de actos y operaciones en CLAUDE.md, agent_docs y skills».

## Riesgos y puntos abiertos

- **`atenderResultadoDeLaTareaDeFirma`**: su forma ya está cerrada (`requestData` fijo a `pdfResolucionFirmada`). Si un trámite futuro pone a firmar otro documento, se añade una sobrecarga con el nombre del campo; no se parametriza antes de tener el caso.
- **Actos disfrazados**: el riesgo de la capa `actos/` es poner nombre de negocio a lo que es un paso o un adaptador, o fundir pasos en un acto compuesto que el siguiente trámite no comparte. La regla está en el `CLAUDE.md` de la capa y en `actos.md`: nombre de paso para los pasos, adaptador declarado, y actos compuestos solo cuando `cpdCheck` señale la repetición.
- **`ControlAccesoActos` a instancia**: cambia la forma de llamar a las guardas en cuatro `PhaseEventManagerImpl` y en su test; es mecánico, pero hay que hacerlo en la fase 2 y no dejar a medias llamadas estáticas e inyectadas (`cpdCheck`/compilación lo delatan).
- **Operaciones de paso**: el riesgo de la capa `operaciones/` es llenarla de envoltorios de una sola llamada. La regla «solo si combina piezas o decide» va en su `CLAUDE.md` y en `k-code-quality-disenyo`; si en la fase 1 una operación queda en una línea, se borra y el acto llama al subsistema.
- **CRAP**: los `*Actos`, `DocumentosExpediente` y `*Operaciones` nuevos tienen que nacer con test; `crapCheck` falla si no.
- **Guice**: no hay ciclo. `firma/` ya inyectaba `TramitadorService`, y el motor obtiene los `PhaseEventManagerImpl` en tiempo de ejecución con `injector.getInstance`.
- **i18n**: los textos de `NotificacionActos` se mueven con la clase; el build regenera los CSV, no hay que tocarlos.
- **`fqcnCallBackData`** (CRITICAL): `TareaFirmaServiceImpl` guarda el FQCN de `ReferenciaEstadoExpediente` en la tarea y lo resuelve con `Class.forName`, así que moverla rompe las tareas **pendientes**.
  En la BD de desarrollo no hay ninguna; pre y pro están sin comprobar.
  Si las hay, antes de desplegar: `UPDATE firmas_tarea_firma SET fqcn_call_back_data = 'com.educaflow.tramites.operaciones.ReferenciaEstadoExpediente' WHERE fqcn_call_back_data = 'com.educaflow.tramites.shared.callback.ReferenciaEstadoExpediente';`
  El `fqcnFirmaNotifier` no cambia, porque los `PhaseEventManagerImpl` no se mueven.
- **Clave en la red**: los usuarios de demo tienen la contraseña guardada y no la escriben, así que la comprobación manual de la clave necesita un usuario que sí la teclee; sigue sin hacerse.
- **`ide_move_file`**: puede devolver éxito sin mover nada; comprobar en disco tras cada movimiento.
- **Paquetes de los tipos**: hoy están en `tramites/alumnos/…` y `tramites/profesores/…`; la lista blanca de E6 se expresa con el paquete base que da `TiposExpediente`, no con una ruta fija.

## Apéndice A — Texto de `tramites/actos/CLAUDE.md`

Va tal cual al principio de `tramites/actos/CLAUDE.md`, subiendo un nivel los títulos.

### Qué es la capa de Actos

Esta carpeta es la **única puerta** de un tipo de expediente a los subsistemas y a la mecánica de `ExpedienteResoluble`.
Los `PhaseEventManagerImpl`, los `InitialEventManagerImpl` y las `<Code>Util` se escriben con su **vocabulario cerrado**: un `trigger*` dice qué hace el trámite («el usuario presenta») y encadena piezas de aquí; nunca toca la mecánica a mano.

Detrás de la puerta hay **tres familias**, cada una con su criterio.
Lo que tienen en común es la puerta (E6) y que ninguna se puede hacer a medias desde un tipo; lo que las distingue es qué se les exige:

| Familia | Clases | Criterio | Nombre |
|---|---|---|---|
| **Actos** | `FirmaActos`, `RegistroActos`, `VerificacionActos`, `ControlAccesoActos`, `TareaFirmaActos` (salvo el adaptador) | acción que negocio reconoce, completa respecto a lo que negocio entiende por ella | de negocio: `firmarSolicitud`, `registrarEntradaSolicitud`, `pedirSubsanacion` |
| **Pasos del expediente** | `DocumentosExpediente` | cada paso deja coherente un invariante de `ExpedienteResoluble` (`pdf<X>` con su `fechaHoraPdf<X>`) y es la única forma de tocarlo | del expediente, no del dispositivo: `generarResolucion`, `descartarResolucion`, `recibirSolicitudEscaneada`, `tomarResolucionFirmadaComoBorrador`; **MUST NOT** aparecer `MetaFile`, `clone` ni un nombre de campo en el nombre |
| **Adaptadores** | `TareaFirmaActos.atenderResultadoDeLaTareaDeFirma` | convierte un callback de un subsistema en un evento del expediente; es la excepción declarada, no un acto más | técnico, y así se documenta |
| **Piezas internas** | `NotificacionActos` | métodos de paquete que solo usan las clases de aquí; un tipo no las ve | — |

Un **acto** es una acción en los términos del expediente: registrar, firmar, notificar, controlar el acceso, poner a firmar.
Un **paso** es una pieza de la mecánica que un trámite combina en el orden que necesite: el `trigger*` se lee como una **receta** de actos y pasos, y la receta vive en `k-tipo-expediente`, `recetas/`.
Un nombre de negocio para algo que no es un acto es un acto disfrazado: se le pone nombre de paso.

**El problema que resuelve.**
  Sin esta capa cada tipo repite a mano invariantes que solo están en la cabeza del autor y en los skills:
    «cada `pdfX` va con su `fechaHoraPdfX`» (al generar es `now()`, al firmar es la última firma del PDF, al escanear es el `createdOn`, al descartar las dos a `null`);
    «tras registrar siempre hay resguardo y aviso».
  Cada tipo importaría para ello `MetaFileHelper`, `MetaFileUtil`, `SecurityUtil`, `ModelServiceFactory`, `UserService`, `TramitadorService`…, y nada impediría hacerlo a medias.
  Con la capa, quien escribe un tipo nuevo descubre qué tiene que hacer abriendo esta carpeta, no recordando reglas.

ANTES (`triggerPresentar` de `entrada/`):

```java
try {
    firmaExpedienteHelper.firmarSolicitudEnServidorSiCorresponde(SecurityUtil.getUser().getDni(), expediente, CAMPO_FIRMA_SOLICITUD);
    firmaExpedienteHelper.actualizarFechaHoraPdfSolicitudFirmada(expediente);
    registroEntradaSalidaExpedienteHelper.registroEntradaSolicitudYNotificar(expediente, List.of(), eventContext);
    eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
} finally {
    expediente.setClaveCertificado(null);
}
```

DESPUÉS:

```java
firmaActos.firmarSolicitud(expediente, CAMPO_FIRMA_SOLICITUD);
registroActos.registrarEntradaSolicitud(expediente, List.of(), eventContext);
eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
```

La clave la borra `firmarSolicitud`; el motor no la deja entrar en otro evento ni la devuelve al cliente.

#### Las tres propiedades de un acto o de un paso

1. **Completo respecto a su invariante.**
  Un acto hace todo lo que el negocio entiende por esa acción: `firmarSolicitud` firma, fecha y borra la clave; `registrarEntradaSolicitud` asienta, guarda resguardo y fecha, avisa y da por atendida la subsanación.
  Un paso deja coherente su invariante: `generarResolucion` pone el PDF **y** su fecha.
  La completitud se exige a cada **invariante**, no a cada línea del `trigger*`: que `triggerFirmar` encadene tres llamadas (recoger, registrar, descartar) es correcto si cada una es completa respecto a lo suyo.
2. **Neutro.**
  Recibe un `Expediente` o un `ExpedienteResoluble`, nunca un tipo concreto ni un campo que solo tenga un tipo.
3. **Única puerta.**
  Es la única manera de llegar a su efecto desde un tipo; lo verifica el test E6 (`tiposexpedientes/phaseeventmanager/UnicaPuertaActosTest`) con la lista blanca de imports de más abajo.

#### Qué se cierra y qué se deja libre

Los trámites son diversos: la capa fija los invariantes y deja el **orden** al tipo, porque el orden es justo lo que cambia entre trámites.

| Se cierra aquí (única puerta) | Se deja libre en el `trigger*` |
|---|---|
| Cada `pdf<X>` con su fecha: solo `DocumentosExpediente` toca esas parejas | En qué evento se genera, se descarta o se pasa al siguiente firmante |
| Firmar = firmar + fechar + borrar la clave | Qué se firma y con qué campo |
| Registrar = asentar + resguardo + aviso | Qué anexos van y en qué evento |
| Poner a firmar = resolver el cargo + crear la tarea con su referencia | Cuántos firmantes y en qué orden |

**Actos compuestos solo por repetición demostrada.**
  **MUST NOT** crearse un acto que encadene otros actos y pasos (`emitirResolucionFirmada` = recoger + registrar + descartar) por anticipación: fijaría una secuencia que el siguiente trámite no comparte.
  Se extrae cuando dos tipos repiten literalmente la misma secuencia y `cpdCheck` la señala, con el nombre de negocio de esa secuencia.

#### Actos frente a operaciones

```
tramites/<tipo>/<vN>/   →   tramites/actos/   →   tramites/operaciones/   →   subsystem/*   →   base
```

| | `actos/` | `operaciones/` |
|---|---|---|
| Vocabulario | del expediente: solicitud, resolución, solicitante, subsanación, firmante, cargo | del dispositivo: `MetaFile`, `DocumentoPdf`, `CampoFirma`, `SituacionFirma`, `Notificacion`, `TareaFirma`, `uidEstado` |
| Quién la usa | solo los tipos | solo los actos |
| Qué importa | `operaciones/`, el motor, y subsistemas o `base` cuando la llamada es directa | subsistemas, `base`, motor; **nunca** `actos/` ni un tipo |

Una operación existe **solo si combina dos o más piezas o toma una decisión técnica** (consultar la situación de firma *y* firmar *y* crear el `MetaFile`; leer las firmas *y* quedarse con la última).
Si el acto solo hace una llamada (`eventContext.createRegistroEntrada`, `userService.getByCentroAndCargo`, `MetaFileHelper.createMetaFile`), la hace él: **MUST NOT** crearse una operación de paso.

#### Residuo técnico de un `trigger*`: dónde va

Antes de envolver en un acto una línea que no es de negocio, por este orden:

1. **¿Es un invariante del transporte o del motor** (qué entra, qué sale, qué se persiste)?
  Lo garantiza el motor (whitelist del validador, `transient`, relectura del registro); el `trigger*` **MUST NOT** repetirlo.
  Ejemplo: `claveCertificado`.
2. **¿Es la limpieza de un dato que consume un acto?**
  La hace ese acto en su `finally`; **MUST NOT** existir un acto aparte solo para limpiar.
3. **¿Es el mismo bloque sobre campos de `ExpedienteResoluble` en más de un tipo?**
  Es un acto que falta.
  Ejemplo: `VerificacionActos`.
4. **Lo que de verdad queda** se declara en «Qué queda fuera a propósito» con su motivo y **MUST NOT** envolverse con nombre de negocio.

Señal de alarma: un **acto** cuyo nombre nadie de negocio reconoce es que se han saltado los pasos 1-2, o que es un paso del expediente con nombre equivocado (va a `DocumentosExpediente`, con nombre de paso).

#### Qué queda fuera a propósito

Es del tipo y no se envuelve:
  `eventContext.updateState(States…)` y `ExpedienteUtil.getState(original)`: solo el tipo puede nombrar sus estados, así que **ningún acto llama a `updateState`**;
  `Preconditions.checkState(...)` de modo único (papel/telemático);
  la limpieza de campos propios del tipo (`setMotivoRechazo(null)`…);
  `getDocumentoPdf(TipoDocumentoPdf.X)`: el PDF es del tipo, el acto recibe el `DocumentoPdf` ya generado;
  las constantes `CAMPO_FIRMA_*`, el asunto de la tarea de firma y la clase del notifier.

#### Cómo se reconoce que falta un acto

Si al escribir un `trigger*` el tipo necesita importar algo que E6 prohíbe, es que falta un acto: se crea aquí, con su test, y el tipo lo llama.
**No se salta la puerta**: ni se importa la operación desde el tipo, ni se copia la mecánica en el `trigger*`.

## Apéndice opcional — `tramites/shared` → `tramites/comun`

Fuera del plan porque toca EFBT (otro repositorio). Si algún día se hace:

1. **EFBT** (`../EducaFlowBuildTools`): `TramitesLayout.getSharedPath()` resuelve `"comun"` en vez de `"shared"`; Javadoc y mensajes de error de `PanelFinder` y `ViewFileFinder`; `mvn install`.
   El mecanismo de `TipoDocumentoPdf` compartidos (`shared/documentospdf/`, `documentos.md` §46) sale de `getSharedPath()`, así que se mueve con él.
2. Mover `src/main/java/com/educaflow/tramites/shared/` → `comun/` (con `ide_move_file`) y `src/test/java/com/educaflow/tramites/shared/firma/{ClaveCertificadoValidaTest,IfSituacionFirmaTest}.kt` a `…/tramites/comun/firma/`.
3. Referencias con el nombre de paquete en texto, que el IDE no cambia: `<call class="com.educaflow.tramites.shared.firma.FirmaClienteController" …>` en los dos `entrada/views.xml`; comentarios en los dos `v1/views.xml` y en `subsystem/expedientes/controller/ExpedienteController.java:19`; imports Kotlin de `ClaveCertificadoValida`/`ifSituacionFirma` en los dos `entrada/StateEventValidatorImpl.kt` (verificar); todas las rutas `tramites/shared` de los skills listados como «no cambian» en la fase 6; la regla de E6 para `tramites.shared..`.
4. `./run.sh` entero: el preprocesado de vistas es lo que más depende de la ruta.
