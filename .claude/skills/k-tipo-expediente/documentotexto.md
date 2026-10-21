# Los documentos de tipo TEXTO (`<documentoTexto>`)

El segundo tipo de documento de `documentospdf/` (el FORMULARIO está en `documentos.md`): prosa —párrafos, listas, tablas sin bordes— con cabecera de logo y título en la primera página (certificados, resoluciones, escritos).

**MUST** leerse junto a `documentos.md`, donde está lo común a los dos tipos y no se repite aquí: carpeta y enum `TipoDocumentoPdf` (§1), idioma (§1.1), fragmentos `_*.xml` e `<include>` (§2.5), traducción del `<valenciano>` (§2.6), expresiones Groovy y test P1 (§2.8), `visible`/`siOculto` (§2.9) y `campoFirma` (§2.10).

Ejemplo real: `src/test/resources/com/educaflow/base/infrastructure/pdfgenerator/documentotexto/certificado/certificado_horario.xml` y los demás `documentotexto/*.xml` de esa carpeta.

---

## 1. Conceptos clave

- Raíz `<documentoTexto>`, XSD `documentoTexto.xsd`, referenciado igual que un FORMULARIO → `documentos.md` §1.
- **CRITICAL — un solo idioma**, el pedido al generador; los dos viven en los hijos `<valenciano>`/`<castellano>` y se estampa solo uno. **MUST NOT** escribir dos documentos, uno por idioma → `documentos.md` §1.1.
- No hay rejilla, `colspan`, `nombreCampo` ni `<check>`: el único valor estampado es el de los `${expresion}` inline.
- **CRITICAL — `<titulo>` es la CABECERA, no un encabezado del texto**: obligatorio, se estampa en la cabecera de la primera página (§4.3). Un encabezado del texto (`VISTO:`, `SE RESUELVE:`) es un `<parrafo negrita="true" mayusculas="true" alineamiento="izquierda">` (§3).
- El build **no** inyecta el nombre del trámite cuando falta el `<titulo>` (a diferencia del FORMULARIO, `documentos.md` §2.7): sin `<titulo>` no valida y rompe el build.
- No hay imágenes ni pie: un `<documentoTexto>` no declara ningún fichero de imagen.
- Los fragmentos `_*.xml` de un TEXTO son de tipo TEXTO: incluir uno de FORMULARIO rompe el build → `documentos.md` §1.

---

## 2. Estructura del XML

```xml
<?xml version="1.0" encoding="UTF-8"?>
<documentoTexto xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                xsi:noNamespaceSchemaLocation="https://raw.githubusercontent.com/educaflow/EducaFlowBuildTools/master/src/main/resources/com/educaflow/common/buildtools/xml2pdf/documentoTexto.xsd">
    <titulo>
        <valenciano>Certificat d'horari del professorat</valenciano>
        <castellano>Certificado de horario del profesorado</castellano>
    </titulo>

    <parrafo negrita="true" mayusculas="true" alineamiento="izquierda">
        <valenciano>...</valenciano>
        <castellano>...</castellano>
    </parrafo>
    <espacio alto="14.76"/>
    <parrafo>
        <valenciano>... ${self.x} ...</valenciano>
        <castellano>... ${self.x} ...</castellano>
    </parrafo>
    <lista>
        <item><castellano>...</castellano></item>
        <item><castellano>...</castellano></item>
    </lista>
    <tabla columnas="2">
        <fila>
            <parrafo alineamiento="centrado"><castellano>...</castellano></parrafo>
            <parrafo alineamiento="centrado"><castellano>...</castellano></parrafo>
        </fila>
    </tabla>
</documentoTexto>
```

**MUST**: el `<titulo>` va el primero, exactamente uno, y no puede faltar.

## 3. Elementos

| Elemento | Qué dibuja | Atributos | Hijos |
|---|---|---|---|
| `<titulo>` (req., exactamente 1) | La cabecera de la primera página (§4.3) | ninguno | `<valenciano>` (opc.), `<castellano>` (opc.) |
| `<include>` | Se sustituye por los hijos de la raíz del fragmento `href` (`documentos.md` §2.5) | `href` (req.) | — |
| `<parrafo>` | Un párrafo; por omisión justificado y en redonda | `alineamiento`, `negrita`, `mayusculas`, `visible`, `siOculto` | `<valenciano>` (opc.), `<castellano>` (opc.) |
| `<lista>` | Lista con viñetas, sangrada | `visible`, `siOculto` | `<item>` (1..n) |
| `<item>` | Un elemento de la lista | `visible`, `siOculto` | `<valenciano>` (opc.), `<castellano>` (opc.) |
| `<espacio>` | Hueco vertical en blanco | `alto` (req., puntos, > 0, decimales), `campoFirma` (hueco de firma, `documentos.md` §2.10), `visible`, `siOculto` | — |
| `<tabla>` | Rejilla **sin bordes** | `columnas` (req., entero > 0), `visible`, `siOculto` | `<fila>` (1..n) |
| `<fila>` | Una fila de la tabla | `visible`, `siOculto` | `<parrafo>`, `<espacio>` |

