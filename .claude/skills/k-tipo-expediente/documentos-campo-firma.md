# 2.10 El hueco de la firma (`campoFirma`)

`campoFirma="<nombre>"` marca el elemento que es el hueco de una firma: el PDF lleva ahí un **campo de firma vacío** con ese nombre y quien firma indica el nombre en vez de coordenadas (`recetas/firma.md`) y la firma cae en su hueco aunque el contenido lo desplace.

| Tipo | Elemento que lo admite | Dónde queda el campo de firma |
|---|---|---|
| FORMULARIO | `<texto>` | En el hueco de la celda **por debajo de sus textos**, a todo su ancho |
| TEXTO | `<espacio>` | En todo el `<espacio>`: su `alto` y el ancho que le toque (el del cuerpo, o el de su columna en una `<tabla>`) |

- El nombre es un identificador (letra inicial; luego letras sin acento, dígitos o `_`) y **MUST NOT** repetirse en el documento expandido: el build aborta en los dos casos.
- Nómbralo por **quién firma**: `firmaSolicitante`.
- En un FORMULARIO el `<texto>` **MUST** llevar `rowSpan` suficiente (recuadro de firma: `4`): sin hueco bajo sus textos, generar el documento aborta.
- Un elemento oculto (colapsado **o** reservado) no deja campo y firmar en un campo inexistente aborta el evento: **MUST NOT** poner `visible` al hueco de una firma que se firma siempre.
- Marca **solo** los huecos que alguien firma de verdad: un campo vacío aparece como firma pendiente.
- **MUST NOT** usar `siOculto="reservar"` para que el hueco no se mueva: `reservar` es solo para conservar la maquetación de un impreso.
- El campo sobrevive a `anyadirDocumentoPdf`.
- Un PDF versionado no pasa por aquí: `recetas/firma.md` §4.
- **MUST NOT** poner junto a la firma, en **ningún** documento, ni el municipio ni la fecha («Municipio, 4 de octubre de 2026»): ni con un campo de la entidad ni con `now`, ni como texto ni como título de sección («Lugar, fecha y firma»).
  La fecha que cuenta es la de la firma digital, que ya va dentro de la firma.
  Junto al hueco solo va la antefirma con el cargo de quien firma, si lo tiene.

- ✅ `<texto colspan="12" rowSpan="4" campoFirma="firmaSolicitante"><castellano>Firma:</castellano></texto>`, solo, dentro de una `<seccion>` «Firma».
- ✅ En un TEXTO, `<fila><espacio alto="88.56"/><espacio alto="88.56" campoFirma="firmaDirector"/></fila>` bajo la fila de los dos cargos (solo firma el director: solo su hueco lleva campo).
- ❌ `<texto colspan="12" campoFirma="firmaSolicitante">` sin `rowSpan` (sin hueco bajo sus textos: generar el documento aborta).
- ❌ `<campo nombreCampo="self.x" colspan="12" campoFirma="firmaSolicitante">` (en un FORMULARIO solo lo admite `<texto>`).
- ❌ `campoFirma="firma del director"` (no es un identificador); `campoFirma="firma"` en la solicitud y en un fragmento que incluye (repetido tras expandir).
- ❌ `<parrafo alineamiento="derecha"><castellano>${self.centro.municipio.name}, ${now}</castellano></parrafo>` encima de los huecos de firma (municipio y fecha junto a la firma).
- ❌ Una `<seccion>` «Lugar, fecha y firma» con `${self.personaInteresada.municipio.name}, ${self.fechaSolicitud}` junto al recuadro de firma (la fecha que cuenta va en la firma digital).
