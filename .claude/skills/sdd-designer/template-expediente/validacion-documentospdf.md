# Bloque I — Documentos PDF (`validacion.md` §2)

Las §N citadas sin fichero son de `validacion.md`, salvo las de los apartados que este fichero contiene.

Las reglas que verifican C-I01, C-I02 y C-I08…C-I11 son de `documentos-pdf.md`: la corrección es cumplirlas.

| ID | Qué se mira | Qué es fallo | Corrección esperada |
|---|---|---|---|
| **C-I01 (CRITICAL)** | El nombre de la carpeta | Es `documentos/` en vez de `documentospdf/` | Renombrarla → `documentos-pdf.md` |
| **C-I02** | Los nombres de fichero | No están en `camelCase`, o llevan espacios o guiones | Renombrarlos → `documentos-pdf.md` |
| **C-I03** | Ambigüedad | Conviven un `<doc>.xml` y un `<doc>.pdf` con el mismo nombre base | Dejar uno: el build aborta |
| **C-I04** | La biyección enum ↔ ficheros | Una constante de `TipoDocumentoPdf` sin fichero en `documentospdf/`, o un `<doc>.xml` sin constante | Añadir o quitar la constante / el fichero hasta que sea **uno a uno** |
| **C-I05** | Los fragmentos | Un fichero con prefijo `_` tiene constante en el enum, su raíz no es `<fragmento>`, o su contenido es del otro tipo de documento que el que lo incluye | Quitarle la constante y corregir raíz y contenido |
| **C-I06** | Las rutas de recurso del enum | La ruta de una constante no es la ruta absoluta de recurso del `<doc>.pdf` bajo el paquete de la versión | Corregirla |
| **C-I07** | Las expresiones de los campos | Un `<campo nombreCampo="self.<x>">` (o un `<check nombreCampo="…">`) que referencia un campo **inexistente** en la entidad y en `Expediente` | Corregir la ruta; cazarlo aquí aunque en el build lo denuncie el test **P1** (`ExpresionesDeDocumentoTest`) |
| **C-I08** | La retícula | `<documentoFormulario>`: los `colspan` de una `<fila>` no suman 12 ni un múltiplo, o un elemento cruza el límite de 12. `<documentoTexto>`: una `<fila>` de una `<tabla columnas="N">` no lleva exactamente N hijos | Reajustar los `colspan` o las celdas → `documentos-pdf.md` |
| **C-I09** | Los idiomas | `valenciano` o `castellano` aparecen como **atributos** | Convertirlos en elementos hijos → `documentos-pdf.md` (omitido ≠ vacío) |
| **C-I10** | Los `<include>` | Un `<include href="_<fragmento>.xml"/>` dentro de una `<seccion>`, o apuntando a un fichero que no existe en el diseño | Moverlo a hijo **directo** de la raíz o del `<fragmento>` → `documentos-pdf.md`; crear el fragmento o corregir el `href` |
| **C-I11** | El campo de firma | Un documento con firmante en la tabla «Documentos PDF» sin elemento con `campoFirma`; nombre distinto entre el XML, la columna «campo de firma» y el argumento de la firma; el elemento con `campoFirma` lleva `visible`, es un `<texto>` sin `rowSpan` o no es `<texto>`/`<espacio>`; o un hueco que nadie firma lleva `campoFirma` | Marcar cada firma con `campoFirma` y el mismo nombre en las tres piezas → `documentos-pdf.md` |
