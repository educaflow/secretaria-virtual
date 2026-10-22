# Receta: firmar documentos en un tipo de expediente

Las tres formas de que un documento acabe firmado, cada una con sus piezas en orden (modelo, vista, validator, trigger).
Ejemplos con el trámite inventado `MiTramite` (`SKILL.md`); uno real: cualquier tipo bajo `src/main/java/com/educaflow/tramites/` con `pdfSolicitudFirmada`.

| Forma | Quién firma | Dónde | Sección |
|---|---|---|---|
| El usuario firma al presentar | El usuario autenticado, con su certificado custodiado (en servidor) o con AutoFirma | Modelo + vista + validator + trigger | `recetas/firma-usuario.md` |
| El centro firma un documento que emite | El certificado del centro (director, secretario…) | Solo el trigger | §2 |
| Poner un documento a firmar a otro usuario | Otro usuario, desde su bandeja de firmas, cuando quiera | Máquina de estados + modelo + trigger + callback + eventos de sistema | `recetas/firma-tarea-firma.md` |

Dónde cae la firma dentro del PDF: §4, igual en las tres.

`recetas/firma-usuario.md` (a través de `tramites/shared/firma`) y §2 firman con `subsystem/criptografia`.
**MUST NOT** depender en ellos de `subsystem/firmas`: es la bandeja portafirmas de `recetas/firma-tarea-firma.md` y podría desaparecer.

## 1. El usuario firma al presentar (en servidor o con AutoFirma)

→ `recetas/firma-usuario.md` (cárgalo cuando el usuario firme un documento al presentar, en servidor o con AutoFirma).

## 2. El centro firma un documento que emite (sello: director, secretario…)

Solo trigger: el servidor firma con el certificado del centro, sin intervención del usuario.

```java
/** El campoFirma del hueco de la firma del director en documentospdf/resolucion.xml. */
private static final String CAMPO_FIRMA_RESOLUCION = "firmaDirector";

@Inject
AlmacenClaveResolver almacenClaveResolver;
...
DocumentoPdf resolucionFirmada = resolucion.firmar(almacenClaveResolver.getDirector(expediente.getCentro()), new CampoFirma(CAMPO_FIRMA_RESOLUCION));
```

- `AlmacenClaveResolver` (inyectado): `getDirector(centro)`, `getSecretario(centro)`, `getByDNI(dni)`, `getDummy()` (pruebas).
- `CampoFirma` dice dónde se firma (§4) y es un builder: `setMensaje/setMotivo/setFontSize/setNumeroPagina/setImage/setFechaFirma`.
- El resultado es un `DocumentoPdf`; guardarlo en la entidad o registrarlo de salida: `acciones-evento.md` §6.1 y §6.3.

## 3. Poner un documento a firmar a otro usuario (`TareaFirma`, subsistema Firmas)

→ `recetas/firma-tarea-firma.md` (cárgalo cuando el tipo ponga un documento a firmar a otro usuario o se muevan carpetas con firmas en marcha).

## 4. Dónde cae la firma dentro del PDF

**MUST** usarse la primera forma siempre que el PDF tenga un campo de firma vacío para esa firma.

| Forma | Cuándo | En el servidor | Con AutoFirma (`<action-method>`) |
|---|---|---|---|
| Por el **nombre de un campo de firma vacío** del PDF | Documento generado de un XML con `campoFirma` (`documentos/campo-firma.md`), o PDF versionado que ya trae el campo | `new CampoFirma("firmaSolicitante")` · `firmarEnServidor(dni, situacion, clave, original, "firmaSolicitante")` | `firmarDocumentoEnCampo(id, origen, destino, "firmaSolicitante")` |
| En un **rectángulo** de una página | El PDF no tiene campo de firma para esa firma (un PDF versionado sin campos, un documento que sube el usuario) | `new CampoFirma(new Rectangulo(x, y, ancho, alto)).setNumeroPagina(n)` · `firmarEnServidor(dni, situacion, clave, original, rectangulo, pagina)` | `firmarDocumento(id, origen, destino, x, y, ancho, alto, pagina)` |

- Con el nombre del campo, página y recuadro son los del campo.
- Firmar en un campo que no existe, o ya firmado, lanza `RuntimeException` y aborta el evento.
- **MUST NOT** firmar en un rectángulo medido a mano un documento generado de un XML: su contenido se desplaza con los datos.
- El rectángulo va en puntos PDF desde la esquina inferior izquierda; sin `setNumeroPagina`, la última página.
- La `TareaFirma` de `recetas/firma-tarea-firma.md` admite las dos: `new TareaFirmaInsertDTO(firmante, centro, pdfs, motivo, "firmaDirector", notifier, datos)` o `new TareaFirmaInsertDTO(firmante, centro, pdfs, motivo, rectangulo, pagina, notifier, datos)`.
  Con el nombre, **todos** los PDFs de la tarea **MUST** tener ese campo de firma vacío: si a alguno le falta, crear la tarea lanza `IllegalArgumentException`.

- ✅ CORRECTO: `<espacio alto="88.56" campoFirma="firmaDirector"/>` en el documento + `resolucion.firmar(almacen, new CampoFirma("firmaDirector"))`.
- ❌ INCORRECTO: `new CampoFirma(new Rectangulo(150, 317, 300, 53))` sobre la resolución generada de `resolucion.xml` (coordenadas medidas con unos datos concretos).
