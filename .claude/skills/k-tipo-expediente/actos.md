# Los actos — el vocabulario cerrado de los `trigger*`

Un `trigger*` dice qué hace el trámite («el usuario presenta») y los **actos** de `src/main/java/com/educaflow/tramites/actos/` hacen la mecánica de `ExpedienteResoluble`: registrar, firmar, notificar, tratar los documentos, controlar el acceso, poner a firmar.
Fuente de verdad del contrato, de las firmas y de cómo se escribe un acto: `tramites/actos/CLAUDE.md` y las clases `*Actos` (léelos en tiempo real); este fichero solo dice cómo se usan desde un tipo.
Ejemplos con el trámite inventado `MiTramite` (`SKILL.md`); reales: el `PhaseEventManagerImpl` de cualquier fase bajo `src/main/java/com/educaflow/tramites/`.

## Índice

§1 Reglas · §2 Catálogo · §3 Lo que queda en el tipo · §4 Lista blanca de imports (E6) · §5 `tramites/operaciones` · §6 Si falta un acto.

## 1. Reglas

- **MUST** cubrir con un acto toda acción sobre el expediente que exista en el catálogo (§2): el `trigger*` no repite su mecánica.
- Los actos son clases concretas: **MUST** inyectarse con `@Inject` de campo (`phaseeventmanager.md` §1), solo los que usa la fase.
- Un acto es **completo** (hace todo lo que el negocio entiende por la acción: `firmarSolicitud` firma, fecha y borra la clave), **neutro** (recibe `Expediente`/`ExpedienteResoluble`, nunca el tipo concreto) y **única puerta** (E6, §4).
- **Ningún acto llama a `updateState`**: el destino es del tipo (§3).
- **MUST NOT** copiar la mecánica de un acto al tipo: CPD rompe el build.

## 2. Catálogo

Todos reciben el expediente (`exp` en los ejemplos); `ExpedienteResoluble` salvo que se indique.

### `DocumentosActos` — las parejas `pdf<X>` / `fechaHoraPdf<X>`

| Llamada | Hace |
|---|---|
| `documentosActos.generarSolicitud(exp, solicitudPdf)` | `pdfSolicitud` + `fechaHoraPdfSolicitud` = ahora |
| `documentosActos.generarSolicitudConJustificante(exp, solicitudPdf, justificante)` | igual, con el justificante (imagen o PDF) detrás de la solicitud |
| `documentosActos.fecharSolicitudEscaneada(exp)` | papel: `fechaHoraPdfSolicitudFirmada` = `createdOn` del escaneado (`recetas/presentacion-papel.md`) |
| `documentosActos.descartarSolicitudFirmada(exp)` | `pdfSolicitudFirmada` y su fecha a `null` |
| `documentosActos.generarResolucion(exp, resolucionPdf)` | `pdfResolucion` + `fechaHoraPdfResolucion` = ahora |
| `documentosActos.descartarResolucion(exp)` / `descartarResolucionFirmada(exp)` | el PDF y su fecha a `null` |
| `documentosActos.pasarResolucionFirmadaASiguienteFirmante(exp)` | la resolución firmada pasa a `pdfResolucion` para el siguiente firmante; descarta la firmada |

### `FirmaActos` — firmar con el certificado del usuario o del centro

| Llamada | Hace |
|---|---|
| `firmaActos.firmarSolicitud(exp, CAMPO_FIRMA_SOLICITUD)` | firma `pdfSolicitud` en servidor si corresponde, fecha con la última firma y borra la `claveCertificado` (`recetas/firma-usuario.md`) |
| `firmaActos.firmarResolucionConCertificadoDelCargo(exp, resolucionPdf, CargoCodigo.DIRECTOR, CAMPO_FIRMA_RESOLUCION)` | firma con el certificado del cargo en el centro; deja `pdfResolucionFirmada` y su fecha (`recetas/firma.md` §2) |
| `firmaActos.descartarClaveCertificado(exp)` | `claveCertificado` a `null`: en el `finally` del `trigger*` que firma y en `triggerBack` |
| `firmaActos.fecharResolucionFirmada(exp)` | fecha con la última firma del PDF |

### `TareaFirmaActos` — poner un documento a la firma de otro (`recetas/firma-tarea-firma.md`)

| Llamada | Hace |
|---|---|
| `tareaFirmaActos.exigeCargoCubierto(exp, CargoCodigo.DIRECTOR)` | falla si nadie ostenta el cargo en el centro (error de configuración); `Expediente` |
| `tareaFirmaActos.ponerResolucionAFirmar(exp, cargo, campoFirma, asunto, notifier)` | crea la `TareaFirma` de `pdfResolucion` para el usuario del cargo |
| `tareaFirmaActos.recogerResolucionFirmada(exp)` | en `triggerFirmar`: clona el documento que llegó de la tarea y lo fecha |
| `tareaFirmaActos.atenderResultadoDeLaTareaDeFirma(tareaFirma, callBackData, repository, EVENTO_FIRMAR, EVENTO_RECHAZAR_FIRMA)` | el cuerpo entero del `notify`: dispara el evento de sistema con el `uidEstado` y anota el rechazo (`eventos-sistema.md`) |

### `RegistroActos` — el registro de entrada y de salida

