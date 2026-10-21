# Contrato de generación de código de tests

Lo leen el **descomponedor** (README §2.1, crea las tareas de test) y el **implementador** (README §2.2, las materializa).
Convierte las descripciones de tests de `design/` en código real en `src/test/...`:

- `design/test-unit-desc.md` → tests unitarios (JUnit 5 + Mockito).
  Los compila y ejecuta `./gradlew clean build` (`build.md`); si fallan, los arregla el bucle de build.
- Los tests **E2E** (`test-e2e-desc.md`) **NO** se generan aquí: los ejecuta `/sdd-debug-with-test-e2e-desc`.
- Sin `test-unit-desc.md` en el diseño (no hay clases Java) → **ninguna** tarea de test, sin error.

---

## 1. Ubicación y skills

| Tipo | Descripción de entrada | Código de salida | Skills de la tarea |
|---|---|---|---|
| Tests unitarios | `design/test-unit-desc.md` | `src/test/java/com/educaflow/<paquete-de-la-clase>/<Clase>Test.java` | `k-code-quality` (y los skills de dominio de la clase bajo test, p.ej. `k-sistemas`) |

El paquete del test **MUST** ser el de la clase que prueba (mismo paquete bajo `src/test/...`).

---

## 2. Tareas de test que crea el descomponedor

En el orden de §2 de `decomposition.md` (tests al final):

1. **Tests unitarios** — una tarea por clase de producción que `test-unit-desc.md` describe (o agrupada con su clase, criterio de acoplamiento de `decomposition.md` §2).
   Cada tarea referencia la **sección concreta** de `test-unit-desc.md` de esa clase.
2. **MUST** añadir a la tarea los skills de §1.

Plantilla del `<texto del prompt>` (rellena la de `decomposition.md` §4):

```
Genera el código de los tests unitarios descritos en `design/test-unit-desc.md`
para la clase <FQN>.

- La descripción es el contrato: implementa EXACTAMENTE los tests que describe (nombre, propósito, mocks,
  acción, aserción/mensaje esperado, y la regla V/R/CC que verifica). **MUST NOT** inventar tests
  que la descripción no liste ni omitir ninguno.
- Ubicación de salida: `src/test/java/com/educaflow/<paquete>/<...>Test.java`.
- Stack: JUnit 5/Jupiter + Mockito.
- Las clases de producción y los XML ya están en el árbol (las tareas previas las materializaron): los tests
  se escriben CONTRA ellas. La descripción y el código **MUST** cuadrar en AMBOS sentidos; si NO cuadran,
  **detente y reporta** (BLOCKED) en vez de adaptar el test. Reporta BLOCKED si:
    - una clase/método que la descripción cita **no existe** en el código, o
    - el código expone una **firma o nombre distinto** del que la descripción cita (p.ej. la descripción dice
      `insert(X)` y el código tiene `guardarX(X, Long)`), o
    - el código expone **clases/métodos públicos que la descripción no lista** (superficie de más). En una clase
      que el diseño **modifica** (fila `Acción: Modificar` — ya existía antes de la iniciativa), este criterio se
      acota a la superficie **nueva/cambiada**: los métodos públicos **preexistentes** de la clase NO son motivo
      de BLOCKED (puedes leer el fichero real, o su `git diff`, para distinguirlos).
  **MUST NOT** "adaptar" los tests al código divergente (ni reinterpretar a qué método apuntan): esa divergencia
  es un fallo previo del implementador que decide el motor/usuario, no algo que el generador de tests deba tapar.
```

---

## 3. Materialización (implementador)

Una tarea de test es código Java → `implementation.md` §2 (cargar los skills de la tarea con `Skill` y delegar en `developer-code-implementer` con el texto verbatim).
`test-unit-desc.md` es el contrato del **qué**; `developer-code-implementer` escribe el **cómo**.

- **MUST NOT** modificar el código de producción para que un test pase: si no cuadra, es un fallo previo → `BLOCKED`.
- **MUST NOT** adaptar un test a una superficie que diverge de la descripción (nombre/firma distintos, o clases/métodos públicos no listados) → `BLOCKED`; adaptarlo enmascara una desviación del implementador.
- **MUST NOT** convertir en tests las reglas `U-` (UI/cliente): se verifican como E2E en `test-e2e-desc.md`.
