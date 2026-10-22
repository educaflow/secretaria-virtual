# Tests E2E supersedidos (`design-contract.md` §15.3)

Las §N citadas sin fichero son de `design-contract.md`, salvo las de los apartados que este fichero contiene.

**CRITICAL — solo aplica a una iniciativa de MODIFICACIÓN de una versión existente** (la fila «Modificación de» de «Identidad del trámite y del tipo»): una versión nueva tiene su propia carpeta de tests y no invalida los de la anterior.

Si la modificación **in situ** deja sin pasar un `.spec.ts` persistido **de esa misma versión** aunque el código sea correcto, el `design.md` **MUST** llevar, dentro de `## 13. Tests`, una subsección `### Tests E2E supersedidos` con **una línea por test invalidado**, cada una con:

- La **ruta** del `.spec.ts`, bajo la carpeta de tests **espejo de la versión que se modifica** (`src/test/e2e/tramites/…/<vN>/`).
- El **identificador de la especificación** (`ESC-NNN`, `VAL-<FASE>-<ESTADO>-<ACCION>-NNN`, `RUI-<FASE>-<ESTADO>-<PERFIL>-NNN`…) del delta que lo invalida.
- Una frase con **qué** del test dejó de ser cierto.

Reglas:

- La subsección existe **si y solo si** hay al menos un test invalidado; **MUST NOT** escribirse vacía ni en una iniciativa que no sea de modificación.
- **MUST NOT** listarse un test que el delta **no** invalida: retirarlo ocultaría una regresión real. Ante la duda, **no** se lista.
- **MUST NOT** listarse un test de otra versión ni de otro trámite.
- El diseñador puede leer (nunca escribir) los `.desc.md` y `.spec.ts` de esa carpeta espejo → `tests-e2e.md` §2.1.

`/sdd-create-tests-e2e` lee esta subsección en su **puerta de regresión**: lo que no esté aquí y salga rojo **para** el pipeline.

> **Ejemplo** (ilustrativo, NO normativo):
>
> ```markdown
> ### Tests E2E supersedidos
>
> - `src/test/e2e/tramites/mi_tramite/v1/t-004-rechazo-sin-motivo.spec.ts` — invalidado por `VAL-REVISION-PENDIENTE_REVISION-RECHAZAR-002`: el motivo del rechazo pasa a ser obligatorio, así que el test ya no puede rechazar sin motivo.
> ```
