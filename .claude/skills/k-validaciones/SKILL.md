---
name: k-validaciones
description: Cómo se IMPLEMENTAN en código Java y XML las restricciones (`RES-`), validaciones (`VAL-`), reglas de negocio (`RN-`), reglas de UI (`RUI-`) y campos calculados (`CC-`) que la especificación (`/sdd-specification`) ya definió y clasificó. Cubre las capas (modelo XML del dominio, `validate*` del servicio, `fireActionRule_*`, vista cliente) y dónde vive cada regla. NO documenta cómo se especifican ni clasifican esas reglas — eso es trabajo de la spec. Úsalo cuando implementes o revises una `RES-`/`VAL-`/`RN-`/`RUI-`/`CC-` de una spec, al escribir un `validate*`, un `fireActionRule_*` o una validación cliente (`<action-condition>`/`<action-validate>`), o al decidir en qué capa va una validación o un campo calculado.
---

# k-validaciones

Cómo se materializan en código y XML las reglas que la spec (`/sdd-specification`) ya definió y clasificó (`RES-`/`VAL-`/`RN-`/`RUI-`/`CC-`): en qué capa vive cada tipo y con qué mecanismo.
Lo cargan los skills `sdd-*` y `developer-*` al implementar.

- **MUST NOT** reabrir aquí qué es cada tipo, cómo se distinguen ni cómo se documentan: para eso, la spec y el `README.md` de la carpeta de plantillas con la que se escribió (la que declare su frontmatter `template:` — `sdd-specification/template-<nombre>/README.md`).
- Cada plantilla usa su propio subconjunto de prefijos: la de **expediente** no usa `RES-`.
- Las `VAL-`/`RN-`/`CC-` de un expediente las implementa `k-tipo-expediente`.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| [`restricciones.md`](restricciones.md) | `RES-`: declarativas en el modelo XML; no declarables en `validate*` | Al implementar una `RES-` |
| [`validaciones.md`](validaciones.md) | `VAL-`: capa servidor (`validate*`), salvaguarda de `DefaultModelService`, `action-group` Local → Remote → save, acciones globales `remote-validation*`, capa cliente, mensajes | Al implementar una `VAL-` o una validación cliente |
| [`reglas-negocio.md`](reglas-negocio.md) | `RN-` y `CC-`: métodos `fireActionRule_*`, `Antes`/`Después` de la persistencia, campos derivados | Al implementar una `RN-` o un `CC-` |
| [`reglas-ui.md`](reglas-ui.md) | `RUI-`: mecanismos de vista (`*If`, `<action-attrs>`, `<action-record>`) | Al implementar una `RUI-` |
| [`examples/ejemplos-validaciones.md`](examples/ejemplos-validaciones.md) | Catálogo de patrones XML cliente (P1, P2…) para copiar y adaptar | Al escribir el XML de una validación cliente, tras elegir el patrón en `validaciones.md` §3 |

---

## 1. Qué implementa cada categoría de la spec

| Categoría (spec) | Dónde se implementa | Detalle |
|---|---|---|
| **Restricción** `RES-` | Modelo XML del dominio; si no es declarable, `validate*` en **todas** las operaciones aplicables. | → [`restricciones.md`](restricciones.md) |
| **Validación** `VAL-` | `validateInsert`/`validateUpdate`/`validateRemove` del `*ServiceImpl` + cliente XML opcional (solo UX), salvo en el form modal de un detalle. | → [`validaciones.md`](validaciones.md) |
| **Regla de negocio** `RN-` | `fireActionRule_<Nombre>` en el `*ServiceImpl`, `Antes` o `Después` de `repository.save/remove`. | → [`reglas-negocio.md`](reglas-negocio.md) §1 |
| **Regla de UI** `RUI-` | `showIf`/`hideIf`/`readonlyIf`/`requiredIf`, `<action-attrs>`, `<action-record>` en la vista. | → [`reglas-ui.md`](reglas-ui.md) |
| **Campo calculado** `CC-` | `momento: escritura` → `fireActionRule_*` `Antes`; `momento: lectura` → campo derivado en el modelo XML. | → [`reglas-negocio.md`](reglas-negocio.md) §2 |

---

## 2. Origen del valor de cada campo: cliente vs servidor

Ortogonal al tipo de regla; la spec lo declara vía `AllowProperties`:

- **cliente**: lo aporta el usuario (aparece en la línea `AllowProperties` de la acción) — es validable con una `VAL-`.
- **servidor**: no aparece en `AllowProperties`; el servidor lo asigna incondicionalmente en el cuerpo de la acción, o en un `fireActionRule_*` `Antes` si es un `CC-` de escritura → `reglas-negocio.md` §2.1 y `k-secure-coding` §3.3.

---

## 3. Coexistencia de validaciones y reglas en una misma operación

`VAL-` y `RN-` coexisten en el mismo `insert`/`update`/`remove` del `*ServiceImpl`: orden y ejemplo → `reglas-negocio.md` §1.2.
