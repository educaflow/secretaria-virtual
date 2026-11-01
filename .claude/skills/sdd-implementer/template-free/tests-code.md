# Contrato de generación de código de tests (TDD, fase red)

Lo leen el **descomponedor** y el **implementador** (quién lee qué → `README.md`).
Convierte `design/test-unit-desc.md` en código real de tests JUnit 5 + Mockito en `src/test/java/...`, **antes** de que exista la pieza de producción.

**CRITICAL — TDD de verdad:** el test se escribe contra las firmas de «Piezas» del `design.md`, no contra código existente; que no compile o falle es lo esperado (fase **red**).
Orden test → pieza → `decomposition.md` §2.

> Sin `test-unit-desc.md` no se crea ninguna tarea de test (sin error): el diseño lo justificó en su «Estrategia de verificación».

---

## 1. Ubicación y skills

| Tipo | Descripción de entrada | Código de salida | Skills de la tarea |
|---|---|---|---|
| Tests unitarios | `design/test-unit-desc.md`, sección `## Clase: <FQN>` | `src/test/java/com/educaflow/<paquete-de-la-clase>/<Clase>Test.java` (el `Fichero de test` que declara la sección) | `k-code-quality` (sobre todo `k-code-quality-tests`) y los skills de dominio de la pieza |

El paquete del test **MUST** reflejar el de la clase que prueba.

---

## 2. Tareas de test que crea el descomponedor

**Una tarea por `## Clase:`** de `test-unit-desc.md`; su posición → `decomposition.md` §2.

Plantilla del `<texto del prompt>` de una tarea de test → `plantilla-tarea-test.md` (cárgalo cuando, como descomponedor, escribas una tarea de test); su marca `(TDD red)` → `decomposition.md` §6.

---

## 3. Materialización (implementador)

1. Una tarea de test es código Java → `implementation.md` §2.
2. Al terminar, **MUST** comprobar que el test compila sintácticamente en lo que depende de sí mismo (imports de JUnit/Mockito, estructura), aceptando que falle o no compile por la ausencia de la clase bajo test; **MUST NOT** crear la clase de producción «para que compile»: eso es la tarea siguiente.
3. No ejecutes `./gradlew test`.
4. Devuelve `DONE` con el resumen «fase red: N tests escritos contra las firmas del diseño; la clase <FQN> la crea `task_MM.md`».

- **MUST NOT** adaptar el test a una superficie distinta de la del diseño.
- **MUST NOT** convertir en tests unitarios lo que la «Estrategia de verificación» del diseño asignó solo a E2E.
