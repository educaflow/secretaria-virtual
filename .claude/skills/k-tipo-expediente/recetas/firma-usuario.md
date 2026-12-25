# 1. El usuario firma al presentar (en servidor o con AutoFirma)

Lo que escribe cada tipo para que el usuario firme el documento que presenta: documento, modelo, vista, validator y trigger.

## Índice

§1.1 Cómo funciona · §1.2 Documento y modelo · §1.3 Vista · §1.4 Validator · §1.5 Trigger · §1.6 Checklist.

## 1.1 Cómo funciona

- Quien firma es siempre el **usuario autenticado** (DNI con `SecurityUtil.getUser().getDni()`, CLAUDE.md «Usuario autenticado»), nunca del bean ni del formulario.
- Servidor (certificado custodiado) o AutoFirma lo decide su `SituacionFirma` (`subsystem/criptografia`), **no el trámite**; el servidor la recalcula del DNI cada vez con `CertificadoDigitalService.getSituacionFirmaByDni(dni)`.
- `SituacionFirma.isFirmaEnServidor()` es **la** definición de «corresponde firmar en servidor».
  **MUST NOT** enumerar valores del enum en validator, vista ni trigger (❌ `showIf="situacionFirma=='DISPOSITIVO_CON_PIN' || ..."`, una situación nueva se quedaría sin botón).
- Servidor: el usuario teclea la clave de su certificado (PIN o contraseña) en `claveCertificado` y el trigger firma con ella.
  AutoFirma: el usuario sube el PDF firmado y el validator comprueba la firma.
- Código común en `tramites/shared/firma/`: `FirmaServidorRules.kt` (reglas del validator) y `FirmaExpedienteHelper` (firma en servidor y fechado de la solicitud/resolución de un `ExpedienteResoluble`; por dentro `FirmaEnServidorService.firmar`; fuente de verdad: `tramites/shared/firma/FirmaExpedienteHelper.java`, léelo en tiempo real).
- La firma de **la solicitud** en la fase común `ENTRADA` (`recetas/presentacion.md` §5) ya está montada (panel `firma.firma-solicitud` §1.3, `FirmaExpedienteHelper.firmarSolicitudEnServidorSiCorresponde` §1.5).

## 1.2 Documento y modelo (`documentospdf/` y `domains.xml`)

- Hueco de la firma: `campoFirma="firmaSolicitante"` → `documentos-campo-firma.md`.
- Par de campos `MetaFile` original/firmado.
  El original lo genera el trigger anterior (`acciones-evento.md` §6.1); el firmado lo sube el usuario (AutoFirma) o lo genera el trigger que presenta (servidor).
  - El de la solicitud (`pdfSolicitud`/`pdfSolicitudFirmada`) ya viene de `ExpedienteResoluble` y **MUST NOT** redeclararse → `modelo.md` §1.
  - Solo un documento que no sea uno de los PDF heredados de `ExpedienteResoluble` declara su par propio:
  ```xml
  <many-to-one name="pdfAnexo" title="PDF del anexo" ref="com.axelor.meta.db.MetaFile" />
  <many-to-one name="pdfAnexoFirmado" title="PDF del anexo firmado" ref="com.axelor.meta.db.MetaFile" />
  ```
- `claveCertificado` ya está heredado de `Expediente` (`modelo.md` §2: transient, `password="true"`, nunca se persiste ni se devuelve): **MUST NOT** redeclararlo.
- La situación de firma **MUST NOT** ser un campo de la entidad (❌ `<string name="situacionFirma" .../>` en el `domains.xml`, es un campo de vista: §1.3).

## 1.3 Vista (`views.xml` de la fase)

Paneles comunes: el visor `expedienteresoluble.ver-pdfSolicitud` (`vistas-visor-pdf.md`) y `firma.firma-solicitud` de `tramites/shared/firma/common-template-views.xml` (`vistas-fases-comunes.md`).
Dónde se declaran las acciones propias → `vistas.md` §6; se nombran `exp-<Code>-…`.
- ✅ CORRECTO: `exp-MiTramiteV1-set-situacionFirma-action`
- ❌ INCORRECTO: `set-situacionFirma-action` (nombre global: chocaría con la acción homónima de otro tipo o versión)

