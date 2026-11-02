## 4. Qué puede y qué NO puede tocar el corrector-build

- **MUST** corregir solo código Java/Kotlin (producción o tests) y los recursos/configuración que una tarea creó (p. ej. una propiedad mal escrita).
  El Java lo delega en `developer-code-implementer` cargando antes los skills de la `tarea` de origen; traducción de su estado → `implementation.md` §2.2.
- XML del diseño como contrato fijo (`DESIGN-ERRATA`/`DESIGN-ERROR`) y tokens de respuesta (`CORREGIDO`, `BLOCKED`…) → `../prompts/corrector-build.md`; bucle → `SKILL.md` §10.
- **`tipo: TEST`** (unitario): decide si el fallo es de la **producción** (corrígela: es la fase green que quedó a medias) o de un **test mal generado** respecto a `design/test-unit-desc.md` (corrige el test para que refleje la descripción).
  **MUST NOT** debilitar un test si el fallo real está en la producción, ni cambiar un mensaje esperado que coincide con la spec.
- **`tipo: ARCH`**: se corrige **respetando la regla**, nunca editando el test de arquitectura/vistas ni añadiendo excepciones a `architecture-rules.md`/`view-rules.md`.
  Si la única forma es cambiar la ubicación que fijó el diseño → `DESIGN-ERROR`.
- **`tipo: QUALITY`**:
  - CPD → extraer el código común (un acto de `tramites/actos` si lo comparten trámites —o una operación de `tramites/operaciones` si es pegamento de bajo nivel—, `base` si es transversal, nunca el motor); `// CPD-OFF` solo para duplicación **deliberada** y justificada.
  - CRAP → añadir los tests que `test-unit-desc.md` ya describe o trocear el método; **MUST NOT** subir `crapUmbral`.
- **`tipo: WARNING`**: corregir como indica el check; `@SuppressWarnings` solo ante falso positivo con comentario; **MUST NOT** desactivar checks en `build.gradle`.
- **CRITICAL — no legitimar superficie no diseñada**: ante «method does not override…» o firma que no cuadra, comprueba el origen en la `task` y en `design.md`; si figura → alinéalo con el diseño; si **no** figura → **elimínalo** (y sus llamadores) en vez de ampliar la interfaz.
  **Guarda anti-borrado**: con `git diff`/`git log`, si el miembro **preexistía** a la iniciativa **MUST NOT** eliminarlo: `DESIGN-ERROR: {motivo}` (el diseño no declara qué hacer con esa superficie preexistente); origen indeterminable → `BLOCKED: {motivo}`.
