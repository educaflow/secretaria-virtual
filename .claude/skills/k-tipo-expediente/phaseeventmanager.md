# El `PhaseEventManager` y el `InitialEventManager` — la lógica del tipo en Java

Clases Java que deciden qué pasa en cada evento y a qué estado se transita.
Esqueletos → `SKILL.md` §3.1 (`CreateFilesTask`; compilar no los genera).
Ejemplos con el trámite inventado `MiTramite` (`SKILL.md`); uno real: el `PhaseEventManagerImpl.java` de cualquier fase bajo `src/main/java/com/educaflow/tramites/`.

- Un `PhaseEventManagerImpl` por fase, en `<vN>/<fase en minúsculas>/`, con **solo** los estados de su fase y los eventos que salen de ellos → `SKILL.md` §1.4.
- Un único `InitialEventManagerImpl` por tipo, en la raíz de la versión: el alta (§2.1).
- Qué hace el motor antes y después de llamar a estos métodos → `SKILL.md` §1.6.

## 1. Anatomía

```java
package com.educaflow.tramites.mi_tramite.v1.resolucion;

import com.educaflow.tramites.mi_tramite.v1.States;

public class PhaseEventManagerImpl extends PhaseEventManager<MiTramiteV1> {

    private final MiTramiteV1Repository repository;
    protected final Logger log = LoggerFactory.getLogger(getClass());

    @Inject
    AlmacenClaveResolver almacenClaveResolver;      // firma con el certificado del centro (§6.4)
    @Inject
    private ModelServiceFactory modelServiceFactory; // servicios de otros subsistemas (§6.6)
    // en las fases comunes: @Inject RegistroEntradaSalidaHelper registroEntradaSalidaHelper; / @Inject FirmaExpedienteHelper firmaExpedienteHelper; / @Inject NotificacionesExpedienteHelper notificacionesExpedienteHelper;

    @Inject
    public PhaseEventManagerImpl(MiTramiteV1Repository repository) {
        super(MiTramiteV1.class);
        this.repository = repository;
    }
    // ... triggers y onEnters
}
```

- Inyección Guice normal: repositorio por constructor, `@Inject` de campo para lo demás (`k-guice` si la construcción no es trivial).
- El repositorio de su entidad y el `log` van **siempre**, aunque no se usen: **MUST NOT** quitarlos al limpiar.
- El trámite es dueño de las entidades de su `domains.xml`: puede usar su repositorio y `JpaRepository.of(...)` sobre ellas.
  **MUST NOT** usar el repositorio ni `JpaRepository.of(...)` de una entidad de otro trámite o de un sistema/subsistema: esos datos se piden al servicio del dueño (§6.6; reglas C26 y C27 de `agent_docs/architecture-rules.md`).
  - ✅ CORRECTO: `JpaRepository.of(MiTramiteV1.class)`
  - ✅ CORRECTO: `(RegistroEntradaService) modelServiceFactory.resolve(RegistroEntrada.class)`
  - ❌ INCORRECTO: `@Inject RegistroEntradaRepository registroEntradaRepository;` (se salta los servicios del subsistema dueño)
- Un estado se nombra `States.<Fase>.<ESTADO>` → `SKILL.md` §2.2, y se compara con `==`. `States` lleva **todas** las fases: un `updateState` que cruza de fase se escribe igual que uno que no.

## 2. Los métodos (convención de nombres)

| Método | Cuándo se invoca | Firma exacta |
|---|---|---|
| `trigger<EventoEnUpperCamel>` | Al disparar el evento (de usuario o de sistema, §5.1) | `@WhenEvent public void trigger<Evento>(<Entidad> expediente, <Entidad> original, EventContext eventContext) throws BusinessException` |
| `onEnter<EstadoEnUpperCamel>` | Al **entrar** en el estado (tras el `trigger*`) | `@OnEnterState public void onEnter<Estado>(<Entidad> expediente, EventContext eventContext)` |

