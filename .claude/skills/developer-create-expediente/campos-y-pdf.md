# Los campos y los PDF

## Índice

1. Los campos: `domains.xml`
2. Los PDF que son texto
3. La solicitud: `<documentoFormulario>`
4. Lo que se escribe en `${…}`, `nombreCampo` y `visible`

## 1. Los campos: `domains.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<domain-models xmlns="http://axelor.com/xml/ns/domain-models" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://axelor.com/xml/ns/domain-models https://axelor.com/xml/ns/domain-models/domain-models_8.1.xsd">
    <module name="expedientes" package="com.educaflow.subsystem.expedientes.db"/>
    <entity name="CertificadoAcademicoV1" extends="ExpedienteResoluble">
        <!-- Lo que se pide -->
        <enum name="tipoCertificado" title="Qué certificado necesita" ref="TipoCertificadoAcademicoV1"/>
        <string name="finalidad" title="Para qué lo necesita" large="true"/>
        <!-- El pago de la tasa -->
        <date name="fechaPago" title="Fecha del pago"/>
        <many-to-one name="justificantePago" title="Justificante del pago de la tasa" ref="com.axelor.meta.db.MetaFile"/>
        <many-to-one name="pdfPago" title="Justificante del pago sin registrar" ref="com.axelor.meta.db.MetaFile"/>
        <many-to-one name="pdfPagoRegistrado" title="Resguardo del justificante del pago" ref="com.axelor.meta.db.MetaFile"/>
        <!-- El certificado -->
        <many-to-one name="pdfCertificado" title="Certificado sin firmar" ref="com.axelor.meta.db.MetaFile"/>
        <many-to-one name="pdfCertificadoFirmado" title="Certificado firmado" ref="com.axelor.meta.db.MetaFile"/>
        <many-to-one name="pdfCertificadoRegistrado" title="Certificado" ref="com.axelor.meta.db.MetaFile"/>
    </entity>
    <enum name="TipoCertificadoAcademicoV1">
        <item name="NOTAS" title="Certificado de notas"/>
        <item name="MATRICULA" title="Certificado de estar matriculado"/>
    </enum>
</domain-models>
```

- Un `<string>` admite 255 letras y el marco no deja pasar más; si es más largo, `large="true"`. Un importe es `<decimal name="importe" precision="10" scale="2"/>`; un número entero que pueda quedar en blanco, `<integer … nullable="true"/>`. Un número obligatorio no admite el 0, salvo que se diga que vale: `MinValue(0)` (`BigDecimal("0")` en un importe) y `nullable="true"`.
- También hay `<boolean>`, `<time>` y referencias (`ref="com.educaflow.subsystem.sistemaeducativo.db.Ciclo"`). Una persona es `ref="com.axelor.auth.db.User"`. El `title` es lo que se lee en la pantalla.
- **Cada documento tiene sus campos**, con este nombre: `pdfX`, `pdfXFirmado` (si alguien lo firma) y `pdfXRegistrado` (si se registra). Los que falten los dice el generador. Si existe `<datetime name="fechaHoraPdfXRegistrado"/>`, el marco le pone la fecha.
- Un fichero que **sube** alguien es otro campo (`justificantePago`), nunca uno de los `pdf…`. Si lo sube el interesado tiene que ir en un documento: `anexos`, `alFinalDelPdf` o `ficheroSubido` (`documentos.md`).
- Ya existen, no los declares: `personaSolicitante` (quien presenta), `personaInteresada` (de quien trata), `centro`, `numeroExpediente`, `resultadoVerificacion`, `textoSubsanacion`, `fechaVerificacion`, y los campos de los documentos `getPdfSolicitud` y `getPdfResolucion`.
- Los ítems de un enum de decisión, en imperativo (`ACEPTAR`), y los estados finales, en participio (`ACEPTADA`): así se ve en el recorrido si están cruzados.
- El `<extra-code-model>` que verás en `domains.xml` lo escribe el build: no lo pongas ni lo toques.

## 2. Los PDF que son texto

Cada `documentospdf/xxxYyy.xml` se convierte en `TipoDocumentoPdf.XXX_YYY`. Lo que emite el centro es texto:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<documentoTexto xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:noNamespaceSchemaLocation="https://raw.githubusercontent.com/educaflow/EducaFlowBuildTools/master/src/main/resources/com/educaflow/common/buildtools/xml2pdf/documentoTexto.xsd">
    <titulo>
        <castellano>CERTIFICADO ACADÉMICO</castellano>
    </titulo>
    <parrafo>
        <castellano>El secretario del centro ${self.centro.name} certifica que ${self.personaInteresada.nombre} ${self.personaInteresada.apellidos}, con DNI__!! ${self.personaInteresada.dni}, consta en los archivos de este centro.</castellano>
    </parrafo>
    <espacio alto="14.76"/>
    <parrafo>
        <castellano>Y para que conste se expide este ${self.tipoCertificado}.</castellano>
    </parrafo>
    <espacio alto="14.76"/>
    <tabla columnas="2">
        <fila>
            <parrafo alineamiento="centrado">
                <castellano>EL SECRETARIO / LA SECRETARIA</castellano>
            </parrafo>
            <parrafo alineamiento="centrado">
                <castellano>VISTO BUENO DEL DIRECTOR / DE LA DIRECTORA</castellano>
            </parrafo>
        </fila>
        <fila>
            <espacio alto="88.56" campoFirma="firmaSecretario"/>
            <espacio alto="88.56" campoFirma="firmaDirector"/>
        </fila>
    </tabla>
</documentoTexto>
```

