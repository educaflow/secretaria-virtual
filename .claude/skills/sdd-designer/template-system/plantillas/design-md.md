# Plantilla del índice `design.md` (`design-contract.md` §7)

Las §N y rutas citadas sin fichero son de `../design-contract.md`, salvo las de los apartados que este fichero contiene.

Estructura del **índice** `design.md`:

```markdown
---
type: design
template: <valor copiado del specification.md>
---

# Diseño: <Nombre>

**Objetivo:** <Una frase>
**Capa:** system|subsystem/<nombre>
**Especificación de origen:** .sdd/drafts/{carpeta-iniciativa}/specification.md
**Skills necesarios para la implementación:** k-sistemas, k-code-quality, k-secure-coding, k-vistas (+ `k-guice` si el diseño incluye módulos Guice; + `k-scheduler` si incluye jobs programados)

## Ficheros a crear o modificar

| Fichero | Acción | Skill | Descripción |
|---------|--------|-------|-------------|
| `subsystem/foo/domains/Bar.xml` | Crear | k-sistemas (modelos.md) | Entidad Bar |
| `subsystem/foo/views/Main-Bar.xml` | Crear | k-vistas (forms.md, grids.md) | Vistas de Bar |
| `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml` | Modificar | k-vistas (menus.md) | Añadir menú del subsistema |
| ... | | | |

> **Nota para `/sdd-implementer`:** los XML de `domains/`, `views/` y `menus.xml` ya están materializados en la carpeta `design/`. **MUST NOT** modificarlos, reescribirlos ni regenerarlos: se **copian verbatim** a su ubicación final (`menus.xml` se fusiona en el `menus.xml` único del proyecto). El código Java es lo único que se implementa a partir de las firmas y comentarios del diseño.

Reglas de la columna `Acción`:

- Una fila `Crear` cuyo destino **ya exista** en el árbol real es un diseño **erróneo**: debe ser `Modificar` (y seguir §1.3).
- Para una **clase Java** con `Acción: Modificar`, el paso declara **solo las firmas nuevas o cambiadas** más la nota "el resto de la clase se conserva"; **MUST NOT** re-documentar los métodos preexistentes que no cambian.

## Pasos

### Paso N — <Título>
...

## Frontera de confianza — AllowProperties por acción
...

## Trazabilidad Origen spec → V/R/U → ubicación
...

## Tests
- **Tests unitarios** (JUnit + Mockito): descritos en `test-unit-desc.md` (lo materializa una fase posterior del pipeline).

## Reglas del spec descartadas
...

## Eliminaciones declaradas
<solo en iniciativas que modifican (§1.3): elemento preexistente eliminado + fichero + ID de spec que lo justifica; omitir la sección si no se elimina nada>

## Tests E2E supersedidos
<solo en iniciativas que modifican (§1.3): ruta de cada `.spec.ts` previo invalidado a propósito + ID de spec; omitir la sección si no hay ninguno>

## Notas y supuestos
<decisiones tomadas ante ambigüedades del spec, para que el juez y el verificador las vean>
```