- `<Estado>` lleva solo el nombre dentro de su fase (`ENTRADA_DATOS` → `onEnterEntradaDatos`) → `SKILL.md` §1.5.
- `expediente` trae los datos del formulario copiados y validados; `original` es el expediente **antes** de copiarlos (desde qué estado se dispara, §5; comparar).
- Los `onEnter<Estado>` pueden quedarse vacíos, pero **MUST** existir todos los de la fase.
- **MUST NOT** declarar un `triggerInitialEvent` en un `PhaseEventManagerImpl`: no lo llama nadie (test E5).

### 2.1 El alta: `InitialEventManagerImpl`, uno por tipo

```java
package com.educaflow.tramites.mi_tramite.v1;

public class InitialEventManagerImpl implements InitialEventManager<MiTramiteV1> {

    @Override
    public void triggerInitialEvent(InitialEventContext<MiTramiteV1> initialEventContext) throws BusinessException {
        MiTramiteV1 expediente = initialEventContext.getExpediente();
        // ... valores iniciales de los campos propios del tipo
        // Fases comunes: en papel se empieza adjuntando la solicitud escaneada y después se copian sus datos
        if (Boolean.TRUE.equals(expediente.getPresentadoEnPapel())) {
            initialEventContext.updateState(States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO);
        } else {
            initialEventContext.updateState(States.Entrada.ENTRADA_DATOS);
        }
    }
}
```

- Parámetro de tipo de `implements InitialEventManager<…>` = la entidad del tipo (test M1) → `modelo.md` §1. **MUST NOT** implementarla en crudo.
- El motor ya ha rellenado los campos del alta (`modelo.md` §2); `initialEventContext.getContextoTramitacion()` da el trámite, el centro y el perfil con que se crea.
- **CRITICAL**: **MUST** fijar el estado inicial con `initialEventContext.updateState(...)`: el XML no declara estado inicial y, si no se fija, el alta revienta sin que ningún test lo detecte.
- El estado inicial depende de `presentadoEnPapel` → `perfiles.md` §3.
- Inicializa aquí los campos propios del tipo que no dependen de lo que teclee el usuario (curso, datos del centro…).
- **MUST NOT** crear ni reasignar `personaSolicitante` ni `personaInteresada`: las decide el alta (`modelo.md` §2.1).
- El `onEnter<Estado>` del estado inicial se ejecuta justo después, en el `PhaseEventManagerImpl` de su fase.
- ❌ INCORRECTO: `initialEventContext.updateState(States.Entrada.ENTRADA_DATOS)` a secas (un expediente en papel nacería sin su escaneado)
- ❌ INCORRECTO: un `triggerInitialEvent` con el cuerpo vacío (el alta falla en runtime)

### 2.2 En cada `trigger<Evento>`

1. Las **guardas** que lanzan `BusinessException`, antes de crear nada → `SKILL.md` §1.6.
2. La lógica de negocio.
3. **La decisión del estado destino**, `eventContext.updateState(States.<Fase>.<ESTADO>)`, que puede depender de los datos (§5) y estar en **otra fase**.

Qué sale a `<Code>Util` y qué queda inline → `SKILL.md` §1.7.

- **Quién puede disparar el evento**, más allá del perfil del estado (es el creador, pertenece al centro del expediente…): una función `exige<Condicion>(expediente, mensaje)` que lanza `BusinessException(I18n.get(mensaje))`, en la primera línea del `trigger*`, con un mensaje propio de cada evento.
- **Limpiar campos que dejan de tener sentido** al cambiar de rama (el motivo de rechazo al aceptar, el texto de subsanación al presentar de nuevo): en el `trigger*` del evento, no en la vista. Si varios eventos limpian lo mismo, una mutación de `<Code>Util`.
- Lo que hacen igual todos los tipos en las fases comunes ya está en `RegistroEntradaSalidaHelper`, `FirmaExpedienteHelper` y `NotificacionesExpedienteHelper` (`recetas/presentacion.md`): el `trigger*` de una fase común delega en ellos y solo añade lo propio del tipo y su `updateState` → `SKILL.md` §1.2.

