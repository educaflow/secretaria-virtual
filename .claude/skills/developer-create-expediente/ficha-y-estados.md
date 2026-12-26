# La ficha y los estados

## Índice

1. La ficha: `TramiteInstance.xml`
2. Los estados: `TipoExpedienteInstance.xml`

## 1. La ficha: `TramiteInstance.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<Tramite>
    <code>CertificadoAcademico</code>
    <name>Certificado académico</name>
    <tipoUsuario>ALUMNO</tipoUsuario>
    <unidadTramitadora>SECRETARIA</unidadTramitadora>
    <defaultTipoExpediente>v1</defaultTipoExpediente>
    <permitidoPresentarEnRepresentacion>true</permitidoPresentarEnRepresentacion>
    <help><![CDATA[
        Con este trámite puedes pedir un certificado académico. Después de presentar la solicitud tendrás que pagar la tasa y adjuntar aquí mismo el justificante del pago.<br>
        Cuando la secretaría compruebe el pago, el certificado lo firmarán el secretario y el director, y te lo enviaremos por correo.
    ]]></help>
</Tramite>
```

- `code` sin guiones ni espacios. La entidad y el tipo se llaman `<code>V1`.
- `tipoUsuario`: a quién va dirigido. De él sale también quién es la **unidad tramitadora**, y no de `unidadTramitadora`, que solo decide en qué bandeja aparece (`SECRETARIA` o `JEFATURA_ESTUDIOS`):

| `tipoUsuario` | Lo pueden presentar | `Quien.UNIDAD_TRAMITADORA` |
|---|---|---|
| `ALUMNO` | el alumno; un familiar, solo con `admiteRepresentacion = true` | los administrativos |
| `PROFESOR` | el profesor | la jefatura de estudios |

- **Exalumnos.** «El alumno» es quien lo es ahora. Si lo puede pedir quien ya ha terminado, la ficha lleva además este `<acl>`, y el resto no cambia:

```xml
<acl>
    <ace perfil="CREADOR"><usuario tipoUsuario="EXALUMNO"/></ace>
</acl>
```

- `<acl>` **añade** perfiles, nunca los quita. Todas las líneas van en el mismo `<acl>`. Con `<ace perfil="TRAMITADOR">` para la jefatura de estudios tramitarían ella **y** los administrativos, así que el generador no lo admite. Para que un paso sea solo de ese cargo se dice en el guion, `turno = Quien.JEFATURA_ESTUDIOS`, `Quien.VICEDIRECTOR` o `Quien.VICESECRETARIO`, y se le da entrada en la ficha:

```xml
<acl>
    <ace perfil="AUDITOR"><usuario cargo="JEFE_ESTUDIOS"/></ace>
</acl>
```

## 2. Los estados: `TipoExpedienteInstance.xml`

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<TipoExpediente>
    <fases>
        <fase name="ENTRADA" title="Entrada">
            <state name="PENDIENTE_DOCUMENTO_ESCANEADO" events="DELETE,CONTINUAR" profile="TRAMITADOR" title="Pendiente de adjuntar la solicitud en papel escaneada"/>
            <state name="ENTRADA_DATOS" events="DELETE,BACK,GUARDAR_DATOS" profile="CREADOR" title="Entrada de datos"/>
            <state name="PENDIENTE_PRESENTACION" events="BACK,PRESENTAR" profile="CREADOR" title="Pendiente de presentación"/>
        </fase>
        <fase name="VERIFICACION" title="Pago y verificación">
            <state name="PENDIENTE_PAGO" events="APORTAR_PAGO,CERRAR_SIN_PAGO" profile="" title="Pendiente del pago de la tasa"/>
            <state name="PENDIENTE_VERIFICACION" events="VERIFICAR" profile="TRAMITADOR" title="Pendiente de comprobar el pago"/>
        </fase>
        <fase name="FIRMA" title="Firma del certificado">
            <state name="PENDIENTE_FIRMA_SECRETARIO" events="" systemEvents="FIRMAR,RECHAZAR_FIRMA" profile="" title="Pendiente de la firma del secretario"/>
            <state name="PENDIENTE_VISTO_BUENO_DIRECTOR" events="" systemEvents="FIRMAR,RECHAZAR_FIRMA" profile="" title="Pendiente del visto bueno del director"/>
        </fase>
        <fase name="CIERRE" title="Cierre">
            <state name="EMITIDO" events="" profile="" title="Certificado emitido" closed="true"/>
            <state name="SIN_PAGAR" events="" profile="" title="Cerrado porque no se ha pagado la tasa" closed="true"/>
        </fase>
    </fases>
</TipoExpediente>
```

- Cada momento en que el expediente **espera a alguien** es un estado, y cada firma que se espera, otro. Un botón es un evento.
- La fase `ENTRADA` se copia tal cual. Si es solo por la web, quita `PENDIENTE_DOCUMENTO_ESCANEADO` y el `BACK` de `ENTRADA_DATOS`. La fase `VERIFICACION` existe siempre.
- Los eventos van en `events`; `FIRMAR` y `RECHAZAR_FIRMA`, en `systemEvents` de los estados de `firmaEnBandeja`, que no tienen más.
- El `profile` sale de quién actúa. Si te equivocas, el generador dice cuál es:

| Actúa | `profile` |
|---|---|
| `Quien.SOLICITANTE` | `CREADOR` |
| `Quien.UNIDAD_TRAMITADORA` | `TRAMITADOR` |
| `Quien.SECRETARIO`, `Quien.DIRECTOR` | `SECRETARIO`, `DIRECTOR` |
| `Quien.JEFATURA_ESTUDIOS`, `VICEDIRECTOR`, `VICESECRETARIO` | `AUDITOR` |
| una `persona(…)` | `COLABORADOR` |
| varios en el mismo estado, nadie (firma en bandeja) o final | `""` |
