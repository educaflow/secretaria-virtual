# Los documentos PDF (`documentospdf/`)

Los documentos son los PDF de la tramitación: los que los usuarios **presentan** (entran por registro de entrada) y los que la aplicación **emite** (salen por registro de salida).
Cada tipo tiene una carpeta `documentospdf/` con, por documento, **o** el XML de definición **o** el PDF ya hecho.
Con el XML, el build expande los `<include>`, pone el título del trámite y traduce el valenciano; la aplicación **dibuja el PDF en runtime** cada vez que un `PhaseEventManagerImpl` lo pide, ya con los datos: sale **plano**, sin formulario, y lo `visible` se quita o se deja en blanco (§2.9).
Este fichero documenta **el formato de ese XML**.
Ejemplos reales: los `*.xml` de `documentospdf/` en `src/main/java/com/educaflow/tramites/**` y `disenyo-grafico/documentos/`.

Hay **dos tipos de documento**, cada uno con su raíz y su XSD:

| Tipo | Raíz | XSD | Qué dibuja | Formato |
|---|---|---|---|---|
| **FORMULARIO** | `<documentoFormulario>` | `documentoFormulario.xsd` | Una tabla sobre una rejilla de 12 columnas: secciones, filas, campos, casillas y textos. **Bilingüe**: estampa siempre castellano y valenciano | §2 de este fichero |
| **TEXTO** | `<documentoTexto>` | `documentoTexto.xsd` | Prosa: párrafos, listas, tablas sin bordes, cabecera de logo y título en la primera página. **Un solo idioma**, el pedido | `documentotexto.md` |

**Común a los dos tipos** (documentado aquí): fragmentos `_*.xml` e `<include>` (§2.5), el `<valenciano>` traducido del `<castellano>` (§2.6), las expresiones Groovy —`${expresion}` inline y el test P1— (§2.8), `visible`/`siOculto` (§2.9) y `campoFirma` (§2.10).

---

## 1. Conceptos clave

- El tipo lo decide el **elemento raíz** y cada raíz se valida contra **su** XSD.
  Todo XML **MUST** referenciar el suyo en la raíz con `xsi:noNamespaceSchemaLocation` por su URL de GitHub en master (la de §2.1, con el nombre del XSD que toque).
  El build valida cada XML y aborta si no valida.
- **CRITICAL**: cada XSD declara **su propio** `<fragmento>`; incluir un fragmento **del otro tipo** no valida y rompe el build (§2.5).
- **FORMULARIO**: **una única tabla** sobre **12 columnas** (19 cm de ancho útil), con cabecera corporativa y secciones con letra automática (A, B, C…).
- Los idiomas van **siempre** en los hijos `<valenciano>`/`<castellano>`, nunca como atributos, en los **dos** tipos.
  Un FORMULARIO estampa los dos (el castellano en cursiva) e **ignora** el idioma pedido; un TEXTO estampa **solo** el pedido (§1.1).
- `<titulo>`: en un FORMULARIO es **opcional** y, si falta, el build lo rellena con el `<name>` del `TramiteInstance.xml` del trámite padre (§2.7); en un TEXTO es **obligatorio** y sin él no valida (`documentotexto.md` §1).
- `<valenciano>` **omitido** → se traduce del `<castellano>` con `apertium` (§2.6).
  `<castellano>` omitido o vacío omite el castellano; `<valenciano>` **vacío** (`<valenciano></valenciano>`) omite el valenciano: omitir y vaciar **no** es lo mismo.
- **CRITICAL**: `nombreCampo` no es un nombre: es una **expresión Groovy** evaluada en runtime (el valor del `<campo>` o el `Boolean` del `<check>`), donde `self` es **el objeto del tipo de expediente** en cuya carpeta está el XML (§2.8).
- `visible="<expresión Groovy>"` quita el elemento si evalúa a `false`; `siOculto` dice si desaparece (`colapsar`, por omisión) o deja el hueco (`reservar`).
  Es **la** forma de hacer alternativas excluyentes (§2.9).
- Carpeta `documentospdf/`: la disyuntiva XML/PDF es **por documento, no por carpeta** (pueden convivir el XML de uno con el PDF de otro).
  Con **impreso oficial**, lo habitual es **redefinirlo por XML** y guardar el original como referencia en `documentospdf/originales/`: el build solo mira lo que cuelga directamente de `documentospdf/`, así que una subcarpeta no produce constante ni interviene en nada.
  Dejar el PDF del impreso en `documentospdf/` es la alternativa cuando debe usarse tal cual (se rellena y se aplana).
  Los `_*.xml` son **fragmentos** (raíz `<fragmento>`) incluidos con `<include href="..."/>` (§2.5) y no generan PDF.
  **MUST NOT** convivir `aa.xml` (raíz de documento, de cualquier tipo) con `aa.pdf`: el build aborta por ambigüedad.
