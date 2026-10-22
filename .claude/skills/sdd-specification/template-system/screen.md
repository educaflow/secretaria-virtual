# Pantalla: <Nombre>

<!-- SOLO si la pantalla ya existe en el código (iniciativa con línea `**Modifica:**`), añadir la línea siguiente; qué se declara entonces → `modificacion.md`. -->
**Pantalla existente:** sí

## Identidad

- **Quién la usa:** <roles que ven o usan la pantalla, y en qué modo cada uno>
- **Qué muestra:** <qué presenta el conjunto, sobre qué modelo(s), con qué filtro en lenguaje natural y en qué modo (lectura / edición)>

## Menú

<!-- Si la pantalla no se abre desde un menú (p. ej. se abre desde el listado de otra pantalla), indícalo. -->

- <Ruta jerárquica> — lo ve <roles>; lleva a esta pantalla.

## Estructura jerárquica de las vistas

<!-- Qué es nodo del árbol y cómo se dibuja → `README.md` «Una pantalla casi siempre tiene varias vistas» y «Estructura jerárquica de las vistas». -->

```
<Listado de X>
└── <Formulario de X>  (se abre al pulsar una fila o con «Nuevo»)
    └── <Listado de hijos Y>  (panel maestro-detalle «Y» del formulario de X)
        └── <Formulario de Y>  (se abre al pulsar una fila del listado de Y o con «Añadir»)
```

---

## Vista: <Nombre de la vista>

<!-- Las subsecciones tras la ficha DEPENDEN del «Tipo»: usa SOLO el bloque de su tipo y borra los demás. «Reglas de UI» es común y va siempre la última. -->

- **Slug:** <identificador corto de la vista en kebab-case, único dentro de la pantalla: listado | formulario | listado-<hijos> | formulario-<hijo> | …>
- **Tipo:** <listado | formulario | gráfica | …>
- **Qué muestra:** <sobre qué modelo, con qué filtro en lenguaje natural y en qué modo (lectura / edición)>
- **Se abre desde:** <la vista padre y la acción que la abre, o «es la vista de entrada de la pantalla»>

<!-- ───────── Si «Tipo: listado» (grid) — un listado NO tiene paneles ───────── -->

### Propiedades

- **Columnas (en orden):** <campos de negocio visibles como columnas, en el orden en que aparecen>
- **Ordenación por defecto:** <por qué campo y en qué sentido; o «sin orden definido»>
- **Búsqueda / filtros:** <si el usuario puede filtrar y por qué campos, o «no»>
- **Al pulsar una fila abre:** <qué formulario abre, o «no abre detalle»>
- **Mensaje de ayuda (opcional):** <texto de ayuda que se muestra al usuario en el listado; omite la viñeta si no hay>

### Botones

<!-- Qué botones admite un listado → `README.md` «Modelo CRUD de una pantalla de mantenimiento» y «Subsecciones de un listado (grid)». -->

- **Nuevo** (barra superior) — <abre el formulario de alta; para quién es visible>
- **<Etiqueta>** (acción de fila) — <SOLO acción de dominio extra (nunca borrar/editar) y SOLO si el usuario la pidió o la aceptó al preguntársela>

<!-- ───────── Si «Tipo: formulario» ───────── -->

### Propiedades

- **Modo:** <cuándo es editable y cuándo solo lectura; p. ej. «editable en el alta; en detalle, solo lectura»>
- **Mensaje de ayuda (opcional):** <texto de ayuda que se muestra al usuario en el formulario; omite la viñeta si no hay>

### Paneles

<!-- Tipos de panel y selectores → README.md «Subsecciones de un formulario». -->

- **<Título>** (normal | maestro-detalle → «<vista hija>» | botonera) — <campos o contenido, en lenguaje de negocio>

### Botones

<!-- Qué botones se enumeran en un formulario → `README.md` «Subsecciones de un formulario» y «Modelo CRUD de una pantalla de mantenimiento». -->

- **<Etiqueta>** — <acción de DOMINIO o DESVIACIÓN del estándar; qué dispara y cuándo es visible>

<!-- ───────── Si «Tipo: gráfica» u otra vista no-formulario ───────── -->

### Propiedades

- **Parámetros de entrada:** <qué parámetros recibe>
- **Representa:** <qué datos agrega y cómo>

<!-- ───────── Común a cualquier tipo ───────── -->

### Reglas de UI

<!-- Qué es, ID y numeración → README.md «Reglas de UI» e «Identificadores numerados». Si no hay, elimina esta sección. -->

- RUI-<pantalla>-<vista>-NNN — <qué ve el usuario en esta vista>
  - disparador: continuo | al crear | al cargar | al cambiar <campo> | al pulsar el botón <botón> | al terminar la acción <acción>
  - condición: <opcional>
  - actor: <opcional>

<!-- Repite el bloque «## Vista» por cada vista del árbol, en el mismo orden, usando las subsecciones del tipo de cada una. -->
