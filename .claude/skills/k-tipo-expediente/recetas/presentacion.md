# Receta: el usuario presenta un documento (acaba en el registro de entrada)

El camino de las dos **fases comunes** `ENTRADA` y `VERIFICACION` (→ `SKILL.md` §"1.2 Fases"), de los datos tecleados al documento **asentado en el registro de entrada** y verificado.
Ejemplos con el trámite inventado `MiTramite` (`SKILL.md`); uno real: las carpetas `entrada/` y `verificacion/` de cualquier tipo bajo `src/main/java/com/educaflow/tramites/`.

## Índice

§0 Máquina de estados · §1 Modelo · §2 Evento inicial · §3 Documento · §4 `ENTRADA_DATOS` · §5 `PENDIENTE_PRESENTACION` (y §5.5 papel) · §6 `PENDIENTE_VERIFICACION` · §7 Checklist · §8 Anti-patrones.

El registro de entrada asienta el documento **firmado por el usuario** (`RegistroEntrada.documentoOriginalFirmado`): la presentación telemática pasa **siempre** por la firma de `recetas/firma-usuario.md`, aunque el trámite «no la necesite» (servidor o AutoFirma según el certificado); en papel se asienta la solicitud firmada a mano y escaneada (`recetas/presentacion-papel.md`).

| Paso | Qué pasa | Dónde | Sección |
|---|---|---|---|
| 0 | Las dos fases comunes: tres estados de `ENTRADA` y uno de `VERIFICACION` | `TipoExpedienteInstance.xml` | §0 |
| 1 | Los campos: datos, anexos y los cinco comunes heredados de `ExpedienteResoluble` | `domains.xml` | §1 |
| 2 | El expediente nace con solicitante e interesado (los del registro) y en el estado que le toca | `InitialEventManagerImpl` | §2 |
| 3 | El documento que se presenta, con hueco para la firma | `documentospdf/` | §3 |
| 4 | El usuario teclea los datos; el trigger genera el PDF | estado `ENTRADA_DATOS` | §4 |
| 5 | El usuario revisa el PDF, firma y presenta; el trigger asienta el registro y guarda el resguardo | estado `PENDIENTE_PRESENTACION` | §5 |
| 5.5 | En papel: el `TRAMITADOR` adjunta el escaneado, copia los datos y presenta | `PENDIENTE_DOCUMENTO_ESCANEADO` y `ENTRADA_DATOS` | `recetas/presentacion-papel.md` |
| 6 | El `TRAMITADOR` verifica: correcta, o a subsanar | estado `PENDIENTE_VERIFICACION` | §6 |

Dependencias:

- El registro lo crea `EventContext` contra `subsystem/registroentradasalida` (`phaseeventmanager.md` §3): no hay que inyectar ni resolver nada del registro en el trámite.
- La mecánica común está en los actos de `tramites/actos/` (`RegistroActos`, `FirmaActos`, `DocumentosActos`, `NotificacionActos`, `ControlAccesoActos`; catálogo en `actos.md`); los paneles, en los `common-template-views.xml` de `tramites/shared` (`vistas-fases-comunes.md`).
- **MUST NOT** copiar esa mecánica al tipo → `SKILL.md` §"1.2 Fases". El tipo escribe solo lo de esta receta, incluidas las reglas de validación, que van en su validador (`validator-fases-comunes.md`).

## 0. La máquina de estados

- Las dos primeras `<fase>` **MUST** ser las del XML de `tipo-expediente-instance.md`, tal cual (`SKILL.md` §"1.2 Fases"). El tipo solo decide lo que viene después.
- `ENTRADA_DATOS` y `PENDIENTE_PRESENTACION` son **dos** estados: el usuario **MUST** ver el PDF antes de firmarlo y el original **MUST** existir persistido antes de firmar (`FirmaPdf` compara contra él, `recetas/firma-usuario.md` §1.4). Primero `GUARDAR_DATOS` (guarda y genera), después `PRESENTAR` (firma y presenta).
- `BACK` desde `PENDIENTE_PRESENTACION` devuelve a `ENTRADA_DATOS`; al repetir `GUARDAR_DATOS` el PDF se regenera.
- Papel y telemático **comparten estados pero no eventos**: `PENDIENTE_DOCUMENTO_ESCANEADO`, su `CONTINUAR` y el `BACK` de `ENTRADA_DATOS` son solo del papel; `PENDIENTE_PRESENTACION` y su `PRESENTAR`, solo del telemático; `GUARDAR_DATOS` hace una cosa distinta en cada uno (§4.3).
- `DELETE` solo antes de presentar y nunca en `PENDIENTE_PRESENTACION` (desde ahí, `BACK` y borrar); presentado, el expediente ya no se borra (§5.4).
- El destino de presentar es siempre `VERIFICACION` / `PENDIENTE_VERIFICACION`.

