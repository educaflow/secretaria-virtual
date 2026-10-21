# Receta: el usuario presenta un documento (acaba en el registro de entrada)

El camino de las dos **fases comunes** `ENTRADA` y `VERIFICACION` (→ `SKILL.md` §"1.2 Fases"): los datos tecleados se convierten en PDF, se firma, se presenta, queda **asentado en el registro de entrada** con su resguardo y se verifica.
Ejemplos con el trámite inventado `MiTramite` (`SKILL.md`); uno real: las carpetas `entrada/` y `verificacion/` de cualquier tipo bajo `src/main/java/com/educaflow/tramites/`.

El registro de entrada asienta el documento **firmado por el usuario** (`RegistroEntrada.documentoOriginalFirmado`): la presentación telemática pasa **siempre** por la firma de `recetas/firma.md` §1 (esta receta la referencia en el paso que le toca); en papel se asienta la solicitud firmada a mano y escaneada (§5.5).

| Paso | Qué pasa | Dónde | Sección |
|---|---|---|---|
| 0 | Las dos fases comunes: tres estados de `ENTRADA` y uno de `VERIFICACION` | `TipoExpedienteInstance.xml` | §0 |
| 1 | Los campos: datos, anexos y los cinco comunes heredados de `ExpedienteResoluble` | `domains.xml` | §1 |
| 2 | El expediente nace con solicitante e interesado (los del registro) y en el estado que le toca | `InitialEventManagerImpl` | §2 |
| 3 | El documento que se presenta, con hueco para la firma | `documentospdf/` | §3 |
| 4 | El usuario teclea los datos; el trigger genera el PDF | estado `ENTRADA_DATOS` | §4 |
| 5 | El usuario revisa el PDF, firma y presenta; el trigger asienta el registro y guarda el resguardo | estado `PENDIENTE_PRESENTACION` | §5 |
| 5.5 | En papel: el `TRAMITADOR` adjunta el escaneado, copia los datos y presenta | `PENDIENTE_DOCUMENTO_ESCANEADO` y `ENTRADA_DATOS` | §5.5 |
| 6 | El `TRAMITADOR` verifica: correcta, o a subsanar | estado `PENDIENTE_VERIFICACION` | §6 |

Dependencias:

- El registro lo crea `EventContext` contra `subsystem/registroentradasalida` (`phaseeventmanager.md` §3): no hay que inyectar ni resolver nada del registro en el trámite.
- Lo común está en `tramites/shared/registro/` (`RegistroEntradaSalidaHelper`), `tramites/shared/firma/` (`FirmaExpedienteHelper`) y `tramites/shared/notificaciones/` (`NotificacionesExpedienteHelper`); los paneles, en los `common-template-views.xml` de `tramites/shared` (`vistas.md` §3.2).
- **MUST NOT** copiar esa lógica al tipo → `SKILL.md` §"1.2 Fases". El tipo escribe solo lo de esta receta, incluidas las reglas de validación, que van en su validador (`validator.md` §3.2).

## 0. La máquina de estados

```xml
<fase name="ENTRADA" title="Entrada">
    <state name="PENDIENTE_DOCUMENTO_ESCANEADO" events="DELETE,CONTINUAR"          profile="TRAMITADOR" title="Pendiente de adjuntar la solicitud en papel escaneada"/>
    <state name="ENTRADA_DATOS"                 events="DELETE,BACK,GUARDAR_DATOS" profile="CREADOR"    title="Entrada de datos"/>
    <state name="PENDIENTE_PRESENTACION"        events="BACK,PRESENTAR"            profile="CREADOR"    title="Pendiente de presentación"/>
</fase>
<fase name="VERIFICACION" title="Verificación">
    <state name="PENDIENTE_VERIFICACION"        events="VERIFICAR"                 profile="TRAMITADOR" title="Pendiente de verificación"/>
</fase>
<fase name="RESOLUCION" title="Resolución">
    <state name="PENDIENTE_RESOLUCION"          events="RESOLVER"                  profile="TRAMITADOR" title="Pendiente de resolución"/>
    ...
</fase>
```

