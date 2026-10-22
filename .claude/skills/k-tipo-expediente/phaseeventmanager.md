# El `PhaseEventManager` y el `InitialEventManager` — la lógica del tipo en Java

Clases Java que deciden qué pasa en cada evento y a qué estado se transita.
Esqueletos → `SKILL.md` §3.1.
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
    AlmacenClaveResolver almacenClaveResolver;      // firma con el certificado del centro (`acciones-evento.md` §6.4)
    @Inject
    private ModelServiceFactory modelServiceFactory; // servicios de otros subsistemas (`acciones-evento.md` §6.6)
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
- Puede usar el repositorio y `JpaRepository.of(...)` de las entidades de su `domains.xml`.
  **MUST NOT** usarlos con una entidad de otro trámite o de un sistema/subsistema: se pide al servicio del dueño (`acciones-evento.md` §6.6; reglas C26 y C27 de `agent_docs/architecture-rules.md`).
  - ✅ CORRECTO: `JpaRepository.of(MiTramiteV1.class)`
  - ✅ CORRECTO: `(RegistroEntradaService) modelServiceFactory.resolve(RegistroEntrada.class)`
  - ❌ INCORRECTO: `@Inject RegistroEntradaRepository registroEntradaRepository;` (se salta los servicios del subsistema dueño)
- Un estado se nombra `States.<Fase>.<ESTADO>` → `SKILL.md` §2.2, y se compara con `==`. `States` lleva **todas** las fases: un `updateState` que cruza de fase se escribe igual que uno que no.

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
- **CRITICAL**: **MUST** fijar el estado inicial con `initialEventContext.updateState(...)`: si no, el alta revienta sin que ningún test lo detecte.
- El estado inicial depende de `presentadoEnPapel` → `perfiles.md` §3.
- Aquí se inicializan los campos propios del tipo que no dependen de lo que teclee el usuario (curso, datos del centro…).
- **MUST NOT** crear ni reasignar `personaSolicitante` ni `personaInteresada`: las decide el alta (`modelo.md` §2.1).
- El `onEnter<Estado>` del estado inicial se ejecuta justo después, en el `PhaseEventManagerImpl` de su fase.
- ❌ INCORRECTO: `initialEventContext.updateState(States.Entrada.ENTRADA_DATOS)` a secas (un expediente en papel nacería sin su escaneado)
- ❌ INCORRECTO: un `triggerInitialEvent` con el cuerpo vacío (el alta falla en runtime)

### 2.2 En cada `trigger<Evento>`

1. Las **guardas** → `SKILL.md` §1.6.
2. La lógica de negocio.
3. **La decisión del estado destino**, `eventContext.updateState(States.<Fase>.<ESTADO>)`, que puede depender de los datos (§5) y estar en **otra fase**.

Qué sale a `<Code>Util` y qué queda inline → `SKILL.md` §1.7.

- **Quién puede disparar el evento**, más allá del perfil del estado (es el creador, es de su centro…): una guarda `exige<Condicion>(expediente, mensaje)` de `<Code>Util` en la primera línea del `trigger*`, con un mensaje propio de cada evento.
- **Limpiar campos que dejan de tener sentido** al cambiar de rama (el motivo de rechazo al aceptar, el texto de subsanación al presentar de nuevo): en el `trigger*` del evento, no en la vista; si varios eventos limpian lo mismo, una mutación de `<Code>Util`.
- En las fases comunes, el `trigger*` delega en `RegistroEntradaSalidaHelper`, `FirmaExpedienteHelper` y `NotificacionesExpedienteHelper` (`recetas/presentacion.md`) y solo añade lo propio del tipo y su `updateState` → `SKILL.md` §1.2.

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
| `getUidEstado()` | El `uidEstado` que conocía quien disparó el evento (la pantalla o un callback, `eventos-sistema.md`) |
| `createRegistroEntrada(MetaFile documentoPdf, List<MetaFile> anexos)` | Crea el registro de entrada (`acciones-evento.md` §6.2) y lo devuelve. **LIMIT**: uno por evento |
| `createRegistroSalida(MetaFile documentoPdf, List<MetaFile> anexos)` | Crea el registro de salida (`acciones-evento.md` §6.3) y lo devuelve. **LIMIT**: uno por evento |
| `getRegistroEntrada()` / `getRegistroSalida()` | El registro creado en este evento |

- En los dos, el documento **MUST** ser un PDF no nulo y los anexos **MUST** tener `fileName`; la lista de anexos puede ser `null`.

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
- **MUST NOT** usar este `switch` en la fase común `ENTRADA` (CPD → `SKILL.md` §1.2): ahí el `BACK` (desde `ENTRADA_DATOS` y `PENDIENTE_PRESENTACION`) pregunta con `RegistroEntradaSalidaHelper.estaEn(original, estado)`:

```java
if (RegistroEntradaSalidaHelper.estaEn(original, States.Entrada.ENTRADA_DATOS)) {
    Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
    eventContext.updateState(States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO);
} else {
    eventContext.updateState(States.Entrada.ENTRADA_DATOS);
}
```

### 5.1 Eventos de sistema: los dispara el servidor

→ `eventos-sistema.md` (cárgalo cuando el tipo declare `systemEvents` o haya que disparar un evento desde un callback).

## 6. Catálogo de acciones de un evento

→ `acciones-evento.md` (cárgalo cuando un `trigger*` deba generar un PDF, crear un registro de entrada o de salida, firmar, enviar un correo o llamar a otro subsistema).

## 7. Los tests que comprueban estas clases

Tabla completa → `tests.md`; el mensaje de fallo trae el código del método que falta, listo para pegar.

- **E0**: existe `<paquete de la fase>.PhaseEventManagerImpl` y extiende `PhaseEventManager`.
- **E1 / E3**: **exactamente un** `trigger<Evento>` por evento de la fase (los de `systemEvents` incluidos) y **un** `onEnter<Estado>` por estado de la fase, con la firma de §2.
- **E2 / E4**: ningún `@WhenEvent`/`@OnEnterState` de más. Si quitas un evento del XML, quita su método (y el del validador); si mueves un estado de fase, mueve su `onEnter`.
- **E5**: §2.
- **I1 / I2**: existe `InitialEventManagerImpl` en la raíz y declara su `triggerInitialEvent`.
- **M1**: todas estas clases usan como entidad la primera `<entity>` del `domains.xml`.
- **A1**: ningún nombre de estado o evento produce un método que pise uno de la clase base.
- Solo cuentan los métodos declarados en la propia clase → `tests.md`.

## 8. Anti-patrones

- **MUST NOT** olvidar `eventContext.updateState(...)` en un `trigger*` que deba transitar.
- **MUST NOT** validar aquí datos que teclea el usuario (→ `validator.md` §1): aquí solo lógica de negocio y guardas.
- **MUST NOT** usar `System.out`: logger slf4j.
- **MUST NOT** poner el `trigger`/`onEnter` de un estado en la clase de otra fase, ni inicializar el expediente en un `PhaseEventManagerImpl` (§2.1).
- **MUST NOT** factorizar los `trigger`/`onEnter` comunes a una superclase compartida: se declaran en cada fase y delegan en `<Code>Util` o, en las fases comunes, en los helpers de shared → `tests.md`.
