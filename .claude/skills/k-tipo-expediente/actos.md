# Los actos — el vocabulario cerrado de los `trigger*`

Un `trigger*` dice qué hace el trámite («el usuario presenta») y los **actos** de `src/main/java/com/educaflow/tramites/actos/` hacen la mecánica de `ExpedienteResoluble`: registrar, firmar, notificar, tratar los documentos, controlar el acceso, poner a firmar.
- Fuente de verdad del contrato, de las firmas y de cómo se escribe un acto: `tramites/actos/CLAUDE.md` y las clases `*Actos` (léelos en tiempo real); este fichero solo dice cómo se usan desde un tipo.
- Ejemplos con el trámite inventado `MiTramite` (`SKILL.md`); reales: el `PhaseEventManagerImpl` de cualquier fase bajo `src/main/java/com/educaflow/tramites/`.

## Índice

§1 Reglas · §2 Catálogo · §3 Lo que queda en el tipo · §4 Lista blanca de imports (E6) · §5 `tramites/operaciones` · §6 Si falta un acto · §7 Residuo técnico de un `trigger*`.

## 1. Reglas

- **MUST** cubrir con una pieza del catálogo (§2) toda acción sobre el expediente que exista en él.
- Detrás de la puerta hay tres familias (`tramites/actos/CLAUDE.md` §«Qué es la capa de Actos»): **actos** (`*Actos`: acción que negocio reconoce), **pasos del expediente** (`DocumentosExpediente`: cada paso deja coherente una pareja `pdf<X>`/`fechaHoraPdf<X>`) y el **adaptador** del callback de firma.
  El `trigger*` encadena actos y pasos como una **receta** (`recetas/`), en el orden que su trámite necesite: el orden es del tipo, los invariantes son de la capa.
- Son clases concretas: **MUST** inyectarse con `@Inject` de campo (`phaseeventmanager.md` §1), solo las que usa la fase.
- Toda pieza es **completa respecto a su invariante** (`firmarSolicitud` firma, fecha y borra la clave; `generarResolucion` pone el PDF y su fecha), **neutra** (recibe `Expediente`/`ExpedienteResoluble`, nunca el tipo concreto) y **única puerta** (E6, §4).
- **Ninguna llama a `updateState`**: el destino es del tipo (§3).
- **MUST NOT** copiar la mecánica de un acto o un paso al tipo: CPD rompe el build.
- **MUST NOT** crear un acto que encadene otros actos y pasos por anticipación: solo cuando dos tipos repiten literalmente la misma secuencia y `cpdCheck` la señala.

## 2. Catálogo

Todos reciben el expediente (`exp` en los ejemplos), salvo `atenderResultadoDeLaTareaDeFirma`, que recibe la `tareaFirma`; `ExpedienteResoluble` salvo que se indique.

### `DocumentosExpediente` — pasos sobre las parejas `pdf<X>` / `fechaHoraPdf<X>`

No son actos de negocio: son la única forma de tocar esas parejas, y el tipo los encadena en el orden de su trámite.

| Llamada | Hace |
|---|---|
| `documentosExpediente.generarSolicitud(exp, solicitudPdf)` | `pdfSolicitud` + `fechaHoraPdfSolicitud` = ahora |
| `documentosExpediente.generarSolicitudConJustificante(exp, solicitudPdf, justificante)` | igual, con el justificante (imagen o PDF) detrás de la solicitud |
| `documentosExpediente.recibirSolicitudEscaneada(exp)` | papel: `fechaHoraPdfSolicitudFirmada` = `createdOn` del escaneado (`recetas/presentacion-papel.md`) |
| `documentosExpediente.descartarSolicitudFirmada(exp)` | `pdfSolicitudFirmada` y su fecha a `null` |
| `documentosExpediente.generarResolucion(exp, resolucionPdf)` | `pdfResolucion` + `fechaHoraPdfResolucion` = ahora |
| `documentosExpediente.descartarResolucion(exp)` | `pdfResolucion` y su fecha a `null` |
| `documentosExpediente.recogerResolucionFirmada(exp)` | en `triggerFirmar`: clona el documento que llegó de la tarea de firma a `pdfResolucionFirmada` y lo fecha con su última firma (`recetas/firma-tarea-firma.md` §3.4) |
| `documentosExpediente.tomarResolucionFirmadaComoBorrador(exp)` | la resolución firmada pasa a `pdfResolucion` para el siguiente firmante; descarta la firmada |

### `FirmaActos` — firmar con el certificado del usuario o del centro

| Llamada | Hace |
|---|---|
| `firmaActos.firmarSolicitud(exp, CAMPO_FIRMA_SOLICITUD)` | firma `pdfSolicitud` en servidor si corresponde, fecha con la última firma y borra la `claveCertificado` (`recetas/firma-usuario.md`) |
| `firmaActos.firmarResolucionConCertificadoDelCargo(exp, resolucionPdf, CargoCodigo.DIRECTOR, CAMPO_FIRMA_RESOLUCION)` | firma con el certificado del cargo en el centro; deja `pdfResolucionFirmada` y su fecha (`recetas/firma.md` §2) |

### `TareaFirmaActos` — poner un documento a la firma de otro (`recetas/firma-tarea-firma.md`)