| Llamada | Hace |
|---|---|
| `registroActos.registrarEntradaSolicitud(exp, anexos, eventContext)` | lo de `recetas/presentacion.md` §1.1 (la solicitud de `ENTRADA`: §5.3) |
| `registroActos.registrarSalidaResolucion(exp, anexos, eventContext)` | asienta `pdfResolucionFirmada` (con los anexos), guarda el **documento registrado** en `pdfResolucionFirmadaRegistroSalida` con la fecha del asiento y avisa al solicitante (documento por correo y número por SMS); la fecha de la firma ya la puso el acto que dejó la resolución firmada (`firmarResolucionConCertificadoDelCargo` o `recogerResolucionFirmada`, `recetas/firma.md`) |

### `NotificacionActos`

| Llamada | Hace |
|---|---|
| `notificacionActos.notificarSubsanacion(exp, exp.getTextoSubsanacion())` | avisa a `personaSolicitante` por correo y SMS (`recetas/presentacion.md` §6.3); `Expediente` |

El aviso de un registro no se llama aparte: va dentro de `RegistroActos`.

### `ControlAccesoActos` — las guardas (`code-util.md`)

Todas reciben `Expediente` y el mensaje, y lanzan `BusinessException`.

| Llamada | Falla si |
|---|---|
| `controlAccesoActos.exigeSerElCreador(exp, "Solo puede modificar sus propias solicitudes")` | el usuario autenticado no es el `usuarioRegistrador` |
| `controlAccesoActos.exigePertenecerAlCentroDelExpediente(exp, "Solo puede verificar solicitudes de su propio centro")` | el usuario no tiene el centro del expediente |
| `controlAccesoActos.exigeOstentarElPerfilDelEstado(exp, "Solo la secretaría del centro puede verificar esta solicitud")` | el usuario no ostenta el perfil del estado (sin la exención del administrador) |

## 3. Lo que queda en el tipo

No se envuelve en un acto porque solo el tipo lo sabe:

- `eventContext.updateState(States…)` y `ExpedienteUtil.getState(original)`.
- `Preconditions.checkState(...)` de modo único (papel o telemático).
- La limpieza de campos propios (`expediente.setMotivoRechazo(null)`).
- `expediente.getDocumentoPdf(TipoDocumentoPdf.X)`: el PDF es del tipo, el acto recibe el `DocumentoPdf` ya generado.
- Las constantes `CAMPO_FIRMA_*` (el hueco de `documentospdf/`), el asunto de la tarea de firma y la clase del notifier.

## 4. Lista blanca de imports (test E6)

`InitialEventManagerImpl` y `PhaseEventManagerImpl` solo importan (lista completa y prohibidos: `tramites/actos/CLAUDE.md` §«Lista blanca de imports de un tipo»; qué exige el test: `tests.md` E6):

- el paquete base del propio tipo (`States`, `<Code>Util`);
- `com.educaflow.tramites.actos..`;
- el motor, `com.educaflow.subsystem.tramitador.tramitacion..` (no `TramitadorService`);
- el dominio: `com.educaflow.subsystem.expedientes..` y las entidades y enumerados de `com.educaflow.subsystem.common.db..` (`Centro`, `Persona`, `CargoCodigo`…);
- `TareaFirmaNotifier` y `TareaFirma` de `subsystem.firmas`;
- tipos valor y utilidades puras: `DocumentoPdf`, `MetaFile`, `BusinessException`, `Convert`, `I18n`, `TextUtil`, `DniUtil`;
- Guice, slf4j, Guava `Preconditions`, `java.*`.

La `<Code>Util` admite la misma lista más `JpaRepository` y `Query` de `com.axelor.db`.

- ❌ INCORRECTO: importar `MetaFileHelper`, `SecurityUtil`, `ModelServiceFactory`, `CampoFirma`, `TramitadorService` o cualquier `*Service` de un subsistema en un `trigger*` (falla E6: falta un acto, §6)
- ❌ INCORRECTO: importar `tramites.shared.*` (los helpers de `shared` ya no existen; `shared` es modelo, paneles y Java de vistas) o `tramites.operaciones.*` (§5)

## 5. `tramites/operaciones`

El pegamento de bajo nivel de los actos (combinar piezas de varios subsistemas o tomar una decisión técnica: `PdfOperaciones`, `FirmaServidorOperaciones`, `NotificacionOperaciones`, `CallbackTareaFirmaOperaciones`, `ReferenciaEstadoExpediente`).
**MUST NOT** llamarse ni importarse desde un tipo: solo lo usan los actos (si falta una capacidad: §6).

## 6. Si falta un acto

Si al escribir un `trigger*` necesitas importar algo que E6 prohíbe, falta un acto.
**MUST NOT** saltarse la puerta (importar la operación, copiar la mecánica en el trigger).

1. Créalo en `tramites/actos/` siguiendo `tramites/actos/CLAUDE.md` §«Cómo se escribe un acto» (clase `*Actos`, `@Inject` de campo, con su test: `crapCheck` falla si no).
2. Hazlo neutro (§1): recibe `Expediente`/`ExpedienteResoluble`, nunca un campo que solo tenga un tipo.
3. Llámalo desde el `trigger*` y añade su fila a §2.
