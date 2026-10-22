# Plantilla del `<texto del prompt>` de una tarea de test unitario

Rellena el `<texto del prompt>` de `decomposition.md` §4:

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
  decide quién falla comparando los dos con las firmas del `design.md`:
    - el **código** no cumple el diseño (la descripción sí) → fallo de una tarea previa: corrige el código de
      producción para que cumpla el diseño y escribe el test; anótalo en tu resumen;
    - la **descripción** no cumple el diseño, o el diseño se contradice → `DESIGN-ERROR: <divergencia>`
      (`DESIGN-ERRATA` si es una errata pequeña).
  Es divergencia si:
    - una clase/método que la descripción cita **no existe** en el código, o
    - el código expone una **firma o nombre distinto** del que la descripción cita (p.ej. la descripción dice
      `insert(X)` y el código tiene `guardarX(X, Long)`), o
    - el código expone **clases/métodos públicos que la descripción no lista** (superficie de más). En una clase
      que el diseño **modifica** (fila `Acción: Modificar` — ya existía antes de la iniciativa), este criterio se
      acota a la superficie **nueva/cambiada**: los métodos públicos **preexistentes** de la clase NO son motivo
      de divergencia (puedes leer el fichero real, o su `git diff`, para distinguirlos).
  **MUST NOT** "adaptar" los tests al código divergente (ni reinterpretar a qué método apuntan): o se corrige el
  código, o la divergencia la resuelve `/sdd-designer`.
```