## 1. Modelo (`domains.xml`)

```xml
<entity name="MiTramiteV1" extends="ExpedienteResoluble">
    <!-- 1. Los datos que el usuario teclea y que van al documento -->
    <string name="dias"/>
    <enum name="motivo" ref="MotivoMiTramiteV1"/>
    <string name="otroMotivo"/>

    <!-- 2. Lo que el usuario adjunta: va como anexo del registro -->
    <many-to-one name="justificante" title="Foto o PDF del justificante" ref="com.axelor.meta.db.MetaFile"/>

    <!-- 3, 4 y 5: pdfSolicitud, pdfSolicitudFirmada, pdfJustificanteRegistroEntrada, resultadoVerificacion y textoSubsanacion, heredados de ExpedienteResoluble -->
    ...
</entity>
```

1. **Datos**: lo que el usuario rellena y el documento estampa con `self.<campo>` (§3).
2. **Anexos**: un `MetaFile` por fichero aportado (imagen o PDF; el registro admite cualquiera como anexo).
3. **Par original/firmado** (`pdfSolicitud`/`pdfSolicitudFirmada`) → `recetas/firma-usuario.md` §1.2. El original lo genera `GUARDAR_DATOS`; el firmado lo produce `PRESENTAR` (servidor), lo sube el usuario (AutoFirma) o, en papel, es el escaneado del `TRAMITADOR`.
4. **Resguardo** (`pdfJustificanteRegistroEntrada`): el `MetaFile` que devuelve el registro, para enseñárselo al usuario (§6.1).
5. **Verificación** (`resultadoVerificacion`, enum compartido `ResultadoVerificacion` con `CORRECTO`/`SUBSANAR`, y `textoSubsanacion`).

- 3, 4 y 5 son los **campos comunes** de `ExpedienteResoluble`, que paneles y código común nombran tal cual; **MUST NOT** redeclararlos → `modelo.md` §"4.1 Los campos comunes".
- `personaSolicitante`, `personaInteresada`, `numeroExpediente`, `centro` y `claveCertificado` heredados de `Expediente`; **MUST NOT** redeclararlos → `modelo.md` §"2. Campos heredados". Son los que lee `RegistroActos.registrarEntradaSolicitud` (§5.3).

- ✅ CORRECTO: `<entity name="MiTramiteV1" extends="ExpedienteResoluble">` sin ninguno de los cinco campos comunes
- ❌ INCORRECTO: `<entity name="MiTramiteV1" extends="Expediente">` (el trigger no compila → §1.1)

### 1.1 Los actos trabajan con `ExpedienteResoluble`

Los actos de `tramites/actos/` (`actos.md`) reciben un `ExpedienteResoluble` y usan sus getters y setters: el tipo **MUST** extender de ella (§1).

- `RegistroActos.registrarEntradaSolicitud` (fuente de verdad: `tramites/actos/RegistroActos.java`, léelo en tiempo real):
  - asienta `pdfSolicitudFirmada` y guarda el resguardo en `pdfJustificanteRegistroEntrada`, con `fechaHoraPdfJustificanteRegistroEntrada` = la fecha del asiento;
  - avisa al solicitante (resguardo por correo y número por SMS; omite sin abortar el canal que falte);
  - vacía `resultadoVerificacion` y `textoSubsanacion` (la subsanación pedida queda atendida al volver a presentar).
- `fechaHoraPdfSolicitudFirmada` no es la del asiento → `modelo.md` §"1. Estructura fija" (telemático: la pone `FirmaActos.firmarSolicitud`, última firma del PDF, §5.3; papel: `DocumentosActos.fecharSolicitudEscaneada`, `recetas/presentacion-papel.md`).