```java
@WhenEvent
public void triggerResolver(MiTramiteV1 expediente, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    MiTramiteV1Util.exigePertenecerAlCentroDelExpediente(expediente, "Solo puede resolver solicitudes de su propio centro");

    MiTramiteV1Util.borrarDevolucion(expediente);   // también lo hacen otros dos eventos
    ... // lo propio de este evento: generar el PDF de la resolución
    eventContext.updateState(States.Resolucion.PENDIENTE_FIRMA_DIRECTOR);
}
```

## 3. API de `EventContext`

| Método | Qué hace |
|---|---|
| `updateState(State)` | Fija el estado destino. Solo admite estados del `States` del propio tipo |
| `getProfile()` | Perfil con el que actúa el usuario |
| `getUidEstado()` | El `uidEstado` que conocía quien disparó el evento (la pantalla o un callback, §5.1); `TramitadorService` ya lo ha comparado con el del expediente antes del `trigger*` |
| `createRegistroEntrada(MetaFile documentoPdf, List<MetaFile> anexos)` | Crea el registro de entrada (§6.2) y lo devuelve. **LIMIT**: uno por evento |
| `createRegistroSalida(MetaFile documentoPdf, List<MetaFile> anexos)` | Crea el registro de salida (§6.3) y lo devuelve. **LIMIT**: uno por evento |
| `getRegistroEntrada()` / `getRegistroSalida()` | El registro creado en este evento |

- El registro de **entrada** toma del expediente el centro, el solicitante, el interesado y el asunto (`"Expediente: <numeroExpediente> - <name>"`); el de **salida**, solo el centro y el asunto.
- En los dos, el documento **MUST** ser un PDF no nulo y los anexos **MUST** tener `fileName`; la lista de anexos puede ser `null`. Los anexos se clonan.
- El registro creado queda enlazado en el historial del expediente sin hacer nada más.

## 4. Eventos comunes

- `EXIT` (cerrar la pestaña): no llega al `PhaseEventManagerImpl`.
- `DELETE`: no valida ni copia campos y borra el expediente. **MUST** existir su `@WhenEvent triggerDelete` (test E1), normalmente solo con las guardas de quién puede borrar. Sin método en el validador → `validator.md` §5.
- `BACK` no es común → `SKILL.md` §1.6; se implementa como cualquier evento (§5).

## 5. Patrones de transición

**Condicional por datos** (un evento, varios destinos):

```java
switch (expediente.getTipoResolucion()) {
    case ACEPTAR ->  eventContext.updateState(States.Resolucion.ACEPTADO);
    case RECHAZAR -> eventContext.updateState(States.Resolucion.RECHAZADO);
    // el destino está en OTRA fase: no hay nada especial que hacer
    case DEVOLVER -> eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    case null -> throw new IllegalArgumentException("Tipo de resolución no reconocido: " + expediente.getTipoResolucion());
}
```

- Sin `default` cuando el `switch` cubre todos los ítems de un enum (así un ítem nuevo sin destino no compila); el `case null` sí hace falta.
- El `VERIFICAR` de la fase común es este patrón sobre `resultadoVerificacion` → `recetas/presentacion.md` §6.3.

**Evento multi-origen** (el mismo evento declarado en varios estados de la fase decide según el estado desde el que se dispara):

```java
State origen = States.INSTANCE
        .getState(original.getCodePhase(), original.getCodeState())
        .orElseThrow(() -> new IllegalStateException("Estado no reconocido: "
                + original.getCodePhase() + "/" + original.getCodeState()));

switch (origen) {
    case States.Resolucion.PENDIENTE_RESOLUCION -> eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    ...
    default -> throw new IllegalStateException("Estado no reconocido: " + origen);
}
```

- El `default` es obligatorio: `State` no es `sealed`.
- Si el evento solo sale de **un** estado, `updateState` directo.
- Si el mismo evento sale de estados de **fases distintas**, cada fase lleva su propio `trigger<Evento>` y cubre solo los estados de la suya.
- **MUST NOT** usar este `switch` en la fase común `ENTRADA` (sería idéntico en todos los tipos y CPD rompería el build): ahí el `BACK` (desde `ENTRADA_DATOS` y `PENDIENTE_PRESENTACION`) pregunta con `RegistroEntradaSalidaHelper.estaEn(original, estado)`:

