# Contrato de la librería `support/`

Crea `support/` con **exactamente** estas clases (`public`, comentarios en español).

1. **`ViewFiles`** — descubrimiento y parseo (cacheado) de los XML de vistas.
   - `static List<ViewFile> all()` — todos los `views/*.xml` del «Ámbito de análisis» **no exentos**, parseados. El discriminador es la carpeta `views/`, no el elemento raíz.
   - `PAQUETES_EXENTOS` — segmentos de ruta exentos.
   - `static Document menusDoc()` / `Path menusPath()` / `List<String> menusLineas()` — acceso al `menus.xml` del «Ámbito de análisis» (DOM y texto crudo).
   - `static Set<String> entidadesDelModulo(ViewFile)` — nombres `<entity name>` de los XML de `../domains` del módulo dueño.
   - Helpers DOM estáticos (sin namespace): `byTag(nodo, tag)`, `childrenByTag(nodo, tag)`, `attr(elem, name)`, `hasAttr(elem, name)`.
   - `DocumentBuilderFactory` con `setNamespaceAware(false)` (namespace por defecto sin prefijo → tags simples) y features de seguridad (sin DTD ni entidades externas).

2. **`ViewFile`** — un fichero de vistas parseado.
   - `Document doc()`, `Path path()`, `String fileName()`, `String rel()` (ruta legible desde `com/educaflow`), `boolean isSubsystem()` / `isSystem()`, `String ownerModule()`.
   - Atajos: `byTag(tag)`, `forms()`, `grids()`, `actionViews()`, `Map<String,List<String>> actionGroups()` (name → lista de `<action name>` hijos).

3. **`NombreVista`** — descomposición del `name` según el glosario (`{contexto}-[{descripcion}-]{tipo}`, `contexto = {marcadorCapa}{Modulo}.{Variante}@{Entidad}[.{Detalle}…]`).
   - `static NombreVista parse(String name)` — `null` si no casa el patrón (acciones globales/predefinidas sin `@`, nombres Axelor adaptados).
   - Accesores: `marcadorCapa`, `modulo`, `variante`, `rutaEntidad` (lista), `descripcion`, `tipo`, `contexto()`, `entidad()` (último segmento de la ruta).
   - `enum Clase { MAESTRO, DETALLE, REFERENCIA }` + `Clase clase()` — deducida mecánicamente: variante `Ref` ⇒ REFERENCIA; ruta de ≥2 segmentos ⇒ DETALLE; si no ⇒ MAESTRO.

4. **`Index`** — índices globales cross-XML y utilidades de resolución de acciones.
   - `PREDEFINIDAS` — las acciones globales/predefinidas que enumera el glosario del catálogo.
   - `grupos()`, `accionesDeclaradas()`, `metodosOScripts()`, `modeloPorVista()`, `onClick(form, btn)`, `accionesDeGrupo(vf, grupo)`.

5. **`Violacion`** — `record (String fichero, String ubicacion, String detalle)` con `toString()` legible y `static void assertNone(String regla, List<Violacion> v)` que falla el test listando todas las violaciones (`regla` = id + mensaje).

Lo que deba coincidir con el catálogo se sincroniza según `SKILL.md` §7, también con `support/` ya existente.