## 2. Evento inicial (`InitialEventManagerImpl`)

- `EventContext.createRegistroEntrada` (que llama `RegistroActos`) compone solicitante e interesado del asiento (`nombre + " " + apellidos` y `dni`) con `personaSolicitante` y `personaInteresada`, que rellena el motor; el `InitialEventManagerImpl` **MUST NOT** tocarlas → `phaseeventmanager.md` §"2.1 El alta".
- Las personas que nacen vacías (representación: `personaInteresada`) se piden y validan en la entrada de datos → `modelo.md` §"2.1 Las personas del expediente" (panel `solicitanteinteresada.persona-interesada` + su `onLoad`, `vistas-personas.md`).
- Estado inicial según `presentadoEnPapel` → `perfiles.md` §"3. Qué implica al escribir el tipo".

## 3. El documento (`documentospdf/solicitud.xml`)

- XML de definición con `nombreCampo="self.<campo>"` (`documentos.md`); el build genera `TipoDocumentoPdf.SOLICITUD`, que pide el trigger (§4.3); el PDF se dibuja en runtime. Impreso oficial: `documentos.md` §1.
- Hueco de firma `campoFirma` (`<texto rowSpan="4" campoFirma="firmaSolicitante">` al final) → `documentos-campo-firma.md`; mismo nombre en la `<action-method>` y en el trigger → `recetas/firma-usuario.md` §1.3 y §1.5.
- El documento no lleva portada (número, fecha, sello): la pone el registro.

## 4. Estado `ENTRADA_DATOS`: teclear los datos y generar el PDF

### 4.1 Vista (`entrada/views.xml`)

El form `profile="CREADOR"` es el de `vistas.md` §1, salvo en representación: ahí el interesado se pide en un `<editor>` editable con su `onLoad` (§2, `vistas-personas.md`); el genérico:

```xml
<form state="ENTRADA_DATOS">
    <include-panels>
        -expedienteresoluble.subsanacion
        -datos-interesado
        -datos-solicitud
        -justificante-readonly
    </include-panels>
    <panel name="avisoEstadoExpediente" colSpan="12" showFrame="false">
        <help variant="info" colSpan="12">La solicitud está pendiente de que el interesado complete y guarde sus datos</help>
    </panel>
    <footer>
        <buttons-left/>
        <buttons-right>
            <button name="EXIT" colSpan="2" title="Salir" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>
```

- Subida del anexo con `widget="binary-link"` (como `presentadoenpapel.solicitud-escaneada-upload`, `vistas-fases-comunes.md`); form genérico → `vistas.md` §6.1.
- Dónde va `-expedienteresoluble.subsanacion` → `vistas-fases-comunes.md`.
- El form del `CREADOR` **MUST NOT** llevar `BACK` ni nada del papel → `perfiles.md` §"3. Qué implica al escribir el tipo"; `BACK` va en el form `profile="TRAMITADOR"` (`recetas/presentacion-papel.md`).
- Los paneles de datos viven en el form plantilla de la raíz (`vistas.md` §1).

### 4.2 Validator (`entrada/StateEventValidatorImpl.kt`)

```kotlin
@BeanValidationRulesForStateAndEvent
fun getForStateEntradaDatosInEventGuardarDatos(): BeanValidationRules = rules {
    field(model::getDias) {
        +Required()
        +Pattern("^...$")
    }
    field(model::getMotivo) {
        +Required()
    }
    field(model::getOtroMotivo) {
        +ifValueIn(model::getMotivo, listOf(MotivoMiTramiteV1.OTROS)) {
            +Required()
        }
    }
    field(model::getJustificante) {
        +Required()
        +FileType(listOf("image/png", "image/jpeg", "application/pdf"))
        +FileMaxSize(5, SizeUnit.MB)
    }
}

@BeanValidationRulesForStateAndEvent
fun getForStateEntradaDatosInEventBack(): BeanValidationRules = rules { }
```

