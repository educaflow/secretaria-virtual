# Los documentos PDF (`documentospdf/`)

Los documentos son los PDF de la tramitación: los que los usuarios **presentan** (entran por registro de entrada) y los que la aplicación **emite** (salen por registro de salida).
Cada tipo tiene una carpeta `documentospdf/` con, por documento, **o** el XML de definición **o** el PDF ya hecho.
Con el XML, el build expande los `<include>`, pone el título del trámite y traduce el valenciano; la aplicación **dibuja el PDF en runtime** cada vez que un `PhaseEventManagerImpl` lo pide (§2.8).
Ejemplos reales: los `*.xml` de `documentospdf/` en `src/main/java/com/educaflow/tramites/**` y `disenyo-grafico/documentos/`.

Hay **dos tipos de documento**, cada uno con su raíz y su XSD:

| Tipo | Raíz | XSD | Qué dibuja | Formato |
|---|---|---|---|---|
| **FORMULARIO** | `<documentoFormulario>` | `documentoFormulario.xsd` | Una tabla sobre una rejilla de 12 columnas: secciones, filas, campos, casillas y textos. **Bilingüe**: estampa siempre castellano y valenciano | §2 de este fichero |
| **TEXTO** | `<documentoTexto>` | `documentoTexto.xsd` | Prosa: párrafos, listas, tablas sin bordes, cabecera de logo y título en la primera página. **Un solo idioma**, el pedido | `documentotexto.md` |

**Común a los dos tipos** (documentado aquí): fragmentos `_*.xml` e `<include>` (`documentos/fragmentos.md`), el `<valenciano>` traducido del `<castellano>` (§2.6), las expresiones Groovy —`${expresion}` inline y el test P1— (§2.8), `visible`/`siOculto` (§2.9) y `campoFirma` (`documentos/campo-firma.md`).

---

## 1. Conceptos clave

- El tipo lo decide el **elemento raíz** y cada raíz se valida contra **su** XSD.
  Todo XML **MUST** referenciar el suyo en la raíz con `xsi:noNamespaceSchemaLocation` por su URL de GitHub en master (la de §2.1, con el nombre del XSD que toque).
  El build valida cada XML y aborta si no valida.
- **CRITICAL**: cada XSD declara **su propio** `<fragmento>`; incluir un fragmento **del otro tipo** no valida y rompe el build (`documentos/fragmentos.md`).
- **FORMULARIO**: **una única tabla** sobre **12 columnas**, con secciones con letra automática (A, B, C…).
- Los idiomas van **siempre** en los hijos `<valenciano>`/`<castellano>`, nunca como atributos, en los **dos** tipos.
  Un FORMULARIO estampa los dos (el castellano en cursiva); el idioma pedido → §1.1.
- `<titulo>`: en un FORMULARIO es **opcional** y, si falta, el build lo rellena con el `<name>` del `TramiteInstance.xml` del trámite padre (§2.7); en un TEXTO es **obligatorio** y sin él no valida (`documentotexto.md` §1).
- `<valenciano>` **omitido** → se traduce del `<castellano>` con `apertium` (§2.6).
  `<castellano>` omitido o vacío omite el castellano; `<valenciano>` **vacío** (`<valenciano></valenciano>`) omite el valenciano: omitir y vaciar **no** es lo mismo.
- **CRITICAL**: `nombreCampo` es una **expresión Groovy** evaluada en runtime (el valor del `<campo>` o el `Boolean` del `<check>`), donde `self` es **el objeto del tipo de expediente** en cuya carpeta está el XML (§2.8).
- `visible="<expresión Groovy>"` quita el elemento si evalúa a `false`; `siOculto` dice si desaparece (`colapsar`, por omisión) o deja el hueco (`reservar`).
  Es **la** forma de hacer alternativas excluyentes (§2.9).
- Carpeta `documentospdf/`: la disyuntiva XML/PDF es **por documento, no por carpeta** (pueden convivir el XML de uno con el PDF de otro).
  Con **impreso oficial**, lo habitual es **redefinirlo por XML** y guardar el original como referencia en `documentospdf/originales/`: el build solo mira lo que cuelga directamente de `documentospdf/` (una subcarpeta no interviene).
  Dejar el PDF del impreso en `documentospdf/` es la alternativa cuando debe usarse tal cual (se rellena y se aplana).
  Los `_*.xml` son **fragmentos** (raíz `<fragmento>`) incluidos con `<include href="..."/>` (`documentos/fragmentos.md`) y no generan PDF.
  **MUST NOT** convivir `aa.xml` (raíz de documento, de cualquier tipo) con `aa.pdf`: el build aborta por ambigüedad.