- Cada documento produce una constante del enum `TipoDocumentoPdf` de la entidad (`modelo.md` §1) con la que el PhaseEventManager lo obtiene con los datos (`phaseeventmanager.md` §6.1).
  Un XML se dibuja; un PDF versionado se rellena (sus campos de formulario son expresiones, §2.8) y se aplana.
  Nombres en camelCase sin espacios ni guiones y extensión en minúsculas (`solicitudFirmada.xml` → `SOLICITUD_FIRMADA`); un nombre inválido rompe la compilación sin aviso del build.
- **CRITICAL — la carpeta MUST llamarse `documentospdf`**: en otra carpeta (`documentos/`) no hay constante en `TipoDocumentoPdf` y el documento queda muerto sin aviso.
- Al enum de **cada** tipo se añaden los documentos de `tramites/shared/documentospdf/` (el mecanismo está activo aunque la carpeta no exista): un documento ahí aparece en el `TipoDocumentoPdf` de **todos** los tipos.

### 1.1 El idioma con el que se pide el documento

- Un **FORMULARIO lo ignora** (siempre bilingüe); un **TEXTO emite solo el idioma pedido**.
- El idioma es el del **expediente** (`Expediente.idioma`: `"es"` → `CASTELLANO`, `"ca"` → `VALENCIANO`; otro o nulo → `CASTELLANO`), **no** el del usuario que dispara el evento.
  Lo resuelve `ExpedienteDocumentoPdfUtil` con `getIdioma()`; el resguardo del registro de entrada lo recibe por el `idioma` del `RegistroEntradaInsertDTO` que rellena `EventContext.createRegistroEntrada`.
- Lo fija el motor al crear el expediente (`Tramitador.updateIdioma`): el del usuario en «Mis trámites», o el que indica quien lo registra en papel.
  **MUST NOT** leer `SecurityUtil.getUser().getLanguage()` para elegir el idioma de un documento.
- **MUST NOT** pasar el idioma como dato ni escribir el documento dos veces, uno por idioma: los dos idiomas van en el mismo XML, en `<valenciano>`/`<castellano>` de cada elemento, y el generador elige.

---

## 2. Formato del XML

§2.1–§2.4 y §2.7 son del **FORMULARIO**; el **TEXTO** está en `documentotexto.md`.
§2.5, §2.6, §2.8, §2.9 y §2.10 valen para los **dos** tipos.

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

Un `<valenciano>` omitido se traduce del `<castellano>` (§2.6):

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
| `<texto>` | Párrafos bilingües sin valor propio | `colspan`, `rowSpan` (opc.), `campoFirma` (opc., §2.10), `visible` (opc.), `siOculto` (opc.) | `<valenciano>` (opc.), `<castellano>` (opc.) |
| `<include>` | Nada por sí mismo: se sustituye por los hijos de la raíz del fragmento `href` (§2.5) | `href` | — |

### 2.3 Reglas

- **MUST**: como máximo un `<titulo>` y, si está, es lo primero del documento (o del fragmento), también tras expandir los includes: si un fragmento lo aporta, el documento **MUST NOT** declarar otro.
  Si falta, el build pone el nombre del trámite (§2.7).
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
- `<valenciano>` omitido se traduce; solo castellano = `<valenciano>` vacío (§2.6).
- **MUST NOT** poner `valenciano`/`castellano` como atributos de ningún elemento (formato antiguo): no valida.

### 2.4 Ejemplos ✅/❌

