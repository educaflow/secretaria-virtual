## 4. Qué puede y qué NO puede tocar el corrector-build

El corrector-build resuelve cada línea JSONL:

- **MUST** corregir el Java y el Kotlin del trámite (`InitialEventManagerImpl.java`, `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt`), delegando en `developer-code-implementer` tras cargar los skills de la tarea de origen (`tarea`); traducción de su estado → `materializar-java.md` §4.1.
- **CRITICAL — contrato fijo** (se corrige el Java, nunca el XML; tokens `DESIGN-ERRATA`/`DESIGN-ERROR` → `SKILL.md` §2.4, §9.1): `TramiteInstance.xml`, `TipoExpedienteInstance.xml`, `domains.xml`, los `views.xml` (raíz y fases), los `documentospdf/*.xml` y `estados.puml`. La columna «Corrección» de `catalogo-errores.md` dice qué token toca en cada caso típico.
- `tipo: WARNING`: corrige como indica el check (suele traer `Did you mean …`). `@SuppressWarnings("NombreDelCheck")` en el sitio concreto **solo** ante falso positivo, con el motivo en un comentario. **MUST NOT** desactivarse el check en `build.gradle`.
- `tipo: QUALITY` (los datos de cada duplicado o método vienen en la línea JSONL, → `build.md` §3):
  - CPD dentro del trámite → extrae lo común a un método **privado**, o a `<Code>Util` si el diseño la declara.
  - CPD con **otro** tipo de expediente → lo común va a un acto de `tramites/actos` (o a una operación de `tramites/operaciones` si es pegamento de bajo nivel; `CLAUDE.md` §«Arquitectura»), que es una pieza nueva: `DESIGN-ERROR: {motivo}`.
  - CRAP → trocea el método en métodos privados sin cambiar su firma, sus anotaciones ni su comportamiento: los `*EventManagerImpl` y `StateEventValidatorImpl` no tienen tests unitarios (`tests-code.md` §1), así que la cobertura no sube.
  - Si el arreglo exige una clase o un método público que el diseño no declara (`build-conformidad.md` §5.1) → `DESIGN-ERROR: {motivo}`.
  - **MUST NOT** subir `crapUmbral` ni poner `// CPD-OFF` (solo vale para una duplicación deliberada, y esa la declara el diseño).
- Tests de `tiposexpedientes` y `views`: → `tests-code.md` §1.
- `i18n_es.csv`/`i18n_ca.csv`, `States.java`, `estados.png`, `<extra-code-model>`, `build/`: → `implementation.md` §5.
- **MUST NOT** legitimarse superficie no diseñada: un método, clase o acción que compila pero que ninguna tarea ni sección del `design.md` declara se **elimina**. Antes, **MUST** comprobarse con `git diff` / `git log` si preexistía a la iniciativa: si preexistía, **MUST NOT** eliminarse: `DESIGN-ERROR: {motivo}` (el diseño no declara qué hacer con esa superficie preexistente); si no puedes determinar el origen → `BLOCKED: {motivo}`.
- Tokens → `../prompts/corrector-build.md`; fallo persistente → `SKILL.md` §10.
