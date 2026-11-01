## 4. Tareas de `.java` y `.kt` — rellenar sobre el esqueleto

**CRITICAL — el implementador MUST NOT escribir el código Java/Kotlin directamente**: se delega en `developer-code-implementer`.

**REQUIRED**, en este orden:

1. Lee `## Skills a usar` de la tarea y **carga cada skill con la herramienta `Skill`**; **MUST NOT** empezar sin haberlos cargado.
2. Si el fichero es de los que genera `CreateFilesTask` (`InitialEventManagerImpl.java`, `PhaseEventManagerImpl.java`, `StateEventValidatorImpl.kt`), comprueba que el esqueleto existe en la ruta destino; si no, `BLOCKED`.
3. **Invoca `developer-code-implementer`** con el `<texto del prompt>` de la tarea **verbatim** (ya incluye §8 del `design.md` para el `InitialEventManagerImpl`, o `### Fase <FASE>` de §9 y §10 para una fase).

Inclúyele además estas notas:

- **Se rellena SOBRE el esqueleto**: paquete, nombre de la clase, supertipo y ubicación **MUST NOT** cambiarse (carpeta de fase en minúsculas → `tests-existentes.md` §2.1 H1).
- **`domains.xml` y `views.xml` son contrato fijo**: los campos del Java **MUST** coincidir con los del dominio y los `trigger<Evento>` con los `name` de los botones; **MUST NOT** editarlos para que cuadre el código.
- **La especificación del diseño es contrato fijo y su ORDEN es normativo**: las acciones de un `trigger*` en el orden de su lista numerada; los argumentos literales del DSL del validador, tal cual.
- **Superficie cerrada (CRITICAL)**: **MUST** implementarse **exactamente** los métodos que lista la especificación, ni uno más ni uno menos.
  Forma y cardinalidad de `trigger<Evento>`, `onEnter<Estado>`, `getForState<Estado>InEvent<Evento>` y del único `triggerInitialEvent` → `tests-existentes.md` §2.
  - **MUST NOT** crearse métodos, clases, campos, enums, constantes ni acciones no listados; si «haría falta» algo → `DESIGN-ERROR: {tarea} — superficie insuficiente: {qué falta y por qué}` (ampliarla lo decide `/sdd-designer`).
  - **MUST NOT** clonarse el patrón de otro trámite → `README.md` §4.1.
  - **MUST NOT** factorizarse ningún `trigger*` / `onEnter*` / `getForState*InEvent*` en una superclase compartida entre fases o versiones (el dispatcher no cuenta los métodos heredados); la lógica común se declara en cada fase delegando en un helper o servicio.
- `import` de `States` de la propia versión → `tests-existentes.md` §2.2 R1.
- **MUST NOT** usarse `System.out`: logger slf4j.
- Los errores de negocio se lanzan como `BusinessException`.
- **Comentarios**: **MUST** aplicarse `k-code-quality-estilo/comentarios.md` (sin comentarios salvo el *por qué*; los separadores de bloque se conservan).
- Parar y reportar ante cualquier bloqueo, sin adivinar → `../prompts/implementador.md`.

### 4.1 Traducir el estado de `developer-code-implementer`

La primera línea de su resultado se traduce a tu token (lista → `../prompts/implementador.md`, `../prompts/corrector-build.md`):

| Estado del delegado | Tu token |
|---|---|
| `DONE: <n> pasos implementados` | Sigue: implementador `DONE` cuando la tarea quede completa; corrector-build `CORREGIDO`. |
| `ERROR: falta el plan`, `BLOCKED: rama protegida <rama>`, `BLOCKED: paso <n> — <qué necesita>` | Según el motivo: del diseño → `DESIGN-ERRATA` si es errata pequeña, si no `DESIGN-ERROR`; del entorno → `BLOCKED`. |
| `STOP-LIMIT: 3 reintentos del paso <n> — <historial>` | `STOP-LIMIT`. |