- Las dos primeras `<fase>` **MUST** ser estas tal cual → `SKILL.md` §"1.2 Fases". El tipo solo decide lo que viene después.
- `ENTRADA_DATOS` y `PENDIENTE_PRESENTACION` son **dos** estados: el usuario **MUST** ver el PDF antes de firmarlo y el original **MUST** existir persistido antes de firmar (`FirmaPdf` compara contra él, `recetas/firma.md` §1.4). Primero `GUARDAR_DATOS` (guarda y genera), después `PRESENTAR` (firma y presenta).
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
3. **Par original/firmado** (`pdfSolicitud`/`pdfSolicitudFirmada`) → `recetas/firma.md` §1.2. El original lo genera `GUARDAR_DATOS`; el firmado lo produce `PRESENTAR` (servidor), lo sube el usuario (AutoFirma) o, en papel, es el escaneado del `TRAMITADOR`.
4. **Resguardo** (`pdfJustificanteRegistroEntrada`): el `MetaFile` que devuelve el registro, para enseñárselo al usuario (§6.1).
5. **Verificación** (`resultadoVerificacion`, enum compartido `ResultadoVerificacion` con `CORRECTO`/`SUBSANAR`, y `textoSubsanacion`).

- 3, 4 y 5 son los **campos comunes** de `ExpedienteResoluble`, que paneles y código común nombran tal cual; **MUST NOT** redeclararlos → `modelo.md` §"4.1 Los campos comunes".
- `personaSolicitante`, `personaInteresada`, `numeroExpediente`, `centro` y `claveCertificado` heredados de `Expediente`; **MUST NOT** redeclararlos → `modelo.md` §"2. Campos heredados". Son los que lee `createRegistroEntrada` (§5.3).

- ✅ CORRECTO: `<entity name="MiTramiteV1" extends="ExpedienteResoluble">` sin ninguno de los cinco campos comunes
- ❌ INCORRECTO: `<entity name="MiTramiteV1" extends="Expediente">` (los helpers reciben un `ExpedienteResoluble`: el trigger no compila)
- ❌ INCORRECTO: `<many-to-one name="pdfSolicitudFirmada" .../>` en el `domains.xml` del tipo (ya lo hereda)

### 1.1 El código común trabaja con `ExpedienteResoluble`

`RegistroEntradaSalidaHelper` (`tramites/shared/registro/`) y `FirmaExpedienteHelper` (`tramites/shared/firma/`) reciben un `ExpedienteResoluble` y usan sus getters y setters: el tipo **MUST** extender de ella (§1).

- `registroEntradaSolicitud` fija `fechaHoraPdfJustificanteRegistroEntrada` con la fecha del asiento y vacía `resultadoVerificacion` y `textoSubsanacion` (la subsanación pedida queda atendida al volver a presentar).
- `fechaHoraPdfSolicitudFirmada` no es la del asiento → `modelo.md` §"1. Estructura fija" (telemático: última firma del PDF, §5.3; papel: `getCreatedOn()` del escaneado, §5.5).

## 2. Evento inicial (`InitialEventManagerImpl`)

- `createRegistroEntrada` compone solicitante e interesado del asiento (`nombre + " " + apellidos` y `dni`) con `personaSolicitante` y `personaInteresada`, que rellena el motor; el `InitialEventManagerImpl` **MUST NOT** tocarlas → `phaseeventmanager.md` §"2.1 El alta".
- Las personas que nacen vacías (representación: `personaInteresada`) **MUST** pedirse y validarse en la entrada de datos (panel `solicitanteinteresada.persona-interesada` + su `onLoad`, `vistas.md` §3.1) → `modelo.md` §"2.1 Las personas del expediente"; si no, el asiento sale sin interesado.
- Estado inicial según `presentadoEnPapel` → `perfiles.md` §"3. Qué implica al escribir el tipo".

## 3. El documento (`documentospdf/solicitud.xml`)

- XML de definición con `nombreCampo="self.<campo>"` (`documentos.md`); el build genera `TipoDocumentoPdf.SOLICITUD`, que pide el trigger (§4.3); el PDF se dibuja en runtime. Impreso oficial: `documentos.md` §1.
- Hueco de firma `campoFirma` (`<texto rowSpan="4" campoFirma="firmaSolicitante">` al final) → `documentos.md` §"2.10 El hueco de la firma"; mismo nombre en la `<action-method>` y en el trigger → `recetas/firma.md` §1.3 y §1.5.
- El registro no necesita nada del documento: la portada (número, fecha, sello) la genera él y la antepone al PDF firmado.