```xml
<form state="PENDIENTE_PRESENTACION" profile="CREADOR" onLoad="exp-MiTramiteV1-PENDIENTE_PRESENTACION-onLoad-action">
    <include-panels>
        -expedienteresoluble.ver-pdfSolicitud
        firma.firma-solicitud
    </include-panels>

    <footer>
        <buttons-left>
            <button name="BACK" colSpan="2" outline="true" title="Atrás" onClick="subsysTramitador-event-action"/>
        </buttons-left>
        <buttons-right>
            <button name="PRESENTAR" colSpan="3" title="Firmar con AutoFirma__!! y Presentar la solicitud" showIf="situacionFirma=='SIN_CERTIFICADO'" onClick="serial:exp-MiTramiteV1-firmarDocumentacionParaPresentar-action,subsysTramitador-event-action" prompt="¿Esta seguro que desea presentar la documentación?&lt;br&gt;No podrá deshacer esta acción"/>
            <button name="PRESENTAR" colSpan="3" title="Firmar y Presentar la solicitud" showIf="firmaEnServidor" onClick="serial:subsysTramitador-event-action,exp-MiTramiteV1-set-claveCertificado-null-action" prompt="¿Esta seguro que desea presentar la documentación?&lt;br&gt;No podrá deshacer esta acción"/>
        </buttons-right>
    </footer>
</form>

<action-group name="exp-MiTramiteV1-PENDIENTE_PRESENTACION-onLoad-action">
    <action name="exp-MiTramiteV1-set-situacionFirma-action"/>
</action-group>

<action-record name="exp-MiTramiteV1-set-situacionFirma-action" model="com.educaflow.subsystem.expedientes.db.MiTramiteV1">
    <field name="situacionFirma" expr="call:com.educaflow.subsystem.criptografia.controller.CertificadoDigitalController:getSituacionFirma()"/>
    <field name="firmaEnServidor" expr="call:com.educaflow.subsystem.criptografia.controller.CertificadoDigitalController:isFirmaEnServidor()"/>
</action-record>

<action-method name="exp-MiTramiteV1-firmarDocumentacionParaPresentar-action">
    <call class="com.educaflow.tramites.shared.firma.FirmaClienteController" method='firmarDocumentoEnCampo(id,"pdfSolicitud","pdfSolicitudFirmada","firmaSolicitante")'/>
</action-method>

<action-record name="exp-MiTramiteV1-set-claveCertificado-null-action" model="com.educaflow.subsystem.expedientes.db.MiTramiteV1">
    <field name="claveCertificado" expr="eval: null"/>
</action-record>
```

1. **Panel común `firma.firma-solicitud`** (fuente de verdad: `tramites/shared/firma/common-template-views.xml` y el enum `subsystem/criptografia/service/SituacionFirma.java`, léelos en tiempo real):
   - Campos de vista `situacionFirma` (string) y `firmaEnServidor` (boolean), con `type=` porque no existen en la entidad; solo viajan servidor→cliente.
   - Un panel por situación con `showIf="situacionFirma=='X'"` (ahí sí se compara el valor: ayuda y PIN/contraseña dependen de cada uno).
     `<field name="claveCertificado" widget="password">` solo en `DISPOSITIVO_SIN_PIN` («PIN») y `FICHERO_SIN_CLAVE` («Contraseña»); `SIN_DNI` lleva un `<help variant="warning">`.
   - **MUST** incluirse **sin guion** (❌ `-firma.firma-solicitud`: `claveCertificado` queda de solo lectura y no se puede firmar en servidor).
   - ❌ declarar inline en el form `firmaSolicitudSinCertificado`, `firmaSolicitudFicheroSinClave`… (ya están en el panel común).
2. `onLoad` del form → `action-group` → `action-record` que rellena los dos campos con `call:` a `CertificadoDigitalController`.
   Es del tipo porque una `action-record` lleva `model`.
3. **LIMIT**: exactamente 2 botones `PRESENTAR` (**MUST**), mismo `name` (mismo evento) y `showIf` excluyentes; con `SIN_DNI` no se muestra ninguno:
   - AutoFirma: `showIf="situacionFirma=='SIN_CERTIFICADO'"` y `serial:` con la `action-method` de `FirmaClienteController.firmarDocumentoEnCampo(...)` **antes** del evento (❌ `showIf="!firmaEnServidor"`: se lo muestra a quien no tiene DNI).
   - Servidor: `showIf="firmaEnServidor"` y `serial:` con el evento **y después** la `action-record` que pone `claveCertificado` a `null` (❌ `onClick="subsysTramitador-event-action"` a secas: la clave se queda en el formulario).
4. `firmarDocumentoEnCampo(id, campoOrigen, campoDestino, nombreCampoFirma)` deja en destino el origen firmado con AutoFirma y exige DNI válido del usuario autenticado.
   El nombre del campo de firma **MUST** ser el mismo que use el trigger (§1.5): la firma cae en el mismo hueco se firme donde se firme.
5. Para firmar así **otro** documento, el tipo declara en su form plantilla un panel propio con el mismo patrón que `firma.firma-solicitud` y su propio par de campos.

## 1.4 Validator (`StateEventValidatorImpl.kt` de la fase)

El evento que presenta declara **LIMIT**: exactamente 2 `field(...)` (**MUST**), una rama por campo:

```kotlin
import com.educaflow.tramites.shared.firma.ClaveCertificadoValida
import com.educaflow.tramites.shared.firma.ifSituacionFirma
...
@BeanValidationRulesForStateAndEvent
fun getForStatePendientePresentacionInEventPresentar(): BeanValidationRules = rules {
    field(model::getClaveCertificado) {
        +ifSituacionFirma({ it.isFirmaEnServidor() }) {
            +ClaveCertificadoValida()
        }
    }
    field(model::getPdfSolicitudFirmada) {
        +ifSituacionFirma({ !it.isFirmaEnServidor() }) {
            +Required()
            +FirmaPdf(model::getPdfSolicitud)
        }
    }
}
```