- Van **todos** los campos que el usuario teclea o sube en este estado (whitelist → `validator.md` §1).
- Las personas que nacen vacías se validan anidadas → `modelo.md` §"2.1 Las personas del expediente".
- **MUST NOT** dar `field(...)` a `pdfSolicitud`, `pdfSolicitudFirmada` ni `pdfJustificanteRegistroEntrada`: los rellena el servidor (§4.3, §5.3, `recetas/presentacion-papel.md`) → `validator.md` §1.
- `DELETE` sin método, `BACK` con `rules { }` vacío → `validator.md` §"5. Los tests que comprueban el validator".

### 4.3 Trigger (`entrada/PhaseEventManagerImpl.java`)

```java
@Inject
RegistroActos registroActos;
@Inject
DocumentosActos documentosActos;
@Inject
ControlAccesoActos controlAccesoActos;

@WhenEvent
public void triggerGuardarDatos(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    controlAccesoActos.exigeSerElCreador(exp, "Solo puede modificar sus propias solicitudes");

    DocumentoPdf solicitudPdf = exp.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.SOLICITUD);
    documentosActos.generarSolicitud(exp, solicitudPdf);

    if (Boolean.TRUE.equals(original.getPresentadoEnPapel())) {
        registroActos.registrarEntradaSolicitud(exp, List.of(exp.getJustificante()), eventContext);
        eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    } else {
        documentosActos.descartarSolicitudFirmada(exp);
        eventContext.updateState(States.Entrada.PENDIENTE_PRESENTACION);
    }
}

@WhenEvent
public void triggerDelete(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    controlAccesoActos.exigeSerElCreador(exp, "Solo puede borrar sus propias solicitudes");
}
```

- Generar el PDF → `DocumentosActos.generarSolicitud` (`acciones-evento.md` §6.1); el acto deja `pdfSolicitud` con su `fechaHoraPdfSolicitud` (`modelo.md` §1).
- Telemáticamente **MUST NOT** registrar aquí `pdfSolicitud`: el asiento lleva el documento firmado, y aún no está firmado ni visto.
- Telemáticamente **MUST** llamar a `descartarSolicitudFirmada`: tras `BACK` o subsanación el firmado anterior ya no vale (`FirmaPdf` lo rechazaría contra el nuevo original).
- En papel **MUST NOT** descartarlo: es el escaneado que se registra; en papel se registra aquí mismo (`recetas/presentacion-papel.md`).
- Lo que el tipo haga además (fechar, limpiar campos del modo no elegido, anexar el justificante al PDF) va antes de generar el PDF.
- `triggerDelete` → `phaseeventmanager.md` §"4. Eventos comunes".

## 5. Estado `PENDIENTE_PRESENTACION`: revisar, firmar y presentar

### 5.1 Vista

La de `recetas/firma-usuario.md` §1.3 tal cual. El genérico: `-expedienteresoluble.ver-pdfSolicitud`, `avisoEstadoExpediente` y `EXIT`.

- **MUST** enseñar el PDF que se va a firmar, no los campos de datos.
- Los dos `PRESENTAR` llevan `prompt` de confirmación: la presentación no se deshace (§5.4).

### 5.2 Validator

- `PRESENTAR`: exactamente `recetas/firma-usuario.md` §1.4; nada más entra en la whitelist (los datos ya se validaron en `GUARDAR_DATOS`).
- `BACK`: `getForStatePendientePresentacionInEventBack()` con `rules { }` vacío → `validator.md` §"5. Los tests que comprueban el validator".

### 5.3 Trigger `PRESENTAR`

```java
private static final String CAMPO_FIRMA_SOLICITUD = "firmaSolicitante";

@Inject
FirmaActos firmaActos;

@WhenEvent
public void triggerPresentar(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    try {
        controlAccesoActos.exigeSerElCreador(exp, "Solo puede presentar sus propias solicitudes");
        Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()) == false, "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());

        // 1. Firma y fecha de la firma (recetas/firma-usuario.md §1.5)
        firmaActos.firmarSolicitud(exp, CAMPO_FIRMA_SOLICITUD);

        // 2. Registro de entrada del documento firmado + los anexos, resguardo, aviso y subsanación atendida
        registroActos.registrarEntradaSolicitud(exp, List.of(exp.getJustificante()), eventContext);

        // 3. Transición: siempre a la verificación
        eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    } finally {
        firmaActos.descartarClaveCertificado(exp);
    }
}

/** Lo disparan dos estados: PENDIENTE_PRESENTACION vuelve a los datos, y ENTRADA_DATOS (solo en papel) vuelve al escaneado. */
@WhenEvent
public void triggerBack(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    firmaActos.descartarClaveCertificado(exp);
    controlAccesoActos.exigeSerElCreador(exp, "Solo puede volver atrás en sus propias solicitudes");

    if (ExpedienteUtil.getState(original) == States.Entrada.ENTRADA_DATOS) {
        Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
        eventContext.updateState(States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO);
    } else {
        eventContext.updateState(States.Entrada.ENTRADA_DATOS);
    }
}
```

