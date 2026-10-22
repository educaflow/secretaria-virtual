# Ejemplo de pantalla de varias vistas

`screen-*.md` abreviado: seis vistas maestro-detalle de dos niveles (→ `../README.md` «Una pantalla casi siempre tiene varias vistas»).
En el fichero real el árbol va en su propio bloque de código.

````
# Pantalla: Ciclo

## Identidad
- **Quién la usa:** Administrador, en edición.
- **Qué muestra:** el listado de ciclos formativos y, al entrar en uno, su configuración con los cursos y, dentro de cada curso, sus módulos.

## Menú
- Configuración → Ciclos — lo ve el Administrador; lleva a esta pantalla.

## Estructura jerárquica de las vistas
Listado de ciclos
└── Formulario de ciclo   (se abre al pulsar una fila o con «Nuevo ciclo»)
    └── Listado de cursos   (panel maestro-detalle «Cursos» del formulario de ciclo)
        └── Formulario de curso   (se abre al pulsar una fila del listado de cursos o con «Añadir un nuevo curso»)
            └── Listado de módulos   (panel maestro-detalle «Módulos» del formulario de curso)
                └── Formulario de módulo   (se abre al pulsar una fila del listado de módulos o con «Añadir un nuevo módulo»)

## Vista: Listado de ciclos
- **Slug:** listado
- **Tipo:** listado
- **Qué muestra:** los ciclos formativos, en lectura.
- **Se abre desde:** es la vista de entrada de la pantalla.
### Propiedades
- **Columnas (en orden):** código, nombre, familia profesional
- **Ordenación por defecto:** por nombre, ascendente
- **Búsqueda / filtros:** no
- **Al pulsar una fila abre:** el formulario de ciclo
- **Mensaje de ayuda (opcional):** «Aquí se listan todos los ciclos que hay en el sistema»
### Botones
- **Nuevo ciclo** (barra superior) — Abre el formulario de alta de un ciclo.

## Vista: Formulario de ciclo
- **Slug:** formulario
- **Tipo:** formulario
- **Qué muestra:** los datos del ciclo, en edición.
- **Se abre desde:** el listado de ciclos, al pulsar una fila o «Nuevo ciclo».
### Propiedades
- **Modo:** editable.
### Paneles
- **Ciclo** (normal) — código, nombre, familia profesional, grado, nivel
- **Cursos** (maestro-detalle → «Listado de cursos») — los cursos del ciclo
### Botones
*(solo los botones estándar: Guardar, Cancelar, Borrar)*

## Vista: Listado de cursos
- **Slug:** listado-cursos
- **Tipo:** listado
- **Qué muestra:** los cursos del ciclo, en lectura.
- **Se abre desde:** embebido como panel «Cursos» en el formulario de ciclo.
### Propiedades
- **Columnas (en orden):** código, nombre, ley educativa
- **Ordenación por defecto:** por nombre, ascendente
- **Búsqueda / filtros:** no
- **Al pulsar una fila abre:** el formulario de curso
### Botones
- **Añadir un nuevo curso** (barra superior) — Abre el formulario de alta de un curso.

## Vista: Formulario de curso
- **Slug:** formulario-curso
- **Tipo:** formulario
- **Qué muestra:** los datos de un curso del ciclo, en edición.
- **Se abre desde:** el listado de cursos, al pulsar una fila o «Añadir un nuevo curso».
### Propiedades
- **Modo:** editable.
### Paneles
- **Curso** (normal) — código, nombre, ley educativa
- **Módulos** (maestro-detalle → «Listado de módulos») — los módulos del curso
### Botones
*(solo los botones estándar: Guardar, Cancelar, Borrar)*
### Reglas de UI
- RUI-ciclos-formulario-curso-001 — Al añadir un curso, su ciclo queda fijado con el ciclo desde cuyo formulario se abre
  - disparador: al crear
  - condición: Siempre

## Vista: Listado de módulos
- **Slug:** listado-modulos
- **Tipo:** listado
- **Qué muestra:** los módulos del curso, en lectura.
- **Se abre desde:** embebido como panel «Módulos» en el formulario de curso.
### Propiedades
- **Columnas (en orden):** módulo
- **Ordenación por defecto:** por nombre del módulo, ascendente
- **Búsqueda / filtros:** no
- **Al pulsar una fila abre:** el formulario de módulo
### Botones
- **Añadir un nuevo módulo** (barra superior) — Abre el formulario de alta de un módulo.

## Vista: Formulario de módulo
- **Slug:** formulario-modulo
- **Tipo:** formulario
- **Qué muestra:** el módulo asociado al curso, en edición.
- **Se abre desde:** el listado de módulos, al pulsar una fila o «Añadir un nuevo módulo».
### Propiedades
- **Modo:** editable.
### Paneles
- **Módulo** (normal) — módulo
### Botones
*(solo los botones estándar: Guardar, Cancelar, Borrar)*
### Reglas de UI
- RUI-ciclos-formulario-modulo-001 — Al añadir un módulo, su curso queda fijado con el curso desde cuyo formulario se abre
  - disparador: al crear
  - condición: Siempre
````

Las RUI de cada vista se numeran desde 001 con su propio slug → `../README.md` «Identificadores numerados».