| Llamada | Hace |
|---|---|
| `tareaFirmaActos.exigeCargoCubierto(exp, CargoCodigo.DIRECTOR)` | falla si no hay exactamente un usuario con el cargo en el centro (error de configuración); `Expediente` |
| `tareaFirmaActos.ponerResolucionAFirmar(exp, cargo, campoFirma, asunto, notifier)` | crea la `TareaFirma` de `pdfResolucion` para el usuario del cargo |
| `tareaFirmaActos.atenderResultadoDeLaTareaDeFirma(tareaFirma, callBackData, repository, EVENTO_FIRMAR, EVENTO_RECHAZAR_FIRMA)` | **adaptador**, no acto: el cuerpo entero del `notify`; dispara el evento de sistema con el `uidEstado` y anota el rechazo (`eventos-sistema.md`) |

### `RegistroActos` — el registro de entrada y de salida

| Llamada | Hace |
|---|---|
| `registroActos.registrarEntradaSolicitud(exp, anexos, eventContext)` | lo de `recetas/presentacion.md` §1.1 (la solicitud de `ENTRADA`: `recetas/presentacion.md` §5.3) |
| `registroActos.registrarSalidaResolucion(exp, anexos, eventContext)` | asienta `pdfResolucionFirmada` (con los anexos), guarda el **documento registrado** en `pdfResolucionFirmadaRegistroSalida` con la fecha del asiento y avisa al solicitante (documento por correo y número por SMS); la fecha de la firma ya la puso el acto que dejó la resolución firmada (`firmarResolucionConCertificadoDelCargo` o `recogerResolucionFirmada`, `recetas/firma.md`) |

### `VerificacionActos` — el resultado de la verificación (`recetas/presentacion.md` §6.3)

| Llamada | Hace |
|---|---|
| `verificacionActos.darPorCorrecta(exp)` | `fechaVerificacion` = hoy y borra `textoSubsanacion` |
| `verificacionActos.pedirSubsanacion(exp)` | `fechaVerificacion` = hoy y avisa a `personaSolicitante` por correo y SMS con el `textoSubsanacion` |

Los avisos no se llaman aparte: van dentro de `RegistroActos` y `VerificacionActos` (`NotificacionActos` es de paquete).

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
- el dominio: `com.educaflow.subsystem.expedientes.db..` (entidades, enumerados y repositorios), `ExpedienteNotasUtil` y las entidades y enumerados de `com.educaflow.subsystem.common.db..` (`Centro`, `Persona`, `CargoCodigo`…);
- `TareaFirmaNotifier` y `TareaFirma` de `subsystem.firmas`;
- tipos valor y utilidades puras: `DocumentoPdf`, `MetaFile`, `BusinessException`, `Convert`, `I18n`, `TextUtil`, `DniUtil`;
- Guice, slf4j, Guava `Preconditions`, `java.*`.

La `<Code>Util` admite la misma lista más `JpaRepository` y `Query` de `com.axelor.db`.

- ❌ INCORRECTO: importar `MetaFileHelper`, `SecurityUtil`, `ModelServiceFactory`, `CampoFirma`, `TramitadorService` o cualquier `*Service` de un subsistema en un `trigger*` (falla E6: falta un acto, §6)
- ❌ INCORRECTO: llamar a `eventContext.createRegistroEntrada` o `createRegistroSalida` desde un `trigger*` (falla E6: es de `RegistroActos`)
- ❌ INCORRECTO: importar `tramites.shared.*` (`shared` es modelo, paneles y Java de vistas) o `tramites.operaciones.*` (§5)

## 5. `tramites/operaciones`

El pegamento de bajo nivel de los actos: combina piezas de varios subsistemas o toma una decisión técnica (clases: `tramites/operaciones/` y su `CLAUDE.md`, léelos en tiempo real).
**MUST NOT** llamarse ni importarse desde un tipo: solo lo usan los actos (si falta una capacidad: §6).

## 6. Si falta un acto

Si al escribir un `trigger*` necesitas importar algo que E6 prohíbe, falta un acto.
**MUST NOT** saltarse la puerta (importar la operación, copiar la mecánica en el trigger).

1. Decide la familia (§1): si negocio reconoce la acción es un acto (`*Actos`); si mantiene una pareja `pdf<X>`/`fechaHoraPdf<X>` es un paso de `DocumentosExpediente`, con nombre de paso (❌ un nombre de negocio para media acción).
2. Créalo en `tramites/actos/` siguiendo `tramites/actos/CLAUDE.md` §«Cómo se escribe un acto o un paso» (`@Inject` de campo, con su test: `crapCheck` falla si no).
3. Hazlo neutro (§1): recibe `Expediente`/`ExpedienteResoluble`, nunca un campo que solo tenga un tipo.
4. Llámalo desde el `trigger*` y añade su fila a §2.

## 7. Residuo técnico de un `trigger*`

Antes de envolver en un acto una línea que no es de negocio, por este orden (detalle: `tramites/actos/CLAUDE.md`):

1. Invariante del transporte o del motor (qué entra, qué sale, qué se persiste): lo garantiza el motor y el `trigger*` **MUST NOT** repetirlo (`claveCertificado`).
2. Limpieza de un dato que consume un acto: la hace ese acto en su `finally`, **MUST NOT** haber un acto aparte.
3. El mismo bloque sobre campos de `ExpedienteResoluble` en más de un tipo: falta un acto (`VerificacionActos`).
4. Lo que queda va a §3 con su motivo: **MUST NOT** envolverse con nombre de negocio.

Señal de alarma: un acto cuyo nombre nadie de negocio reconoce es un paso del expediente con nombre equivocado, o residuo de los pasos 1-2.