- Cada documento produce una constante del enum `TipoDocumentoPdf` de la entidad (`modelo.md` §1) con la que el PhaseEventManager lo obtiene con los datos (`acciones-evento.md` §6.1).
  Un XML se dibuja; un PDF versionado se rellena (sus campos de formulario son expresiones, §2.8) y se aplana.
  Nombres en camelCase sin espacios ni guiones y extensión en minúsculas (`solicitudFirmada.xml` → `SOLICITUD_FIRMADA`); un nombre inválido rompe la compilación sin aviso del build.
- **CRITICAL — la carpeta MUST llamarse `documentospdf`**: en otra carpeta (`documentos/`) no hay constante en `TipoDocumentoPdf` y el documento queda muerto sin aviso.
- Al enum de **cada** tipo se añaden los documentos de `tramites/shared/documentospdf/` (el mecanismo está activo aunque la carpeta no exista): un documento ahí aparece en el `TipoDocumentoPdf` de **todos** los tipos.

### 1.1 El idioma con el que se pide el documento

- Un **FORMULARIO lo ignora** (siempre bilingüe); un **TEXTO emite solo el idioma pedido**.
- El idioma es el del **expediente** (`Expediente.idioma`: `"es"` → `CASTELLANO`, `"ca"` → `VALENCIANO`; otro o nulo → `CASTELLANO`), **no** el del usuario que dispara el evento.
  **MUST NOT** leer `SecurityUtil.getUser().getLanguage()` para elegir el idioma de un documento.
- **MUST NOT** pasar el idioma como dato ni escribir el documento dos veces, uno por idioma: los dos idiomas van en el mismo XML, en `<valenciano>`/`<castellano>` de cada elemento, y el generador elige.

---

## 2. Formato del XML

§2.1–§2.4 y §2.7 son del **FORMULARIO** (el **TEXTO** está en `documentotexto.md`); el resto de §2 vale para los **dos** tipos.

### 2.1 Estructura

```xml
<?xml version="1.0" encoding="UTF-8"?>
<documentoFormulario xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                     xsi:noNamespaceSchemaLocation="https://raw.githubusercontent.com/educaflow/EducaFlowBuildTools/master/src/main/resources/com/educaflow/common/buildtools/xml2pdf/documentoFormulario.xsd">
    <titulo>
        <valenciano>...</valenciano>
        <castellano>...</castellano>
    </titulo>
    <seccion>
        <valenciano>...</valenciano>
        <castellano>...</castellano>
        <fila>
            <campo nombreCampo="self.x" colspan="5">
                <valenciano>...</valenciano>
                <castellano>...</castellano>
            </campo>
            <check nombreCampo="self.y" colspan="3">
                <valenciano>...</valenciano>
                <castellano>...</castellano>
            </check>
            <texto colspan="4">
                <valenciano>...</valenciano>
                <castellano>...</castellano>
            </texto>
        </fila>
    </seccion>
</documentoFormulario>
```

La URL del `xsi:noNamespaceSchemaLocation` es siempre esa para un FORMULARIO, esté donde esté el fichero; un TEXTO referencia igual su `documentoTexto.xsd`.

`<valenciano>` omitido (§2.6):

```xml
    <campo nombreCampo="self.centro.name" colspan="4">
        <castellano>Nombre</castellano>
    </campo>
```

### 2.2 Elementos