```java
if (RegistroEntradaSalidaHelper.estaEn(original, States.Entrada.ENTRADA_DATOS)) {
    Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
    eventContext.updateState(States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO);
} else {
    eventContext.updateState(States.Entrada.ENTRADA_DATOS);
}
```

### 5.1 Eventos de sistema: los dispara el servidor

Un evento de `systemEvents` (`SKILL.md` §2.1) no tiene botón (→ `vistas.md` §10): lo dispara el propio código cuando ocurre lo que el expediente esperaba (p. ej. el callback de una `TareaFirma`, `recetas/firma.md` §3).
Ese código hace de **controlador**: saca del hecho ocurrido lo que `TramitadorController` saca de la petición (expediente, evento, `requestData` y `uidEstado` del `EventContext`) y llama al mismo `TramitadorService`, sin devolver vista.

```java
@Inject
TramitadorService tramitadorService;
@Inject
ModelServiceFactory modelServiceFactory;
...
Map<String, Object> requestData = Map.of("pdfResolucionFirmada", Map.of("id", documentoFirmado.getId()));
try {
    tramitadorService.triggerEvent(expediente, "FIRMAR", requestData, new EventContext(expediente, getEstado(expediente).getProfile(), referenciaEstadoExpediente.getUidEstado(), modelServiceFactory));
} catch (BusinessException ex) {
    throw new IllegalStateException("No se ha podido disparar el evento FIRMAR del expediente " + expediente.getNumeroExpediente() + ": " + ex.getBusinessMessages(), ex);
}
```

- `requestData`: lo que el `trigger*` necesita del hecho, con la forma de una petición: clave = campo de la entidad; un escalar tal cual, una referencia como `Map.of("id", <id>)`; `Map.of()` si nada.
- Cada clave del `requestData` lleva su `field(...) { +Required() }` en el validador de la pareja (estado, evento) → `validator.md` §1; así el `trigger*` los lee del expediente.
- El perfil del `EventContext` es el del estado desde el que se dispara: `getEstado(expediente).getProfile()`, con `getEstado` un método privado del `PhaseEventManagerImpl` que resuelve con `States.INSTANCE.getState(...)` (`recetas/firma.md` §3.4). **MUST NOT** poner un perfil a mano (`Profile.DIRECTOR`): los `systemEvents` no aportan perfil → `SKILL.md` §2.1.
- El `uidEstado` del `EventContext` (tercer parámetro) es el que tenía el expediente cuando se dejó esperando el hecho (`ReferenciaEstadoExpediente.getUidEstado()` del `callBackData`, `recetas/firma.md` §3.3). **MUST** ir en el contexto, no en el `requestData`: sin él `TramitadorService` lanza un error, y si ya no es el del expediente rechaza el evento (otra persona lo ha tramitado entre medias).
- El motor hace lo mismo que con cualquier evento → `SKILL.md` §1.6.
- Un usuario no puede dispararlo con una petición: `TramitadorController.triggerEvent` lanza `UnauthorizedException` si el evento está en `State.getSystemEvents()`.
- **MUST NOT** guardar en el expediente una referencia a lo que dispara el evento (la `TareaFirma`…) para que el `trigger*` vuelva a por sus datos: el `trigger*` solo conoce el expediente.
- ✅ CORRECTO: `notify` pasa en el `requestData` el documento firmado, y `triggerFirmar` lo lee con `expediente.getPdfResolucionFirmada()` (`recetas/firma.md` §3.4).
- ❌ INCORRECTO: un `many-to-one` a la `TareaFirma` en el `domains.xml` y `triggerFirmar` leyendo `expediente.getTareaFirmaResolucion().getDocumentosFirma()`.
- ❌ INCORRECTO: una clave en el `requestData` sin su `field` en el validador (no se copia, en silencio).

## 6. Catálogo de acciones de un evento

Catálogo **abierto**: una capacidad nueva se añade aquí como un apartado más con su patrón.

### 6.1 Generar un documento PDF y guardarlo en la entidad

```java
DocumentoPdf solicitudPdf = expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.SOLICITUD);
expediente.setPdfSolicitud(MetaFileHelper.createMetaFile(solicitudPdf));
```