## 4. Estado `ENTRADA_DATOS`: teclear los datos y generar el PDF

### 4.1 Vista (`entrada/views.xml`)

```xml
<form state="ENTRADA_DATOS" profile="CREADOR">
    <include-panels>
        -expedienteresoluble.subsanacion
        -datos-interesado
        datos-solicitud
        justificante-upload
    </include-panels>
    <footer>
        <buttons-left>
            <button name="DELETE" colSpan="3" css="btn-danger" outline="true" icon="trash" title="Borrar el expediente"
                    onClick="subsysTramitador-event-action" prompt="¿Está seguro que desea borrar el expediente?"/>
        </buttons-left>
        <buttons-right>
            <button name="GUARDAR_DATOS" colSpan="3" title="Siguiente" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>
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
            <button name="EXIT" colSpan="3" title="Salir" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>
```

- El form del `CREADOR` incluye editables los paneles de datos y el de subida del anexo (`widget="binary-link"`, `vistas.md` §6); el genérico los incluye todos con `-`, solo `EXIT` y `avisoEstadoExpediente` (`vistas.md` §6.1).
- `-expedienteresoluble.subsanacion` va el primero en los forms de `ENTRADA` donde se corrige la solicitud: solo se ve cuando el verificador pidió subsanar.
- El form del `CREADOR` **MUST NOT** llevar `BACK` ni nada del papel → `perfiles.md` §"3. Qué implica al escribir el tipo"; `BACK` va en el form `profile="TRAMITADOR"` (§5.5).
- Los paneles de datos viven en el form plantilla de la raíz (`vistas.md` §1); los comunes, en `tramites/shared` (`vistas.md` §3.2).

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

- Van **todos** los campos que el usuario teclea o sube en este estado: el `rules { }` es la whitelist del evento (`validator.md` §1).
- Las personas que nacen vacías se validan anidadas → `modelo.md` §"2.1 Las personas del expediente".
- **MUST NOT** dar `field(...)` a `pdfSolicitud`, `pdfSolicitudFirmada` ni `pdfJustificanteRegistroEntrada`: los rellena el servidor (§4.3, §5.3, §5.5) → `validator.md` §"6. Anti-patrones".
- `DELETE` sin método, `BACK` con `rules { }` vacío → `validator.md` §"5. Los tests que comprueban el validator".

### 4.3 Trigger (`entrada/PhaseEventManagerImpl.java`)

```java
@Inject
RegistroEntradaSalidaHelper registroEntradaSalidaHelper;

@WhenEvent
public void triggerGuardarDatos(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    DocumentoPdf solicitudPdf = exp.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.SOLICITUD);
    exp.setPdfSolicitud(MetaFileHelper.createMetaFile(solicitudPdf));

    if (Boolean.TRUE.equals(original.getPresentadoEnPapel())) {
        registroEntradaSalidaHelper.registroEntradaSolicitud(exp, List.of(exp.getJustificante()), eventContext);
        eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    } else {
        exp.setPdfSolicitudFirmada(null);
        eventContext.updateState(States.Entrada.PENDIENTE_PRESENTACION);
    }
}

@WhenEvent
public void triggerDelete(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    MiTramiteV1Util.exigeSerElCreador(exp, "Solo puede borrar sus propias solicitudes");
}
```

- Genera el PDF (`phaseeventmanager.md` §6.1) y decide por `original.getPresentadoEnPapel()`.
- Telemáticamente **MUST NOT** crear aquí el registro: el documento aún no está firmado ni visto; un asiento lleva lo presentado, no un borrador.
- Telemáticamente **MUST** vaciar `pdfSolicitudFirmada`: tras `BACK` o subsanación el firmado anterior ya no vale (`FirmaPdf` lo rechazaría contra el nuevo original).
- En papel **MUST NOT** vaciarlo: es el escaneado que se registra; en papel se registra aquí mismo (§5.5).
- Lo que el tipo haga además (fechar, limpiar campos del modo no elegido, anexar el justificante al PDF) va antes de generar el PDF.
- `triggerDelete` → `phaseeventmanager.md` §"4. Eventos comunes".

## 5. Estado `PENDIENTE_PRESENTACION`: revisar, firmar y presentar

### 5.1 Vista

