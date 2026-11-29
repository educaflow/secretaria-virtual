# El modelo del tipo de expediente (`domains.xml`)

Entidad JPA del expediente de esta versión: va en la **raíz de la carpeta de versión**; **LIMIT**: exactamente 1 entidad de expediente por tipo (**MUST**).
El esqueleto lo genera `CreateFilesTask` (→ `SKILL.md` §"3.1 Esqueletos"); tú añades los campos.
Tipos de campo y relaciones de Axelor: `k-sistemas` (`modelos.md`).

## Índice

§1 Estructura fija (base `ExpedienteResoluble`, `fechaHoraPdf<X>`) · §2 Campos heredados de `Expediente` (§2.1 personas) · §3 Enums propios · §4 Campos `MetaFile` (§4.1 los comunes de `ENTRADA`/`VERIFICACION`) · §5 Checklist.

## 1. Estructura fija

```xml
<domain-models ...>
    <module name="expedientes" package="com.educaflow.subsystem.expedientes.db"/>
    <entity name="MiTramiteV1" extends="ExpedienteResoluble">
        <!-- tus campos -->
        <extra-code-model><![CDATA[ ... generado por el build ... ]]></extra-code-model>
    </entity>
    <!-- tus enums y, si hacen falta, entidades auxiliares -->
</domain-models>
```

- **MUST NOT** cambiar el `<module>`: todas las entidades de expediente se generan en `com.educaflow.subsystem.expedientes.db` y el código y los tests las buscan ahí.
- El `name` de la entidad **MUST** ser exactamente el `code` del tipo (code del trámite + `VN`); si no, el build falla.
- Todo tipo con las fases comunes `ENTRADA`/`VERIFICACION` **MUST** declarar `extends="ExpedienteResoluble"`; `extends="Expediente"` queda solo para los tipos sin esas fases (como `tramites/prueba/v1`).
  - El esqueleto de `CreateFilesTask` ya elige la base según las fases del `TipoExpedienteInstance.xml`.
  - Con `Expediente` en un tipo con esas fases los actos no compilan (`recetas/presentacion.md` §1.1) y los paneles `expedienteresoluble.*` se pintan vacíos (`vistas.md` §3).
  - `ExpedienteResoluble` (`tramites/shared/expedienteresoluble/domains.xml`; fuente de verdad: ese `domains.xml`, léelo en tiempo real) es la entidad base compartida.
  - El tipo **hereda y MUST NOT redeclarar** sus campos, por familia (lista completa en su `domains.xml`):
    - `many-to-one` a `MetaFile`, los PDF: `pdfSolicitud`, `pdfSolicitudFirmada`, `pdfJustificanteRegistroEntrada`, `pdfResolucion`, `pdfResolucionFirmada`, `pdfResolucionFirmadaRegistroSalida`;
    - `<datetime>` `fechaHoraPdf<X>`, uno por cada PDF anterior;
    - los de la verificación: `resultadoVerificacion` (enum compartido `ResultadoVerificacion`, declarado en ese mismo `domains.xml`), `textoSubsanacion` y `fechaVerificacion` (`<date>`, la fija `VerificacionActos`).
  - Cada `pdf<X>` va con su `fechaHoraPdf<X>`, y la pareja la mantiene el acto (`actos.md` §2): **MUST NOT** asignarla a mano en el tipo. Qué fecha pone cada acto:
    - PDF nuevo: la hora actual; si sale de un asiento del registro, su `getFecha()`.
    - PDF que se vacía: `null`.
    - `pdfJustificanteRegistroEntrada`: la fija ya `RegistroActos.registrarEntradaSolicitud` (`recetas/presentacion.md` §1.1).
    - `pdfSolicitudFirmada` / `pdfResolucionFirmada`:
      - con firma electrónica, la de la **última firma del propio PDF**, que pone `FirmaActos` (`firmarSolicitud`, `firmarResolucionConCertificadoDelCargo`) o `DocumentosExpediente.recogerResolucionFirmada` cuando el documento tiene todas sus firmas;
      - en papel (escaneado sin firma electrónica), el `getCreatedOn()` del `MetaFile` subido, que fija `DocumentosExpediente.recibirSolicitudEscaneada` (`recetas/presentacion-papel.md`).
  - Los paneles `expedienteresoluble.ver-pdf*`/`descargar-pdf*` (`vistas-visor-pdf.md`) pintan esa fecha junto al PDF.
  - ❌ INCORRECTO: `expediente.setPdfResolucion(null);` en un `trigger*` (lo hace `descartarResolucion` con su fecha; si no, el panel pinta la fecha de un PDF que ya no está)
  - ❌ INCORRECTO: un campo propio `fechaHoraPresentacion` (es `fechaHoraPdfJustificanteRegistroEntrada`, ya heredado)
- La entidad del expediente **MUST** ser la **primera** `<entity>` del fichero; las auxiliares (entidades hija) van después, **MUST NOT** por delante.
  Es la que parametriza el `InitialEventManagerImpl` y los `PhaseEventManagerImpl` → test M1 (`tests.md`).
- **MUST NOT** editar el `<extra-code-model>`: el build lo reescribe en cada compilación con el enum `TipoDocumentoPdf` (una constante por documento de `documentospdf/`) y el método `getDocumentoPdf(...)` (`acciones-evento.md` §6.1).

## 2. Campos heredados de `Expediente`

**MUST NOT** redeclararlos (fuente de verdad: `subsystem/expedientes/domains/Expediente.xml`):