1. **Firma**: `firmaActos.firmarSolicitud(exp, CAMPO_FIRMA_SOLICITUD)` firma en el servidor si corresponde y fecha `fechaHoraPdfSolicitudFirmada`; `descartarClaveCertificado` en el `finally` y en `triggerBack` (`firmarSolicitud` ya la borra por su cuenta) → `recetas/firma-usuario.md` §1.5.
2. **`registroActos.registrarEntradaSolicitud(expediente, anexos, eventContext)`**: lo de §1.1.
3. **Transición** con el `States` del tipo: los actos no pueden nombrar los estados de cada tipo.
4. `Preconditions.checkState(...)` en línea (**MUST NOT** extraerse a una función: no dice más que el código): `PRESENTAR` es solo del telemático → `perfiles.md` §"3. Qué implica al escribir el tipo".
5. `triggerBack` decide con `ExpedienteUtil.getState(original) == …`, no con `switch` → `phaseeventmanager.md` §"5. Patrones de transición".

El registro de entrada es de `RegistroActos`. **LIMIT**: 1 registro de entrada por evento (restricciones del PDF y los anexos → `phaseeventmanager.md` §"3. API de `EventContext`"). No hay `BusinessException` que capturar: sus fallos son de programación, no del usuario.

- ✅ CORRECTO: `registroActos.registrarEntradaSolicitud(exp, List.of(exp.getJustificante()), eventContext)` (sin anexos: `List.of()`)
- ❌ INCORRECTO: `eventContext.createRegistroEntrada(exp.getPdfSolicitudFirmada(), ...)` + `exp.setPdfJustificanteRegistroEntrada(...)` a mano en el trigger (es lo que hace `registrarEntradaSolicitud`, y E6 prohíbe saltarse el acto; se olvida el aviso y vaciar la subsanación)
- ❌ INCORRECTO: dejar en `pdfSolicitudFirmada` el `pdfSolicitud` sin firmar antes de `registrarEntradaSolicitud` (registra el original sin firmar)
- ❌ INCORRECTO: resolver `RegistroEntradaService` con `modelServiceFactory` desde el trigger (ya lo hace `EventContext`, que además rellena solicitante, interesado y asunto)

### 5.4 Por qué la presentación no tiene vuelta atrás

El expediente presentado no se «despresenta»: para corregir algo, `VERIFICAR` con `SUBSANAR` (§6) devuelve a `ENTRADA` y la nueva presentación crea **otro** asiento; los dos quedan en el historial.

### 5.5 El camino en papel

→ `recetas/presentacion-papel.md` (cárgalo cuando escribas o toques `PENDIENTE_DOCUMENTO_ESCANEADO`, el form `TRAMITADOR` de `ENTRADA_DATOS` o `CONTINUAR`).

## 6. Fase `VERIFICACION`: el estado `PENDIENTE_VERIFICACION`

El `TRAMITADOR` dice **correcta** (pasa a la fase propia) o a **subsanar** (vuelve a `ENTRADA`).
**MUST NOT** aceptarse ni rechazarse aquí la solicitud: eso es de la fase propia.

### 6.1 Vista (`verificacion/views.xml`)

```xml
<form state="PENDIENTE_VERIFICACION" profile="TRAMITADOR">
    <include-panels>
        -datos-interesado
        -datos-solicitud-readonly
        -justificante-readonly
        -expedienteresoluble.ver-pdfSolicitudFirmada
        expedienteresoluble.verificacion
    </include-panels>
    <footer>
        <buttons-left/>
        <buttons-right>
            <button name="VERIFICAR" colSpan="2" title="Siguiente" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>
```

