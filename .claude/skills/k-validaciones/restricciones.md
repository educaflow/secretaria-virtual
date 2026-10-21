# Restricciones (`RES-`)

Una restricción (`RES-`) es un invariante de la entidad: una condición que debe cumplirse en **toda** operación, no en una acción concreta.
Por eso su hogar natural es el **modelo XML del dominio**.

---

## 1. Capa principal: el modelo XML del dominio

La mayoría de `RES-` se implementan de forma **declarativa** con un atributo del dominio Axelor: `required="true"` (o `nullable="false"`), `unique="true"`, `<unique-constraint columns="A,B"/>`, `min`/`max` (valor numérico en `<integer>`/`<decimal>`/`<long>`, longitud en `<string>`), `precision`/`scale` (`<decimal>`).
**REQUIRED** — la sintaxis exacta de cada atributo está en [`../k-sistemas/references/models.md`](../k-sistemas/references/models.md); **MUST NOT** duplicar aquí la sintaxis del dominio.

- **MUST NOT** repetir en la vista un `required`/`min`/`max` que ya declara el dominio.
- Cuando un atributo del modelo cubre la restricción, **no hace falta replicarla** en `validate*`; replícala en servidor solo si quieres un mensaje personalizado en lugar del genérico de JPA.

---

## 2. Capa de respaldo: `validate*` para restricciones no declarables

Las restricciones que no se pueden expresar con un atributo del modelo (comparaciones cruzadas entre campos, unicidad de ámbito, cardinalidad de hijos) se implementan en `validate*` del `*ServiceImpl` y, por ser restricciones, se comprueban en **todas** las operaciones aplicables (una `VAL-` se ancla a **una** acción):

- Una restricción de estado del registro → `validateInsert` **y** `validateUpdate`.
- Una restricción que también deba protegerse al borrar → además `validateRemove`.

La mecánica de `validate*` (firma, `BusinessMessages`, salvaguarda de `DefaultModelService`): ver [`validaciones.md`](validaciones.md) §2.