La de `recetas/firma.md` §1.3 tal cual: `-expedienteresoluble.ver-pdfSolicitud`, `firma.firma-solicitud`, el `onLoad`, `BACK` a la izquierda y los dos `PRESENTAR` a la derecha. El genérico: `-expedienteresoluble.ver-pdfSolicitud`, `avisoEstadoExpediente` y `EXIT`.

- **MUST** enseñar el PDF que se va a firmar, no los campos de datos: el usuario firma un documento y tiene que verlo.
- Los dos `PRESENTAR` llevan `prompt` de confirmación: la presentación no se deshace (§5.4).
- Acciones `exp-<Code>-…` → `recetas/firma.md` §1.3.

### 5.2 Validator

- `PRESENTAR`: exactamente `recetas/firma.md` §1.4 (dos `field(...)`, dos ramas complementarias). Nada más entra en la whitelist: los datos se validaron en `GUARDAR_DATOS` y aquí no se editan.
- `BACK`: `getForStatePendientePresentacionInEventBack()` con `rules { }` vacío → `validator.md` §"5. Los tests que comprueban el validator".

### 5.3 Trigger `PRESENTAR`

```java
private static final String CAMPO_FIRMA_SOLICITUD = "firmaSolicitante";

@WhenEvent
public void triggerPresentar(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    try {
        Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()) == false, "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());

        // 1. Firma (recetas/firma.md §1.5)
        firmaExpedienteHelper.firmarSolicitudEnServidor(SecurityUtil.getUser().getDni(), exp, CAMPO_FIRMA_SOLICITUD);
        FirmaExpedienteHelper.actualizarFechaHoraPdfSolicitudFirmada(exp);

        // 2. Registro de entrada del documento firmado + los anexos, resguardo y subsanación atendida
        registroEntradaSalidaHelper.registroEntradaSolicitud(exp, List.of(exp.getJustificante()), eventContext);

        // 3. Transición: siempre a la verificación
        eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    } finally {
        exp.setClaveCertificado(null);
    }
}

/** Lo disparan dos estados: PENDIENTE_PRESENTACION vuelve a los datos, y ENTRADA_DATOS (solo en papel) vuelve al escaneado. */
@WhenEvent
public void triggerBack(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    exp.setClaveCertificado(null);

    if (RegistroEntradaSalidaHelper.estaEn(original, States.Entrada.ENTRADA_DATOS)) {
        Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
        eventContext.updateState(States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO);
    } else {
        eventContext.updateState(States.Entrada.ENTRADA_DATOS);
    }
}
```

1. **Firma** (`firmarSolicitudEnServidor` + `actualizarFechaHoraPdfSolicitudFirmada`, `claveCertificado` a `null` en el `finally` y en `triggerBack`) → `recetas/firma.md` §1.5.
2. **`registroEntradaSolicitud(expediente, anexos, eventContext)`**: `eventContext.createRegistroEntrada(pdfSolicitudFirmada, anexos)` (`phaseeventmanager.md` §3), guarda el resguardo (`getDocumentoResguardoPresentacion()`) en `pdfJustificanteRegistroEntrada` con la fecha del asiento y vacía la subsanación (§1.1).
3. **Transición** con el `States` del tipo: lo único que el código común no puede hacer, porque cada tipo solo nombra sus propios estados.
4. `Preconditions.checkState(...)` en línea (**MUST NOT** extraerse a una función: no dice más que el código): `PRESENTAR` es solo del telemático → `perfiles.md` §"3. Qué implica al escribir el tipo".
5. `triggerBack` decide con `RegistroEntradaSalidaHelper.estaEn`, no con `switch` → `phaseeventmanager.md` §"5. Patrones de transición".
6. Los helpers se inyectan con `@Inject` de campo; `estaEn` y `actualizarFechaHoraPdf*Firmada` son estáticos.

Restricciones de `createRegistroEntrada` (uno por evento, PDF no nulo, anexos con `fileName`) → `phaseeventmanager.md` §"3. API de `EventContext`". No hay `BusinessException` que capturar: sus fallos son de programación, no del usuario.