El genérico es el ✅ de `vistas.md` §6.1 con `-datos-interesado` como primer panel.

- El `TRAMITADOR` ve `pdfSolicitudFirmada` (la firmada o, en papel, la escaneada: lo que verifica) y edita `expedienteresoluble.verificacion` (sin guion).
- El `CREADOR` cae en el genérico y ve `pdfJustificanteRegistroEntrada` (el resguardo).

### 6.2 Validator (`verificacion/StateEventValidatorImpl.kt`)

`getForStatePendienteVerificacionInEventVerificar()` → `validator-fases-comunes.md` (`resultadoVerificacion` obligatorio; `textoSubsanacion` de 10 a 1000 caracteres solo con `SUBSANAR`).

### 6.3 Trigger (`verificacion/PhaseEventManagerImpl.java`)

```java
@Inject
NotificacionActos notificacionActos;
@Inject
ControlAccesoActos controlAccesoActos;

@WhenEvent
public void triggerVerificar(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    controlAccesoActos.exigePertenecerAlCentroDelExpediente(exp, "Solo puede verificar solicitudes de su propio centro");
    controlAccesoActos.exigeOstentarElPerfilDelEstado(exp, "Solo la secretaría del centro puede verificar esta solicitud");

    exp.setFechaVerificacion(LocalDate.now(Convert.defaultZoneId));

    ResultadoVerificacion resultadoVerificacion = exp.getResultadoVerificacion();
    switch (resultadoVerificacion) {
        case CORRECTO -> {
            exp.setTextoSubsanacion(null);
            eventContext.updateState(States.Resolucion.PENDIENTE_RESOLUCION);   // el primer estado de la fase propia
        }
        case SUBSANAR -> {
            notificacionActos.notificarSubsanacion(exp, exp.getTextoSubsanacion());

            // En papel la persona entregará una solicitud nueva: se vuelve a empezar por el escaneado
            if (Boolean.TRUE.equals(original.getPresentadoEnPapel())) {
                eventContext.updateState(States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO);
            } else {
                eventContext.updateState(States.Entrada.ENTRADA_DATOS);
            }
        }
        case null -> throw new IllegalArgumentException("Resultado de la verificación no reconocido: " + resultadoVerificacion);
    }
}
```

- `notificarSubsanacion(expediente, textoSubsanacion)` avisa a `personaSolicitante` por correo y SMS.
- Con `SUBSANAR`, `resultadoVerificacion` y `textoSubsanacion` **se conservan** (los enseña `-expedienteresoluble.subsanacion` en `ENTRADA`) hasta que `registrarEntradaSolicitud` los vacía al volver a presentar (§1.1).
- El `switch` **MUST** quedarse en cada tipo: el destino de `CORRECTO` es un estado de su fase propia (§5.3 punto 3).
- `fechaVerificacion` la fija este trigger (`modelo.md` §1); las guardas van al principio → `motor.md`.

## 7. Checklist

- [ ] Máquina: fases comunes tal cual; presentar → `PENDIENTE_VERIFICACION` (§0).
- [ ] Modelo: `extends="ExpedienteResoluble"`, datos y anexos, sin redeclarar heredados (§1).
- [ ] Evento inicial: estado según `presentadoEnPapel`, sin tocar las personas (§2).
- [ ] Documento con `campoFirma`, mismo nombre en la `<action-method>` y el trigger (§3).
- [ ] `ENTRADA_DATOS`: forms, validator (todos los tecleados, ningún PDF) y trigger por modo (§4).
- [ ] `PENDIENTE_PRESENTACION`: vista y validator de `recetas/firma-usuario.md`; `triggerPresentar` y `triggerBack` (§5).
- [ ] `PENDIENTE_DOCUMENTO_ESCANEADO` → `recetas/presentacion-papel.md`.
- [ ] `PENDIENTE_VERIFICACION`: forms `TRAMITADOR` y genérico, validator común, `triggerVerificar` (§6).

## 8. Anti-patrones

- **MUST NOT** guardar `getDocumentoOriginalFirmado()` como resguardo: el resguardo es `getDocumentoResguardoPresentacion()`, y ya lo guarda `RegistroActos.registrarEntradaSolicitud`.
