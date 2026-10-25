# 2.5 Fragmentos reutilizables (`_*.xml` + `<include>`)

**Mecánica**:

- Un **fragmento** es un fichero cuyo nombre **MUST** empezar por `_`, con raíz `<fragmento>`, la referencia al XSD **de su tipo** y el mismo contenido posible que la raíz de ese tipo (FORMULARIO: `titulo`, `seccion`, `include`).
- **CRITICAL**: un fragmento es **de un tipo de documento**; un documento **MUST NOT** incluir uno del otro tipo: no valida y el build aborta.
- `<include href="..."/>` va **solo como hijo directo** de la raíz del documento o de un `<fragmento>`, en cualquier posición y cuantas veces haga falta; **MUST NOT** ir dentro de una `<seccion>`.
- Cada `<include>` se sustituye por **los hijos de la raíz** del fragmento, recursivamente; el `href` es relativo al fichero que lo incluye; **MUST NOT** hacer ciclos de `<include>` (el build aborta).
- Las letras de sección se asignan sobre el documento expandido.
- FQCN de enums versionados dentro de un fragmento → `recetas/versionado.md` §2.2.

**Cuándo MUST extraerse** (regla de autoría: el build **no** la comprueba):

- **MUST**: **LIMIT**: ≥2 documentos con la misma `<seccion>` **literalmente idéntica** → fragmento que ambos incluyen, **al escribir los documentos**, no después.
- **Literalmente idéntica** = mismo texto en **ambos** idiomas, mismos `nombreCampo`, mismos `colspan`/`rowSpan`.
- **MUST**: **LIMIT**: 1 fragmento por bloque común, nunca uno con todos: cada documento coloca sus `<include>` donde le toca y ese orden fija sus letras.
- **MUST NOT** unificar un bloque que **no** es literalmente idéntico cambiando el contenido de un documento: `<include>` no admite parámetros, así que eso es **cambiar el PDF** (decisión funcional).
- Que no haya nada idéntico es válido: **MUST NOT** inventar una factorización artificial.

**Nombres** — por **lo que contiene**, en camelCase tras el `_`:

- ✅ `_datosAlumno.xml`.
- ❌ `_comun.xml`, `_fragmento2.xml` (no dicen qué hay dentro).

```xml
<documentoFormulario ...>
    <include href="_cabecera.xml"/>
    <seccion>... lo específico de este documento ...</seccion>
    <include href="../../otra_carpeta/_proteccionDatos.xml"/>
</documentoFormulario>
```

- ✅ en un FORMULARIO, un fragmento con `<titulo>` (el documento ya no declara otro; en un TEXTO no valida, `documentotexto.md` §6).
- ❌ `href="cabecera.xml"` sin `_` (no valida).
