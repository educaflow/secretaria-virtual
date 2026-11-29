# El `PhaseEventManager` y el `InitialEventManager` — la lógica del tipo en Java

Clases Java que deciden qué pasa en cada evento y a qué estado se transita.
Esqueletos → `SKILL.md` §3.1.
Ejemplos con el trámite inventado `MiTramite` (`SKILL.md`); uno real: el `PhaseEventManagerImpl.java` de cualquier fase bajo `src/main/java/com/educaflow/tramites/`.

- `PhaseEventManagerImpl`: **LIMIT**: exactamente 1 por fase (**MUST**), en `<vN>/<fase en minúsculas>/`, con **solo** los estados de su fase y los eventos que salen de ellos → `SKILL.md` §1.4.
- `InitialEventManagerImpl`: **LIMIT**: exactamente 1 por tipo (**MUST**), en la raíz de la versión: el alta (§2.1).
- Qué hace el motor antes y después de llamar a estos métodos → `motor.md`.

## Índice

§1 Anatomía · §2 Los métodos (§2.1 el alta, §2.2 cada `trigger*`) · §3 API de `EventContext` · §4 Eventos comunes · §5 Patrones de transición · §6 Catálogo de acciones · §7 Tests · §8 Anti-patrones.

## 1. Anatomía

```java
package com.educaflow.tramites.mi_tramite.v1.resolucion;

import com.educaflow.tramites.mi_tramite.v1.States;

public class PhaseEventManagerImpl extends PhaseEventManager<MiTramiteV1> {

    private final MiTramiteV1Repository repository;
    protected final Logger log = LoggerFactory.getLogger(getClass());

    @Inject
    DocumentosExpediente documentosExpediente; // los actos que usa la fase (`actos.md`): registrar, firmar, notificar, documentos, guardas
    @Inject
    ControlAccesoActos controlAccesoActos;

    @Inject
    public PhaseEventManagerImpl(MiTramiteV1Repository repository) {
        super(MiTramiteV1.class);
        this.repository = repository;
    }
    // ... triggers y onEnters
}
```

- Repositorio por constructor, `@Inject` de campo para los actos (`k-guice` si la construcción no es trivial).
- Un `trigger*` **solo** llama a los actos de `tramites/actos/`, a su `<Code>Util` y al motor (lista blanca de imports y qué hacer si falta algo → `actos.md`).
- El repositorio de su entidad y el `log` van **siempre**, aunque no se usen: **MUST NOT** quitarlos al limpiar.
- Usa su repositorio inyectado; `JpaRepository.of(...)` de las entidades de su `domains.xml` solo va en la `<Code>Util` (`actos.md` §4).
  **MUST NOT** usarlos con una entidad de otro trámite o de un sistema/subsistema: lo que necesite del dueño lo hace un acto (`acciones-evento.md` §6.6; reglas C26 y C27 de `agent_docs/architecture-rules.md`).
  - ✅ CORRECTO: `JpaRepository.of(MiTramiteV1.class)` en la `<Code>Util`
  - ❌ INCORRECTO: `JpaRepository.of(MiTramiteV1.class)` en un `PhaseEventManagerImpl` (falla E6)
  - ❌ INCORRECTO: `@Inject RegistroEntradaRepository registroEntradaRepository;` (se salta los servicios del subsistema dueño)
  - ❌ INCORRECTO: `(RegistroEntradaService) modelServiceFactory.resolve(RegistroEntrada.class)` en un `trigger*` (E6: el registro es de `RegistroActos`)
- Un estado se nombra `States.<Fase>.<ESTADO>` → `tipo-expediente-instance.md` §2.2, y se compara con `==`. `States` lleva **todas** las fases: un `updateState` que cruza de fase se escribe igual que uno que no.

## 2. Los métodos (convención de nombres)

| Método | Cuándo se invoca | Firma exacta |
|---|---|---|
| `trigger<EventoEnUpperCamel>` | Al disparar el evento (de usuario o de sistema, `eventos-sistema.md`) | `@WhenEvent public void trigger<Evento>(<Entidad> expediente, <Entidad> original, EventContext eventContext) throws BusinessException` |
| `onEnter<EstadoEnUpperCamel>` | Al **entrar** en el estado (tras el `trigger*`) | `@OnEnterState public void onEnter<Estado>(<Entidad> expediente, EventContext eventContext)` |

