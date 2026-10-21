---
name: k-validaciones
description: Cómo se IMPLEMENTAN en código Java y XML las restricciones (`RES-`), validaciones (`VAL-`), reglas de negocio (`RN-`), reglas de UI (`RUI-`) y campos calculados (`CC-`) que la especificación (`/sdd-specification`) ya definió y clasificó. Cubre las capas (modelo XML del dominio, `validate*` del servicio, `fireActionRule_*`, vista cliente) y dónde vive cada regla. NO documenta cómo se especifican ni clasifican esas reglas — eso es trabajo de la spec.
---

# k-validaciones

Cómo se materializan en código y XML las reglas que la spec (`/sdd-specification`) ya definió y clasificó (`RES-`/`VAL-`/`RN-`/`RUI-`/`CC-`): en qué capa vive cada tipo y con qué mecanismo.
Lo cargan los skills `sdd-*` y `developer-*` al implementar.

- **MUST NOT** reabrir aquí qué es cada tipo, cómo se distinguen ni cómo se documentan: para eso, la spec y el `README.md` de la carpeta de plantillas con la que se escribió (la que declare su frontmatter `template:` — `sdd-specification/template-<nombre>/README.md`).
- Cada plantilla usa su propio subconjunto de prefijos: la de **expediente** no usa `RES-`.

---

## 1. Qué implementa cada categoría de la spec

| Categoría (spec) | Dónde se implementa | Detalle |
|---|---|---|
| **Restricción** `RES-` | Modelo XML del dominio; si no es declarable, `validate*` en **todas** las operaciones. | → [`restricciones.md`](restricciones.md) |
| **Validación** `VAL-` | `validateInsert`/`validateUpdate`/`validateRemove` del `*ServiceImpl` + cliente XML opcional (solo UX). | → [`validaciones.md`](validaciones.md) |
| **Regla de negocio** `RN-` | `fireActionRule_<Nombre>` en el `*ServiceImpl`, `Antes` o `Después` de `repository.save/remove`. | → [`reglas-negocio.md`](reglas-negocio.md) §1 |
| **Regla de UI** `RUI-` | `showIf`/`hideIf`/`readonlyIf`/`requiredIf`, `<action-attrs>`, `<action-record>` en la vista. | → [`reglas-ui.md`](reglas-ui.md) |
| **Campo calculado** `CC-` | `momento: escritura` → `fireActionRule_*` `Antes`; `momento: lectura` → campo derivado en el modelo XML. | → [`reglas-negocio.md`](reglas-negocio.md) §2 |

Patrones XML cliente listos para copiar: [`examples/ejemplos-validaciones.md`](examples/ejemplos-validaciones.md) (P1–P17).

---

## 2. Origen del valor de cada campo: cliente vs servidor

Ortogonal al tipo de regla; la spec lo declara vía `AllowProperties`:

- **cliente**: lo aporta el usuario (aparece en la línea `AllowProperties` de la acción) — es validable con una `VAL-`.
- **servidor**: no aparece en `AllowProperties`; lo asigna una `RN-` `Antes` incondicionalmente → `reglas-negocio.md` §2 y `[[k-secure-coding]]` §3.

---

## 3. Coexistencia de validaciones y reglas en una misma operación

`VAL-` y `RN-` coexisten en el mismo `insert`/`update`/`remove` del `*ServiceImpl`, en este orden:

```java
@Override
public T insert(T entidad) {
    validateInsert(entidad).ifPresent(BusinessMessages::throwIfInvalid);   // VAL- (primera línea)
    fireActionRule_X_Antes(entidad);     // RN- que escriben sobre el mismo registro
    entidad = repository.save(entidad);  // persiste (NUNCA super.insert)
    fireActionRule_Y_Despues(entidad);   // RN- con efectos colaterales (correos, PDFs, otros registros)
    return entidad;
}
```

- Salvaguarda de `DefaultModelService` y `validateXxx(...)` como primera línea al sobrescribir → `validaciones.md` §2.
- `Antes`/`Después`, `repository.save` (nunca `super.*`) y qué lleva el prefijo `fireActionRule_` → `reglas-negocio.md` §1.0 y §1.2.

---

## 4. Dónde está cada cosa

- [`restricciones.md`](restricciones.md) — `RES-`: declarativas en el modelo XML; no declarables en `validate*`.
- [`validaciones.md`](validaciones.md) — `VAL-`: capa servidor (`validate*`), salvaguarda de `DefaultModelService`, patrón `action-group` Local → Remote → save, acciones globales `remote-validation*`, capa cliente.
- [`reglas-negocio.md`](reglas-negocio.md) — `RN-` y `CC-`: métodos `fireActionRule_*`, momento `Antes`/`Después`.
- [`reglas-ui.md`](reglas-ui.md) — `RUI-`: mecanismos de vista (`*If`, `<action-attrs>`, `<action-record>`).
- [`examples/ejemplos-validaciones.md`](examples/ejemplos-validaciones.md) — 17 patrones XML cliente (P1–P17).