- `alineamiento`: `izquierda` \| `centrado` \| `derecha` \| `justificado` (por omisión `justificado`); otro valor aborta la generación.
- `negrita` y `mayusculas`: `true` \| `false` (por omisión `false`); otro valor aborta la generación.
- Encabezado = `<parrafo negrita="true" mayusculas="true" alineamiento="izquierda">`: el `alineamiento` va explícito porque el `justificado` por omisión estiraría un encabezado de más de una línea.

## 4. Reglas

### 4.1 Textos

- **MUST**: idiomas en los hijos `<valenciano>`/`<castellano>`, nunca atributos; valenciano omitido se traduce, vacío = sin valenciano → `documentos.md` §2.6.
- Un `\n` dentro del texto es un salto de línea duro.
- La línea que cierra un `\n` y la última de un párrafo no se justifican.
- `${expresion}` vale en cualquier `<castellano>`/`<valenciano>` y se estampa como una palabra más (`documentos.md` §2.8); solo se evalúan los del idioma emitido.
- El inline hereda las `mayusculas` de su párrafo pero no la `negrita`: siempre en redonda.
- `<item>` no admite `alineamiento`, `negrita` ni `mayusculas`.

### 4.2 Tablas

- **MUST**: cada `<fila>` lleva exactamente `columnas` hijos; lo comprueba el build sobre el XML completo (ignorando `visible`) y aborta. Celda en blanco = `<parrafo/>`.
- El ancho se reparte a partes iguales entre las `columnas`.
- La tabla no reparte el alto: cada fila mide su celda más alta.
- Una `<fila>` no se parte entre páginas; un `<parrafo>` o una `<lista>` sueltos sí.
- En una `<fila>` solo caben `<parrafo>` y `<espacio>`: **MUST NOT** anidar `<tabla>` ni `<lista>`.

### 4.3 Cabecera y paginación

- Cabecera en tres partes: logo de la GVA, `<titulo>` centrado en seminegrita y siempre en mayúsculas (no hay atributo que lo decida), hueco en blanco a la derecha.
- El hueco es para el QR del registro de salida, estampado después sobre el PDF; no se declara en el XML y queda siempre.
- La cabecera va solo en la primera página; no hay pie.
- El `<titulo>` admite `${expresion}` inline; solo se evalúan los del idioma emitido.

### 4.4 Visibilidad y errores

- `visible`/`siOculto` valen en todos los elementos del cuerpo (el `<titulo>` no), con la semántica y reglas de `documentos.md` §2.9.
- Un elemento reservado se mide con sus inline vacíos, porque no se evalúan.
- **CRITICAL**: expresión que no evalúa o `visible` no `Boolean` → `RuntimeException`, aborta el evento (`documentos.md` §2.8). Sin `<titulo>` no valida y rompe el build.

---

## 5. Ejemplo

Recorte del certificado de horario (fichero completo en `src/test/resources/.../documentotexto/certificado/certificado_horario.xml`):

```xml
<documentoTexto ...>
    <titulo>
        <valenciano>Certificat d'horari del professorat</valenciano>
        <castellano>Certificado de horario del profesorado</castellano>
    </titulo>

    <parrafo negrita="true" mayusculas="true" alineamiento="justificado">
        <valenciano>JAVIER ELVIRA SORIA, SECRETARI DEL CENTRE ...</valenciano>
        <castellano>JAVIER ELVIRA SORIA, SECRETARIO DEL CENTRO ...</castellano>
    </parrafo>
    <espacio alto="14.76"/>
    <parrafo negrita="true" mayusculas="true" alineamiento="izquierda">
        <valenciano>CERTIFICA:</valenciano>
        <castellano>CERTIFICA:</castellano>
    </parrafo>

    <espacio alto="29.52"/>
    <parrafo>
        <valenciano>Que Sr. ${self.nombre} amb DNI ${self.dni} és professor definitiu en aquest centre, amb el següent horari:</valenciano>
        <castellano>Que D. ${self.nombre} con DNI ${self.dni} es profesor definitivo en este centro, con el siguiente horario:</castellano>
    </parrafo>

    <espacio alto="14.76"/>
    <lista>
        <item>
            <valenciano>Dilluns: 16.50 - 20.50 hores</valenciano>
            <castellano>Lunes: 16:50 - 20:50 horas</castellano>
        </item>
        <item>
            <valenciano>Dimarts: 9.10 - 14.05 hores</valenciano>
            <castellano>Martes: 9:10 - 14:05 horas</castellano>
        </item>
    </lista>

    <espacio alto="44.28"/>
    <tabla columnas="2">
        <fila>
            <parrafo alineamiento="centrado">
                <valenciano>Vistiplau</valenciano>
                <castellano>VºBº</castellano>
            </parrafo>
            <parrafo/>
        </fila>
        <fila>
            <parrafo alineamiento="centrado">
                <valenciano>EL DIRECTOR</valenciano>
                <castellano>EL DIRECTOR</castellano>
            </parrafo>
            <parrafo alineamiento="centrado">
                <valenciano>EL SECRETARI</valenciano>
                <castellano>EL SECRETARIO</castellano>
            </parrafo>
        </fila>
        <fila>
            <espacio alto="132.84"/>
            <parrafo/>
        </fila>
        <fila>
            <parrafo alineamiento="centrado">
                <valenciano>Signat: José Mariano Monzó del Olmo</valenciano>
                <castellano>Fdo: José Mariano Monzó del Olmo</castellano>
            </parrafo>
            <parrafo alineamiento="centrado">
                <valenciano>Signat: Javier Elvira Soria</valenciano>
                <castellano>Fdo: Javier Elvira Soria</castellano>
            </parrafo>
        </fila>
    </tabla>
</documentoTexto>
```