- `<Estado>` lleva solo el nombre dentro de su fase (`ENTRADA_DATOS` → `onEnterEntradaDatos`) → `SKILL.md` §1.5.
- `expediente` trae los datos del formulario copiados y validados; `original`, el expediente **antes** de copiarlos (estado origen, §5; comparar).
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
- **CRITICAL**: **MUST** fijar el estado inicial con `initialEventContext.updateState(...)`: si no, el alta revienta sin que ningún test lo detecte.
- El estado inicial depende de `presentadoEnPapel` (un `updateState(States.Entrada.ENTRADA_DATOS)` a secas haría nacer sin su escaneado un expediente en papel) → `perfiles.md` §3.
- Aquí se inicializan los campos propios del tipo que no dependen de lo que teclee el usuario (curso, datos del centro…).
- **MUST NOT** crear ni reasignar `personaSolicitante` ni `personaInteresada`: las decide el alta (`modelo.md` §2.1).
- El `onEnter<Estado>` del estado inicial se ejecuta justo después, en el `PhaseEventManagerImpl` de su fase.

### 2.2 En cada `trigger<Evento>`

1. Las **guardas** → `motor.md`.
2. La lógica de negocio.
3. **La decisión del estado destino**, `eventContext.updateState(States.<Fase>.<ESTADO>)`, que puede depender de los datos (§5) y estar en **otra fase**.

Qué sale a `<Code>Util` y qué queda inline → `code-util.md`.

- **Quién puede disparar el evento**, más allá del perfil del estado (es el creador, es de su centro…): una guarda al principio del `trigger*`, con un mensaje propio de cada evento.
- **Limpiar campos que dejan de tener sentido** al cambiar de rama (p. ej. el motivo de rechazo al aceptar): en el `trigger*` del evento, no en la vista; si lo limpian varios eventos (**LIMIT**: ≥2), una mutación de `<Code>Util` → `code-util.md`.
- El `trigger*` delega en los actos (en las fases comunes, `recetas/presentacion.md`) y solo añade lo propio del tipo y su `updateState` → `SKILL.md` §1.2.

```java
@WhenEvent
public void triggerResolver(MiTramiteV1 expediente, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    controlAccesoActos.exigePertenecerAlCentroDelExpediente(expediente, "Solo puede resolver solicitudes de su propio centro");   // guarda de ControlAccesoActos

    MiTramiteV1Util.borrarDevolucion(expediente);   // mutación propia del tipo, también la hacen otros dos eventos
    DocumentoPdf resolucionPdf = expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.RESOLUCION);   // el PDF es del tipo
    documentosExpediente.generarResolucion(expediente, resolucionPdf);                                      // el acto guarda pdfResolucion con su fecha
    eventContext.updateState(States.Resolucion.PENDIENTE_FIRMA_DIRECTOR);                              // el estado destino es del tipo
}
```

## 3. API de `EventContext`

Fuente de verdad: `subsystem/tramitador/tramitacion/eventmanager/EventContext.java` (léela en tiempo real).

| Método | Qué hace |
|---|---|
| `updateState(State)` | Fija el estado destino. Solo admite estados del `States` del propio tipo |
| `getProfile()` | Perfil con el que actúa el usuario |
| `getUidEstado()` | El `uidEstado` que conocía quien disparó el evento (la pantalla o un callback, `eventos-sistema.md`) |
| `createRegistroEntrada(MetaFile documentoPdf, List<MetaFile> anexos)` | Crea el registro de entrada y lo devuelve. **LIMIT**: 1 por evento |
| `createRegistroSalida(MetaFile documentoPdf, List<MetaFile> anexos)` | Crea el registro de salida y lo devuelve. **LIMIT**: 1 por evento |
| `getRegistroEntrada()` / `getRegistroSalida()` | El registro creado en este evento |

