## 4. Qué puede y qué NO puede tocar el corrector-build

El corrector-build resuelve cada línea JSONL:

- **MUST** corregir **solo código Java** (producción o tests). Delega en `developer-code-implementer` cargando antes los skills de la tarea de origen (`tarea`); traducción de su estado → `materializar-java.md` §2.2.
- Los XML del diseño ya colocados (dominios, vistas, `menus.xml`; `implementation.md` §1/§4) son contrato fijo; qué hacer si el error solo se resuelve cambiando el diseño (`DESIGN-ERRATA: corrector-build` / `DESIGN-ERROR`) → `SKILL.md` §2.4, §9.1 y §10.
- `tipo: WARNING` (Error Prone): corrige como indica el check. `@SuppressWarnings("NombreDelCheck")` en el sitio concreto **solo** ante un falso positivo, con el motivo en un comentario al lado. **MUST NOT** desactivar el check en `build.gradle`.
- `tipo: QUALITY` (los datos de cada duplicado o método vienen en la línea JSONL, → `build.md` §3):
  - CPD → extrae lo común a un método **privado** de una de las clases implicadas o de una clase que el diseño ya declare.
  - CRAP → añade los casos que `design/test-unit-desc.md` describa para ese método, o trocea el método en métodos privados sin cambiar su firma ni su comportamiento.
  - Si el arreglo exige una pieza que el diseño no declara (una clase o un método público nuevos, que `build-conformidad.md` reportaría) → `DESIGN-ERROR: {motivo}`.
  - **MUST NOT** subir `crapUmbral` ni poner `// CPD-OFF` (solo vale para una duplicación deliberada, y esa la declara el diseño).
- `tipo: TEST`: decide si el fallo es del **código de producción** (corrige la producción) o del **test mal generado** (corrige el test según `design/test-unit-desc.md`). **MUST NOT** debilitar un test si el fallo real está en la producción.
- **CRITICAL — no legitimar superficie no diseñada**: ante *"method does not override or implement a method from a supertype"* (o un `@Override`/firma que no cuadra), **MUST NOT** ampliar la interfaz/supertipo ni crear el método sin antes comprobar si figura en la `task` de origen o en `design.md`:
  - si figura → alinéalo con la firma del diseño;
  - si no figura (superficie inventada por una tarea previa) → elimínalo del impl y de cualquier llamador, nunca lo añadas a la interfaz (ampliar la API consolida el invento);
  - **CRITICAL — guarda anti-borrado**: antes de eliminar, **MUST** comprobar con `git diff`/`git log` del fichero si preexistía a la iniciativa; si preexistía → **MUST NOT** eliminarlo: `DESIGN-ERROR: {motivo}` (el diseño no declara qué hacer con esa superficie preexistente). Solo es eliminable lo que añadió el diff de **esta** iniciativa;
  - si no puedes determinar el origen → `BLOCKED: {motivo}`, no adivines.
- Tokens de primera línea (`CORREGIDO`, `BLOCKED` del entorno, `STOP-LIMIT`, `DESIGN-ERRATA`/`DESIGN-ERROR` del diseño) → `../prompts/corrector-build.md`.

Relanzamiento del verificador, LIMIT 20 y fallo persistente → `SKILL.md` §10.
