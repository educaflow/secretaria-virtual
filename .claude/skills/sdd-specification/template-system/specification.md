---
type: specification
template: <nombre de la carpeta de la plantilla activa sin el prefijo `template-`, o el valor reservado `external` si esa carpeta es externa; lo fija §8 del skill>
---

# Objetivo

<Una frase con lo que tiene que hacer; si es un **sistema** o un **subsistema**; dependencias funcionales de subsistemas existentes.>

<!-- SOLO si la iniciativa modifica un sistema/subsistema ya implementado, añadir la línea siguiente (el nombre debe existir en `src/main/java/com/educaflow/{subsystem,system}/`). Ausente = iniciativa greenfield. -->
**Modifica:** <subsystem|system>/<nombre>

# Actores

- **<Actor>**: <quién es y qué papel juega>

# Historias de usuario

<!-- Formato de las HU y de los pasos de cada ESC → README.md «Historias de usuario». -->

## HU-001 — Como <Actor> quiero <feature> para <motivo>

- ESC-001 — <Nombre corto>:
  1. <El actor inicia sesión.>
  2. <Prepara los datos que necesita la prueba, un paso por interacción.>
  3. <Realiza la acción que se prueba.>
  4. <El sistema responde.>
- ESC-002 — <Nombre corto>:
  1. <El actor inicia sesión.>
  2. <Prepara los datos que necesita la prueba, un paso por interacción.>
  3. <Realiza la acción que se prueba.>
  4. Si <condición>: <el sistema hace esto>.
  5. Si no: <el sistema hace esto otro y no hace aquello>.

## HU-002 — Como <Actor> quiero <feature> para <motivo>

- ESC-003 — <Nombre corto>:
  1. <El actor inicia sesión.>
  2. <Prepara los datos que necesita la prueba, un paso por interacción.>
  3. <Realiza la acción que se prueba.>
  4. <El sistema responde.>

# Modelos

<!-- Una fila por modelo; su detalle (descripción, campos, estados, RES, CC y, por acción, VAL y RN) va en entity-<Nombre>.md. -->

| Fichero | Modelo | Qué representa |
|---|---|---|
| [entity-<Nombre>.md](./entity-<Nombre>.md) | <Nombre> | <una línea: qué es> |

<Relaciones entre los modelos, en lenguaje de negocio: padre/hijo, borrado en cascada, referencias opcionales a entidades externas.>

# Pantallas

<!-- Una fila por pantalla; su detalle (identidad, menú, paneles, botones y RUI) va en screen-<slug>.md. -->

| Fichero | Pantalla | Para qué sirve |
|---|---|---|
| [screen-<slug>.md](./screen-<slug>.md) | <Nombre> | <una línea: qué muestra y a quién> |

# Seguridad

- **<Rol>:** <qué puede ver/crear/editar/borrar, indicando su alcance por centro: solo su centro / todos los centros / solo sus propios registros>
- **<Rol>:** <…>

# Recursos y datos iniciales

<Recursos estáticos (plantillas PDF, XSD, certificados…) y datos precargados al arrancar. Si no hay: *(no aplica)*>

# Fuera de alcance

- <Cosa que el negocio decide no hacer>
