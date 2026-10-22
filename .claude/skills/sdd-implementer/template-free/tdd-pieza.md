## 3. Regla TDD — la tarea de pieza se cierra con su test en verde

Si la tarea es de **pieza** y su `<texto del prompt>` nombra la **tarea de test** que la precede, tras `developer-code-implementer` **MUST**:

1. Ejecutar **solo** ese test (patrón por FQN; `agent_docs/deploy.md`):
   ```bash
   ./gradlew test --tests '<FQN de la clase de test>'
   ```
   **MUST NOT** usar `clean build` (es del verificador-build) ni arrancar la app.
2. Pasa → `DONE`.
3. Falla por la **producción** → volver al paso 2 de `implementation.md` §2 con el fallo concreto, **LIMIT 3 intentos**; si sigue en rojo → `STOP-LIMIT: 3 intentos — {tarea}: el test <Clase>Test sigue en rojo: {fallo}`.
4. Falla porque el **test no cuadra con el diseño** (firma o mensaje que el diseño no declara) → **MUST NOT** adaptar el test ni la pieza (→ `tests-code.md` §3): `DESIGN-ERRATA` si es errata pequeña, si no `DESIGN-ERROR` explicando la divergencia.
5. No compila porque falta **otra** pieza de una tarea posterior (dependencia cruzada) → anotarlo en el resumen y `DONE`; lo cierra el verificador-build.

- ✅ CORRECTO: `DONE: task_04.md` — «`AvisoGlobalServiceTest` 6/6 en verde».
- ❌ INCORRECTO: `DONE` sin haber ejecutado el test.
- ❌ INCORRECTO: cambiar el mensaje del test para que coincida con el de la pieza (el mensaje lo fija la spec).