| Elemento | Genera | Atributos | Hijos |
|---|---|---|---|
| `<titulo>` (opc., §2.7) | Fila de cabecera: logo GVA + título bilingüe centrado | — | `<valenciano>` (opc.), `<castellano>` (opc.) |
| `<seccion>` | Fila con letra gris automática (A, B, C…) + título | `visible` (opc.), `siOculto` (opc.) | `<valenciano>` (opc.), `<castellano>` (opc.), `<fila>` |
| `<fila>` | Una o varias líneas de la tabla | `visible` (opc.), `siOculto` (opc.) | `campo`/`check`/`texto` |
| `<campo>` | Etiqueta bilingüe en mayúsculas + el valor de `nombreCampo` debajo | `nombreCampo`, `colspan`, `rowSpan` (opc.), `visible` (opc.), `siOculto` (opc.) | `<valenciano>` (opc.), `<castellano>` (opc.) |
| `<check>` | Casilla (ocupa 1 columna), marcada según el `Boolean` de `nombreCampo`, + etiqueta bilingüe al lado | `nombreCampo`, `colspan`, `rowSpan` (opc.), `visible` (opc.), `siOculto` (opc.) | `<valenciano>` (opc.), `<castellano>` (opc.) |
| `<texto>` | Párrafos bilingües sin valor propio | `colspan`, `rowSpan` (opc.), `campoFirma` (opc., `documentos/campo-firma.md`), `visible` (opc.), `siOculto` (opc.) | `<valenciano>` (opc.), `<castellano>` (opc.) |
| `<include>` | Nada por sí mismo: se sustituye por los hijos de la raíz del fragmento `href` (`documentos/fragmentos.md`) | `href` | — |

### 2.3 Reglas

- **MUST**: como máximo un `<titulo>` y, si está, es lo primero del documento (o del fragmento), también tras expandir los includes: si un fragmento lo aporta, el documento **MUST NOT** declarar otro.
- **MUST**: los `colspan` de una `<fila>` suman **12 o un múltiplo de 12**; cada grupo de 12 es una línea y las siguientes se apilan **dentro del mismo rectángulo**.
  Un elemento **MUST NOT** cruzar el límite de 12.
  Se comprueba sobre el XML **completo**, ignorando `visible` (§2.9).
- `colspan` admite decimales (`colspan="3.5"`).
- `rowSpan` (≥1, admite decimales) es un **mínimo** de alto de la fila y del hueco del valor: un valor largo lo hace crecer.
  Úsalo para el recuadro de firma y para los campos largos.
- **Valores inline**: `${expresion}` dentro de `<valenciano>`/`<castellano>` de cualquier elemento estampa el valor **en el propio texto**, como una palabra más: ocupa lo que mide, y un valor vacío **no ocupa nada**.
  Si aparece en ambos idiomas se estampa en los dos.
- `nombreCampo` con comillas dobles → atributo con comillas simples: `nombreCampo='"    " + com...sha256(self.justificante)'`.
- Un `<campo>` sin hijos (o con los dos vacíos) es un campo **sin etiqueta** (para apilar varios campos en un rectángulo).

### 2.4 Ejemplos ✅/❌

- ✅ `<fila>` con `colspan` 5 + 5 + 2; con cuatro `<texto colspan="12">` (48 = 4 líneas apiladas); con 6 + 2.1 + 3.9 (decimales).
- ❌ `<fila>` con 5 + 3 + 2 (suma 10: el generador aborta).
- ❌ `<fila>` con 8 + 8 (el segundo cruza el límite de 12).
- ✅ `<valenciano>Periodo parcial. De ${self.horaInicio} hores a ${self.horaFin} hores</valenciano>`.
- ❌ `${…;n}` (formato antiguo: el `;n` entra en la expresión Groovy y no se estampa el valor).
- ✅ `<campo nombreCampo="self.x" colspan="4"><castellano>Nombre</castellano></campo>` (se traduce a "Nom" en el build); `<valenciano></valenciano>` + `<castellano>...</castellano>` (solo castellano).
- ❌ `<campo nombreCampo="self.x" valenciano="Nom" castellano="Nombre" colspan="4"/>` (idiomas como atributos, en cualquier elemento, formato antiguo: no valida).
- Alternativas excluyentes con `<check>` → §2.9.

### 2.5 Fragmentos reutilizables (`_*.xml` + `<include>`)

→ `documentos/fragmentos.md` (cárgalo cuando el tipo tenga más de un documento o se use o cree un fragmento).

### 2.6 El `<valenciano>` que falta se traduce del `<castellano>`

El build traduce con `apertium` el `<valenciano>` omitido (§1), **después** de expandir los `<include>`; el XML versionado **no** se modifica: el traducido se revisa en el XML resuelto de `build/src-gen/main/resources`.

- **No se traducen** los `${expresion}` ni las URL.
- Sufijo `__!!` en el `<castellano>` (`(RATs__!!)`) → skill `k-i18n` §"El sufijo `__!!`".
- Si apertium no sabe traducir una palabra, **el build falla**: escribe el `<valenciano>` a mano o marca la palabra con `__!!`.
- Para texto legal largo, revisa la traducción.