`getDocumentoPdf` genera el documento de `documentospdf/` con los datos del expediente (`documentos.md`); `MetaFileHelper.createMetaFile(documentoPdf)` lo convierte en un `MetaFile` asignable a un campo.

**MUST** asignar los datos que estampa el documento **antes** de llamar a `getDocumentoPdf`, en el mismo evento: el PDF es una foto de la entidad en ese instante.
Ni la fecha ni el municipio de la firma son de esos datos → `documentos.md` §2.10.

- ✅ CORRECTO:
  ```java
  if (expediente.getTipoResolucion() != TipoResolucionMiTramiteV1.RECHAZAR) {
      expediente.setMotivoRechazo(null);
  }
  DocumentoPdf resolucionPdf = expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.RESOLUCION);
  ```
- ❌ INCORRECTO: generar `resolucionPdf` y limpiar `motivoRechazo` en la línea siguiente (el documento sale con un motivo que ya no aplica).
- ❌ INCORRECTO: limpiar `motivoRechazo` en `onEnter<Estado>` del estado destino (se ejecuta después del evento que ya generó el documento).

Operaciones útiles de `DocumentoPdf`: `firmar(...)` (§6.4), `anyadirDocumentoPdf` (concatenar; p. ej. anexar un justificante con `MetaFileHelper.getDocumentoPdfFromImagenOrPdf(metaFile)`), `estamparTextoConAppend`, `addNewPage`, `getPlainText`.

**Generar en un evento y firmar en otro posterior.** El PDF que un evento dejó en un campo se recupera con `MetaFileHelper.getDocumentoPdf(metaFile)`:

```java
// evento 1 (p.ej. ENVIAR_A_FIRMA): se genera sin firmar para que el firmante lo revise
expediente.setPdfResolucion(MetaFileHelper.createMetaFile(expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.RESOLUCION)));

// evento 2 (p.ej. FIRMAR): se recupera, se firma (recetas/firma.md §2) y se registra de salida (§6.3)
DocumentoPdf resolucion = MetaFileHelper.getDocumentoPdf(expediente.getPdfResolucion());
DocumentoPdf resolucionFirmada = resolucion.firmar(almacenDirector, new CampoFirma(CAMPO_FIRMA_RESOLUCION));
MetaFile pdfResolucionFirmada = MetaFileHelper.createMetaFile(resolucionFirmada);
```

- Si entre los dos eventos cambian datos que el documento estampa, en el evento 2 se **regenera** con `getDocumentoPdf` en vez de recuperarlo.
- **MUST NOT** generar ni firmar un documento que el destino no necesita (p. ej. la resolución cuando se pide subsanar).

### 6.2 Registro de entrada (el usuario presenta documentación)

```java
RegistroEntrada registroEntrada = eventContext.createRegistroEntrada(expediente.getPdfSolicitudFirmada(), List.of(expediente.getJustificante()));
expediente.setPdfJustificanteRegistroEntrada(registroEntrada.getDocumentoResguardoPresentacion());
```

El registro devuelve el **resguardo de presentación** sellado, que se guarda en la entidad para mostrarlo.
Para la solicitud de la fase `ENTRADA` no se escriben estas líneas: `RegistroEntradaSalidaHelper.registroEntradaSolicitud(...)` → `recetas/presentacion.md` §5.3.

### 6.3 Registro de salida (la administración emite un documento)

```java
expediente.setPdfResolucionFirmada(pdfResolucionFirmada);
FirmaExpedienteHelper.actualizarFechaHoraPdfResolucionFirmada(expediente);
registroEntradaSalidaHelper.registroSalidaResolucion(expediente, List.of(), eventContext);
```

`registroSalidaResolucion` (`tramites/shared/registro`, `@Inject`) llama a `eventContext.createRegistroSalida(pdfResolucionFirmada, anexos)`, guarda el **documento registrado** (`getDocumento()`) en `pdfResolucionFirmadaRegistroSalida` con la fecha del asiento y avisa al solicitante con `NotificacionesExpedienteHelper.notificarRegistroSalida`.
La fecha de la firma (`fechaHoraPdfResolucionFirmada`) la pone antes el tipo, del propio PDF, con `FirmaExpedienteHelper.actualizarFechaHoraPdfResolucionFirmada` (`recetas/firma.md` §3.4).

