# Sección «Documentos PDF» (`design-contract.md` §7)

Las §N citadas sin fichero son de `design-contract.md`, salvo las de los apartados que este fichero contiene.

Una tabla con una fila por documento generable (sin ninguno → `design-contract.md` §7):

| fichero | constante | en qué transición se genera | en qué campo se guarda | quién lo firma | campo de firma | se registra |
|---|---|---|---|---|---|---|
| `documentospdf/<doc>.xml` | `<DOC>` | `<FASE>.<ESTADO>` + `<EVENTO>` | `<campo>` (`servidor`) | `cliente (AutoFirma__!!)` \| `servidor: DIRECTOR` \| `servidor: SECRETARIO` \| `servidor: DNI <expr>` \| `—` | `<campoFirma>` \| `—` | `entrada` \| `salida` \| `—` |

Y una lista aparte de los **fragmentos** `documentospdf/_<fragmento>.xml` con quién los incluye.

Reglas:

- **CRITICAL — la carpeta MUST llamarse `documentospdf`**; `documentos/` **MUST NOT** usarse: el documento queda muerto sin aviso.
- Los nombres de fichero **MUST** ir en `camelCase`, sin espacios ni guiones (se convierten en la constante `UPPER_SNAKE_CASE`).
- **CRITICAL — todo documento que alguien firma MUST marcar el hueco con `campoFirma="<campoFirma>"`**: en un `<documentoFormulario>`, en el `<texto>` del recuadro de firma, que **MUST** llevar `rowSpan`; en un `<documentoTexto>`, en el `<espacio>` del hueco.
  - El nombre es un identificador (`[A-Za-z][A-Za-z0-9_]*`), único en el documento, y dice **quién firma**: `firmaSolicitante`, `firmaDirector`.
  - **MUST** ser el mismo en las tres piezas: el atributo `campoFirma` del XML, la columna «campo de firma» de esta tabla y el argumento de la firma (la `<action-method>` de AutoFirma, `vistas.md` §6, o la constante de `FIRMAR_SERVIDOR`, §11).
  - El elemento con `campoFirma` **MUST NOT** llevar `visible`: firmar abortaría el evento.
  - Un hueco que nadie firma **MUST NOT** llevar `campoFirma`.
- **MUST NOT** convivir un `<doc>.xml` y un `<doc>.pdf` con el mismo nombre: el build aborta.
- Dos tipos de documento, por raíz: `<documentoFormulario>` (rejilla de 12 columnas, bilingüe) y `<documentoTexto>` (prosa, un idioma). El diseño **MUST** decir de qué tipo es cada uno.
- `<titulo>` es **solo** del `<documentoFormulario>`; en un `<documentoTexto>` un encabezado es `<parrafo negrita="true" mayusculas="true" alineamiento="izquierda">`.
- Un fichero `_<fragmento>.xml` es un **fragmento**: raíz `<fragmento>`, sin PDF propio ni constante. Un documento **MUST NOT** incluir un fragmento del otro tipo.
- `<include href="_<fragmento>.xml"/>` va **solo** como hijo directo de la raíz del documento o de un `<fragmento>`, **nunca** dentro de una `<seccion>`.
- Los `colspan` de cada `<fila>` de un `<documentoFormulario>` **MUST** sumar 12 o un múltiplo; un elemento **MUST NOT** cruzar el límite de 12. En un `<documentoTexto>`, cada `<fila>` de una `<tabla>` **MUST** llevar exactamente un hijo por columna.
- `<valenciano>` y `<castellano>` **MUST** ir como **elementos hijos**, nunca atributos. Omitir `<valenciano>` → lo traduce el build; **vacío** → solo castellano. **MUST NOT** quitarse un `<valenciano>` ya escrito para que lo retraduzca el build.
- **CRITICAL — una expresión que falla en runtime ABORTA EL EVENTO** (`nombreCampo` y `${expresion}` son Groovy con `self` = el expediente y `now`; también un `visible`/`check` no `Boolean`). El diseño **MUST** usar solo rutas `self.*` que existan en la entidad (o en `Expediente`), y el paso de verificación final **MUST** exigir revisar el PDF generado en runtime.

Raíces admitidas, `<documentoFormulario>` y `<documentoTexto>`, con su `xsi:noNamespaceSchemaLocation` literal → `k-tipo-expediente` → `documentos.md` §2.1 y `documentotexto.md` §2 (esqueletos y formato completo).
Un fragmento es idéntico salvo que su raíz es `<fragmento>` y no lleva `<titulo>`.