- ✅ `<fila>` con `colspan` 5 + 5 + 2; con cuatro `<texto colspan="12">` (48 = 4 líneas apiladas); con 6 + 2.1 + 3.9 (decimales).
- ❌ `<fila>` con 5 + 3 + 2 (suma 10: el generador aborta).
- ❌ `<fila>` con 8 + 8 (el segundo cruza el límite de 12).
- ✅ `<valenciano>Periodo parcial. De ${self.horaInicio} hores a ${self.horaFin} hores</valenciano>`.
- ❌ `${…;n}` (formato antiguo: el `;n` reservaba el hueco de un campo de formulario; hoy entra en la expresión Groovy y no se estampa el valor).
- ✅ `<campo nombreCampo="self.x" colspan="4"><castellano>Nombre</castellano></campo>` (se traduce a "Nom" en el build); `<valenciano></valenciano>` + `<castellano>...</castellano>` (solo castellano).
- ❌ `<campo nombreCampo="self.x" valenciano="Nom" castellano="Nombre" colspan="4"/>` (idiomas como atributos, también en `titulo`/`seccion`).
- ✅ `<check nombreCampo="true" colspan="12" visible="self.tipoPeriodo==com...TipoPeriodoMiTramiteV1.PERIODO_COMPLETO">` (una línea por opción del enum; solo sale la elegida, §2.9).
- ❌ `<check nombreCampo="self.tipoPeriodo==...PERIODO_COMPLETO" colspan="12"><castellano>Del ${self.tipoPeriodo==...PERIODO_COMPLETO ? self.fechaInicio : null}</castellano></check>` repetido por opción (salen todas las líneas con una sola casilla marcada y la condición repetida: es lo que resuelve `visible`).

### 2.5 Fragmentos reutilizables (`_*.xml` + `<include>`)

**Mecánica**:

- Un **fragmento** es un fichero cuyo nombre **MUST** empezar por `_`, con raíz `<fragmento>`, la referencia al XSD **de su tipo** y el mismo contenido posible que la raíz de ese tipo (FORMULARIO: `titulo`, `seccion`, `include`).
- **CRITICAL**: un fragmento es **de un tipo de documento**; un documento **MUST NOT** incluir uno del otro tipo: no valida y el build aborta.
- `<include href="..."/>` va **solo como hijo directo** de la raíz del documento o de un `<fragmento>`, en cualquier posición y cuantas veces haga falta; **MUST NOT** ir dentro de una `<seccion>`.
- Cada `<include>` se sustituye por **los hijos de la raíz** del fragmento, recursivamente; el `href` es relativo al fichero que lo incluye; un ciclo aborta.
- Se valida cada fichero por separado **y** el documento expandido; las letras de sección se asignan sobre el expandido.
- Cambiar un fragmento vuelve a resolver todos los documentos que lo incluyen.
- **CRITICAL para el versionado**: los FQCN de enums versionados dentro de un fragmento (`...TipoPeriodoMiTramiteV1.PERIODO_COMPLETO`) cambian en cada versión (`recetas/versionado.md`).

**Cuándo MUST extraerse** (regla de autoría: el build **no** la comprueba):

- **MUST**: toda `<seccion>` **literalmente idéntica** en dos o más documentos va a un fragmento que ambos incluyen.
  Umbral: una sección y dos documentos; es MUST porque el criterio es mecánico y el incumplimiento es silencioso (el duplicado se queda viejo sin aviso).
- **MUST** extraer **al escribir los documentos**, no después.
- **Literalmente idéntica** = mismo texto en **ambos** idiomas, mismos `nombreCampo`, mismos `colspan`/`rowSpan`.
- **MUST**: **un fragmento por cada bloque común**, nunca uno con todos: cada documento coloca sus `<include>` donde le toca y ese orden fija sus letras.
- **MUST NOT** unificar un bloque que **no** es literalmente idéntico cambiando el contenido de un documento: `<include>` no admite parámetros, así que eso es **cambiar el PDF** (decisión funcional).
- Que no haya nada idéntico es válido: **MUST NOT** inventar una factorización artificial.

**Nombres** — por **lo que contiene**, en camelCase tras el `_`:

- ✅ `_datosAlumno.xml`, `_proteccionDatos.xml`, `_pieFirma.xml`.
- ❌ `_template1.xml`, `_fragmento2.xml`, `_comun.xml` (no dicen qué hay dentro).

```xml
<documentoFormulario ...>
    <include href="_cabecera.xml"/>
    <seccion>... lo específico de este documento ...</seccion>
    <include href="../../otra_carpeta/_proteccionDatos.xml"/>
</documentoFormulario>
```

- ✅ `<include href="_datosAlumno.xml"/>` como hijo de `<documentoFormulario>`, antes o después de cualquier `<seccion>`; un fragmento con `<titulo>` (el documento ya no declara otro); dos secciones comunes no contiguas → dos fragmentos.
- ❌ `<include>` dentro de `<seccion>`; `href="cabecera.xml"` sin `_` (no valida).
- ❌ `_comun.xml` con las tres secciones compartidas (obliga a llevarlas seguidas y en el mismo orden).

