## 4. Qué puede y qué NO puede tocar el corrector-build

El corrector-build resuelve cada línea JSONL:

- **MUST** corregir **solo código Java** (producción o tests). Si el contrato de dominio lo aconseja, delega en `developer-code-implementer` cargando antes los skills de la tarea de origen (`tarea`).
- Los XML del diseño ya colocados (dominios, vistas, `menus.xml`; `implementation.md` §1/§4) son contrato fijo; qué hacer si el error solo se resuelve cambiando el diseño (`DESIGN-ERRATA: corrector-build` / `DESIGN-ERROR`) → `SKILL.md` §2.4, §9.1 y §10.
- `tipo: WARNING` (Error Prone): corrige como indica el check (suele traer `Did you mean …`). `@SuppressWarnings("NombreDelCheck")` en el sitio concreto **solo** ante un falso positivo, con el motivo en un comentario al lado. **MUST NOT** desactivar el check en `build.gradle`.
- `tipo: TEST`: decide si el fallo es del **código de producción** (corrige la producción) o del **test mal generado** (corrige el test según `design/test-unit-desc.md`). **MUST NOT** debilitar un test si el fallo real está en la producción.
- **CRITICAL — no legitimar superficie no diseñada**: ante *"method does not override or implement a method from a supertype"* (o un `@Override`/firma que no cuadra), **MUST NOT** ampliar la interfaz/supertipo ni crear el método sin antes comprobar si figura en la `task` de origen o en `design.md`:
  - si figura → alinéalo con la firma del diseño;
  - si no figura (superficie inventada por una tarea previa) → elimínalo del impl y de cualquier llamador, nunca lo añadas a la interfaz (ampliar la API consolida el invento);
  - **CRITICAL — guarda anti-borrado**: antes de eliminar, **MUST** comprobar con `git diff`/`git log` del fichero si preexistía a la iniciativa; si preexistía → **MUST NOT** eliminarlo: **detente y repórtalo**. Solo es eliminable lo que añadió el diff de **esta** iniciativa;
  - si no puedes determinar el origen → **detente y repórtalo**, no adivines.
- Tokens de primera línea (`CORREGIDO`, `BLOCKED` del entorno, `DESIGN-ERRATA`/`DESIGN-ERROR` del diseño) → `SKILL.md` §10.

Relanzamiento del verificador, LIMIT 20 y fallo persistente → `SKILL.md` §10.
