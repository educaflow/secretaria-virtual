# Contrato de generación de código de tests

Lo leen el **descomponedor** (README §2.1, crea las tareas de test) y el **implementador** (README §2.2, las materializa).
Convierte las descripciones de tests de `design/` en código real en `src/test/...`:

- `design/test-unit-desc.md` → tests unitarios (JUnit 5 + Mockito).
  Los compila y ejecuta `./gradlew clean build` (`build.md`); si fallan, los arregla el bucle de build.
- Los tests **E2E** (`test-e2e-desc.md`) **NO** se generan aquí: los ejecuta `/sdd-debug-with-test-e2e-desc`.
- Sin `test-unit-desc.md` en el diseño (no hay clases Java) → **ninguna** tarea de test, sin error.

---

## 1. Ubicación y skills

- Salida: `src/test/java/com/educaflow/<paquete-de-la-clase>/<Clase>Test.java`; el paquete del test **MUST** ser el de la clase que prueba.
- Skills de la tarea: `k-code-quality` y los de dominio de la clase bajo test (p.ej. `k-sistemas`).

---

## 2. Tareas de test que crea el descomponedor

Orden: → `decomposition.md` §2 (tests al final).

1. Una tarea por clase de producción que `test-unit-desc.md` describe (o agrupada con su clase, criterio de acoplamiento de `decomposition.md` §2).
   Cada tarea referencia la **sección concreta** de `test-unit-desc.md` de esa clase.
2. **MUST** añadir a la tarea los skills de §1.

Plantilla del `<texto del prompt>` de una tarea de test → `plantilla-tarea-test.md` (cárgalo cuando, como descomponedor, escribas una tarea de test).

---

## 3. Materialización (implementador)

Una tarea de test es código Java → `materializar-java.md` (cargar los skills de la tarea con `Skill` y delegar en `developer-code-implementer` con el texto verbatim).
`test-unit-desc.md` es el contrato del **qué**; `developer-code-implementer` escribe el **cómo**.

- **MUST NOT** modificar el código de producción para que un test pase: si no cuadra, es un fallo previo → `BLOCKED`.
- **MUST NOT** adaptar un test a una superficie que diverge de la descripción (nombre/firma distintos, o clases/métodos públicos no listados) → `BLOCKED`; adaptarlo enmascara una desviación del implementador.
- **MUST NOT** convertir en tests las reglas `U-` (UI/cliente): se verifican como E2E en `test-e2e-desc.md`.