- ✅ CORRECTO: `registroEntradaSalidaHelper.registroEntradaSolicitud(exp, List.of(exp.getJustificante()), eventContext)` (sin anexos: `List.of()`)
- ❌ INCORRECTO: `eventContext.createRegistroEntrada(exp.getPdfSolicitudFirmada(), ...)` + `exp.setPdfJustificanteRegistroEntrada(...)` a mano en el trigger (es lo que hace `registroEntradaSolicitud`; CPD rompe el build y se olvida vaciar la subsanación)
- ❌ INCORRECTO: dejar en `pdfSolicitudFirmada` el `pdfSolicitud` sin firmar antes de `registroEntradaSolicitud` (registra el original sin firmar)
- ❌ INCORRECTO: `eventContext.updateState(States.Resolucion.PENDIENTE_RESOLUCION)` tras presentar (se salta la fase común `VERIFICACION`)
- ❌ INCORRECTO: resolver `RegistroEntradaService` con `modelServiceFactory` desde el trigger (ya lo hace `EventContext`, que además rellena solicitante, interesado y asunto)

### 5.4 Por qué la presentación no tiene vuelta atrás

El asiento tiene número y fecha oficiales y queda en el historial del expediente y en el registro del centro: el expediente no se "despresenta".
Si hay que corregir algo, `VERIFICAR` con `SUBSANAR` (§6) devuelve a `ENTRADA` y la nueva presentación crea **otro** asiento; los dos quedan en el historial.

### 5.5 El camino en papel

El `TRAMITADOR` registra una solicitud entregada en papel (`perfiles.md`): el documento es la solicitud **firmada a mano y escaneada**, en el mismo campo `pdfSolicitudFirmada`. Es parte de la fase común, no una variante opcional.

1. Nace en `PENDIENTE_DOCUMENTO_ESCANEADO` cuando `presentadoEnPapel` es `true` (§2).
2. Ahí el `TRAMITADOR` sube el escaneado con el panel común `presentadoenpapel.solicitud-escaneada-upload`; `CONTINUAR` exige PDF y pasa a `ENTRADA_DATOS`.
3. En `ENTRADA_DATOS` copia los datos con el form `profile="TRAMITADOR"`, incluidas las personas, que en papel nacen vacías (`modelo.md` §2.1). `BACK` vuelve al escaneado.
4. `GUARDAR_DATOS` registra directamente con `registroEntradaSolicitud(...)` (§4.3): sin `PENDIENTE_PRESENTACION` ni firma.
5. Eventos de un solo modo: `Preconditions.checkState(...)` en línea → `perfiles.md` §"3. Qué implica al escribir el tipo".

```xml
<!-- entrada/views.xml -->
<form state="PENDIENTE_DOCUMENTO_ESCANEADO" profile="TRAMITADOR">
    <include-panels>
        -expedienteresoluble.subsanacion
        presentadoenpapel.solicitud-escaneada-upload
    </include-panels>
    <footer>
        <buttons-left>
            <button name="DELETE" colSpan="3" css="btn-danger" outline="true" icon="trash" title="Borrar el expediente"
                    onClick="subsysTramitador-event-action" prompt="¿Está seguro que desea borrar el expediente?"/>
        </buttons-left>
        <buttons-right>
            <button name="CONTINUAR" colSpan="3" title="Siguiente" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>

<form state="ENTRADA_DATOS" profile="TRAMITADOR" onLoad="subsysExpedientes-persona-interesada-onLoad-action">
    <include-panels>
        -expedienteresoluble.subsanacion
        datos-interesado-editable
        datos-solicitud
        justificante-upload
        -presentadoenpapel.solicitud-escaneada-readonly
    </include-panels>

    <panel name="avisoEntradaDatosTramitador" colSpan="12" showFrame="false">
        <help variant="info" colSpan="12" showIf="!presentadoEnPapel">La solicitud está pendiente de que el interesado complete o corrija los datos y la presente</help>
        <help variant="info" colSpan="12" showIf="presentadoEnPapel">Copie los datos de la solicitud entregada en papel que ha adjuntado escaneada. Al presentarla se registrará su entrada</help>
    </panel>

    <footer>
        <buttons-left>
            <button name="DELETE" colSpan="3" showIf="presentadoEnPapel" .../>
            <button name="BACK" showIf="presentadoEnPapel" colSpan="3" outline="true" title="Atrás" onClick="subsysTramitador-event-action"/>
        </buttons-left>
        <buttons-right>
            <button name="GUARDAR_DATOS" showIf="presentadoEnPapel" colSpan="3" title="Presentar la solicitud" onClick="subsysTramitador-event-action"
                    prompt="Va a presentar la solicitud entregada en papel. Una vez presentada no podrá modificarla"/>
        </buttons-right>
    </footer>
</form>
```