### 2.6 El `<valenciano>` que falta se traduce del `<castellano>`

El build traduce con `apertium` (el mismo de la i18n) el `<valenciano>` omitido, **después** de expandir los `<include>`; el XML versionado **no** se modifica: el traducido solo existe en el XML resuelto de `build/src-gen/main/resources`.

- Texto **solo en castellano** → `<valenciano></valenciano>`; omitirlo significa "tradúcelo".
- **No se traducen** los `${expresion}` ni las URL.
- Sufijo `__!!` en el `<castellano>` (`(RATs__!!)`) evita la traducción de esa palabra y **no se dibuja**.
- Si apertium no sabe traducir una palabra, **el build falla**: escribe el `<valenciano>` a mano o marca la palabra con `__!!`.
- Para texto legal largo, revisa la traducción: apertium acierta la gramática, no el registro administrativo.

### 2.7 El `<titulo>` que falta sale del trámite

Si un **FORMULARIO** no lleva `<titulo>` (ni propio ni de un fragmento), el build añade **al principio** el `<name>` del `TramiteInstance.xml` del **trámite padre**, traducido (§2.6).
**Solo del FORMULARIO**: en un TEXTO el `<titulo>` es obligatorio y no se inyecta nada.

- El `TramiteInstance.xml` se busca **subiendo por las carpetas padre** desde la del XML; **MUST** existir y tener `<name>`, o el build falla.
- Cambiar ese `<name>` vuelve a resolver los documentos del trámite.
- Pon `<titulo>` explícito solo cuando el documento **deba** titularse distinto del trámite.

```xml
<documentoFormulario ...>
    <seccion>...</seccion>
</documentoFormulario>
```

### 2.8 Las expresiones Groovy (`nombreCampo` y `${...}`)

**Cuándo se evalúan**: en **runtime**, no en el build, cada vez que el PhaseEventManager pide el documento (`expediente.getDocumentoPdf(...)`).
Primero los `visible` **por niveles** (secciones, luego filas visibles, luego sus celdas) y después los valores **solo de lo que se ve**: lo oculto no se evalúa nunca (§2.9).
En un TEXTO no hay `nombreCampo`: solo `${expresion}` inline, y solo se evalúan las del **idioma emitido**.

**Contexto** (binding):

| Variable | Valor |
|---|---|
| `self` | El **objeto del tipo de expediente**: la instancia de la entidad (`extends Expediente`), con sus campos propios y heredados (`self.personaInteresada.nombre`, `self.numeroExpediente`, `self.centro.name`…) |
| `now` | `java.time.LocalDateTime.now()` |

**Potencia** (`GroovyShell`, cualquier expresión Groovy):

- Navegación: `self.personaInteresada.dni`; segura y elvis: `self.otroMotivo?.toUpperCase()`, `self.otroMotivo ?: ""`.
- Métodos: `String.valueOf(self.anyo)`, `now.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))`.
- Clases por FQCN, sin imports: `com.educaflow.base.util.MetaFileUtil.sha256(self.justificante)`.
- Comparaciones: `self.tipoPeriodo==com.educaflow.subsystem.expedientes.db.TipoPeriodo<Entidad>.PERIODO_COMPLETO`, o el literal `true`.
  Un `<check>` y un `visible` **MUST** devolver `Boolean`.
- Concatenación: `'"    " + com...sha256(self.justificante)'` (comillas simples, §2.3).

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
Los PDF versionados que se rellenan (`DocumentoPdfUtil.generate`) dejan log y campo vacío.

**Test P1** (`src/test/java/com/educaflow/tiposexpedientes/documentos/ExpresionesDeDocumentoTest.java`, a mano, `SKILL.md` §3.3):

- Lee cada documento de `documentospdf/` **del classpath** (el XML resuelto, con el parser del runtime `PdfGenerator.getExpresiones`: `nombreCampo`, inline de los dos idiomas y `visible`, fragmentos expandidos; o los nombres de campo del PDF versionado con `DocumentoPdfFactory`).
- **Compila** (no evalúa) cada expresión en un método `@groovy.transform.TypeChecked` con parámetros `<Entidad> self` y `java.time.LocalDateTime now`, siendo `<Entidad>` la primera `<entity>` del `domains.xml`: rechaza la propiedad inexistente, el FQCN que no resuelve (el enum `...V1` que queda al duplicar la versión) y el error de sintaxis.
- Corre con `./gradlew test` (y `./run.sh`); solo: `./gradlew test --tests 'com.educaflow.tiposexpedientes.documentos.*'`.
- **P1 NO ve** lo que depende de los datos (relación a `null`, patrón de `DateTimeFormatter` inválido): tras cambiar esas expresiones **MUST** probar el evento con datos reales (con y sin los opcionales).
- ✅ `self.tipoResolucion.title` (`ValueEnum` aporta `getTitle()` como `default`).
- ❌ `self.personaInteresada.nombreCompleto` si `Persona` no tiene ese campo (`No such property: nombreCompleto for class: ...Persona`).
- ❌ `...db.SentidoRevisionMiTramiteV1.RECHAZAR` en el XML de la `v2` (`The variable [com] is undeclared`: el enum de la `v2` es `...V2`).