### 2.7 El `<titulo>` que falta sale del trámite

Si un **FORMULARIO** no lleva `<titulo>` (ni propio ni de un fragmento), el build añade **al principio** el `<name>` del `TramiteInstance.xml` del **trámite padre**, traducido (§2.6).
**Solo del FORMULARIO** (en TEXTO es obligatorio: `documentotexto.md` §1).

- El `TramiteInstance.xml` se busca **subiendo por las carpetas padre** desde la del XML; **MUST** existir y tener `<name>`, o el build falla.
- Pon `<titulo>` explícito solo cuando el documento **deba** titularse distinto del trámite.

```xml
<documentoFormulario ...>
    <seccion>...</seccion>
</documentoFormulario>
```

### 2.8 Las expresiones Groovy (`nombreCampo` y `${...}`)

Se evalúan en **runtime**, no en el build, cada vez que el PhaseEventManager pide el documento (`expediente.getDocumentoPdf(...)`); lo oculto no se evalúa (§2.9).
En un TEXTO no hay `nombreCampo`: solo `${expresion}` inline, y solo se evalúan las del **idioma emitido**.

**Contexto** (binding):

| Variable | Valor |
|---|---|
| `self` | El **objeto del tipo de expediente**: la instancia de la entidad (`extends Expediente`), con sus campos propios y heredados (`self.personaInteresada.nombre`, `self.numeroExpediente`, `self.centro.name`…) |
| `now` | `java.time.LocalDateTime.now()` |

Vale cualquier expresión Groovy; las clases van por FQCN, sin imports (`com.educaflow.base.util.MetaFileUtil.sha256(self.justificante)`, `self.tipoPeriodo==com.educaflow.subsystem.expedientes.db.TipoPeriodo<Entidad>.PERIODO_COMPLETO`).
Un `<check>` y un `visible` **MUST** devolver `Boolean`.

**Conversión del resultado a texto**:

| Resultado | Se estampa |
|---|---|
| `Boolean` | En un `<check>`, marca o desmarca la casilla; en un `<campo>` o un inline sale "Sí"/"No" |
| `null` | vacío (en un inline **no ocupa nada**) |
| Enteros / decimales | formateados con locale español (decimales: máximo 2) |
| `LocalDate` / `LocalTime` / `LocalDateTime` | `dd/MM/yyyy` / `HH:mm` / `dd/MM/yyyy HH:mm` |
| Enum de Axelor | su `title` del `<item>` del dominio (o el `name` humanizado si no tiene `title`); también vale `self.tipoResolucion.title` |
| Resto | `toString()` |

**CRITICAL — los fallos en runtime abortan el evento**: una expresión que revienta (relación a `null` en la cadena, método inexistente) o un `visible`/`<check>` que no devuelve `Boolean` hace que `PdfGenerator.generate` lance `RuntimeException` y el evento **no** termine, a propósito.
**MUST NOT** taparse con `?.` ni `?: ""` por sistema: lo que puede faltar legítimamente se quita con `visible` (§2.9).

→ `documentos/test-p1.md` (cárgalo cuando falle `ExpresionesDeDocumentoTest` o haya que lanzar el test P1).

### 2.9 Visibilidad condicional (`visible` y `siOculto`)

En un FORMULARIO lo admiten `campo`, `check`, `texto`, `fila` y `seccion`; en un TEXTO, **todos** sus elementos (`documentotexto.md`).
Misma semántica en los dos:

| Atributo | Valor | Efecto |
|---|---|---|
| `visible` | expresión Groovy (contexto de `nombreCampo`: `self`, `now`) que **MUST** devolver `Boolean` | `false` → el elemento **no se dibuja**. Omitido → siempre se dibuja |
| `siOculto` | `colapsar` (por omisión) o `reservar` | Qué se hace con el sitio del elemento oculto. **Solo** junto a `visible`: sin él, el build aborta |

- **`colapsar`**: desaparece y lo de alrededor ocupa su sitio; una `seccion` colapsada **no consume letra**.
- **`reservar`**: conserva sitio y alto (solo sus bordes); una `seccion` reservada **sí consume letra**.
- Lo oculto no se evalúa (ni `nombreCampo`, ni inline, ni los `visible` de sus hijos): `visible` también **protege** una expresión que depende de un dato (`visible="self.justificante != null"` en la fila de `self.justificante.fileName`).
- Tras colapsar, la última línea de una `fila` puede quedar corta: se cierra con un recuadro vacío y es lícito (§2.3).
- Una `fila` sin celdas desaparece; una `seccion` visible sin filas se queda con su cabecera.