**MUST** avisar al solicitante de todo registro de salida: un `trigger*` que llame a `createRegistroSalida` directamente **MUST** llamar justo después a `NotificacionesExpedienteHelper.notificarRegistroSalida` (`tramites/shared/notificaciones`, `@Inject`), que envía el documento por correo y el número por SMS y omite sin abortar el canal que falte.

### 6.4 Firmar documentos

→ `recetas/firma.md`: el usuario firma al presentar (§1), el centro firma con su certificado (§2), poner a firmar a otro usuario (§3).

### 6.5 Enviar correos (subsistema Correos)

Se inserta un `Correo` con su servicio; el alta ya programa el envío.
Los avisos al solicitante ya están en `NotificacionesExpedienteHelper` (`tramites/shared/notificaciones`): este patrón es solo para un correo que no sea uno de ellos.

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

- `insert` lanza si el correo no supera `validateInsert` (`dniDestinatario` válido, al menos una dirección válida en `para`…). Cuando el correo es **una cortesía y no parte del trámite**, pregunta antes con `validateInsert` y no lo envíes si no se puede (en papel puede faltar el correo del solicitante). **MUST NOT** dejar que un aviso aborte el evento.
- El correo no se puede modificar ni borrar después de crearlo.
- Subsanación: `notificarSubsanacion`, no una copia de este patrón → `recetas/presentacion.md` §6.3.

### 6.6 Acceder a servicios de otros subsistemas

`modelServiceFactory.resolve(<Entidad>.class)` devuelve el `ModelService` del subsistema dueño. Para dependencias que no son `ModelService`, inyección Guice normal.

## 7. Los tests que comprueban estas clases

Tabla completa → `SKILL.md` §3.3; el mensaje de fallo trae el código del método que falta, listo para pegar.

- **E0**: existe `<paquete de la fase>.PhaseEventManagerImpl` y extiende `PhaseEventManager`.
- **E1 / E3**: **exactamente un** `trigger<Evento>` por evento de la fase (los de `systemEvents` incluidos) y **un** `onEnter<Estado>` por estado de la fase, con la firma de §2.
- **E2 / E4**: ningún `@WhenEvent`/`@OnEnterState` de más. Si quitas un evento del XML, quita su método (y el del validador); si mueves un estado de fase, mueve su `onEnter`.
- **E5**: ningún `PhaseEventManagerImpl` declara `triggerInitialEvent`.
- **I1 / I2**: existe `InitialEventManagerImpl` en la raíz y declara su `triggerInitialEvent`.
- **M1**: todas estas clases usan como entidad la primera `<entity>` del `domains.xml`.
- **A1**: ningún nombre de estado o evento produce un método que pise uno de la clase base.
- Solo cuentan los métodos declarados en la propia clase → `SKILL.md` §3.3.

## 8. Anti-patrones

- **MUST NOT** olvidar `eventContext.updateState(...)` en un `trigger*` que deba transitar.
- **MUST NOT** validar aquí datos que teclea el usuario: eso es del validador (que además es la whitelist). Aquí solo lógica de negocio y guardas.
- **MUST NOT** usar `System.out`: logger slf4j.
- **MUST NOT** poner el `trigger`/`onEnter` de un estado en la clase de otra fase.
- **MUST NOT** inicializar el expediente en un `PhaseEventManagerImpl`: va en el `InitialEventManagerImpl` (§2.1).
- **MUST NOT** factorizar los `trigger`/`onEnter` comunes a una superclase compartida: el método queda declarado en cada fase y delega en `<Code>Util` o, en las fases comunes, en los helpers de shared → `SKILL.md` §3.3.
- Estados por strings, editar `States`, copiar la lógica común, `BusinessException` tras crear algo, `TareaFirma` en el expediente, dos registros en un evento: ya en §1, §2.2, §3 y §5.1 y en `SKILL.md`.