## 6. Ejemplos ✅/❌

- ✅ CORRECTO: `<tabla columnas="2">` cuyas filas llevan dos hijos, con el hueco de firma como `<fila><espacio alto="132.84"/><parrafo/></fila>` (los huecos se hacen con `<espacio>`: no hay `rowSpan`).
- ✅ CORRECTO: `<espacio alto="88.56" campoFirma="firmaDirector"/>` como hueco de la firma que estampa la aplicación (`documentos.md` §2.10).
- ✅ CORRECTO: `<parrafo alineamiento="centrado">` para un cargo bajo el hueco de firma.
- ✅ CORRECTO: `<parrafo negrita="true" mayusculas="true" alineamiento="izquierda"><castellano>Visto:</castellano></parrafo>` para un encabezado (sale `VISTO:`).
- ✅ CORRECTO: `<titulo><castellano>Resolución de anulación de matrícula</castellano></titulo>` como primer hijo (sale en la cabecera, en mayúsculas).
- ❌ INCORRECTO: `<fila><parrafo>...</parrafo></fila>` en una `<tabla columnas="2">` (falta una celda: el build aborta).
- ❌ INCORRECTO: `<item alineamiento="centrado">` (el XSD no valida).
- ❌ INCORRECTO: `<titulo><castellano>CERTIFICA:</castellano></titulo>` para un encabezado del texto (el `<titulo>` es la cabecera y solo hay uno).
- ❌ INCORRECTO: `<parrafo negrita="si">` (solo `true`/`false`).
- ❌ INCORRECTO: `<parrafo negrita="true" mayusculas="true">` sin `alineamiento` para un encabezado de dos líneas (se estira justificado).
- ❌ INCORRECTO: un `<documentoTexto>` sin `<titulo>`, o con el `<titulo>` detrás del primer `<parrafo>` (el build aborta).
- ❌ INCORRECTO: un `<fragmento>` que lleve `<titulo>` (el título es del documento: el XSD no valida).

---

## 7. Anti-patrones

- **MUST NOT** escribir el texto de un encabezado ya en mayúsculas en vez de `mayusculas="true"`: así el `<castellano>` sigue siendo el texto que se traduce.
- **MUST NOT** simular una tabla con espacios o tabuladores dentro de un `<parrafo>`: para alinear dos columnas está `<tabla>`.
- **MUST NOT** usar una `<tabla>` para dibujar un recuadro: no lleva bordes.
- **MUST NOT** contar con que una `<fila>` alta se parta entre páginas; lo que debe partirse es un `<parrafo>` o una `<lista>`.
- **MUST NOT** repetir el `<titulo>` como primer `<parrafo>` del cuerpo: ya sale en la cabecera.
- **MUST NOT** documentar ni reimplementar aquí cómo se resuelve el XML ni cómo se maqueta el PDF: este fichero describe el formato.

---

## Quick Guidelines

- Raíz `<documentoTexto>`, XSD `documentoTexto.xsd`; un solo idioma, el pedido; lo común con el FORMULARIO está en `documentos.md`.
- `<titulo>` obligatorio y el primero: es la cabecera de la primera página, no un encabezado del texto. Cuerpo: `<parrafo>`, `<lista>`/`<item>`, `<espacio>`, `<tabla>`/`<fila>`. Sin rejilla, `colspan`, `nombreCampo` ni `<check>`.
- `alineamiento` (`justificado` por omisión), `negrita`/`mayusculas` (`true`/`false`); `<item>` no admite ninguno. Encabezado = `<parrafo negrita="true" mayusculas="true" alineamiento="izquierda">`.
- `\n` = salto duro; `${expresion}` como una palabra más, solo del idioma emitido; hereda `mayusculas`, no `negrita`.
- Hueco de firma = `<espacio campoFirma="<nombre>">`.
- `<tabla>`: sin bordes, ancho igual, cada `<fila>` con exactamente `columnas` hijos, no se parte entre páginas.
- Cabecera solo en la primera página; sin pie ni imágenes.
- `visible`/`siOculto` en todo el cuerpo (no en `<titulo>`); lo reservado no evalúa sus inline.
- **CRITICAL**: expresión que no evalúa o `visible` no `Boolean` → aborta el evento; sin `<titulo>` → el build no valida.