### 2.9 Visibilidad condicional (`visible` y `siOculto`)

En un FORMULARIO lo admiten `campo`, `check`, `texto`, `fila` y `seccion`; en un TEXTO, **todos** sus elementos (`documentotexto.md`).
Misma semántica en los dos:

| Atributo | Valor | Efecto |
|---|---|---|
| `visible` | expresión Groovy (contexto de `nombreCampo`: `self`, `now`) que **MUST** devolver `Boolean` | `false` → el elemento **no se dibuja**. Omitido → siempre se dibuja |
| `siOculto` | `colapsar` (por omisión) o `reservar` | Qué se hace con el sitio del elemento oculto. **Solo** junto a `visible`: sin él, el build aborta |

- **`colapsar`**: desaparece; lo de detrás se desplaza, lo de debajo sube, y una `seccion` colapsada **no consume letra**.
- **`reservar`**: conserva sitio y alto; en un FORMULARIO solo se dibujan sus bordes (ni textos, valor, casilla, letra ni gris).
  Una `seccion` reservada **sí consume letra**.
- Lo oculto no se evalúa (ni `nombreCampo`, ni inline, ni los `visible` de sus hijos): `visible` también **protege** una expresión que depende de un dato (`visible="self.justificante != null"` en la fila de `self.justificante.fileName`).
- Tras colapsar, la última línea de una `fila` puede quedar corta: se cierra con un recuadro vacío y es lícito (el múltiplo de 12 se comprueba sobre el XML completo, §2.3).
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

- ✅ Alternativas excluyentes = un elemento por alternativa con su `visible`, y `nombreCampo="true"` en el check (si se ve, aplica).
- ✅ `visible="self.presentadoEnRepresentacion" siOculto="reservar"` en la fila del representante de un impreso que debe conservar su maquetación.
- ❌ `visible="self.tipoJornada"` (no es `Boolean`: el evento aborta).
- ❌ `siOculto="reservar"` sin `visible` (el build aborta).
- ❌ Repetir la condición del `visible` en los inline (`${cond ? self.fechaInicio : null}`).

### 2.10 El hueco de la firma (`campoFirma`)

`campoFirma="<nombre>"` marca el elemento que es el hueco de una firma: el PDF lleva ahí un **campo de firma vacío** con ese nombre y quien firma indica el nombre en vez de coordenadas (`recetas/firma.md`), así la firma cae en su hueco aunque el contenido lo desplace.

| Tipo | Elemento que lo admite | Dónde queda el campo de firma |
|---|---|---|
| FORMULARIO | `<texto>` | En el hueco de la celda **por debajo de sus textos**, a todo su ancho |
| TEXTO | `<espacio>` | En todo el `<espacio>`: su `alto` y el ancho que le toque (el del cuerpo, o el de su columna en una `<tabla>`) |

- El nombre es un identificador (letra inicial; luego letras sin acento, dígitos o `_`) y **MUST NOT** repetirse en el documento expandido: el build aborta en los dos casos.
- Nómbralo por **quién firma**: `firmaSolicitante`, `firmaDirector`.
- En un FORMULARIO el `<texto>` **MUST** llevar `rowSpan` suficiente (recuadro de firma: `4`): sin hueco bajo sus textos, generar el documento aborta.
- Un elemento oculto (colapsado **o** reservado) no deja campo y firmar en un campo inexistente aborta el evento: **MUST NOT** poner `visible` al hueco de una firma que se firma siempre.
- Marca **solo** los huecos que alguien firma de verdad: un campo vacío aparece como firma pendiente.
- **MUST NOT** usar `siOculto="reservar"` para que el hueco no se mueva: con `campoFirma` la firma sigue a su hueco; `reservar` es solo para conservar la maquetación de un impreso.
- El campo sobrevive a `anyadirDocumentoPdf`.
- Un PDF versionado no pasa por aquí: `recetas/firma.md` §4.
- **MUST NOT** poner junto a la firma, en **ningún** documento, ni el municipio ni la fecha («Municipio, 4 de octubre de 2026»): ni con un campo de la entidad ni con `now`, ni como texto ni como título de sección («Lugar, fecha y firma»).
  La fecha que cuenta es la de la firma digital, que ya va dentro de la firma y no coincidiría con una escrita al generar el documento.
  Junto al hueco solo va la antefirma con el cargo de quien firma, si lo tiene.

