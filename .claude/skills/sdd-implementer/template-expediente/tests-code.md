# Contrato de generación de código de tests

Lo leen el **descomponedor** (`README.md` §3.1), el **implementador** (`README.md` §3.2) y el **corrector-build** (§1, `README.md` §3.4).

---

## 1. CRITICAL — este artefacto no genera tests propios, salvo la excepción de §4

La conformidad la dan los tests genéricos **ya existentes** de `src/test/java/com/educaflow/tiposexpedientes/`, que recorren **todos** los tipos del árbol: un tipo nuevo queda cubierto sin registrar nada.

- **MUST NOT** generarse ningún test para este artefacto, en ninguna ubicación, ni crearse **ninguna tarea de tests** ni escribirse **ningún** fichero bajo `src/test/...`, **salvo la excepción de §4**.
- **MUST NOT** editarse, ampliarse, debilitarse, exonerarse ni excluirse ningún test existente: si uno falla, **el fallo está en el trámite generado**.
- Ni `agent_docs/*-rules.md`, ni skill generador, ni regeneración con `/developer-create-arch-tests`/`/developer-create-view-tests` → `CLAUDE.md` §"Tipos de expediente"; exclusión de las vistas del tipo de `view-rules.md`/`k-vistas` → `implementation.md` §"5. Prohibiciones duras".
- **MUST NOT** proponerse tests unitarios de `PhaseEventManagerImpl`, `StateEventValidatorImpl` ni `InitialEventManagerImpl`: su verificación es el build más el recorrido en runtime.

Sin tareas de test es el caso normal, **no un error ni una omisión**; la excepción de §4 **MUST** cumplir sus condiciones.

---

## 2. Qué exigen los tests ya existentes

→ `tests-existentes.md` (cárgalo cuando, como implementador, escribas una tarea de código o XML, o, como corrector-build, leas un fallo de test).

---

## 3. `design/test-e2e-desc.md` — se propaga VERBATIM

- Copia literal del descomponedor y contrato fijo hacia abajo → `decomposition.md` §"5. Escribir el índice `tasks.md` y propagar `test-e2e-desc.md`".
- **NO se ejecuta aquí**: lo ejecuta `/sdd-debug-with-test-e2e-desc`; este artefacto no arranca la aplicación.

---

## 4. `design/test-unit-desc.md` — normalmente no hay nada que implementar

Aquí es una **declaración de cobertura** de los tests existentes (`tests-existentes.md`), sin tests nuevos.

- Si declara que el tipo **no lleva tests unitarios de clases**: **MUST NOT** crearse tarea ni fichero (no es error ni omisión).
- **Única excepción a §1.** Si describe el test de una pieza de **lógica de negocio pura y aislable** que **no** vive en el `PhaseEventManagerImpl`, el `StateEventValidatorImpl` ni el `InitialEventManagerImpl`: se crea una tarea de test para esa clase, en el **mismo paquete** de la clase bajo `src/test/java/...`, con `k-code-quality` entre sus skills, materializada delegando en `developer-code-implementer` con el texto de la tarea verbatim.
- **MUST NOT** convertirse en tests las reglas de UI: se verifican como E2E en `test-e2e-desc.md`.