- `showIf="presentadoEnPapel"` en botones y aviso del form `TRAMITADOR`, y aviso `showIf="!presentadoEnPapel"` → `perfiles.md` §"3. Qué implica al escribir el tipo". El `<field hidden="true"/>` de `presentadoEnPapel` ya lo declara el panel editable de la persona (`vistas.md` §6.2).
- Validator de `CONTINUAR` (`pdfSolicitudFirmada`: `Required` + `FileType` PDF + `FileMaxSize` 10 MB) → `validator.md` §"3.2 Reglas de las fases comunes". Es el **único** evento en que `pdfSolicitudFirmada` entra en la whitelist sin `FirmaPdf`.

```java
/** Solo en papel: adjuntada la solicitud escaneada, se pasa a copiar sus datos. */
@WhenEvent
public void triggerContinuar(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
    exp.setFechaHoraPdfSolicitudFirmada(exp.getPdfSolicitudFirmada().getCreatedOn());

    eventContext.updateState(States.Entrada.ENTRADA_DATOS);
}
```

- `fechaHoraPdfSolicitudFirmada` = `getCreatedOn()` del escaneado (`actualizarFechaHoraPdfSolicitudFirmada` lanza `IllegalStateException` sin firmas) → `modelo.md` §"1. Estructura fija". Si se resube tras `BACK`, `CONTINUAR` la recalcula.
- `PENDIENTE_DOCUMENTO_ESCANEADO` lleva además su form genérico (solo `EXIT` y `avisoEstadoExpediente`).
- `GUARDAR_DATOS` lleva título distinto en cada form: «Siguiente» para el `CREADOR`, «Presentar la solicitud» con `prompt` para el `TRAMITADOR`, que es quien presenta.

## 6. Fase `VERIFICACION`: el estado `PENDIENTE_VERIFICACION`

Toda presentación acaba aquí. El `TRAMITADOR` dice una de dos cosas: **correcta** (pasa a la fase propia) o a **subsanar** (vuelve a `ENTRADA`). **MUST NOT** aceptarse ni rechazarse aquí la solicitud: eso es de la fase propia.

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
            <button name="VERIFICAR" colSpan="3" title="Siguiente" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>
<form state="PENDIENTE_VERIFICACION">
    <include-panels>
        -datos-interesado
        -datos-solicitud-readonly
        -expedienteresoluble.ver-pdfJustificanteRegistroEntrada
    </include-panels>
    <panel name="avisoEstadoExpediente" colSpan="12" showFrame="false">
        <help variant="info" colSpan="12">La solicitud está pendiente de que la secretaría del centro la verifique</help>
    </panel>
    <footer>
        <buttons-left/>
        <buttons-right>
            <button name="EXIT" colSpan="3" title="Salir" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>
```

- El `TRAMITADOR` ve `pdfSolicitudFirmada` (la firmada o, en papel, la escaneada: lo que verifica) y edita `expedienteresoluble.verificacion` (sin guion).
- El `CREADOR` cae en el genérico y ve `pdfJustificanteRegistroEntrada`: el resguardo con número de registro, su prueba de haber presentado.
- La cabecera global ya enseña el historial con los registros de cada estado (`vistas.md` §3): nada más que declarar.

### 6.2 Validator (`verificacion/StateEventValidatorImpl.kt`)

`getForStatePendienteVerificacionInEventVerificar()` → `validator.md` §"3.2 Reglas de las fases comunes" (`resultadoVerificacion` obligatorio; `textoSubsanacion` de 10 a 1000 caracteres solo con `SUBSANAR`).

### 6.3 Trigger (`verificacion/PhaseEventManagerImpl.java`)

```java
@Inject
NotificacionesExpedienteHelper notificacionesExpedienteHelper;

