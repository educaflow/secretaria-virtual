# `tramites/actos` — el vocabulario cerrado de los `trigger*`

## Qué es la capa de Actos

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

### Las tres propiedades de un acto o de un paso

1. **Completo respecto a su invariante.**
  Un acto hace todo lo que el negocio entiende por esa acción: `firmarSolicitud` firma, fecha y borra la clave; `registrarEntradaSolicitud` asienta, guarda resguardo y fecha, avisa y da por atendida la subsanación.
  Un paso deja coherente su invariante: `generarResolucion` pone el PDF **y** su fecha.
  La completitud se exige a cada **invariante**, no a cada línea del `trigger*`: que `triggerFirmar` encadene tres llamadas (recoger, registrar, descartar) es correcto si cada una es completa respecto a lo suyo.
2. **Neutro.**
  Recibe un `Expediente` o un `ExpedienteResoluble`, nunca un tipo concreto ni un campo que solo tenga un tipo.
3. **Única puerta.**
  Es la única manera de llegar a su efecto desde un tipo; lo verifica el test E6 (`tiposexpedientes/phaseeventmanager/UnicaPuertaActosTest`) con la lista blanca de imports de más abajo.

### Qué se cierra y qué se deja libre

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

### Actos frente a operaciones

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

### Residuo técnico de un `trigger*`: dónde va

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

### Qué queda fuera a propósito

Es del tipo y no se envuelve:
  `eventContext.updateState(States…)` y `ExpedienteUtil.getState(original)`: solo el tipo puede nombrar sus estados, así que **ningún acto llama a `updateState`**;
  `Preconditions.checkState(...)` de modo único (papel/telemático);
  la limpieza de campos propios del tipo (`setMotivoRechazo(null)`…);
  `getDocumentoPdf(TipoDocumentoPdf.X)`: el PDF es del tipo, el acto recibe el `DocumentoPdf` ya generado;
  las constantes `CAMPO_FIRMA_*`, el asunto de la tarea de firma y la clase del notifier.

### Cómo se reconoce que falta un acto

Si al escribir un `trigger*` el tipo necesita importar algo que E6 prohíbe, es que falta un acto: se crea aquí, con su test, y el tipo lo llama.
**No se salta la puerta**: ni se importa la operación desde el tipo, ni se copia la mecánica en el `trigger*`.

## Cómo se escribe un acto o un paso

- Clase concreta, una por propósito, en este paquete plano; sufijo `Actos` para los actos y `Expediente` para los pasos del expediente.
  El catálogo se ve de un vistazo a propósito.
- Dependencias con `@Inject` de campo y JIT binding de Guice, sin módulo.
  Quien la usa la recibe por `@Inject`.
- **MUST** nacer con su test en `src/test/java/com/educaflow/tramites/actos/`: `crapCheck` falla si no.
- Las propiedades de arriba son obligatorias: completo respecto a su invariante, neutro y única puerta.
- **MUST NOT** llamar a `updateState`.
- Un método público que ningún tipo llama es código muerto con nombre de acto: se hace privado o se borra.

## Catálogo

Una fila por clase; las firmas son las de la clase y el modo de uso desde un tipo está en el skill `k-tipo-expediente`, `actos.md`.

| Clase | Familia | Propósito | Métodos |
|---|---|---|---|
| `DocumentosExpediente` | pasos | las parejas `pdf<X>` / `fechaHoraPdf<X>` | `generarSolicitud`, `generarSolicitudConJustificante`, `recibirSolicitudEscaneada`, `descartarSolicitudFirmada`, `generarResolucion`, `descartarResolucion`, `recogerResolucionFirmada`, `tomarResolucionFirmadaComoBorrador` |
| `FirmaActos` | actos | firmar con el certificado del usuario o del cargo | `firmarSolicitud`, `firmarResolucionConCertificadoDelCargo` |
| `TareaFirmaActos` | actos + adaptador | poner un documento a la firma de otro | `exigeCargoCubierto`, `ponerResolucionAFirmar`; adaptador: `atenderResultadoDeLaTareaDeFirma` |
| `RegistroActos` | actos | el registro de entrada y de salida, con su aviso | `registrarEntradaSolicitud`, `registrarSalidaResolucion` |
| `VerificacionActos` | actos | el resultado de la verificación | `darPorCorrecta`, `pedirSubsanacion` |
| `ControlAccesoActos` | actos (guardas) | las guardas de usuario | `exigeSerElCreador`, `exigePertenecerAlCentroDelExpediente`, `exigeOstentarElPerfilDelEstado` |
| `NotificacionActos` | pieza interna | los textos de cada aviso; métodos de paquete, un tipo no la llama | `notificarRegistroEntrada`, `notificarRegistroSalida`, `notificarSubsanacion` |

Dependencias que hay que vigilar:

- `FirmaActos` **MUST NOT** depender de `subsystem/firmas`, que es la bandeja de tareas y podría desaparecer.
- `TareaFirmaActos` es la única clase de `actos/` que depende de `subsystem/firmas`, y a través de `operaciones/` del motor.
- El aviso es una cortesía: un canal cuyo destinatario no tiene dato no se envía y el evento sigue; cualquier otro fallo para el evento.
  No está en `subsystem/registroentradasalida` porque sería un ciclo (regla C7).

## Lista blanca de imports de un tipo

`InitialEventManagerImpl` y `PhaseEventManagerImpl` solo importan:

- el paquete base del propio tipo (`States`, `<Code>Util`, sus fases);
- `com.educaflow.tramites.actos..`;
- motor: `com.educaflow.subsystem.tramitador.tramitacion..` (`PhaseEventManager`, `EventContext`, `@WhenEvent`, `@OnEnterState`, `ExpedienteUtil`, `State`);
- dominio: `com.educaflow.subsystem.expedientes.db..` (entidades, enums, repositorios) y `com.educaflow.subsystem.common.db..` (`Centro`, `Persona`, `CargoCodigo`…), más `ExpedienteNotasUtil`, utilidad pura del dominio;
- contrato del callback de firma: `TareaFirmaNotifier` y `TareaFirma` de `subsystem.firmas`;
- tipos valor y utilidades puras: `DocumentoPdf`, `MetaFile`, `BusinessException`, `Convert`, `I18n`, `TextUtil`, `DniUtil`;
- Guice, slf4j, Guava `Preconditions`, `java.*`.

La `<Code>Util` recibe la misma lista más `com.axelor.db.JpaRepository` y `com.axelor.db.Query`, para sus predicados de validación con consulta.

Prohibidos, entre otros: `com.educaflow.tramites.operaciones..`, `com.educaflow.tramites.shared..`, `MetaFileHelper`, `MetaFileUtil`, `SecurityUtil`, `ModelServiceFactory`, `UserService`, `CertificadoDigitalService`, `AlmacenClave`, `CampoFirma`, `TareaFirmaService`, `TareaFirmaInsertDTO`, `TramitadorService`, cualquier `*Service` de un subsistema, y llamar a `EventContext.createRegistroEntrada` o `createRegistroSalida`, que son de `RegistroActos`.

Dirección entre capas, también en E6: `tramites.operaciones..` no depende de `tramites.actos..` ni de ningún tipo; `tramites.actos..` no depende de ningún tipo; `tramites.shared..` no depende de `actos` ni de `operaciones`.
