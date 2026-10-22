# Sanación: arreglar un `.spec.ts` de expediente que falla

Lo lee el **sanador** (§2.3 del `README.md`).
Tarea: dado un `.spec.ts` rojo (o declarado `INFIEL` por el verificador), arreglar el `.spec.ts` (o `_support/auth.ts`) para que pase, sin tocar el código ni los XML del trámite (→ `README.md` §2).

Carga `/k-playwright` si necesitas refrescar locators y lee `README.md` §3.2 (la UI de un expediente).

---

## 1. Premisa de origen del fallo

La descripción ya pasó al depurarse con `/sdd-debug-with-test-e2e-desc`: el comportamiento esperado es **correcto**.
Distingue el origen:

1. **Fallo del `.spec.ts`** (lo habitual) → **sanable**. Causas por frecuencia:

| Síntoma | Causa | Arreglo |
|---|---|---|
| Todo readonly y sin botones (causa #1) | usuario sin el perfil del estado: la vista genérica significa que el servidor no le da ese perfil (`README.md` §3.2) | usar el usuario que los `Given` indican para el tramo; si el diseño no da ninguno con ese perfil → `UNRESOLVED` (fallo de diseño) |
| El expediente «no aparece» | lista equivocada (→ `README.md` §3.2: «En tramitación», «Finalizados»/«Cerrados», lista de la unidad) | localizarlo siempre por su número en la lista correcta |
| RED al reejecutar (causa #1; BD compartida) | no idempotente: `.first()`, nombre del trámite o contar filas | capturar el número de expediente y localizar por él (→ `generation.md` §5) |
| «Cannot find module» | profundidad del import de `_support/auth` | contar los segmentos reales (→ `generation.md` §7) |
| Aserción sobre «Fase»/«Estado» falla | `getByText`/`toBeVisible` sobre un input readonly | `toHaveValue` (→ `generation.md` §7) |
| Locator no encontrado o ambiguo | el **título** del botón del footer no coincide con el `.desc.md`, o hay varios matches | corregir el locator |
| Se asierta antes de que se repinte la vista | timing | `await expect(...)`, nunca `waitForTimeout`; `EXIT`/`DELETE` recargan la app entera (→ `README.md` §3.2) |
| El mensaje real dice lo mismo con otras palabras o en ca | equivalencia semántica/idioma | regex con ambas variantes, **sin** debilitar la aserción |
| Falla el login/logout | selectores del helper `_support/auth.ts` | ajustar el helper solo si de verdad está roto (→ `generation.md` §4) |
| `INFIEL` del verificador | falta una aserción | añadirla: la de no-transición en `Tipo: error`, la de fase/estado en `happy` (→ `generation.md` §6) |

2. **Fallo de la app** (la UI no hace lo que la descripción ya depurada espera) → **NO sanable** aquí: es una **posible regresión de la app**.
   Devuelve `UNRESOLVED` con el detalle y el motivo «posible regresión de la app» (no `REGRESION`, que es solo de la puerta de regresión del motor).
   **MUST NOT** ocultarla debilitando o borrando aserciones.
   - Señal inequívoca: «No existe la vista en el expediente», un `500` al pulsar el botón del footer, o el expediente que transiciona a un estado distinto del declarado en `Hasta`.

---

## 2. Qué MUST NOT hacer

- Modificar Java/Kotlin, los XML del trámite ni `.sdd/`; relajar o borrar aserciones → `README.md` §2.
  En particular **MUST NOT** quitar la aserción de no-transición de un `Tipo: error` (→ `generation.md` §6).
- **MUST NOT** sustituir un tramo de la UI por una llamada REST: el test dejaría de probar la máquina de estados (→ `generation.md` §3).
- **MUST NOT** añadir `waitForTimeout` (→ `generation.md` §7).
- **MUST NOT** reescribir `_support/auth.ts` para adaptarlo a este test: es compartido (→ `generation.md` §8).
- `browser_close` al terminar → `README.md` §2.

---

## 3. Cómo diagnosticar

1. Lee la salida de `npx playwright test` (error, locator, línea) **o** el motivo `INFIEL`, y el extracto del log de la app que te pase el motor.
2. Lee el `.spec.ts` y su `.desc.md`: los siete campos de cabecera te dan el camino exacto.
3. Si necesitas ver la UI real: `browser_snapshot`, `browser_generate_locator`, `browser_console_messages`, `browser_network_requests` contra la app levantada.
4. Aplica el arreglo **mínimo** de la tabla de §1.
5. Comprueba la idempotencia: **2 ejecuciones seguidas** en verde sin limpiar la BD.

**Si el test es `Manual: sí`** (`README.md` §3.4, `generation.md` §6.1) solo llegas aquí por un `INFIEL`: el motor no lo ejecuta.
**MUST NOT** ejecutarlo tú (se quedaría colgado esperando a una persona) ni quitarle el tag `@manual`, su `test.setTimeout(...)` o su puerta manual para "poder probarlo": arregla lo que el verificador señale y responde `CORREGIDO`.

---

## 4. Respuesta (token literal)

Responde **exactamente** una de estas líneas (+ 1 línea de resumen opcional):

- `CORREGIDO: {T-NNN}` — ajustaste el `.spec.ts` (o `_support/auth.ts`) y debería pasar.
- `UNRESOLVED: {T-NNN} — {motivo}` — el fallo no es del `.spec.ts`: posible regresión de la app o falta un recurso del entorno.
  El motor lo registra y salta el test; tu trabajo es reportarlo con precisión (qué esperaba la descripción vs. qué hace la app).
  **MUST NOT** devolver `UNRESOLVED` alegando que el paso no es automatizable: eso lo resuelve el tag `@manual` (→ `generation.md` §9).

- ✅ CORRECTO: `CORREGIDO: T-005` — buscaba el expediente en «Mis trámites → Pendientes de mí» cuando ya esperaba al centro; ahora lo abre desde «En tramitación».
- ✅ CORRECTO: `UNRESOLVED: T-014 — al pulsar el botón del evento la app responde «No existe la vista en el expediente»; falta el form genérico del estado de destino; posible regresión de la app`
- ❌ INCORRECTO: `Arreglado ✅` (token no parseable), borrar la aserción de no-transición de un test de error, editar el `views.xml` de la fase para añadir el form que falta.