@WhenEvent
public void triggerVerificar(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    ResultadoVerificacion resultadoVerificacion = exp.getResultadoVerificacion();
    switch (resultadoVerificacion) {
        case CORRECTO -> {
            exp.setTextoSubsanacion(null);
            eventContext.updateState(States.Resolucion.PENDIENTE_RESOLUCION);   // el primer estado de la fase propia
        }
        case SUBSANAR -> {
            notificacionesExpedienteHelper.notificarSubsanacion(exp, exp.getTextoSubsanacion());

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

- `notificarSubsanacion(expediente, textoSubsanacion)` avisa a `personaSolicitante` por correo y SMS. Es cortesía: el canal sin dato no se envía y la verificación sigue.
- Con `SUBSANAR`, `resultadoVerificacion` y `textoSubsanacion` **se conservan** (los enseña `-expedienteresoluble.subsanacion` en `ENTRADA`) hasta que `registroEntradaSolicitud` los vacía al volver a presentar (§1.1).
- Con `CORRECTO` se vacía el texto que hubiera quedado tecleado.
- El `switch` **MUST** quedarse en cada tipo: el destino de `CORRECTO` es un estado de su fase propia y solo él puede nombrar su `States`.
- Lo que el tipo haga además (guardas, fecha y autor de la verificación) va al principio del trigger → `SKILL.md` §"1.6 Qué hace el motor por ti".

## 7. Checklist

- [ ] Máquina: las dos fases comunes tal cual (§0); presentar transita siempre a `VERIFICACION` / `PENDIENTE_VERIFICACION`.
- [ ] Modelo: `extends="ExpedienteResoluble"`, datos y anexos; sin redeclarar los cinco comunes ni `personaSolicitante`/`personaInteresada`/`claveCertificado` (§1).
- [ ] Evento inicial: estado según `presentadoEnPapel`, sin tocar las personas; la entrada de datos pide y valida las que nacen vacías (§2).
- [ ] Documento: XML en `documentospdf/` con `campoFirma`; mismo nombre en la `<action-method>` y en el trigger (§3).
- [ ] `ENTRADA_DATOS`: forms `CREADOR`, `TRAMITADOR` y genérico con `-expedienteresoluble.subsanacion`; validator con **todos** los tecleados y **ninguno** de los PDF; trigger que genera `pdfSolicitud` y, telemáticamente, vacía el firmado y transita sin registrar; en papel, `registroEntradaSolicitud` (§4).
- [ ] `PENDIENTE_PRESENTACION`: vista y validator de `recetas/firma.md` §1; trigger con `checkState` telemático, firma, `registroEntradaSolicitud`, transición y `finally`; `triggerBack` vacía la clave y decide con `estaEn` (§5).
- [ ] `PENDIENTE_DOCUMENTO_ESCANEADO`: form `TRAMITADOR` con `presentadoenpapel.solicitud-escaneada-upload`, validator del PDF escaneado, `triggerContinuar` con `checkState` papel y `getCreatedOn()` (§5.5).
- [ ] `PENDIENTE_VERIFICACION`: `TRAMITADOR` ve `-expedienteresoluble.ver-pdfSolicitudFirmada` y edita `expedienteresoluble.verificacion`; genérico con `-expedienteresoluble.ver-pdfJustificanteRegistroEntrada`; validator común; trigger con `notificarSubsanacion` y destino según resultado y modo (§6).

## 8. Anti-patrones

- **MUST NOT** registrar en la rama telemática de `GUARDAR_DATOS` ni registrar `pdfSolicitud`: el asiento lleva el documento **firmado**, y la firma ocurre en `PRESENTAR` (§4.3).
- **MUST NOT** guardar `getDocumentoOriginalFirmado()` como resguardo: el resguardo es `getDocumentoResguardoPresentacion()`, y ya lo guarda `registroEntradaSolicitud`.
- **MUST NOT** hablar con `subsystem/registroentradasalida` desde el trámite: la única puerta es `eventContext.createRegistroEntrada`, a través de `registroEntradaSolicitud` (§5.3).
- **MUST NOT** saltarse la firma "porque este trámite no la necesita": el registro asienta un documento firmado y `recetas/firma.md` §1 decide servidor o AutoFirma según el certificado. Única excepción, el papel (§5.5), con la firma manuscrita del escaneado.
- **MUST NOT** cambiar nombres de fases, estados, eventos o campos comunes → `SKILL.md` §"1.2 Fases"; ni saltarse `VERIFICACION` (§0).
- **MUST NOT** aceptar ni rechazar la solicitud en `VERIFICAR` (§6).
