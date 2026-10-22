# Sanación: arreglar un `.spec.ts` que falla

Lo lee el **sanador** (§2.3 del `README.md`). Tarea: dado un `.spec.ts` que falla al ejecutarse, **arreglar el `.spec.ts`** (o el helper `_support/auth.ts`) para que pase, sin tocar el código Java.

Reglas comunes a los tres roles (cargar `/k-playwright`, no tocar Java ni `.sdd/`, no debilitar aserciones, `browser_close`) → `README.md` §"2. Roles".

---

## 1. Premisa de origen del fallo

La descripción ya pasó al depurarse con `/sdd-debug-with-test-e2e-desc`: el comportamiento esperado es **correcto**. Ante un fallo, distingue el **origen**:

1. **Fallo del `.spec.ts`** (lo habitual) → **sanable**. Causas típicas:
   - **No idempotente** (causa #1 de RED al reejecutar): nombres fijos que ya existen de runs previos, recurso no liberado o "pegado" por un run abortado → patrón de `generation.md` §"4. Idempotencia OBLIGATORIA"; verificar **2 ejecuciones seguidas** en verde sin limpiar la BD.
   - **Locator** desactualizado o ambiguo (texto/rol que no casa, varios matches).
   - **Timing** (se asierta antes de que la UI actualice) → `await expect(...)`, **nunca** `waitForTimeout` (→ `generation.md` §"5. Plantilla literal del `.spec.ts`").
   - **Equivalencia semántica de textos** (mismo mensaje con otras palabras u otro idioma es/ca) → regex con ambas variantes, **sin** debilitar la aserción.
   - **Auth**: selectores de login/logout que no casan con la UI real → ajustar el helper, que es test code (→ `generation.md` §"3. Ciclo de autenticación").
2. **Fallo de la app** (la UI no hace lo que la descripción ya depurada espera) → **NO sanable** aquí: es una **posible regresión de la app**. Devuelve `UNRESOLVED` con el detalle (no `REGRESION`, que es solo de la puerta de regresión del motor). **MUST NOT** ocultarla debilitando o borrando aserciones.

---

## 2. Qué MUST NOT hacer

- **MUST NOT** modificar Java (`src/main/...`) ni `.sdd/`; **MUST NOT** borrar ni relajar aserciones del `## Resultado esperado`; **MUST** `browser_close` al terminar → `README.md` §"2. Roles".
- **MUST NOT** añadir `waitForTimeout` como parche de timing → `generation.md` §"5. Plantilla literal del `.spec.ts`".

---

## 3. Cómo diagnosticar

1. Lee la **salida de `npx playwright test`** (error, locator que falló, línea) y el extracto del log de la app que te pase el motor.
2. Lee el `.spec.ts` y su `.desc.md` (autocontenido) para confirmar qué debería pasar.
3. Si necesitas ver la UI real: `browser_snapshot`, `browser_generate_locator`, `browser_console_messages`, `browser_network_requests` contra la app levantada.
4. Aplica el arreglo **mínimo** (locator, espera correcta, regex es/ca, o el helper de auth).

---

## 4. Respuesta (token literal)

Responde **exactamente** una de estas líneas (+ 1 línea de resumen opcional):

- `CORREGIDO: {T-NNN}` — ajustaste el `.spec.ts` (o `_support/auth.ts`) y debería pasar.
- `UNRESOLVED: {T-NNN} — {motivo}` — el fallo no es del `.spec.ts`: posible regresión de la app o recurso del entorno. El motor lo registra y salta el test; tu trabajo es **reportarlo con precisión** (qué esperaba la descripción vs. qué hace la app).

- ✅ CORRECTO: `CORREGIDO: T-005` — el botón era "Quitar", no "Eliminar"; ajustado el locator por rol.
- ✅ CORRECTO: `UNRESOLVED: T-014 — la pantalla de notas del alumno no carga (500 en /ws/rest/...); posible regresión de la app`
- ❌ INCORRECTO: `Arreglado ✅` (token no parseable), borrar una aserción del resultado esperado, editar un servicio Java.