```xml
<fila>
    <texto colspan="12"><castellano>No ha podido impartir las siguientes horas</castellano></texto>
    <check nombreCampo="true" colspan="12" visible="self.tipoJornada==com...TipoJornadaMiTramiteV1.UN_DIA">
        <castellano>El día ${self.fechaInicio}</castellano>
    </check>
    <check nombreCampo="true" colspan="12" visible="self.tipoJornada==com...TipoJornadaMiTramiteV1.VARIOS_DIAS">
        <castellano>Desde el ${self.fechaInicio} hasta el ${self.fechaFin}</castellano>
    </check>
</fila>
<seccion visible="self.justificante != null">
    <castellano>Documentación aportada</castellano>
    <fila><campo nombreCampo="self.justificante.fileName" colspan="12"/></fila>
</seccion>
```

- ✅ Alternativas excluyentes = un elemento por alternativa con su `visible`, y `nombreCampo="true"` en el check.
- ✅ `visible="self.presentadoEnRepresentacion" siOculto="reservar"` en la fila del representante de un impreso que debe conservar su maquetación.
- ❌ `visible="self.tipoJornada"` (no es `Boolean`: el evento aborta).
- ❌ `siOculto="reservar"` sin `visible` (el build aborta).
- ❌ Un `<check nombreCampo="<cond>">` por opción con la condición repetida en los inline (`${cond ? self.fechaInicio : null}`): salen todas las líneas.

### 2.10 El hueco de la firma (`campoFirma`)

→ `documentos/campo-firma.md` (cárgalo cuando el documento lleve un hueco de firma).

---

## 3. Anti-patrones

- **MUST NOT** buscar un PDF generado que "arreglar": no existe hasta que un expediente lo pide; cambia el XML.
- **MUST NOT** quitar un `<valenciano>` ya escrito para que lo traduzca el build: la traducción automática (§2.6) es para textos **nuevos**.

---

## Quick Guidelines

- Dos tipos por raíz: `<documentoFormulario>` (§2) y `<documentoTexto>` (`documentotexto.md`); cada uno con su XSD y su `<fragmento>`: **MUST NOT** mezclar fragmentos de tipos (§1, `documentos/fragmentos.md`).
- Idioma = el del expediente, nunca el del usuario; FORMULARIO lo ignora, TEXTO emite solo ese (§1.1).
- Idiomas siempre como hijos `<valenciano>`/`<castellano>`; `<valenciano>` omitido = traducido, vacío = solo castellano; `${...}` y URL no se traducen; `__!!` protege una palabra (§2.6).
- `<titulo>`: opcional en FORMULARIO (sale del `<name>` del trámite, §2.7), obligatorio en TEXTO.
- Todo XML referencia su XSD de `EducaFlowBuildTools` por URL de GitHub en master; puedes adelantar la validación con `xmllint --schema` contra la copia local de `../EducaFlowBuildTools` (§1).
- FORMULARIO: cada `<fila>` suma 12 o múltiplo; `colspan`/`rowSpan` con decimales, `rowSpan` es mínimo; la casilla de un `<check>` ocupa 1 columna (§2.3).
- `${expresion}` inline en los dos tipos, sin `;n` (§2.3, §2.4).
- `nombreCampo` y `visible` son Groovy en runtime con `self` y `now`; P1 compila las expresiones, lo que depende de datos aborta el evento (§2.8).
- `visible`/`siOculto` para alternativas y para no evaluar datos opcionales (§2.9).
- `campoFirma` en `<texto>`/`<espacio>`: nombre único por quién firma, nunca con `visible`; ni municipio ni fecha junto a la firma (`documentos/campo-firma.md`).
- `documentospdf/`: XML **o** PDF por documento; impreso oficial redefinido por XML con el original en `originales/` (§1).
- Fragmentos `_*.xml` + `<include>` solo a nivel documento/fragmento; **MUST** extraer desde el principio toda `<seccion>` idéntica, un fragmento por bloque, nombrado por contenido (`documentos/fragmentos.md`).