- Ambos están siempre, aunque el trámite «solo vaya a usar» un camino (❌ solo el del PDF «porque es de AutoFirma»: la firma en servidor falla): son la whitelist del evento (`validator.md` §1) y la rama la decide el usuario que presenta.
- Las dos ramas **MUST** ser complementarias (`it.isFirmaEnServidor()` / `!it.isFirmaEnServidor()`): toda situación cae en una; sin DNI cae en AutoFirma y `FirmaPdf` la rechaza (❌ `ifSituacionFirma({ it == SituacionFirma.SIN_CERTIFICADO })`: deja sin rama a `SIN_DNI`).
- `ClaveCertificadoValida` **solo** en la rama de servidor: fuera de ella revienta con `IllegalStateException` (❌ `field(model::getClaveCertificado) { +ClaveCertificadoValida() }` sin rama).
- `FirmaPdf(original)` **solo** en la rama de AutoFirma, con `Required()`; sin DNI válido **falla** aunque el campo venga vacío (❌ sin rama: obliga a subir el PDF a quien firma en servidor).
- **MUST NOT** escribir una regla de firma que «se calle» según la situación confiando en que otra tape el caso: decide la rama, no la regla.
- Fuente de verdad: `tramites/shared/firma/FirmaServidorRules.kt` y `FirmaPdf` en `base/.../validation/rules/PdfRules.kt`.

## 1.5 Trigger (`PhaseEventManagerImpl.java` de la fase)

```java
/** El campoFirma del hueco de la firma en documentospdf/solicitud.xml: el mismo que la <action-method> de AutoFirma pasa a firmarDocumentoEnCampo (§1.3). */
private static final String CAMPO_FIRMA_SOLICITUD = "firmaSolicitante";

@Inject
FirmaExpedienteHelper firmaExpedienteHelper;

// En el try de triggerPresentar, antes del registro (los dos métodos enteros → recetas/presentacion.md §5.3):
firmaExpedienteHelper.firmarSolicitudEnServidorSiCorresponde(SecurityUtil.getUser().getDni(), exp, CAMPO_FIRMA_SOLICITUD);
firmaExpedienteHelper.actualizarFechaHoraPdfSolicitudFirmada(exp);

// En su finally y al principio de triggerBack:
exp.setClaveCertificado(null);
```

1. `FirmaExpedienteHelper.firmarSolicitudEnServidorSiCorresponde(dniFirmante, expediente, nombreCampoFirma)` recalcula la situación, firma en servidor solo si `isFirmaEnServidor()` (deja el `MetaFile` en `pdfSolicitudFirmada`) y con AutoFirma no hace nada: **MUST NOT** repetir ese `if` en el trámite (❌ `firmaEnServidorService.firmar` + `MetaFileHelper.createMetaFile` a mano en el `triggerPresentar` de `ENTRADA` → `SKILL.md` §1.2, CPD).
   **MUST NOT** leer la situación del formulario: no existe como campo.
   **MUST NOT** capturar la `CredentialsFailureException` de una clave errónea: el validator ya la comprobó y llegar aquí es error de programación.
2. `firmaExpedienteHelper.actualizarFechaHoraPdfSolicitudFirmada(exp)` fecha con la última firma del PDF, en servidor o con AutoFirma → `modelo.md` §1 (`fechaHoraPdf*`).
3. Registro de entrada y transición: `recetas/presentacion.md` §5.3.
4. `claveCertificado` **MUST** ponerse a `null` en un `finally` (que no sobreviva si algo falla después) y también en `triggerBack` (el cliente puede haberla enviado).
5. `FirmaExpedienteHelper` se inyecta con `@Inject` de campo (`phaseeventmanager.md` §1) y recibe un `ExpedienteResoluble` (`recetas/presentacion.md` §1.1).
6. Resolución: `firmarResolucionEnServidorSiCorresponde` (de `pdfResolucion` a `pdfResolucionFirmada`) y `actualizarFechaHoraPdfResolucionFirmada`.
   **Otro** documento: el trigger llama a `FirmaEnServidorService.firmar` (inyectado) dentro de un `if (situacionFirma.isFirmaEnServidor())`, con esos mismos pasos.

## 1.6 Checklist

- [ ] Documento §1.2: `campoFirma`.
- [ ] Modelo §1.2: par original/firmado, sin redeclarar `claveCertificado`, sin `situacionFirma`.
- [ ] Vista §1.3: visor y `firma.firma-solicitud` sin guion, `onLoad`, dos `PRESENTAR` excluyentes, clave vaciada tras el evento de servidor.
- [ ] Validator §1.4: dos `field(...)` con ramas complementarias sobre `isFirmaEnServidor()`.
- [ ] Trigger §1.5: helper de firma y de fecha, mismo nombre de campo de firma que la `action-method`, clave vaciada en `finally` y en `triggerBack`.