- Un tipo **MUST NOT** llamar a `createRegistroEntrada` / `createRegistroSalida`: solo los llama `RegistroActos` (E6, `actos.md`).
- En los dos, el documento **MUST** ser un PDF no nulo y los anexos **MUST** tener `fileName`; la lista de anexos puede ser `null`.

## 4. Eventos comunes

- `EXIT` (cerrar la pestaña): no llega al `PhaseEventManagerImpl`.
- `DELETE`: no valida ni copia campos y borra el expediente. **MUST** existir su `@WhenEvent triggerDelete` (test E1), normalmente solo con las guardas de quién puede borrar. Sin método en el validador → `validator.md` §5.
- `BACK` no es común → `motor.md`; se implementa como cualquier evento (§5).

## 5. Patrones de transición

**Condicional por datos** (un evento, varios destinos):

```java
switch (expediente.getTipoResolucion()) {
    case ACEPTAR ->  eventContext.updateState(States.Resolucion.ACEPTADO);
    case RECHAZAR -> eventContext.updateState(States.Resolucion.RECHAZADO);
    case DEVOLVER -> eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    case null -> throw new IllegalArgumentException("Tipo de resolución no reconocido: " + expediente.getTipoResolucion());
}
```

- Sin `default` cuando el `switch` cubre todos los ítems de un enum (así un ítem nuevo sin destino no compila); el `case null` sí hace falta.
- El `VERIFICAR` de la fase común es este patrón sobre `resultadoVerificacion` → `recetas/presentacion.md` §6.3.

**Evento multi-origen** (el mismo evento declarado en varios estados de la fase decide según el estado desde el que se dispara):

```java
State origen = States.INSTANCE.getState(original.getCodePhase(), original.getCodeState()).orElseThrow(() -> new IllegalStateException("Estado no reconocido: " + original.getCodePhase() + "/" + original.getCodeState()));

switch (origen) {
    case States.Resolucion.PENDIENTE_RESOLUCION -> eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    ...
    default -> throw new IllegalStateException("Estado no reconocido: " + origen);
}
```

- El `default` es obligatorio: `State` no es `sealed`.
- Si el evento solo sale de **un** estado, `updateState` directo.
- Si el mismo evento sale de estados de **fases distintas**: **LIMIT**: 1 `trigger<Evento>` por fase, que cubre solo los estados de la suya.
- **MUST NOT** usar este `switch` en la fase común `ENTRADA` (CPD → `SKILL.md` §1.2): ahí el `BACK` (desde `ENTRADA_DATOS` y `PENDIENTE_PRESENTACION`) pregunta con `ExpedienteUtil.getState(original) == <estado>` (`subsystem/tramitador/tramitacion/util/ExpedienteUtil`) → el `triggerBack` de `recetas/presentacion.md` §5.3.

### 5.1 Eventos de sistema: los dispara el servidor

→ `eventos-sistema.md` (cárgalo cuando el tipo declare `systemEvents` o haya que disparar un evento desde un callback).

## 6. Catálogo de acciones de un evento

→ `acciones-evento.md` (cárgalo cuando un `trigger*` deba generar un PDF, registrar de entrada o de salida, firmar, avisar al solicitante o llamar a otro subsistema) y, para los actos y sus firmas, `actos.md`.

## 7. Los tests que comprueban estas clases

Qué exige cada test (E0–E6, I1–I2, M1, A1) y qué hacer al cambiar estados o eventos del XML o mover un estado de fase → `tests.md`; el mensaje de fallo trae el código del método que falta, listo para pegar.

## 8. Anti-patrones

- **MUST NOT** olvidar `eventContext.updateState(...)` en un `trigger*` que deba transitar.
- **MUST NOT** validar aquí datos que teclea el usuario (→ `validator.md` §1): aquí solo lógica de negocio y guardas.
- **MUST NOT** poner el `trigger`/`onEnter` de un estado en la clase de otra fase, ni inicializar el expediente en un `PhaseEventManagerImpl` (§2.1).
- Lo común a varios `trigger`/`onEnter` delega en `<Code>Util` o en los actos; nunca en una superclase → `tests.md`.
- **MUST NOT** saltarse la puerta de los actos con una llamada directa a un subsistema o a `tramites/operaciones` → `actos.md`.