- ✅ `<texto colspan="12" rowSpan="4" campoFirma="firmaSolicitante"><castellano>Firma:</castellano></texto>`, solo, dentro de una `<seccion>` «Firma».
- ✅ En un TEXTO, `<fila><espacio alto="88.56"/><espacio alto="88.56" campoFirma="firmaDirector"/></fila>` bajo la fila de los dos cargos (solo firma el director: solo su hueco lleva campo).
- ❌ `<texto colspan="12" campoFirma="firmaSolicitante">` sin `rowSpan` (la generación aborta).
- ❌ `<campo nombreCampo="self.x" colspan="12" campoFirma="firmaSolicitante">` (en un FORMULARIO solo lo admite `<texto>`).
- ❌ `campoFirma="firma del director"` (no es un identificador); `campoFirma="firma"` en la solicitud y en un fragmento que incluye (repetido tras expandir).
- ❌ `<parrafo alineamiento="derecha"><castellano>${self.centro.municipio.name}, ${now}</castellano></parrafo>` encima de los huecos de firma.
- ❌ Una `<seccion>` «Lugar, fecha y firma» con `${self.personaInteresada.municipio.name}, ${self.fechaSolicitud}` junto al recuadro de firma.

---

## 3. Anti-patrones

- **MUST NOT** buscar un PDF generado que "arreglar": no existe hasta que un expediente lo pide.
  Cambia el XML; el build lo resuelve y la aplicación lo dibuja en el siguiente evento.
- **MUST NOT** quitar un `<valenciano>` ya escrito para que lo traduzca el build: la traducción automática (§2.6) es para textos **nuevos**, no sustituye el valenciano oficial de un documento existente.
- El resto de prohibiciones viven en su sección: firma (§2.10), `visible` (§2.9), `null` (§2.8), fragmentos (§2.5), idioma (§1.1), `${…;n}` (§2.4).

---

## Quick Guidelines

- Dos tipos por raíz: `<documentoFormulario>` (§2) y `<documentoTexto>` (`documentotexto.md`); cada uno con su XSD y su `<fragmento>`: **MUST NOT** mezclar fragmentos de tipos (§1, §2.5).
- Idioma = el del expediente, nunca el del usuario; FORMULARIO lo ignora, TEXTO emite solo ese (§1.1).
- Idiomas siempre como hijos `<valenciano>`/`<castellano>`; `<valenciano>` omitido = traducido, vacío = solo castellano; `${...}` y URL no se traducen; `__!!` protege una palabra (§2.6).
- `<titulo>`: opcional en FORMULARIO (sale del `<name>` del trámite, §2.7), obligatorio en TEXTO.
- Todo XML referencia su XSD de `EducaFlowBuildTools` por URL de GitHub en master; puedes adelantar la validación con `xmllint --schema` contra la copia local de `../EducaFlowBuildTools` (§1).
- FORMULARIO: cada `<fila>` suma 12 o múltiplo; `colspan`/`rowSpan` con decimales, `rowSpan` es mínimo; la casilla de un `<check>` ocupa 1 columna (§2.3).
- `${expresion}` inline en los dos tipos, sin `;n` (§2.3, §2.4).
- `nombreCampo` y `visible` son Groovy en runtime con `self` y `now`; P1 compila las expresiones, lo que depende de datos aborta el evento (§2.8).
- `visible`/`siOculto` para alternativas y para no evaluar datos opcionales (§2.9).
- `campoFirma` en `<texto>`/`<espacio>`: nombre único por quién firma, nunca con `visible`; ni municipio ni fecha junto a la firma (§2.10).
- `documentospdf/`: XML **o** PDF por documento; impreso oficial redefinido por XML con el original en `originales/` (§1).
- Fragmentos `_*.xml` + `<include>` solo a nivel documento/fragmento; **MUST** extraer desde el principio toda `<seccion>` idéntica, un fragmento por bloque, nombrado por contenido (§2.5).