| Campo | Qué es | Quién lo escribe |
|---|---|---|
| `tipoExpediente`, `centro`, `usuarioRegistrador`, `name`, `numeroExpediente` | Datos del alta | el motor, al crear |
| `presentadoEnPapel`, `presentadoEnRepresentacion` | Cómo y para quién se presentó (`perfiles.md`) | el motor, al crear; el cliente **no** puede cambiarlos |
| `personaSolicitante`, `personaInteresada` | Las dos personas (§2.1) | el motor, al crear; el tipo completa sus datos |
| `codePhase`/`namePhase`, `codeState`/`nameState`, `perfilEstado`, `fechaUltimoEstado`, `abierto` | El estado actual | el motor, en cada `updateState` |
| `historialEstados` | El historial | el motor, en cada evento |
| `claveCertificado` | Clave del certificado al firmar en servidor; `transient`, nunca se guarda (`recetas/firma-usuario.md`) | el usuario, al firmar |

### 2.1 Las personas del expediente

Los datos de una persona (nombre, apellidos, DNI, NIA, email, teléfono, dirección, municipio, CP; fuente de verdad: `subsystem/common/domains/Persona.xml`, léelo en tiempo real) viven **solo** en `personaSolicitante` y `personaInteresada`.

- **MUST NOT** declarar en el `domains.xml` del tipo un campo que se llame como uno de `Persona`: lo caza el test M2.
- Cómo nacen, según lo que eligió el usuario al crear el expediente («datos del usuario» = nombre, apellidos, DNI, email y teléfono de `User`):

| Modo | `personaSolicitante` | `personaInteresada` |
|---|---|---|
| Telemático, «para mí» | datos del usuario | datos del usuario |
| Telemático, en representación | datos del usuario | **vacía** |
| En papel (lo registra el `TRAMITADOR`) | **vacía** | **vacía** |

- Lo que nace vacío **MUST** pedirse y validarse en el estado de entrada de datos (nombre, apellidos y DNI como mínimo): si no, el registro de entrada sale sin interesado o sin solicitante.
  En papel y «para mí» solo se teclea el interesado: el motor copia su identificación y su contacto (email y teléfono) en el solicitante.
- El email y el teléfono de `personaSolicitante` son a donde se le avisa del expediente (correos y SMS de `RegistroActos` y `VerificacionActos`, `actos.md`).
  En papel **MUST** pedirse también (sin `Required`: no todo el mundo los tiene) y validarse el teléfono con `Phone()`.
- Para validar o completar datos de una persona, el validador los declara **anidados** sobre la relación, y así entran en la whitelist del evento:

```kotlin
field(model::getPersonaInteresada) {
    field(Persona::getNombre) { +Required() }
    field(Persona::getNia) { +Required(); +Nia() }
}
```

- Una `Lambda` en un campo anidado recibe la `Persona` → `validator.md` §3.1.
- La identificación que el modo no deja teclear —y, si presenta el usuario, el contacto del solicitante— la restaura el motor en cada evento, y rechaza que la petición cambie la `Persona` por otra: no hace falta protegerla en el tipo.
  En el alta **MUST NOT** crearse ni reasignarse → `phaseeventmanager.md` §2.1.
- Las vistas de las personas: `vistas-personas.md`.

## 3. Enums propios

- **MUST** sufijar el nombre del enum con el nombre completo de la entidad (con versión): todos los enums de todos los tipos comparten el paquete `db`.
- Se admiten enums `numeric="true"` con `value=` por item.

- ✅ CORRECTO: `<enum name="TipoResolucionMiTramiteV1">`
- ❌ INCORRECTO: `<enum name="TipoResolucionMiTramite">` (sin la versión: colisiona con la siguiente versión del propio trámite)

## 4. Campos `MetaFile` para los PDF

Cada PDF que el expediente guarde es un `many-to-one` a `com.axelor.meta.db.MetaFile`, con un `title` propio:

```xml
<many-to-one name="pdfAnexo" title="PDF del anexo" ref="com.axelor.meta.db.MetaFile" />
```

- Firmar un documento exige el **par** original/firmado → `recetas/firma-usuario.md` §1.2.

### 4.1 Los campos comunes de las fases `ENTRADA` y `VERIFICACION`

Los cinco campos que usan las dos fases se heredan de `ExpedienteResoluble` (§1) con **exactamente estos nombres**, y **MUST NOT** redeclararse: los paneles comunes de los `common-template-views.xml` de `tramites/shared` (`vistas-fases-comunes.md`) y los actos (`actos.md`, `recetas/presentacion.md` §1.1) los nombran así.

- `pdfSolicitud`, `pdfSolicitudFirmada`, `pdfJustificanteRegistroEntrada`, `resultadoVerificacion` y `textoSubsanacion`.
- `pdfSolicitudFirmada` es la solicitud que se registra: la firmada por el usuario o, en papel, la escaneada.
- `resultadoVerificacion` usa el enum compartido `ResultadoVerificacion` (ítems `CORRECTO` y `SUBSANAR`, que nombran el panel común `verificacion` y los `trigger*`); **MUST NOT** crear un enum propio del tipo para él.

- ❌ INCORRECTO: usar `pdfSolicitudFirmado`, `solicitudEscaneada` o `motivoSubsanacion` en un panel, trigger o validador (no existen: el nombre heredado es el de arriba)

## 5. Checklist

- §1 (`<module>`, `name`, `extends="ExpedienteResoluble"` si tiene las fases comunes, primera `<entity>`, `<extra-code-model>`), §2 y §4.1 (nada heredado redeclarado), §3 (sufijo entidad+versión).