## 3. La solicitud: `<documentoFormulario>`

La solicitud es un `<documentoFormulario>`. Las filas suman 12 columnas:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<documentoFormulario xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:noNamespaceSchemaLocation="https://raw.githubusercontent.com/educaflow/EducaFlowBuildTools/master/src/main/resources/com/educaflow/common/buildtools/xml2pdf/documentoFormulario.xsd">
    <titulo>
        <valenciano>SOL·LICITUD DE CERTIFICAT ACADÈMIC</valenciano>
        <castellano>SOLICITUD DE CERTIFICADO ACADÉMICO</castellano>
    </titulo>
    <seccion>
        <valenciano>Dades de la persona interessada</valenciano>
        <castellano>Datos de la persona interesada</castellano>
        <fila>
            <campo nombreCampo="self.personaInteresada.apellidos" colspan="5">
                <valenciano>Cognoms</valenciano>
                <castellano>Apellidos</castellano>
            </campo>
            <campo nombreCampo="self.personaInteresada.nombre" colspan="4">
                <valenciano>Nom</valenciano>
                <castellano>Nombre</castellano>
            </campo>
            <campo nombreCampo="self.personaInteresada.dni" colspan="3">
                <valenciano>DNI__!! / NIE__!!</valenciano>
                <castellano>DNI__!! / NIE__!!</castellano>
            </campo>
        </fila>
        <fila visible="self.presentadoEnRepresentacion == true">
            <campo nombreCampo='self.personaSolicitante.nombre + " " + self.personaSolicitante.apellidos + " (" + self.personaSolicitante.dni + ")"' colspan="12">
                <valenciano>Presentada en el seu nom per</valenciano>
                <castellano>Presentada en su nombre por</castellano>
            </campo>
        </fila>
    </seccion>
    <seccion>
        <valenciano>Certificat que sol·licita</valenciano>
        <castellano>Certificado que solicita</castellano>
        <fila>
            <campo nombreCampo="self.tipoCertificado" colspan="12">
                <valenciano>Certificat</valenciano>
                <castellano>Certificado</castellano>
            </campo>
        </fila>
        <fila>
            <campo nombreCampo="self.finalidad" colspan="12">
                <valenciano>Finalitat</valenciano>
                <castellano>Finalidad</castellano>
            </campo>
        </fila>
        <fila>
            <texto colspan="12" rowSpan="4" campoFirma="firmaSolicitante">
                <valenciano>La persona sol·licitant</valenciano>
                <castellano>La persona solicitante</castellano>
            </texto>
        </fila>
    </seccion>
</documentoFormulario>
```

- Si se puede presentar en nombre de otro, la solicitud tiene que decir quién la presenta: la fila con `visible="self.presentadoEnRepresentacion == true"`.
- `campoFirma` es el **recuadro** que se nombra en `Tramite.kt` con `recuadroDeFirma`. Si esa firma lleva `soloSi`, su `<espacio>` y su rótulo llevan un `visible` con la misma condición; si no, quedaría un recuadro sin firmar. El de una firma que se pone siempre no lleva `visible`: sin recuadro no se puede firmar.
- `visible="self.tipoResolucion == com.educaflow.subsystem.expedientes.db.TipoResolucionMiTramiteV1.ACEPTAR"` en un `<parrafo>` lo pone solo a veces: úsalo en vez de hacer dos documentos que solo cambian en el texto.
- Con solo `<castellano>`, el valenciano lo pone el traductor automático: escribe `<valenciano>` donde importe. Lo que no se traduce acaba en `__!!` (`DNI__!!`).

## 4. Lo que se escribe en `${…}`, `nombreCampo` y `visible`

`${…}`, `nombreCampo` y `visible` son expresiones Groovy sobre `self`, que es el expediente, y `now`:

| | Cómo sale |
|---|---|
| un enum | su `title` |
| una fecha, una fecha con hora, una hora | `03/12/2026`, `03/12/2026 10:15`, `10:15` |
| una cantidad | con punto de miles: `1.060` |
| un año | escribe `self.anyo.toString()`: si no, sale «2.026» |
| un importe | escribe `String.format('%,.2f', self.importe)`: si no, 20,50 sale «20,5» |

Lo que se puede nombrar de lo que cuelga del expediente, en los PDF y en el guion:

| | |
|---|---|
| `centro` | `name`, `code`, `direccion`, `municipio.name`, `provincia.name`, `codigoPostal`, `conselleria`, `comunidadAutonoma` y `curso`: el **curso académico** en marcha, un número (2026 es el 2026-2027). No lo calcules con la fecha de hoy |
| `personaInteresada`, `personaSolicitante` | `nombre`, `apellidos`, `nombreApellidos`, `apellidosNombre`, `dni`, `nia`, `nrp`, `email`, `telefono`, `direccion`, `municipio.name`, `municipio.provincia.name`, `cp` |
| un ciclo (`com.educaflow.subsystem.sistemaeducativo.db.Ciclo`) | `name`, `code`, `cursos`, `grado`, `nivel`, `familiaProfesional.name` |
